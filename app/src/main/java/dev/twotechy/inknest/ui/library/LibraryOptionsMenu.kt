package dev.twotechy.inknest.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.components.ContextMenu
import dev.twotechy.inknest.ui.components.ContextMenuEntry
import dev.twotechy.inknest.ui.components.ContextMenuEntryRow
import dev.twotechy.inknest.ui.components.ContextMenuHeader
import dev.twotechy.inknest.ui.components.HeaderIconButton
import dev.twotechy.inknest.ui.components.HeaderIconPlacement
import dev.twotechy.inknest.ui.settings.sourceFolderLabel

private enum class LibraryMenuPage(val title: Int) {
    Root(R.string.library_options),
    Browse(R.string.library_menu_browse),
    Folders(R.string.book_folders),
    Layout(R.string.library_menu_layout),
    Sort(R.string.sort_by),
}
private data class LibraryMenuChoice(
    val label: String,
    val selected: Boolean,
    val icon: Int? = null,
    val action: () -> Unit,
)

@Composable
internal fun LibraryOptionsMenu(state: LibraryUiState, actions: LibraryActions) {
    var page by remember { mutableStateOf<LibraryMenuPage?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { page = null }
    Box {
        HeaderIconButton(
            R.drawable.ic_options,
            stringResource(R.string.library_options),
            placement = HeaderIconPlacement.Centered,
        ) {
            page =
                LibraryMenuPage.Root
        }
        page?.let { current ->
            ContextMenu(
                onDismiss = {
                    page = null
                },
                alignToEnd = true,
            ) {
                if (current == LibraryMenuPage.Root) {
                    LibraryMenuSections(state) { page = it }
                    HorizontalDivider()
                    ContextMenuEntryRow(
                        ContextMenuEntry(
                            stringResource(R.string.library_refresh),
                            enabled = !state.notConfigured && !state.isRefreshing,
                            leadingIcon = R.drawable.ic_settings_sync,
                        ),
                    ) {
                        page = null
                        actions.refresh()
                    }
                } else {
                    ContextMenuHeader(stringResource(current.title)) { page = LibraryMenuPage.Root }
                    libraryMenuChoices(current, state, actions).forEach { choice ->
                        ContextMenuEntryRow(
                            ContextMenuEntry(
                                choice.label,
                                selected = choice.selected,
                                leadingIcon = choice.icon ?: current.icon(),
                            ),
                        ) {
                            page = null
                            choice.action()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryMenuSections(state: LibraryUiState, select: (LibraryMenuPage) -> Unit) {
    val pages = if (state.seriesIndex) {
        listOf(LibraryMenuPage.Browse, LibraryMenuPage.Folders, LibraryMenuPage.Layout)
    } else if (state.authorIndex) {
        listOf(LibraryMenuPage.Browse, LibraryMenuPage.Folders)
    } else {
        listOf(
            LibraryMenuPage.Browse,
            LibraryMenuPage.Folders,
            LibraryMenuPage.Layout,
            LibraryMenuPage.Sort,
        )
    }
    pages.forEach { page ->
        ContextMenuEntryRow(
            ContextMenuEntry(
                stringResource(page.title),
                leadingIcon = page.icon(),
                trailingIcon = R.drawable.ic_chevron_right,
                enabled = state.folders.isNotEmpty(),
            ),
        ) {
            select(page)
        }
    }
}

@Composable
private fun libraryMenuChoices(
    page: LibraryMenuPage,
    state: LibraryUiState,
    actions: LibraryActions,
): List<LibraryMenuChoice> = when (page) {
    LibraryMenuPage.Browse -> LibraryBrowse.entries.map { mode ->
        LibraryMenuChoice(
            stringResource(
                when (mode) {
                    LibraryBrowse.Books -> R.string.library_all_books
                    LibraryBrowse.Authors -> R.string.library_authors
                    LibraryBrowse.Series -> R.string.library_series
                },
            ),
            mode == state.options.browse,
        ) { actions.browse(mode) }
    }

    LibraryMenuPage.Folders -> (listOf<String?>(null) + state.folders.map { it.uri }).map { uri ->
        LibraryMenuChoice(
            uri?.let(::sourceFolderLabel) ?: stringResource(R.string.all_book_folders),
            uri == state.options.folderUri,
        ) { actions.folder(uri) }
    }

    LibraryMenuPage.Layout -> LibraryViewMode.entries.map { view ->
        val grid = view == LibraryViewMode.Grid
        LibraryMenuChoice(
            stringResource(if (grid) R.string.layout_grid else R.string.layout_list),
            view == state.options.viewMode,
            icon = if (grid) R.drawable.ic_view_grid else R.drawable.ic_view_list,
        ) {
            if (view != state.options.viewMode) actions.toggleView()
        }
    }

    LibraryMenuPage.Sort -> LibrarySort.entries.map { sort ->
        LibraryMenuChoice(stringResource(sort.label()), sort == state.options.sort, sort.icon()) {
            actions.sort(sort)
        }
    }

    LibraryMenuPage.Root -> emptyList()
}

private fun LibrarySort.label() = when (this) {
    LibrarySort.Recent -> R.string.library_sort_recent
    LibrarySort.Title -> R.string.library_sort_title
    LibrarySort.Progress -> R.string.library_sort_progress
    LibrarySort.Series -> R.string.library_sort_series
}

private fun LibrarySort.icon() = when (this) {
    LibrarySort.Recent -> R.drawable.ic_clock
    LibrarySort.Title -> R.drawable.ic_sort_name_ascending
    LibrarySort.Progress -> R.drawable.ic_reading_progress
    LibrarySort.Series -> R.drawable.ic_library_sort
}

private fun LibraryMenuPage.icon(): Int = when (this) {
    LibraryMenuPage.Root, LibraryMenuPage.Browse -> R.drawable.ic_nav_library_outline
    LibraryMenuPage.Folders -> R.drawable.ic_book_folders
    LibraryMenuPage.Layout -> R.drawable.ic_view_grid
    LibraryMenuPage.Sort -> R.drawable.ic_library_sort
}
