package dev.twotechy.inknest.data.repository.apps.impl

import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.preferences.UserPreferencesRepository
import dev.twotechy.inknest.data.source.apps.InstalledAppsDataSource
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.AppVisibilityChange
import dev.twotechy.inknest.model.LauncherApps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class AndroidInstalledAppsRepository(
    private val dataSource: InstalledAppsDataSource,
    private val preferencesRepository: UserPreferencesRepository,
    applicationScope: CoroutineScope,
) : InstalledAppsRepository {
    private data class Catalog(
        val apps: List<AppInfo> = emptyList(),
        val loading: Boolean = true,
        val error: String? = null,
    )

    private val catalog = MutableStateFlow(Catalog())
    private val reloadMutex = Mutex()
    private val pendingRemovals = mutableSetOf<String>()
    override val installedApps = catalog.map { it.apps }.distinctUntilChanged()
    override val isLoading = catalog.map { it.loading }.distinctUntilChanged()
    override val error: Flow<String?> = combine(catalog, preferencesRepository.readError) {
            apps,
            prefsError,
        ->
        apps.error ?: prefsError
    }.distinctUntilChanged()

    override val launcherApps = combine(
        installedApps,
        preferencesRepository.launcherAppPreferences,
        ::projectLauncherApps,
    ).stateIn(applicationScope, SharingStarted.Eagerly, LauncherApps())

    override val pinnedApps = launcherApps.map { it.pinned }.distinctUntilChanged()

    init {
        applicationScope.launch { reload() }
    }

    override suspend fun reload(retainPackages: Set<String>) {
        preferencesRepository.retryRead()
        reloadMutex.withLock {
            val removals = synchronized(pendingRemovals) {
                pendingRemovals.toSet().also { pendingRemovals.clear() }
            }
            catalog.value = catalog.value.copy(loading = true, error = null)
            var reconciled = false
            try {
                val queried = dataSource.loadInstalledApps()
                // A replacing package can be absent from PackageManager temporarily.
                val retained = catalog.value.apps.filter {
                    it.packageName in retainPackages
                }
                val apps = (queried + retained).distinctBy(AppInfo::componentId)
                catalog.value = Catalog(apps, loading = true)
                preferencesRepository.reconcileLauncherApps(
                    validComponentIds = apps.mapTo(mutableSetOf(), AppInfo::componentId),
                    installedAt = queried.associate { it.packageName to it.firstInstallTime },
                    removedPackages = removals,
                )
                reconciled = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                catalog.value =
                    catalog.value.copy(error = "Unable to refresh apps. Please try again.")
            } finally {
                if (!reconciled) synchronized(pendingRemovals) { pendingRemovals.addAll(removals) }
                catalog.value = catalog.value.copy(loading = false)
            }
        }
    }

    override fun recordPackageRemoval(packageName: String) {
        synchronized(pendingRemovals) { pendingRemovals.add(packageName) }
    }

    override suspend fun pin(componentId: String) = preferencesRepository.pin(componentId)
    override suspend fun unpin(componentId: String) = preferencesRepository.unpin(componentId)
    override suspend fun movePin(componentId: String, offset: Int) =
        preferencesRepository.movePin(componentId, offset)

    override suspend fun hideApp(componentId: String) {
        reloadMutex.withLock {
            val app = checkNotNull(catalog.value.apps.firstOrNull { it.componentId == componentId })
            check(synchronized(pendingRemovals) { app.packageName !in pendingRemovals })
            preferencesRepository.changeAppVisibility(
                AppVisibilityChange.Hide(app.packageName, app.firstInstallTime),
            )
        }
    }

    override suspend fun showApp(packageName: String) =
        preferencesRepository.changeAppVisibility(AppVisibilityChange.Show(packageName))
}
