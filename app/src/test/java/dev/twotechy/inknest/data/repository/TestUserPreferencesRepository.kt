package dev.twotechy.inknest.data.repository

import dev.twotechy.inknest.data.repository.preferences.UserPreferencesRepository
import dev.twotechy.inknest.model.AppPreferences
import dev.twotechy.inknest.model.AppVisibilityChange
import dev.twotechy.inknest.model.DisplayMode
import dev.twotechy.inknest.model.LauncherAppPreferences
import dev.twotechy.inknest.model.LibraryBrowsingPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class TestUserPreferencesRepository : UserPreferencesRepository {
    override val libraryBrowsing = MutableStateFlow(LibraryBrowsingPreferences())
    override suspend fun setLibraryBrowsing(value: LibraryBrowsingPreferences) {
        failure?.let { throw it }
        libraryBrowsing.value = value
    }
    override val appPreferences = MutableStateFlow(AppPreferences())
    override val pinnedComponentIds = MutableStateFlow(listOf("reader/Activity"))
    override val launcherAppPreferences = pinnedComponentIds.map { LauncherAppPreferences(it) }
    var failure: Exception? = null
    private fun update(transform: (AppPreferences) -> AppPreferences) {
        failure?.let { throw it }
        appPreferences.value = transform(appPreferences.value)
    }
    override suspend fun setDisplayMode(mode: DisplayMode) = update { it.copy(displayMode = mode) }
    override suspend fun setShowHomeHeatmap(show: Boolean) =
        update { it.copy(showHomeHeatmap = show) }
    override suspend fun setShowHomeStats(show: Boolean) = update { it.copy(showHomeStats = show) }
    override suspend fun setShowHomePinnedApps(show: Boolean) =
        update { it.copy(showHomePinnedApps = show) }
    override suspend fun setOnboardingLauncherPending(pending: Boolean) =
        update { it.copy(onboardingLauncherPending = pending) }
    override suspend fun completeOnboarding() = update {
        it.copy(onboardingCompleted = true, onboardingLauncherPending = false)
    }
    override suspend fun pin(componentId: String) = Unit
    override suspend fun unpin(componentId: String) = Unit
    override suspend fun movePin(componentId: String, offset: Int) = Unit
    override suspend fun changeAppVisibility(change: AppVisibilityChange) = Unit
    override suspend fun reconcileLauncherApps(
        validComponentIds: Set<String>,
        installedAt: Map<String, Long>,
        removedPackages: Set<String>,
    ) = Unit
}
