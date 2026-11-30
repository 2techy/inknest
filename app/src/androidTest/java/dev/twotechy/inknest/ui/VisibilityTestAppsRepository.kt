package dev.twotechy.inknest.ui

import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.apps.impl.UnconnectedInstalledAppsRepository
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.HiddenApp
import dev.twotechy.inknest.model.LauncherApps
import dev.twotechy.inknest.model.PinnedApp
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals

internal class VisibilityTestAppsRepository(private val app: AppInfo) :
    InstalledAppsRepository by UnconnectedInstalledAppsRepository() {
    private var failNextHide = true
    override val launcherApps = MutableStateFlow(
        LauncherApps(listOf(app), listOf(PinnedApp(app.componentId, app.label))),
    )

    override suspend fun hideApp(componentId: String) {
        assertEquals(app.componentId, componentId)
        if (failNextHide) {
            failNextHide = false
            throw IOException("Disk full")
        }
        launcherApps.value = LauncherApps(hidden = listOf(HiddenApp(app.packageName, app.label)))
    }
}
