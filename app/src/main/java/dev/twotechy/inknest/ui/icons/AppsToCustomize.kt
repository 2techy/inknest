package dev.twotechy.inknest.ui.icons

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.ui.components.ChoiceTabGroup
import dev.twotechy.inknest.ui.components.ConfirmationDialog
import dev.twotechy.inknest.ui.components.ConfirmationPrompt
import dev.twotechy.inknest.ui.theme.InkSpacing

internal fun LazyListScope.appsToCustomize(state: IconUiState, actions: IconActions) {
    item(key = "app_search") {
        IconPickerSearch(
            state.query,
            enabled = !state.saving,
            onQuery = actions.search,
            placeholder = stringResource(R.string.icon_pack_search_apps),
        )
    }
    item(key = "filters") { IconFilters(state, actions.page) }
    if (state.page == IconPage.Custom && state.hasCustomizations) {
        item(key = "reset") { ResetIcons(state, actions.resetAll) }
    }
    val ready = !state.loading && !state.error
    if (state.matches.isEmpty() && ready) {
        item { NoAppsToCustomize(state) }
    }
    items(state.matches, key = AppInfo::componentId) { app ->
        IconPackRow(
            title = app.label,
            enabled = !state.saving,
            leading = { IconPackAppThumbnail(app) },
            preview = { IconSource(state, app) },
            onClick = { actions.edit(app) },
        )
    }
}

@Composable
private fun IconFilters(state: IconUiState, select: (IconPage) -> Unit) {
    val labels = linkedMapOf(
        IconPage.All to filterLabel(R.string.icon_filter_all, state.all.size),
    )
    if (state.active != null || state.page == IconPage.Missing) {
        labels[IconPage.Missing] = filterLabel(R.string.icon_filter_missing, state.missing.size)
    }
    labels[IconPage.Custom] = filterLabel(R.string.icon_filter_custom, state.custom.size)
    ChoiceTabGroup(labels.values.toList(), labels.keys.indexOf(state.page)) {
        if (!state.saving) select(labels.keys.elementAt(it))
    }
}

@Composable
private fun filterLabel(label: Int, count: Int) =
    stringResource(R.string.icon_filter_count, stringResource(label), count)

@Composable
private fun IconSource(state: IconUiState, app: AppInfo) {
    val source = state.sources[app.componentId]
    val text = when {
        source != null -> stringResource(R.string.icon_custom_source, source)
        state.active == null || app in state.missing -> stringResource(R.string.icon_original)
        state.error && !state.writeError -> return
        else -> state.active.label
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun NoAppsToCustomize(state: IconUiState) {
    val message = when {
        state.query.isNotBlank() -> R.string.icon_pack_no_app_results
        state.page == IconPage.Custom -> R.string.icon_pack_custom_empty
        state.page == IconPage.Missing -> R.string.icon_pack_missing_empty
        else -> R.string.icon_pack_no_apps
    }
    Text(
        stringResource(message),
        modifier = Modifier.padding(top = InkSpacing.sm),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun ResetIcons(state: IconUiState, reset: () -> Unit) {
    var confirm by rememberSaveable(state.active?.packageName) { mutableStateOf(false) }
    IconPackRow(
        title = stringResource(R.string.icon_pack_reset_all),
        icon = R.drawable.ic_icon_reset,
        enabled = !state.saving,
        showChevron = false,
        onClick = { confirm = true },
    )
    if (confirm) {
        ConfirmationDialog(
            ConfirmationPrompt(
                title = stringResource(R.string.icon_pack_reset_all),
                message = stringResource(R.string.icon_pack_reset_all_message),
                confirmLabel = stringResource(R.string.icon_pack_reset),
                confirmEnabled = !state.saving,
            ),
            onConfirm = {
                confirm = false
                reset()
            },
            onDismiss = { confirm = false },
        )
    }
}
