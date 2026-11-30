package dev.twotechy.inknest.model

data class HiddenApp(val packageName: String, val label: String, val launcherEntry: AppInfo? = null)
