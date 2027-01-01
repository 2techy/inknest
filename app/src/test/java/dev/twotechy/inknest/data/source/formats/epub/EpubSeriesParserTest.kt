package dev.twotechy.inknest.data.source.formats.epub

import dev.twotechy.inknest.data.source.formats.xml.XmlNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpubSeriesParserTest {
    private fun meta(text: String = "", vararg attrs: Pair<String, String>) =
        XmlNode("meta", attrs.toMap()).also { it.text.append(text) }
    private fun metadata(vararg nodes: XmlNode) =
        XmlNode("metadata", emptyMap()).also { it.children.addAll(nodes) }

    @Test fun calibreSeriesKeepsFractionalPositionsAndTrimsNames() {
        val result = epubSeries(
            metadata(
                meta("", "name" to "calibre:series", "content" to "  The Cycle  "),
                meta("", "name" to "calibre:series_index", "content" to "0.5"),
            ),
        )
        assertEquals("The Cycle" to 0.5, result)
    }

    @Test fun epub3RefinementsBelongToTheirCollectionAndTakePrecedence() {
        val result = epubSeries(
            metadata(
                meta("Box set", "property" to "belongs-to-collection", "id" to "set"),
                meta("set", "property" to "collection-type", "refines" to "#set"),
                meta("99", "property" to "group-position", "refines" to "#set"),
                meta("Cycle", "property" to "belongs-to-collection", "id" to "cycle"),
                meta("series", "property" to "collection-type", "refines" to "#cycle"),
                meta("2.5", "property" to "group-position", "refines" to "#cycle"),
                meta("", "name" to "calibre:series", "content" to "Legacy"),
            ),
        )
        assertEquals("Cycle" to 2.5, result)
    }

    @Test fun invalidOrMissingPositionKeepsSeriesWithoutInventingOrder() {
        for (value in listOf("NaN", "Infinity", "-1", "book two", "")) {
            assertEquals(
                "Cycle" to null,
                epubSeries(
                    metadata(
                        meta("", "name" to "calibre:series", "content" to "Cycle"),
                        meta("", "name" to "calibre:series_index", "content" to value),
                    ),
                ),
            )
        }
        assertNull(epubSeries(metadata(meta("Set", "property" to "belongs-to-collection"))))
        assertNull(epubSeries(metadata(meta("", "name" to "calibre:series", "content" to " "))))
    }
}
