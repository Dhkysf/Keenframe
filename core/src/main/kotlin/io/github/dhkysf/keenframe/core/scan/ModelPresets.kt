package io.github.dhkysf.keenframe.core.scan

data class ProviderPreset(val modelId: String, val effort: String?)

enum class ScanProvider(
    val displayName: String,
    val keyHint: String,
    val consoleUrl: String,
    val fast: ProviderPreset,
    val better: ProviderPreset,
    val customEffort: String?
) {
    GEMINI(
        displayName = "Gemini",
        keyHint = "AIza\u2026",
        consoleUrl = "https://aistudio.google.com/",
        fast = ProviderPreset("gemini-3.5-flash-lite", "minimal"),
        better = ProviderPreset("gemini-4-hydrogen", "low"),
        customEffort = "low"
    ),
    OPENAI(
        displayName = "OpenAI",
        keyHint = "sk-\u2026",
        consoleUrl = "https://platform.openai.com/usage",
        fast = ProviderPreset("gpt-6-luna", "none"),
        better = ProviderPreset("gpt-6.1-terra", "low"),
        customEffort = "low"
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        keyHint = "sk-or-\u2026",
        consoleUrl = "https://openrouter.ai/activity",
        fast = ProviderPreset("nvidia/nemotron-3.5-super-vl:free", null),
        better = ProviderPreset("google/gemma-4-31b-it:free", null),
        customEffort = null
    ),
    ANTHROPIC(
        displayName = "Anthropic",
        keyHint = "sk-ant-\u2026",
        consoleUrl = "https://platform.claude.com/",
        fast = ProviderPreset("claude-haiku-5-5", "low"),
        better = ProviderPreset("claude-sonnet-5-5", "low"),
        customEffort = "low"
    )
}

const val CUSTOM_THINKING_LEVEL = "low"

enum class ModelChoice {
    FAST,
    BETTER,
    CUSTOM
}

private val CUSTOM_MODEL_ID_REGEX = Regex("^[a-z0-9][a-z0-9.\\-]*$")
private val OPENROUTER_MODEL_ID_REGEX = Regex("^[a-z0-9][a-z0-9._:/\\-]*$")

fun isValidCustomModelId(id: String): Boolean = CUSTOM_MODEL_ID_REGEX.matches(id)

fun isValidCustomModelId(provider: ScanProvider, id: String): Boolean = when (provider) {
    ScanProvider.OPENROUTER -> OPENROUTER_MODEL_ID_REGEX.matches(id)
    else -> CUSTOM_MODEL_ID_REGEX.matches(id)
}

fun resolveModel(provider: ScanProvider, choice: ModelChoice, customModelId: String): ProviderPreset =
    when (choice) {
        ModelChoice.FAST -> provider.fast
        ModelChoice.BETTER -> provider.better
        ModelChoice.CUSTOM -> {
            val trimmed = customModelId.trim()
            if (isValidCustomModelId(provider, trimmed)) {
                ProviderPreset(trimmed, provider.customEffort)
            } else {
                provider.fast
            }
        }
    }

fun resolveModel(choice: ModelChoice, customModelId: String): Pair<String, String> {
    val preset = resolveModel(ScanProvider.GEMINI, choice, customModelId)
    return preset.modelId to (preset.effort ?: CUSTOM_THINKING_LEVEL)
}
