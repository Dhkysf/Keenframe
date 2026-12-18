package io.github.dhkysf.keenframe.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

fun loadJson(path: String): JsonElement {
    val resourcePath = if (path.startsWith("/")) path else "/$path"
    val stream = object {}.javaClass.getResourceAsStream(resourcePath)
        ?: error("Missing test fixture: $path")
    return Json.parseToJsonElement(stream.bufferedReader().use { it.readText() })
}
