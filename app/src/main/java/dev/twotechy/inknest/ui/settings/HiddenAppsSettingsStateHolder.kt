package dev.twotechy.inknest.ui.settings

import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.ui.shared.AppVisibilityStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class HiddenAppsSettingsStateHolder(
    private val repository: InstalledAppsRepository,
    private val scope: CoroutineScope,
) {
    private val visibility = AppVisibilityStateHolder(repository, scope)
    private var reload: Job? = null
    val actions = HiddenAppsSettingsActions(
        showApp = visibility::showApp,
        retry = ::retry,
        hideApp = visibility::hideApp,
    )
    private val catalog = combine(
        repository.launcherApps,
        repository.isLoading,
        repository.error,
    ) { apps, loading, error ->
        HiddenAppsSettingsState(
            apps = apps.hidden,
            availableApps = apps.visible.distinctBy(AppInfo::packageName),
            initialLoading = loading && apps.visible.isEmpty() && apps.hidden.isEmpty(),
            catalogFailed = error != null,
        )
    }
    val state = catalog.combine(visibility.state) { state, operation ->
        state.copy(visibility = operation)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), HiddenAppsSettingsState())

    private fun retry() {
        if (reload?.isActive == true) return
        reload = scope.launch { repository.reload() }
    }
}
