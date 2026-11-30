package dev.twotechy.inknest.ui.apps

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.model.LauncherApps
import dev.twotechy.inknest.ui.shared.AppVisibilityStateHolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class AppsViewModel(
    private val installedAppsRepository: InstalledAppsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private data class Catalog(val apps: LauncherApps, val loading: Boolean, val error: String?)
    private data class Display(
        val query: String,
        val searching: Boolean,
        val mode: AppsViewMode,
        val sort: AppsSort,
    )

    private val actionError = MutableStateFlow<AppsError?>(null)
    val visibility = AppVisibilityStateHolder(installedAppsRepository, viewModelScope)
    private var reloadJob: Job? = null
    private val catalog = combine(
        installedAppsRepository.launcherApps,
        installedAppsRepository.isLoading,
        installedAppsRepository.error,
    ) { apps, loading, error -> Catalog(apps, loading, error) }
    private val display = combine(
        savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, ""),
        savedStateHandle.getStateFlow(KEY_SEARCH_ACTIVE, false),
        savedStateHandle.getStateFlow(KEY_VIEW_MODE, AppsViewMode.Grid.name),
        savedStateHandle.getStateFlow(KEY_SORT, AppsSort.NameAscending.name),
    ) { query, searching, mode, sort ->
        Display(
            query,
            searching,
            AppsViewMode.entries.find {
                it.name == mode
            } ?: AppsViewMode.Grid,
            AppsSort.entries.find { it.name == sort } ?: AppsSort.NameAscending,
        )
    }

    val uiState: StateFlow<AppsUiState> = combine(catalog, display, actionError) {
            data,
            preferences,
            error,
        ->
        val pins = data.apps.pinned
        val positions = pins.withIndex().associate { it.value.componentId to it.index }
        fun item(id: String, label: String, version: Long): AppItemUiModel {
            val index = positions[id]
            return AppItemUiModel(
                id,
                label,
                index != null,
                version,
                canMoveEarlier = index != null && index > 0,
                canMoveLater = index != null && index < pins.lastIndex,
            )
        }
        val query = preferences.query.trim()
        val visible = data.apps.visible
        val matches = if (preferences.searching && query.isNotEmpty()) {
            visible.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.componentId.contains(query, ignoreCase = true)
            }
        } else {
            visible
        }
        val hasApps = data.apps.visible.isNotEmpty() || data.apps.hidden.isNotEmpty()
        AppsUiState(
            searchQuery = preferences.query,
            isSearchActive = preferences.searching,
            viewMode = preferences.mode,
            sort = preferences.sort,
            allApps = preferences.sort.order(matches).map {
                item(it.componentId, it.label, it.iconVersion)
            },
            pinnedApps = pins.map { item(it.componentId, it.label, it.iconVersion) },
            hasHiddenApps = data.apps.hidden.isNotEmpty(),
            isLoading = data.loading && !hasApps,
            isRefreshing = data.loading && hasApps,
            error = error ?: data.error?.let { AppsError.Catalog },
            canDismissError = error != null,
        )
    }.combine(visibility.state) { state, visibilityState ->
        state.copy(visibility = visibilityState)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppsUiState())

    fun onSearchQueryChanged(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }
    fun onSearchActiveChanged(active: Boolean) {
        savedStateHandle[KEY_SEARCH_ACTIVE] = active
        if (!active) savedStateHandle[KEY_SEARCH_QUERY] = ""
    }
    fun toggleViewMode() {
        val current = savedStateHandle.get<String>(KEY_VIEW_MODE)
        savedStateHandle[KEY_VIEW_MODE] = if (current == AppsViewMode.List.name) {
            AppsViewMode.Grid.name
        } else {
            AppsViewMode.List.name
        }
    }
    fun sortBy(sort: AppsSort) {
        savedStateHandle[KEY_SORT] = sort.name
    }
    fun pin(componentId: String) = updatePins { installedAppsRepository.pin(componentId) }
    fun unpin(componentId: String) = updatePins { installedAppsRepository.unpin(componentId) }
    fun movePin(componentId: String, offset: Int) = updatePins {
        installedAppsRepository.movePin(componentId, offset)
    }
    private fun updatePins(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                actionError.value = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                actionError.value = AppsError.SavePins
            }
        }
    }
    fun dismissActionError() {
        actionError.value = null
    }

    fun refresh() {
        if (reloadJob?.isActive == true || uiState.value.isRefreshing) return
        reloadJob = viewModelScope.launch { installedAppsRepository.reload() }
    }
    private companion object {
        const val KEY_SEARCH_QUERY = "appsSearchQuery"
        const val KEY_SEARCH_ACTIVE = "appsSearchActive"
        const val KEY_VIEW_MODE = "appsViewMode"
        const val KEY_SORT = "appsSort"
    }
}
