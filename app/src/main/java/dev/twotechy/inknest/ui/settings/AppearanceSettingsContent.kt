package dev.twotechy.inknest.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.appearance.label
import dev.twotechy.inknest.ui.theme.InkSettingsTokens

@Composable
internal fun AppearanceSettingsContent(state: SettingsUiState, actions: SettingsActions) {
    val preferences = state.preferences ?: return
    var choosingMode by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { choosingMode = false }
    Column(verticalArrangement = Arrangement.spacedBy(InkSettingsTokens.sectionGap)) {
        SettingsSection(stringResource(R.string.settings_general_heading)) {
            SettingsRow(
                stringResource(R.string.language_title),
                stringResource(state.language.label()),
                onClick = actions.language,
            )
            SettingsRow(
                stringResource(R.string.display_mode_heading),
                stringResource(preferences.displayMode.titleRes()),
                enabled = !state.saving,
                onClick = { choosingMode = true },
            )
        }
        SettingsSection(stringResource(R.string.apps_heading)) {
            SettingsRow(
                stringResource(R.string.app_appearance_settings_title),
                state.appearanceSummary?.layoutText()
                    ?: stringResource(R.string.app_appearance_settings_summary),
                onClick = actions.openAppAppearance,
            )
            SettingsRow(
                stringResource(R.string.icon_pack_settings_title),
                state.appearanceSummary?.customText()
                    ?: stringResource(R.string.icon_pack_settings_summary),
                onClick = actions.openIconPack,
            )
        }
        SettingsSection(stringResource(R.string.home_options_heading)) {
            SettingsToggle(
                stringResource(R.string.mini_stats),
                stringResource(R.string.mini_stats_description),
                preferences.showHomeStats,
                !state.saving,
                actions.showStats,
            )
            SettingsToggle(
                stringResource(R.string.home_heatmap),
                stringResource(R.string.home_heatmap_description),
                preferences.showHomeHeatmap,
                !state.saving,
                actions.showHeatmap,
            )
            SettingsToggle(
                stringResource(R.string.home_pins),
                stringResource(R.string.home_pins_description),
                preferences.showHomePinnedApps,
                !state.saving,
                actions.showPins,
            )
        }
    }
    if (choosingMode) {
        SettingsSelectionDialog(
            stringResource(R.string.display_mode_heading),
            onDismiss = { choosingMode = false },
        ) {
            DisplayModeChoices(preferences.displayMode, !state.saving) {
                choosingMode = false
                actions.displayMode(it)
            }
        }
    }
}

@Composable
private fun AppearanceSummary.layoutText(): String {
    val pack = theme.active?.label ?: stringResource(
        if (theme.activeId.isEmpty()) R.string.icon_pack_system else R.string.icon_pack_unavailable,
    )
    val layout = theme.appearance
    val grid = if (layout.columns == 0) {
        stringResource(R.string.appearance_auto)
    } else {
        stringResource(R.string.grid_count, layout.columns)
    }
    return listOf(pack, stringResource(layout.style.label()), grid).joinToString(" · ")
}

@Composable
private fun AppearanceSummary.customText(): String {
    val count = stringResource(R.string.custom_total, custom)
    if (theme.catalog == null) return count
    return count + " · " + stringResource(R.string.missing_total, missing)
}
