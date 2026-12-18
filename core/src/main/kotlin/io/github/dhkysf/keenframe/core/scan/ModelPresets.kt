package io.github.dhkysf.keenframe.core.scan

enum class ModelPreset(val modelId: String, val thinkingLevel: String) {
    FAST("gemini-3.5-flash-lite", "minimal"),
    BETTER("gemini-4-hydrogen", "low")
}

const val CUSTOM_THINKING_LEVEL = "low"
