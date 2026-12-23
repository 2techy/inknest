package dev.twotechy.inknest.data.repository.preferences

import dev.twotechy.inknest.model.AppPreferences
import dev.twotechy.inknest.model.AppVisibilityChange
import dev.twotechy.inknest.model.DisplayMode
import dev.twotechy.inknest.model.LauncherAppPreferences
import dev.twotechy.inknest.model.LibraryBrowsingPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

interface UserPreferencesRepository {
    val libraryBrowsing: Flow<LibraryBrowsingPreferences>
    suspend fun setLibraryBrowsing(value: LibraryBrowsingPreferences)

    val appPreferences: Flow<AppPreferences>
    suspend fun setDisplayMode(mode: DisplayMode)
    suspend fun setShowHomeHeatmap(show: Boolean)
    suspend fun setShowHomeStats(show: Boolean)
    suspend fun setShowHomePinnedApps(show: Boolean)
    suspend fun setOnboardingLauncherPending(pending: Boolean)
    suspend fun completeOnboarding()

    val launcherAppPreferences: Flow<LauncherAppPreferences>
    val pinnedComponentIds: Flow<List<String>>
        get() = launcherAppPreferences.map { it.pinnedComponentIds }.distinctUntilChanged()
    val readError: Flow<String?> get() = flowOf(null)
    fun retryRead() = Unit

    suspend fun pin(componentId: String)
    suspend fun unpin(componentId: String)
    suspend fun movePin(componentId: String, offset: Int)
    suspend fun changeAppVisibility(change: AppVisibilityChange)
    suspend fun reconcileLauncherApps(
        validComponentIds: Set<String>,
        installedAt: Map<String, Long> = emptyMap(),
        removedPackages: Set<String> = emptySet(),
    )
}
