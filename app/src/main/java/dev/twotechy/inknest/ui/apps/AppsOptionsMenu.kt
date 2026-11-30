package dev.twotechy.inknest.ui.apps

import androidx.compose.foundation.layout.Box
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

private enum class AppsMenuPage(val title: Int, val icon: Int) {
    Options(R.string.apps_options, R.drawable.ic_options),
    Layout(R.string.apps_menu_layout, R.drawable.ic_view_grid),
    Sort(R.string.sort_by, R.drawable.ic_library_sort),
}

@Composable
internal fun AppsOptionsMenu(state: AppsUiState, actions: AppsActions) {
    var page by remember { mutableStateOf<AppsMenuPage?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { page = null }
    Box {
        HeaderIconButton(
            AppsMenuPage.Options.icon,
            stringResource(AppsMenuPage.Options.title),
            placement = HeaderIconPlacement.Centered,
        ) { page = AppsMenuPage.Options }
        page?.let { current ->
            ContextMenu(onDismiss = { page = null }, alignToEnd = true) {
                when (current) {
                    AppsMenuPage.Options -> AppsMenuEntries(
                        openPage = { page = it },
                        onOpenHiddenApps = {
                            page = null
                            actions.onOpenHiddenApps()
                        },
                    )

                    AppsMenuPage.Layout, AppsMenuPage.Sort -> {
                        ContextMenuHeader(stringResource(current.title)) {
                            page = AppsMenuPage.Options
                        }
                        if (current == AppsMenuPage.Layout) {
                            AppsLayoutChoices(state.viewMode) { mode ->
                                page = null
                                if (mode != state.viewMode) actions.onToggleViewMode()
                            }
                        } else {
                            AppsSortChoices(state.sort) { sort ->
                                page = null
                                actions.onSortBy(sort)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppsMenuEntries(openPage: (AppsMenuPage) -> Unit, onOpenHiddenApps: () -> Unit) {
    listOf(AppsMenuPage.Layout, AppsMenuPage.Sort).forEach { page ->
        ContextMenuEntryRow(
            ContextMenuEntry(
                stringResource(page.title),
                leadingIcon = page.icon,
                trailingIcon = R.drawable.ic_chevron_right,
            ),
        ) { openPage(page) }
    }
    ContextMenuEntryRow(
        ContextMenuEntry(
            stringResource(R.string.hidden_apps),
            leadingIcon = R.drawable.ic_nav_apps_outline,
            trailingIcon = R.drawable.ic_chevron_right,
        ),
        onClick = onOpenHiddenApps,
    )
}

@Composable
private fun AppsLayoutChoices(selected: AppsViewMode, onSelect: (AppsViewMode) -> Unit) {
    AppsViewMode.entries.forEach { mode ->
        val grid = mode == AppsViewMode.Grid
        ContextMenuEntryRow(
            ContextMenuEntry(
                stringResource(if (grid) R.string.layout_grid else R.string.layout_list),
                selected = mode == selected,
                leadingIcon = if (grid) R.drawable.ic_view_grid else R.drawable.ic_view_list,
            ),
        ) { onSelect(mode) }
    }
}

@Composable
private fun AppsSortChoices(selected: AppsSort, onSelect: (AppsSort) -> Unit) {
    AppsSort.entries.forEach { sort ->
        ContextMenuEntryRow(
            ContextMenuEntry(
                stringResource(sort.label),
                selected = sort == selected,
                leadingIcon = sort.icon,
            ),
        ) { onSelect(sort) }
    }
}
