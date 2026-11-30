package dev.twotechy.inknest.ui.settings

import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.HiddenApp
import dev.twotechy.inknest.ui.shared.AppVisibilityState

internal data class HiddenAppsSettingsState(
    val apps: List<HiddenApp> = emptyList(),
    val availableApps: List<AppInfo> = emptyList(),
    val initialLoading: Boolean = true,
    val catalogFailed: Boolean = false,
    val visibility: AppVisibilityState = AppVisibilityState(),
)
