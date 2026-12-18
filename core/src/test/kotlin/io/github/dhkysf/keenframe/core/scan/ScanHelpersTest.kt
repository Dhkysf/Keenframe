package io.github.dhkysf.keenframe.core.scan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScanHelpersTest {

    @Test
    fun customModelIdValidation() {
        assertTrue(isValidCustomModelId("gemini-3.5-flash-lite"))
        assertTrue(isValidCustomModelId("gemini-4.0-pro"))
        assertTrue(isValidCustomModelId("a1"))
        assertFalse(isValidCustomModelId(""))
        assertFalse(isValidCustomModelId("-gemini"))
        assertFalse(isValidCustomModelId(".gemini"))
        assertFalse(isValidCustomModelId("Gemini-4"))
        assertFalse(isValidCustomModelId("gemini 4"))
        assertFalse(isValidCustomModelId("gemini/4"))
    }

    @Test
    fun resolveModelPresetsAndCustom() {
        assertEquals(
            "gemini-3.5-flash-lite" to "minimal",
            resolveModel(ModelChoice.FAST, "")
        )
        assertEquals(
            "gemini-4-hydrogen" to "low",
            resolveModel(ModelChoice.BETTER, "")
        )
        assertEquals(
            "gemini-4-custom" to "low",
            resolveModel(ModelChoice.CUSTOM, "  gemini-4-custom  ")
        )
        assertEquals(
            "gemini-3.5-flash-lite" to "minimal",
            resolveModel(ModelChoice.CUSTOM, "INVALID")
        )
    }

    @Test
    fun scanLanguageMapping() {
        assertEquals("Indonesian", scanLanguageForLocale("id"))
        assertEquals("Indonesian", scanLanguageForLocale("in"))
        assertEquals("Indonesian", scanLanguageForLocale("IN"))
        assertEquals("English", scanLanguageForLocale("en"))
        assertEquals("English", scanLanguageForLocale("fr"))
    }

    @Test
    fun validateScanJsonWrapper() {
        assertEquals(
            ScanOutcome.Failed("EMPTY"),
            validateScanJson("   ", 1.0 / 6.0, -2.0, 2.0)
        )
        assertEquals(
            ScanOutcome.Failed("BAD_JSON"),
            validateScanJson("{not json", 1.0 / 6.0, -2.0, 2.0)
        )
        val s01 = javaClass.getResource("/scan/responses/S01.json")!!.readText()
        val ok = assertIs<ScanOutcome.Ok>(validateScanJson(s01, 1.0 / 6.0, -2.0, 2.0))
        assertEquals("red boat", ok.subject)

        assertEquals(
            ScanOutcome.Failed("EMPTY"),
            validateScanResponse(ScanProvider.OPENROUTER, "   ", 1.0 / 6.0, -2.0, 2.0)
        )
        assertEquals(
            ScanOutcome.Failed("BAD_JSON"),
            validateScanResponse(ScanProvider.OPENROUTER, "{not json", 1.0 / 6.0, -2.0, 2.0)
        )
        val po01 = javaClass.getResource("/scan/providers/responses/PO01.json")!!.readText()
        val poOk = assertIs<ScanOutcome.Ok>(
            validateScanResponse(ScanProvider.OPENROUTER, po01, 1.0 / 6.0, -2.0, 2.0)
        )
        assertEquals("red boat", poOk.subject)
    }

    @Test
    fun requestBodyJsonHelper() {
        val getReq = buildTestKeyRequest("gemini-3.5-flash-lite", "k")
        assertNull(getReq.bodyJson())

        val postReq = buildScanRequest(
            model = "gemini-3.5-flash-lite",
            thinkingLevel = "minimal",
            apiKey = "k",
            jpegBase64 = "abc",
            language = "English",
            aspect = "3:4",
            zoom = 1.0,
            zoomMin = 1.0,
            zoomMax = 10.0,
            mode = "thirds"
        )
        assertNotNull(postReq.bodyJson())
    }
}
