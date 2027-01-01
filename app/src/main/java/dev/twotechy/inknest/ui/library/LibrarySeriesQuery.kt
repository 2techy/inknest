package dev.twotechy.inknest.ui.library

import dev.twotechy.inknest.model.ReadingItem
import java.util.Locale

private val seriesWhitespace = Regex("[\\s\\p{Z}]+")
private fun seriesName(value: String?): String? =
    value?.trim()?.replace(seriesWhitespace, " ")?.takeIf(String::isNotEmpty)

internal fun librarySeriesKey(value: String?): String =
    seriesName(value)?.let { "known:" + it.lowercase(Locale.ROOT) } ?: "unknown:"

internal fun librarySeries(
    books: List<ReadingItem>,
    includeCoverPreviews: Boolean = true,
): List<LibrarySeries> = books.groupBy { librarySeriesKey(it.series) }.map { (key, items) ->
    LibrarySeries(
        key,
        seriesName(items.first().series),
        items.size,
        if (includeCoverPreviews) seriesCoverPreviews(items) else emptyList(),
    )
}.sortedWith(compareBy<LibrarySeries> { it.name == null }.thenBy { it.key })

private fun seriesCoverPreviews(items: List<ReadingItem>): List<String?> {
    val firstThree = ArrayList<ReadingItem>(4)
    for (book in items) {
        val insertionIndex = firstThree.indexOfFirst {
            seriesPositionOrder.compare(book, it) < 0
        }
        if (insertionIndex >= 0) {
            firstThree.add(insertionIndex, book)
            if (firstThree.size > 3) firstThree.removeAt(3)
        } else if (firstThree.size < 3) {
            firstThree.add(book)
        }
    }
    return firstThree.map { it.coverUri }
}

private val seriesPositionOrder: Comparator<ReadingItem> =
    compareBy<ReadingItem> {
        it.seriesIndex?.takeIf { n -> n.isFinite() && n >= 0 } == null
    }
        .thenBy { it.seriesIndex?.takeIf { n -> n.isFinite() && n >= 0 } }
        .thenBy { it.title.lowercase(Locale.ROOT) }

internal val librarySeriesOrder: Comparator<IndexedValue<ReadingItem>> =
    compareBy<IndexedValue<ReadingItem>> { librarySeriesKey(it.value.series) == "unknown:" }
        .thenBy { librarySeriesKey(it.value.series) }
        .thenBy(seriesPositionOrder) { it.value }
