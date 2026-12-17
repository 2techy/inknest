package dev.twotechy.inknest.ui.apps

import dev.twotechy.inknest.ui.shared.HideAppActions

internal data class AppItemActions(
    val launch: (String) -> Unit,
    val openInfo: (String) -> Unit,
    val togglePin: (String, Boolean) -> Unit,
    val movePin: (String, Int) -> Unit,
    val hide: HideAppActions,
    val changeIcon: (String) -> Unit,
)
