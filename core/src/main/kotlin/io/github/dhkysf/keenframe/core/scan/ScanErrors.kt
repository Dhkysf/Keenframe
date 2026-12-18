package io.github.dhkysf.keenframe.core.scan

sealed interface HttpFailure {
    data class Status(val code: Int, val body: String?) : HttpFailure
    data object Offline : HttpFailure
    data object Timeout : HttpFailure
}

fun mapScanError(f: HttpFailure): String = when (f) {
    HttpFailure.Offline -> "OFFLINE"
    HttpFailure.Timeout -> "TIMEOUT"
    is HttpFailure.Status -> when {
        f.code == 400 && f.body?.contains("API_KEY_INVALID") == true -> "KEY_INVALID"
        f.code == 400 -> "BAD_REQUEST"
        f.code == 401 || f.code == 403 -> "KEY_REJECTED"
        f.code == 404 -> "MODEL_NOT_FOUND"
        f.code == 429 -> "QUOTA"
        f.code in 500..599 -> "SERVER"
        else -> "UNKNOWN"
    }
}
