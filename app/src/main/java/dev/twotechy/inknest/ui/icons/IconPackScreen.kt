package dev.twotechy.inknest.ui.icons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.components.ActionButton
import dev.twotechy.inknest.ui.components.ScreenHeader
import dev.twotechy.inknest.ui.components.ScreenScaffold
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun IconPackScreen(
    state: IconUiState,
    actions: IconActions,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val editing = state.page == IconPage.Picker
    val title = if (editing) R.string.app_change_icon else R.string.icon_pack_settings_title
    val pages = rememberSaveableStateHolder()
    ScreenScaffold(
        modifier = Modifier.imePadding(),
        contentPadding = contentPadding,
        header = { ScreenHeader(stringResource(title), isDetail = true, onBack = actions.back) },
        footer = if (editing) {
            { IconPickerActions(state, actions) }
        } else {
            null
        },
        gesturesEnabled = false,
    ) {
        pages.SaveableStateProvider(state.page.name) {
            if (editing) {
                IconPickerContent(state, actions)
            } else {
                IconPackSettingsContent(state, actions)
            }
        }
    }
}

@Composable
private fun IconPackSettingsContent(state: IconUiState, actions: IconActions) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        if (state.error || state.loading) {
            item(key = "status") { IconPackStatus(state, actions.retry) }
        }
        appsToCustomize(state, actions)
    }
}

@Composable
internal fun IconPackStatus(state: IconUiState, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(InkSpacing.sm)) {
        if (state.error) {
            val message = if (state.writeError) {
                R.string.preferences_save_error
            } else {
                R.string.icon_pack_read_error
            }
            Text(
                stringResource(message),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
            // Saving can be retried by repeating the attempted action.
            if (!state.writeError) {
                ActionButton(
                    stringResource(R.string.retry),
                    enabled = !state.loading,
                    onClick = onRetry,
                )
            }
        }
        if (state.loading || state.saving) {
            Text(
                stringResource(R.string.icon_pack_loading),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
