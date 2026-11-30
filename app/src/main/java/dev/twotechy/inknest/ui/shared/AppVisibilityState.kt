package dev.twotechy.inknest.ui.shared

internal data class AppVisibilityState(
    val hideTarget: HideTarget? = null,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    data class HideTarget(val componentId: String, val label: String)
}
