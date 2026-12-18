package io.github.dhkysf.keenframe.scan

import android.os.SystemClock
import android.util.Log
import io.github.dhkysf.keenframe.core.scan.HttpFailure
import io.github.dhkysf.keenframe.core.scan.SCAN_RETRY_DELAY_MS
import io.github.dhkysf.keenframe.core.scan.SCAN_TIMEOUT_MS
import io.github.dhkysf.keenframe.core.scan.ScanHttpRequest
import io.github.dhkysf.keenframe.core.scan.bodyJson
import io.github.dhkysf.keenframe.core.scan.mapScanError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicReference

sealed interface GeminiResult {
    data class Success(val body: String) : GeminiResult
    data class Error(val code: String) : GeminiResult
}

object GeminiClient {

    suspend fun execute(
        modelId: String,
        request: ScanHttpRequest,
        retryOnServerError: Boolean
    ): GeminiResult = withContext(Dispatchers.IO) {
        val startMs = SystemClock.elapsedRealtime()
        try {
            withTimeout(SCAN_TIMEOUT_MS) {
                val first = executeOnce(modelId, request, startMs)
                if (retryOnServerError && first is GeminiResult.Error && first.code == "SERVER") {
                    delay(SCAN_RETRY_DELAY_MS)
                    executeOnce(modelId, request, startMs)
                } else {
                    first
                }
            }
        } catch (_: TimeoutCancellationException) {
            val dur = SystemClock.elapsedRealtime() - startMs
            Log.w("Keenframe", "Gemini model=$modelId error=TIMEOUT durationMs=$dur")
            GeminiResult.Error(mapScanError(HttpFailure.Timeout))
        }
    }

    private suspend fun executeOnce(
        modelId: String,
        request: ScanHttpRequest,
        startMs: Long
    ): GeminiResult = withContext(Dispatchers.IO) {
        val connRef = AtomicReference<HttpURLConnection?>(null)
        val handle = coroutineContext.job.invokeOnCompletion {
            connRef.getAndSet(null)?.disconnect()
        }
        try {
            val conn = (URL(request.url).openConnection() as HttpURLConnection).apply {
                requestMethod = request.method
                connectTimeout = SCAN_TIMEOUT_MS.toInt()
                readTimeout = SCAN_TIMEOUT_MS.toInt()
                useCaches = false
                for ((k, v) in request.headers) {
                    setRequestProperty(k, v)
                }
                val bodyStr = request.bodyJson()
                if (bodyStr != null) {
                    doOutput = true
                    outputStream.use { out ->
                        out.write(bodyStr.toByteArray(Charsets.UTF_8))
                    }
                }
            }
            connRef.set(conn)

            val status = conn.responseCode
            val dur = SystemClock.elapsedRealtime() - startMs
            if (status in 200..299) {
                val body = conn.inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                Log.i("Keenframe", "Gemini model=$modelId status=$status durationMs=$dur")
                GeminiResult.Success(body)
            } else {
                val errBody = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                val code = mapScanError(HttpFailure.Status(status, errBody))
                Log.w("Keenframe", "Gemini model=$modelId status=$status error=$code durationMs=$dur")
                GeminiResult.Error(code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            val dur = SystemClock.elapsedRealtime() - startMs
            val code = mapScanError(HttpFailure.Timeout)
            Log.w("Keenframe", "Gemini model=$modelId error=$code durationMs=$dur")
            GeminiResult.Error(code)
        } catch (e: UnknownHostException) {
            logOffline(modelId, startMs)
        } catch (e: ConnectException) {
            logOffline(modelId, startMs)
        } catch (e: NoRouteToHostException) {
            logOffline(modelId, startMs)
        } catch (_: Exception) {
            val dur = SystemClock.elapsedRealtime() - startMs
            Log.w("Keenframe", "Gemini model=$modelId error=UNKNOWN durationMs=$dur")
            GeminiResult.Error("UNKNOWN")
        } finally {
            handle.dispose()
            connRef.getAndSet(null)?.disconnect()
        }
    }

    private fun logOffline(modelId: String, startMs: Long): GeminiResult {
        val dur = SystemClock.elapsedRealtime() - startMs
        val code = mapScanError(HttpFailure.Offline)
        Log.w("Keenframe", "Gemini model=$modelId error=$code durationMs=$dur")
        return GeminiResult.Error(code)
    }
}
