package io.github.dhkysf.keenframe.core.util

import java.util.Locale
import kotlin.math.abs

fun formatEv(ev: Double, locale: Locale = Locale.ROOT): String {
    val sign = if (ev >= 0.0) "+" else "\u2212"
    return sign + String.format(locale, "%.1f", abs(ev))
}

fun formatZoom(zoom: Double, locale: Locale = Locale.ROOT): String =
    String.format(locale, "%.1f", zoom)

fun formatExposureNs(ns: Long, locale: Locale = Locale.US): String {
    if (ns <= 0L) return "0 s"
    val sec = ns / 1_000_000_000.0
    return if (sec < 1.0) {
        val denom = 1_000_000_000.0 / ns
        String.format(locale, "1/%.0f s", denom)
    } else {
        String.format(locale, "%.2f s", sec)
    }
}

fun formatScanTitle(
    subject: String,
    fallback: String,
    locale: Locale = Locale.ROOT
): String = subject.ifBlank { fallback }.replaceFirstChar { ch ->
    if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
}
