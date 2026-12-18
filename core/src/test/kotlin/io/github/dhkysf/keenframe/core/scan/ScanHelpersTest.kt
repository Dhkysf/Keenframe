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
    fun customModelIdValidationPerProvider() {
        assertTrue(isValidCustomModelId(ScanProvider.OPENROUTER, "nvidia/nemotron-3.5-super-vl:free"))
        assertTrue(isValidCustomModelId(ScanProvider.OPENROUTER, "org/model_v1.2:free"))

        for (provider in listOf(ScanProvider.GEMINI, ScanProvider.OPENAI, ScanProvider.ANTHROPIC)) {
            assertTrue(isValidCustomModelId(provider, "model-1.5"), "$provider valid")
            assertFalse(isValidCustomModelId(provider, "org/model"), "$provider slash")
            assertFalse(isValidCustomModelId(provider, "model:free"), "$provider colon")
            assertFalse(isValidCustomModelId(provider, "model_1"), "$provider underscore")
        }

        for (provider in ScanProvider.entries) {
            assertFalse(isValidCustomModelId(provider, ""), "$provider empty")
            assertFalse(isValidCustomModelId(provider, "Model-1"), "$provider uppercase")
            assertFalse(isValidCustomModelId(provider, "Nvidia/Model"), "$provider uppercase slash")
            assertFalse(isValidCustomModelId(provider, "-model"), "$provider leading dash")
            assertFalse(isValidCustomModelId(provider, ".model"), "$provider leading dot")
            assertFalse(isValidCustomModelId(provider, "model 1"), "$provider space")
        }
    }

    @Test
    fun resolveModelForEveryProvider() {
        for (provider in ScanProvider.entries) {
            assertEquals(provider.fast, resolveModel(provider, ModelChoice.FAST, ""), "$provider FAST")
            assertEquals(provider.better, resolveModel(provider, ModelChoice.BETTER, ""), "$provider BETTER")

            val validCustom = if (provider == ScanProvider.OPENROUTER) "  org/custom_1:free  " else "  custom-model-1.0  "
            assertEquals(
                ProviderPreset(validCustom.trim(), provider.customEffort),
                resolveModel(provider, ModelChoice.CUSTOM, validCustom),
                "$provider valid CUSTOM"
            )

            assertEquals(provider.fast, resolveModel(provider, ModelChoice.CUSTOM, "INVALID"), "$provider invalid CUSTOM")
            assertEquals(provider.fast, resolveModel(provider, ModelChoice.CUSTOM, ""), "$provider empty CUSTOM")
            if (provider != ScanProvider.OPENROUTER) {
                assertEquals(provider.fast, resolveModel(provider, ModelChoice.CUSTOM, "a/b"), "$provider slash CUSTOM")
            }
        }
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

    @Test
    fun providerMetadataPresent() {
        assertEquals("Gemini", ScanProvider.GEMINI.displayName)
        assertEquals("AIza\u2026", ScanProvider.GEMINI.keyHint)
        assertEquals("https://aistudio.google.com/", ScanProvider.GEMINI.consoleUrl)

        assertEquals("OpenAI", ScanProvider.OPENAI.displayName)
        assertEquals("sk-\u2026", ScanProvider.OPENAI.keyHint)
        assertEquals("https://platform.openai.com/usage", ScanProvider.OPENAI.consoleUrl)

        assertEquals("OpenRouter", ScanProvider.OPENROUTER.displayName)
        assertEquals("sk-or-\u2026", ScanProvider.OPENROUTER.keyHint)
        assertEquals("https://openrouter.ai/activity", ScanProvider.OPENROUTER.consoleUrl)

        assertEquals("Anthropic", ScanProvider.ANTHROPIC.displayName)
        assertEquals("sk-ant-\u2026", ScanProvider.ANTHROPIC.keyHint)
        assertEquals("https://platform.claude.com/", ScanProvider.ANTHROPIC.consoleUrl)
    }
}
