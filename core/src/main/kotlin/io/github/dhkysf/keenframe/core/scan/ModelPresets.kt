package io.github.dhkysf.keenframe.core.scan

enum class ModelPreset(val modelId: String, val thinkingLevel: String) {
    FAST("gemini-3.5-flash-lite", "minimal"),
    BETTER("gemini-4-hydrogen", "low")
}

const val CUSTOM_THINKING_LEVEL = "low"

enum class ModelChoice {
    FAST,
    BETTER,
    CUSTOM
}

private val CUSTOM_MODEL_ID_REGEX = Regex("^[a-z0-9][a-z0-9.\\-]*$")

fun isValidCustomModelId(id: String): Boolean = CUSTOM_MODEL_ID_REGEX.matches(id)

fun resolveModel(choice: ModelChoice, customModelId: String): Pair<String, String> = when (choice) {
    ModelChoice.FAST -> ModelPreset.FAST.modelId to ModelPreset.FAST.thinkingLevel
    ModelChoice.BETTER -> ModelPreset.BETTER.modelId to ModelPreset.BETTER.thinkingLevel
    ModelChoice.CUSTOM -> {
        val trimmed = customModelId.trim()
        if (isValidCustomModelId(trimmed)) {
            trimmed to CUSTOM_THINKING_LEVEL
        } else {
            ModelPreset.FAST.modelId to ModelPreset.FAST.thinkingLevel
        }
    }
}
