package dev.twotechy.inknest.model

data class LauncherApps(
    val visible: List<AppInfo> = emptyList(),
    val pinned: List<PinnedApp> = emptyList(),
    val hidden: List<HiddenApp> = emptyList(),
)
