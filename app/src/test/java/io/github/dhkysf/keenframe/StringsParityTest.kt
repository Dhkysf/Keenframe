package io.github.dhkysf.keenframe

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringsParityTest {

    private val placeholderRegex = Regex("""%\d+\$[sd]""")

    @Test
    fun `english and indonesian strings match keys and placeholders`() {
        val enFile = resolveResFile("src/main/res/values/strings.xml")
        val idFile = resolveResFile("src/main/res/values-in/strings.xml")

        val en = parseStrings(enFile)
        val id = parseStrings(idFile)

        val missingInId = en.strings.keys - id.strings.keys
        val extraInId = id.strings.keys - en.strings.keys
        assertTrue(missingInId.isEmpty(), "Missing in values-in/strings.xml: $missingInId")
        assertTrue(extraInId.isEmpty(), "Extra in values-in/strings.xml: $extraInId")

        for ((key, enVal) in en.strings) {
            val idVal = id.strings.getValue(key)
            assertTrue(enVal.isNotBlank(), "Blank English string: $key")
            assertTrue(idVal.isNotBlank(), "Blank Indonesian string: $key")
            assertEquals(
                placeholders(enVal),
                placeholders(idVal),
                "Format placeholder mismatch for string '$key'"
            )
        }

        assertEquals(en.plurals.keys, id.plurals.keys, "Plurals keys mismatch")
        for ((key, enItems) in en.plurals) {
            val idItems = id.plurals.getValue(key)
            assertEquals(enItems.keys, idItems.keys, "Plural quantities mismatch for '$key'")
            for ((qty, enVal) in enItems) {
                assertEquals(
                    placeholders(enVal),
                    placeholders(idItems.getValue(qty)),
                    "Format placeholder mismatch for plural '$key[$qty]'"
                )
            }
        }
    }

    private fun placeholders(value: String): List<String> =
        placeholderRegex.findAll(value).map { it.value }.sorted().toList()

    private fun resolveResFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromRoot = File("app/$relativePath")
        if (fromRoot.exists()) return fromRoot
        error("Could not find $relativePath from ${File(".").absolutePath}")
    }

    private data class ParsedResources(
        val strings: Map<String, String>,
        val plurals: Map<String, Map<String, String>>
    )

    private fun parseStrings(file: File): ParsedResources {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings = linkedMapOf<String, String>()
        val plurals = linkedMapOf<String, Map<String, String>>()

        val stringNodes = doc.getElementsByTagName("string")
        for (i in 0 until stringNodes.length) {
            val el = stringNodes.item(i) as Element
            strings[el.getAttribute("name")] = el.textContent
        }

        val pluralNodes = doc.getElementsByTagName("plurals")
        for (i in 0 until pluralNodes.length) {
            val el = pluralNodes.item(i) as Element
            val items = linkedMapOf<String, String>()
            val itemNodes = el.getElementsByTagName("item")
            for (j in 0 until itemNodes.length) {
                val item = itemNodes.item(j) as Element
                items[item.getAttribute("quantity")] = item.textContent
            }
            plurals[el.getAttribute("name")] = items
        }

        return ParsedResources(strings, plurals)
    }
}
