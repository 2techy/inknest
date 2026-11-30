package dev.twotechy.inknest.ui.apps

import dev.twotechy.inknest.ui.shared.AppVisibilityState

internal data class AppsUiState(
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val viewMode: AppsViewMode = AppsViewMode.Grid,
    val sort: AppsSort = AppsSort.NameAscending,
    val pinnedApps: List<AppItemUiModel> = emptyList(),
    val allApps: List<AppItemUiModel> = emptyList(),
    val hasHiddenApps: Boolean = false,
    val visibility: AppVisibilityState = AppVisibilityState(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: AppsError? = null,
    val canDismissError: Boolean = false,
)
