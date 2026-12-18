package io.github.dhkysf.keenframe.core.util

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class FormattersTest {

    @Test
    fun formatEvFormatsPositiveNegativeZeroAndLocale() {
        assertEquals("+0.7", formatEv(0.7))
        assertEquals("\u22121.3", formatEv(-1.3))
        assertEquals("+0.0", formatEv(0.0))
        assertEquals("+0,7", formatEv(0.7, Locale.forLanguageTag("id")))
    }

    @Test
    fun formatZoomFormatsValuesAndLocale() {
        assertEquals("1.0", formatZoom(1.0))
        assertEquals("2.5", formatZoom(2.5))
        assertEquals("2,5", formatZoom(2.5, Locale.forLanguageTag("id")))
    }

    @Test
    fun formatExposureNsFormatsSubSecondSecondsAndZero() {
        assertEquals("1/500 s", formatExposureNs(2_000_000L))
        assertEquals("1/15 s", formatExposureNs(66_666_667L))
        assertEquals("1.00 s", formatExposureNs(1_000_000_000L))
        assertEquals("2.50 s", formatExposureNs(2_500_000_000L))
        assertEquals("0 s", formatExposureNs(0L))
    }

    @Test
    fun formatScanTitleUppercasesFirstLetterAndFallsBack() {
        assertEquals("Red boat", formatScanTitle("red boat", "AI Scan"))
        assertEquals("AI Scan", formatScanTitle("   ", "AI Scan"))
        assertEquals("Coffee", formatScanTitle("Coffee", "AI Scan"))
        assertEquals("Istanbul", formatScanTitle("istanbul", "AI Scan"))
    }
}
