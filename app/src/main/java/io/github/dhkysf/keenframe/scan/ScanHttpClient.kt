package io.github.dhkysf.keenframe.scan

import android.os.SystemClock
import android.util.Log
import io.github.dhkysf.keenframe.core.scan.HttpFailure
import io.github.dhkysf.keenframe.core.scan.SCAN_RETRY_DELAY_MS
import io.github.dhkysf.keenframe.core.scan.SCAN_TIMEOUT_MS
import io.github.dhkysf.keenframe.core.scan.ScanHttpRequest
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import io.github.dhkysf.keenframe.core.scan.bodyJson
import io.github.dhkysf.keenframe.core.scan.mapScanError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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

sealed interface ScanHttpResult {
    data class Success(val body: String) : ScanHttpResult
    data class Error(val code: String) : ScanHttpResult
}

object ScanHttpClient {

    suspend fun execute(
        provider: ScanProvider,
        modelId: String,
        request: ScanHttpRequest,
        retryOnServerError: Boolean
    ): ScanHttpResult = withContext(Dispatchers.IO) {
        val startMs = SystemClock.elapsedRealtime()
        try {
            withTimeout(SCAN_TIMEOUT_MS) {
                val first = executeOnce(provider, modelId, request, startMs)
                if (retryOnServerError && first is ScanHttpResult.Error && first.code == "SERVER") {
                    delay(SCAN_RETRY_DELAY_MS)
                    executeOnce(provider, modelId, request, startMs)
                } else {
                    first
                }
            }
        } catch (_: TimeoutCancellationException) {
            val dur = SystemClock.elapsedRealtime() - startMs
            val code = mapScanError(provider, HttpFailure.Timeout)
            Log.w("Keenframe", "Scan provider=${provider.name} model=$modelId error=$code durationMs=$dur")
            ScanHttpResult.Error(code)
        }
    }

    private suspend fun executeOnce(
        provider: ScanProvider,
        modelId: String,
        request: ScanHttpRequest,
        startMs: Long
    ): ScanHttpResult = withContext(Dispatchers.IO) {
        val connRef = AtomicReference<HttpURLConnection?>(null)
        val handle = coroutineContext.job.invokeOnCompletion {
            connRef.getAndSet(null)?.disconnect()
        }
        try {
            val conn = URL(request.url).openConnection() as HttpURLConnection
            connRef.set(conn)
            coroutineContext.ensureActive()
            conn.apply {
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

            val status = conn.responseCode
            val dur = SystemClock.elapsedRealtime() - startMs
            if (status in 200..299) {
                val body = conn.inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                Log.i("Keenframe", "Scan provider=${provider.name} model=$modelId status=$status durationMs=$dur")
                ScanHttpResult.Success(body)
            } else {
                val errBody = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                val code = mapScanError(provider, HttpFailure.Status(status, errBody))
                Log.w("Keenframe", "Scan provider=${provider.name} model=$modelId status=$status error=$code durationMs=$dur")
                ScanHttpResult.Error(code)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SocketTimeoutException) {
            val dur = SystemClock.elapsedRealtime() - startMs
            val code = mapScanError(provider, HttpFailure.Timeout)
            Log.w("Keenframe", "Scan provider=${provider.name} model=$modelId error=$code durationMs=$dur")
            ScanHttpResult.Error(code)
        } catch (_: UnknownHostException) {
            logOffline(provider, modelId, startMs)
        } catch (_: ConnectException) {
            coroutineContext.ensureActive()
            logOffline(provider, modelId, startMs)
        } catch (_: NoRouteToHostException) {
            logOffline(provider, modelId, startMs)
        } catch (_: Exception) {
            coroutineContext.ensureActive()
            val dur = SystemClock.elapsedRealtime() - startMs
            Log.w("Keenframe", "Scan provider=${provider.name} model=$modelId error=UNKNOWN durationMs=$dur")
            ScanHttpResult.Error("UNKNOWN")
        } finally {
            handle.dispose()
            connRef.getAndSet(null)?.disconnect()
        }
    }

    private fun logOffline(provider: ScanProvider, modelId: String, startMs: Long): ScanHttpResult {
        val dur = SystemClock.elapsedRealtime() - startMs
        val code = mapScanError(provider, HttpFailure.Offline)
        Log.w("Keenframe", "Scan provider=${provider.name} model=$modelId error=$code durationMs=$dur")
        return ScanHttpResult.Error(code)
    }
}
