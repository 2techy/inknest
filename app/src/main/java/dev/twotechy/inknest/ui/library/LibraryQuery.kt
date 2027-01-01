package dev.twotechy.inknest.ui.library

import dev.twotechy.inknest.data.repository.library.LibraryCatalog
import dev.twotechy.inknest.data.repository.library.LibraryFolder
import dev.twotechy.inknest.model.ReadingItem
import dev.twotechy.inknest.model.ReadingStatus
import java.util.Locale

// The repository's list order is the source history order; never infer identity from a title.
internal fun selectLibraryBooks(
    books: List<ReadingItem>,
    options: LibraryOptions,
): List<ReadingItem> {
    val query = options.query.trim()
    return books.withIndex().filter { (_, book) ->
        book.matches(options.filter) && book.matches(query)
    }.sortedWith(
        bookOrder(options.sort).thenBy { it.index }
            .thenBy { it.value.id.sourceId }.thenBy { it.value.id.path },
    )
        .map { it.value }
}

private fun ReadingItem.matches(query: String): Boolean = query.isEmpty() ||
    title.contains(
        query,
        ignoreCase = true,
    ) || author?.contains(query, ignoreCase = true) == true ||
    series?.contains(query, ignoreCase = true) == true

private fun ReadingItem.matches(filter: LibraryFilter): Boolean = when (filter) {
    LibraryFilter.All -> true
    LibraryFilter.Reading -> status == ReadingStatus.Reading
    LibraryFilter.Finished -> status == ReadingStatus.Finished
    LibraryFilter.Unknown -> status == ReadingStatus.Unknown
}

private fun bookOrder(sort: LibrarySort): Comparator<IndexedValue<ReadingItem>> = when (sort) {
    LibrarySort.Recent -> compareByDescending<IndexedValue<ReadingItem>> {
        it.value.lastReadAt !=
            null
    }
        .thenByDescending { it.value.lastReadAt }

    LibrarySort.Title -> compareBy<IndexedValue<ReadingItem>> { it.value.title.isBlank() }
        .thenBy { it.value.title.lowercase(Locale.ROOT) }

    LibrarySort.Series -> librarySeriesOrder

    LibrarySort.Progress -> compareByDescending<IndexedValue<ReadingItem>> {
        it.value.progress !=
            null
    }
        .thenByDescending { it.value.progress }
}

internal fun libraryUiState(catalog: LibraryCatalog, options: LibraryOptions): LibraryUiState {
    val folder = catalog.folders.firstOrNull { it.uri == options.folderUri }
    val scoped = scopedBooks(catalog.books, folder)
    val matches = selectLibraryBooks(scoped, options)
    return LibraryUiState(
        options = options,
        books = selectedShelfBooks(matches, options),
        authors = libraryAuthors(matches),
        series = seriesIndex(matches, options),
        totalCount = scoped.size,
        folders = catalog.folders,
        loading = (folder?.loading ?: catalog.loading) && scoped.isEmpty(),
        notConfigured = !catalog.configured && !catalog.loading,
        error = if (folder == null) catalog.sync.error else folder.sync.error,
        sync = folder?.sync?.copy(running = catalog.sync.running) ?: catalog.sync,
    )
}

private fun scopedBooks(books: List<ReadingItem>, folder: LibraryFolder?): List<ReadingItem> =
    folder?.itemIds?.let { membership ->
        books.filter { it.id in membership }
    } ?: books

private fun selectedShelfBooks(
    books: List<ReadingItem>,
    options: LibraryOptions,
): List<ReadingItem> = books.filter {
    (options.authorKey == null || libraryAuthorKey(it.author) == options.authorKey) &&
        (options.seriesKey == null || librarySeriesKey(it.series) == options.seriesKey)
}

private fun seriesIndex(books: List<ReadingItem>, options: LibraryOptions): List<LibrarySeries> =
    if (options.browse == LibraryBrowse.Series && options.seriesKey == null) {
        librarySeries(books, includeCoverPreviews = options.viewMode == LibraryViewMode.Grid)
    } else {
        emptyList()
    }
