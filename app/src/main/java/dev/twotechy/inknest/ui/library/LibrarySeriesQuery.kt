package dev.twotechy.inknest.ui.library

import dev.twotechy.inknest.model.ReadingItem
import java.util.Locale

private val seriesWhitespace = Regex("[\\s\\p{Z}]+")
private fun seriesName(value: String?): String? =
    value?.trim()?.replace(seriesWhitespace, " ")?.takeIf(String::isNotEmpty)

internal fun librarySeriesKey(value: String?): String =
    seriesName(value)?.let { "known:" + it.lowercase(Locale.ROOT) } ?: "unknown:"

internal fun librarySeries(books: List<ReadingItem>): List<LibrarySeries> =
    books.groupBy { librarySeriesKey(it.series) }.map { (key, items) ->
        LibrarySeries(
            key,
            seriesName(items.first().series),
            items.size,
            items.withIndex().sortedWith(librarySeriesOrder).take(3).map { it.value.coverUri },
        )
    }.sortedWith(compareBy<LibrarySeries> { it.name == null }.thenBy { it.key })

internal val librarySeriesOrder: Comparator<IndexedValue<ReadingItem>> =
    compareBy<IndexedValue<ReadingItem>> { librarySeriesKey(it.value.series) == "unknown:" }
        .thenBy { librarySeriesKey(it.value.series) }
        .thenBy { it.value.seriesIndex?.takeIf { n -> n.isFinite() && n >= 0 } == null }
        .thenBy { it.value.seriesIndex?.takeIf { n -> n.isFinite() && n >= 0 } }
        .thenBy { it.value.title.lowercase(Locale.ROOT) }
