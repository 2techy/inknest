package dev.twotechy.inknest.data.source.formats.epub

import dev.twotechy.inknest.data.source.formats.xml.XmlNode

// EPUB 3 collections must explicitly identify themselves as a series, not a set.
internal fun epubSeries(metadata: XmlNode): Pair<String, Double?>? {
    val nodes = metadata.descendants("meta")
    val refinements = nodes.filter { "refines" in it.attrs }.groupBy { it.attrs["refines"] }
    for (collection in nodes.filter { it.attrs["property"] == "belongs-to-collection" }) {
        val id = collection.attrs["id"] ?: continue
        val details = refinements["#$id"].orEmpty()
        if (!details.any { it.isSeriesType() }) continue
        val name = collection.text.toString().trim()
        if (name.isEmpty()) continue
        val index = details.firstOrNull { it.attrs["property"] == "group-position" }
            ?.text?.toString().seriesNumber()
        return name to index
    }
    return calibreSeries(nodes)
}

private fun XmlNode.isSeriesType(): Boolean =
    attrs["property"] == "collection-type" && text.toString().trim() == "series"

private fun calibreSeries(nodes: List<XmlNode>): Pair<String, Double?>? {
    val name = nodes.firstOrNull { it.attrs["name"] == "calibre:series" }
        ?.attrs?.get("content")?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val index = nodes.firstOrNull { it.attrs["name"] == "calibre:series_index" }
        ?.attrs?.get("content").seriesNumber()
    return name to index
}

private fun String?.seriesNumber(): Double? =
    this?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
