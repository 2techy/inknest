package dev.twotechy.inknest.data.repository.apps.impl

import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.HiddenApp
import dev.twotechy.inknest.model.LauncherAppPreferences
import dev.twotechy.inknest.model.LauncherApps
import dev.twotechy.inknest.model.PinnedApp

internal fun projectLauncherApps(
    apps: List<AppInfo>,
    preferences: LauncherAppPreferences,
): LauncherApps {
    val hiddenPackages = preferences.hiddenInstallTimes.keys
    val (hidden, visible) = apps.partition { it.packageName in hiddenPackages }
    val visibleByComponent = visible.associateBy(AppInfo::componentId)
    val pins = preferences.pinnedComponentIds.mapNotNull { componentId ->
        visibleByComponent[componentId]?.let { PinnedApp(it.componentId, it.label, it.iconVersion) }
    }
    val missingPackages = hiddenPackages - hidden.mapTo(mutableSetOf(), AppInfo::packageName)
    val hiddenApps = hidden.distinctBy(AppInfo::packageName).map {
        HiddenApp(it.packageName, it.label, it)
    } + missingPackages.sorted().map { HiddenApp(it, it) }
    return LauncherApps(visible, pins, hiddenApps)
}
