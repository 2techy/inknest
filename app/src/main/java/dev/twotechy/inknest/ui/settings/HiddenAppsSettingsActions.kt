package dev.twotechy.inknest.ui.settings

import dev.twotechy.inknest.model.HiddenApp

internal data class HiddenAppsSettingsActions(
    val showApp: (HiddenApp) -> Unit,
    val retry: () -> Unit,
    val hideApp: (String) -> Unit,
)
