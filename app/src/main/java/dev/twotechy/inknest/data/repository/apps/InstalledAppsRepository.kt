package dev.twotechy.inknest.data.repository.apps

import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.LauncherApps
import dev.twotechy.inknest.model.PinnedApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface InstalledAppsRepository {
    val installedApps: Flow<List<AppInfo>>
    val launcherApps: Flow<LauncherApps>
    val pinnedApps: Flow<List<PinnedApp>>
    val isLoading: Flow<Boolean>
    val error: Flow<String?> get() = flowOf(null)

    suspend fun reload(retainPackages: Set<String> = emptySet())
    fun recordPackageRemoval(packageName: String)
    suspend fun pin(componentId: String)
    suspend fun unpin(componentId: String)
    suspend fun movePin(componentId: String, offset: Int)
    suspend fun hideApp(componentId: String)
    suspend fun showApp(packageName: String)
}
