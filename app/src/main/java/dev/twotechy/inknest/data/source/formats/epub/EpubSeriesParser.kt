package dev.twotechy.inknest.data.source.formats.epub

import dev.twotechy.inknest.data.source.formats.xml.XmlNode

// EPUB 3 collections must explicitly identify themselves as a series, not a set.
internal fun epubSeries(metadata: XmlNode): Pair<String, Double?>? {
    val nodes = metadata.descendants("meta")
    for (collection in nodes.filter { it.attrs["property"] == "belongs-to-collection" }) {
        val id = collection.attrs["id"] ?: continue
        val refinements = nodes.filter { it.attrs["refines"] == "#$id" }
        if (refinements.none {
                it.attrs["property"] == "collection-type" && it.text.toString().trim() == "series"
            }
        ) {
            continue
        }
        val name = collection.text.toString().trim().takeIf(String::isNotEmpty) ?: continue
        val index = refinements.firstOrNull { it.attrs["property"] == "group-position" }
            ?.text?.toString().seriesNumber()
        return name to index
    }
    val name = nodes.firstOrNull { it.attrs["name"] == "calibre:series" }
        ?.attrs?.get("content")?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val index = nodes.firstOrNull { it.attrs["name"] == "calibre:series_index" }
        ?.attrs?.get("content").seriesNumber()
    return name to index
}

private fun String?.seriesNumber(): Double? =
    this?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
