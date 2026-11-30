package dev.twotechy.inknest.model

data class LauncherAppPreferences(
    val pinnedComponentIds: List<String> = emptyList(),
    val hiddenInstallTimes: Map<String, Long> = emptyMap(),
)
