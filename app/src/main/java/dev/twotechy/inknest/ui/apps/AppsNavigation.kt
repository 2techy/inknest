package dev.twotechy.inknest.ui.apps

internal data class AppsNavigation(
    val openHiddenApps: () -> Unit,
    val changeIcon: (String) -> Unit,
)
