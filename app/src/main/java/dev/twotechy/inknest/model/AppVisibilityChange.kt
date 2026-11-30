package dev.twotechy.inknest.model

sealed interface AppVisibilityChange {
    val packageName: String

    data class Hide(override val packageName: String, val firstInstallTime: Long) :
        AppVisibilityChange

    data class Show(override val packageName: String) : AppVisibilityChange
}
