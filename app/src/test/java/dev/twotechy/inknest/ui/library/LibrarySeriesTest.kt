package dev.twotechy.inknest.ui.library

import dev.twotechy.inknest.data.repository.library.LibraryCatalog
import dev.twotechy.inknest.data.repository.library.LibraryFolder
import dev.twotechy.inknest.model.ReadingItem
import dev.twotechy.inknest.model.ReadingItemId
import dev.twotechy.inknest.model.ReadingStatus
import dev.twotechy.inknest.model.ReadingSyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySeriesTest {
    private fun book(id: String, series: String? = "Cycle", index: Double? = null) = ReadingItem(
        ReadingItemId("source", id),
        id,
        "Author",
        null,
        series = series,
        seriesIndex = index,
    )

    @Test fun seriesSortUsesNumericPositionsAndKeepsExactIdentityAndProgress() {
        val books = listOf(
            book("ten", index = 10.0),
            book("two", index = 2.0),
            book("novella", index = 0.5).copy(progress = 42, status = ReadingStatus.Reading),
            book("unknown"),
            book("standalone", series = null),
            book("one", index = 1.0),
        )
        val sorted = selectLibraryBooks(books, LibraryOptions(sort = LibrarySort.Series))
        assertEquals(
            listOf("novella", "one", "two", "ten", "unknown", "standalone"),
            sorted.map {
                it.title
            },
        )
        assertEquals(books.toSet(), sorted.toSet())
        assertEquals(42, sorted.first().progress)
    }

    @Test fun groupingNormalizesWhitespaceAndCaseButDoesNotGuessOrStripAccents() {
        val groups = librarySeries(
            listOf(
                book("a", " Cycle "),
                book("b", "CYCLE"),
                book("c", null),
                book("d", " "),
                book("e", "Cýcle"),
                book("f", "No series"),
            ),
        )
        assertEquals(4, groups.size)
        assertEquals(2, groups.single { it.key == librarySeriesKey("Cycle") }.count)
        assertEquals(2, groups.last().count)
        assertEquals(null, groups.last().name)
    }

    @Test fun folderAndReadingFiltersApplyBeforeSeriesCounts() {
        val first = book("one").copy(status = ReadingStatus.Reading)
        val other = book("two").copy(status = ReadingStatus.Finished)
        val outside = book("three", "Outside").copy(status = ReadingStatus.Reading)
        val folder = LibraryFolder("tree", setOf(first.id, other.id), ReadingSyncStatus(), false)
        val state = libraryUiState(
            LibraryCatalog(
                listOf(first, other, outside),
                configured = true,
                folders = listOf(folder),
            ),
            LibraryOptions(
                query = "cycle",
                filter = LibraryFilter.Reading,
                folderUri = "tree",
                browse = LibraryBrowse.Series,
            ),
        )
        assertTrue(state.seriesIndex)
        assertEquals(1, state.series.single().count)
        assertEquals(listOf(first), state.books)
        assertEquals(listOf(first.coverUri), state.series.single().coverUris)
    }

    @Test fun seriesGroupsAreBuiltOnlyForTheIndexAndListModeSkipsPreviews() {
        val books = listOf(book("one", index = 1.0), book("two", index = 2.0))
        val catalog = LibraryCatalog(books, configured = true)

        assertTrue(libraryUiState(catalog, LibraryOptions()).series.isEmpty())
        val authors = libraryUiState(catalog, LibraryOptions(browse = LibraryBrowse.Authors))
        assertTrue(authors.series.isEmpty())
        val listIndex = libraryUiState(
            catalog,
            LibraryOptions(browse = LibraryBrowse.Series, viewMode = LibraryViewMode.List),
        )
        assertEquals(1, listIndex.series.size)
        assertEquals(2, listIndex.series.single().count)
        assertTrue(listIndex.series.single().coverUris.isEmpty())

        val shelf = libraryUiState(
            catalog,
            LibraryOptions(browse = LibraryBrowse.Series, seriesKey = librarySeriesKey("Cycle")),
        )
        assertTrue(shelf.series.isEmpty())
    }

    @Test fun coverPreviewsUseSeriesOrderAndAreBounded() {
        val books = listOf(
            book("four", index = 4.0).copy(coverUri = "four"),
            book("two", index = 2.0),
            book("one", index = 1.0).copy(coverUri = "one"),
            book("three", index = 3.0).copy(coverUri = "three"),
        )
        val series = librarySeries(books).single()
        assertEquals(4, series.count)
        assertEquals(listOf("one", null, "three"), series.coverUris)
        assertEquals(series.coverUris, librarySeries(books.reversed()).single().coverUris)
        assertTrue(librarySeries(books, includeCoverPreviews = false).single().coverUris.isEmpty())
    }

    @Test fun selectedMissingSeriesRemainsEmptyAndNoSeriesIsSelectable() {
        val books = listOf(book("one", null), book("two", "Other"))
        val catalog = LibraryCatalog(books, configured = true)
        val missing = libraryUiState(
            catalog,
            LibraryOptions(
                browse = LibraryBrowse.Series,
                seriesKey = librarySeriesKey("Missing"),
                seriesName = "Missing",
            ),
        )
        assertTrue(missing.books.isEmpty())
        assertTrue(!missing.seriesIndex)
        val unknown = libraryUiState(
            catalog,
            LibraryOptions(
                browse = LibraryBrowse.Series,
                seriesKey = librarySeriesKey(null),
            ),
        )
        assertEquals(listOf(books.first()), unknown.books)
    }
}
