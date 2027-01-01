package dev.twotechy.inknest.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.ReadingItem
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkLibraryTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun LibraryBooks(
    state: LibraryUiState,
    actions: LibraryActions,
    header: @Composable () -> Unit,
) {
    val options = state.options
    // Keep the index scroll state across shelf changes. Only books depend on the shelf sort.
    val (index, seriesGrid) = key(
        options.query,
        options.filter,
        options.folderUri,
        options.browse,
    ) {
        rememberLazyListState() to rememberLazyGridState()
    }
    val (list, grid) = key(
        options.query,
        options.filter,
        options.folderUri,
        options.browse,
        options.shelfKey,
        options.sort,
    ) {
        rememberLazyListState() to rememberLazyGridState()
    }
    if (state.collectionIndex &&
        !(state.seriesIndex && state.options.viewMode == LibraryViewMode.Grid)
    ) {
        LibraryCollectionIndex(state, actions, header, index)
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val gap = InkSpacing.lg
        val width = InkLibraryTokens.minCellWidth * fontScale
        val columns = ((maxWidth + gap) / (width + gap)).toInt().coerceAtLeast(1)
        if (state.options.viewMode == LibraryViewMode.Grid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = if (state.seriesIndex) seriesGrid else grid,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(InkSpacing.lg),
            ) {
                item(key = "controls", span = {
                    GridItemSpan(maxLineSpan)
                }, contentType = "controls") {
                    header()
                }
                if (state.seriesIndex) {
                    items(state.series, key = LibrarySeries::key, contentType = { "series" }) {
                        LibrarySeriesCard(it) { actions.series(it) }
                    }
                } else {
                    items(state.books, key = ReadingItem::libraryKey, contentType = { "book" }) {
                        LibraryGridBook(
                            it,
                            {
                                actions.open(it)
                            },
                            { actions.details(it) },
                            inSeries =
                                options.seriesKey != null,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(InkSpacing.md),
            ) {
                item(key = "controls", contentType = "controls") { header() }
                items(state.books, key = ReadingItem::libraryKey, contentType = { "book" }) {
                    LibraryListBook(
                        it,
                        { actions.open(it) },
                        { actions.details(it) },
                        inSeries =
                            options.seriesKey != null,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryCollectionIndex(
    state: LibraryUiState,
    actions: LibraryActions,
    header: @Composable () -> Unit,
    index: LazyListState,
) {
    LazyColumn(
        state = index,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(InkSpacing.md),
    ) {
        item(key = "controls") { header() }
        if (state.seriesIndex) {
            itemsIndexed(state.series, key = { _, series -> series.key }) { row, series ->
                LibraryCollectionRow(
                    series.name ?: stringResource(R.string.library_no_series),
                    series.count,
                ) { actions.series(series) }
                if (row < state.series.lastIndex) {
                    HorizontalDivider(
                        thickness = InkBorder.thin,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        } else {
            items(state.authors, key = LibraryAuthor::key) {
                LibraryCollectionRow(
                    it.name ?: stringResource(R.string.library_unknown_author),
                    it.count,
                ) { actions.author(it) }
            }
        }
    }
}

private fun ReadingItem.libraryKey() = id.sourceId + ":" + id.path
