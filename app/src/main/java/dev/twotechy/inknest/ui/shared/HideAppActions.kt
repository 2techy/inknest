package dev.twotechy.inknest.ui.shared

internal data class HideAppActions(
    val request: (String, String) -> Unit,
    val confirm: () -> Unit,
    val dismiss: () -> Unit,
)
