package dev.twotechy.inknest.data.repository.preferences.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.twotechy.inknest.data.repository.preferences.UserPreferencesRepository
import dev.twotechy.inknest.data.repository.shared.ObservationRetry
import dev.twotechy.inknest.data.repository.shared.recoverObservation
import dev.twotechy.inknest.model.AppPreferences
import dev.twotechy.inknest.model.AppVisibilityChange
import dev.twotechy.inknest.model.DisplayMode
import dev.twotechy.inknest.model.LauncherAppPreferences
import dev.twotechy.inknest.model.LibraryBrowsingPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DataStoreUserPreferencesRepository(private val dataStore: DataStore<Preferences>) :
    UserPreferencesRepository {

    private val preferencesError = MutableStateFlow<String?>(null)
    private val readRetry = ObservationRetry()
    override val readError = preferencesError.asStateFlow()
    private val preferences = dataStore.data.recoverObservation(
        readRetry,
        onError = { preferencesError.value = "Unable to read preferences. Retrying…" },
        onSuccess = { preferencesError.value = null },
    )

    override val libraryBrowsing = preferences.map {
        LibraryBrowsingPreferences(
            browse = it[KEY_LIBRARY_BROWSE] ?: "Books",
            layout = it[KEY_LIBRARY_LAYOUT] ?: "Grid",
            sort = it[KEY_LIBRARY_SORT] ?: "Recent",
            authorKey = it[KEY_LIBRARY_AUTHOR],
            authorName = it[KEY_LIBRARY_AUTHOR_NAME],
            seriesKey = it[KEY_LIBRARY_SERIES],
            seriesName = it[KEY_LIBRARY_SERIES_NAME],
        )
    }.distinctUntilChanged()

    override suspend fun setLibraryBrowsing(value: LibraryBrowsingPreferences) {
        dataStore.edit {
            it[KEY_LIBRARY_BROWSE] = value.browse
            it[KEY_LIBRARY_LAYOUT] = value.layout
            it[KEY_LIBRARY_SORT] = value.sort
            for ((key, text) in listOf(
                KEY_LIBRARY_AUTHOR to value.authorKey,
                KEY_LIBRARY_AUTHOR_NAME to value.authorName,
                KEY_LIBRARY_SERIES to value.seriesKey,
                KEY_LIBRARY_SERIES_NAME to value.seriesName,
            )) {
                if (text == null) it.remove(key) else it[key] = text
            }
        }
    }

    override val launcherAppPreferences = preferences.map {
        it.launcherApps()
    }.distinctUntilChanged()

    override val appPreferences = preferences.map {
        AppPreferences(
            displayMode = it.decodeDisplayMode(),
            showHomeHeatmap = it[KEY_SHOW_HEATMAP] ?: true,
            showHomeStats = it[KEY_SHOW_STATS] ?: true,
            showHomePinnedApps = it[KEY_SHOW_PINS] ?: true,
            onboardingCompleted = it[KEY_ONBOARDING_COMPLETED] ?: false,
            onboardingLauncherPending = it[KEY_ONBOARDING_LAUNCHER_PENDING] ?: false,
        )
    }.distinctUntilChanged()

    override suspend fun setDisplayMode(mode: DisplayMode) {
        dataStore.edit {
            it[KEY_DISPLAY_MODE] = when (mode) {
                DisplayMode.Grayscale -> "grayscale"
                DisplayMode.Color -> "color"
            }
        }
    }
    override suspend fun setShowHomeHeatmap(show: Boolean) {
        dataStore.edit { it[KEY_SHOW_HEATMAP] = show }
    }
    override suspend fun setShowHomeStats(show: Boolean) {
        dataStore.edit { it[KEY_SHOW_STATS] = show }
    }
    override suspend fun setShowHomePinnedApps(show: Boolean) {
        dataStore.edit { it[KEY_SHOW_PINS] = show }
    }
    override suspend fun setOnboardingLauncherPending(pending: Boolean) {
        dataStore.edit {
            if (pending) {
                it[KEY_ONBOARDING_LAUNCHER_PENDING] = true
            } else {
                it.remove(KEY_ONBOARDING_LAUNCHER_PENDING)
            }
        }
    }
    override suspend fun completeOnboarding() {
        dataStore.edit {
            it[KEY_ONBOARDING_COMPLETED] = true
            it.remove(KEY_ONBOARDING_LAUNCHER_PENDING)
        }
    }

    override fun retryRead() {
        readRetry.retry()
    }

    override suspend fun pin(componentId: String) {
        updateLauncherApps { current ->
            if (componentId.substringBefore('/') in current.hiddenInstallTimes ||
                componentId in current.pinnedComponentIds
            ) {
                return@updateLauncherApps current
            }
            current.copy(pinnedComponentIds = current.pinnedComponentIds + componentId)
        }
    }

    override suspend fun unpin(componentId: String) {
        updateLauncherApps { current ->
            current.copy(pinnedComponentIds = current.pinnedComponentIds - componentId)
        }
    }

    override suspend fun movePin(componentId: String, offset: Int) {
        updateLauncherApps { current ->
            val ids = current.pinnedComponentIds
            val fromIndex = ids.indexOf(componentId)
            val toIndex = fromIndex + offset
            if (fromIndex < 0 || toIndex !in ids.indices || fromIndex == toIndex) {
                return@updateLauncherApps current
            }
            val reordered = ids.toMutableList()
            reordered.add(toIndex, reordered.removeAt(fromIndex))
            current.copy(pinnedComponentIds = reordered)
        }
    }

    override suspend fun changeAppVisibility(change: AppVisibilityChange) {
        updateLauncherApps { current ->
            val packageName = change.packageName
            when (change) {
                is AppVisibilityChange.Hide -> current.copy(
                    pinnedComponentIds = current.pinnedComponentIds.filterNot {
                        it.substringBefore('/') == packageName
                    },
                    hiddenInstallTimes =
                        current.hiddenInstallTimes + (packageName to change.firstInstallTime),
                )

                is AppVisibilityChange.Show ->
                    current.copy(hiddenInstallTimes = current.hiddenInstallTimes - packageName)
            }
        }
    }

    override suspend fun reconcileLauncherApps(
        validComponentIds: Set<String>,
        installedAt: Map<String, Long>,
        removedPackages: Set<String>,
    ) {
        updateLauncherApps { current ->
            current.copy(
                pinnedComponentIds = current.pinnedComponentIds.filter { it in validComponentIds },
                hiddenInstallTimes = current.hiddenInstallTimes.filter { (pkg, time) ->
                    pkg !in removedPackages && (installedAt[pkg] ?: time) == time
                },
            )
        }
    }

    private suspend fun updateLauncherApps(
        transform: (LauncherAppPreferences) -> LauncherAppPreferences,
    ) {
        dataStore.edit { preferences ->
            val current = preferences.launcherApps()
            val updated = transform(current)
            if (current.pinnedComponentIds != updated.pinnedComponentIds) {
                preferences[KEY_PINNED_COMPONENT_IDS] = encodeList(updated.pinnedComponentIds)
            }
            if (current.hiddenInstallTimes != updated.hiddenInstallTimes) {
                preferences[KEY_HIDDEN_APPS] = encodeHiddenApps(updated.hiddenInstallTimes)
            }
        }
    }

    internal companion object {
        private fun Preferences.decodeDisplayMode(): DisplayMode = when (this[KEY_DISPLAY_MODE]) {
            "grayscale", "EInk" -> DisplayMode.Grayscale
            "color", "Standard" -> DisplayMode.Color
            else -> DisplayMode.Grayscale
        }

        val KEY_PINNED_COMPONENT_IDS = stringPreferencesKey("pinned_component_ids")
        private val KEY_HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        private val KEY_DISPLAY_MODE = stringPreferencesKey("display_mode")
        private val KEY_SHOW_HEATMAP = booleanPreferencesKey("show_home_heatmap")
        private val KEY_SHOW_STATS = booleanPreferencesKey("show_home_stats")
        private val KEY_SHOW_PINS = booleanPreferencesKey("show_home_pinned_apps")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_ONBOARDING_LAUNCHER_PENDING =
            booleanPreferencesKey("onboarding_launcher_pending")
        private val KEY_LIBRARY_BROWSE = stringPreferencesKey("library_browse")
        private val KEY_LIBRARY_LAYOUT = stringPreferencesKey("library_layout")
        private val KEY_LIBRARY_SORT = stringPreferencesKey("library_sort")
        private val KEY_LIBRARY_AUTHOR = stringPreferencesKey("library_author")
        private val KEY_LIBRARY_AUTHOR_NAME = stringPreferencesKey("library_author_name")
        private val KEY_LIBRARY_SERIES = stringPreferencesKey("library_series")
        private val KEY_LIBRARY_SERIES_NAME = stringPreferencesKey("library_series_name")
        private const val DELIMITER = "\n"

        private fun Preferences.launcherApps() =
            LauncherAppPreferences(decodeList(this[KEY_PINNED_COMPONENT_IDS]), hiddenApps())

        private fun Preferences.hiddenApps(): Map<String, Long> =
            this[KEY_HIDDEN_APPS].orEmpty().mapNotNull { entry ->
                val packageName = entry.substringBefore('/')
                val time = entry.substringAfter('/', "").toLongOrNull()
                time?.let { packageName to it }
            }.toMap()

        private fun encodeHiddenApps(hidden: Map<String, Long>): Set<String> =
            hidden.mapTo(mutableSetOf()) { (packageName, time) -> "$packageName/$time" }

        fun encodeList(items: List<String>): String = items.joinToString(DELIMITER)

        fun decodeList(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(DELIMITER).filter { it.isNotBlank() }.distinct()
        }
    }
}
