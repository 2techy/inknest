package dev.twotechy.inknest.ui.apps

import androidx.lifecycle.SavedStateHandle
import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.apps.impl.UnconnectedInstalledAppsRepository
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.HiddenApp
import dev.twotechy.inknest.model.LauncherApps
import dev.twotechy.inknest.model.PinnedApp
import dev.twotechy.inknest.ui.settings.HiddenAppsSettingsStateHolder
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val installedAppsFlow = MutableStateFlow<List<AppInfo>>(emptyList())
    private val pinnedAppsFlow = MutableStateFlow<List<PinnedApp>>(emptyList())
    private val hiddenAppsFlow = MutableStateFlow<List<HiddenApp>>(emptyList())
    private val isLoadingFlow = MutableStateFlow(true)

    private var pinFailure: Exception? = null
    private var visibilityFailure: Exception? = null

    private val pinnedCalls = mutableListOf<String>()

    private val fakeRepo = object : InstalledAppsRepository by
    UnconnectedInstalledAppsRepository() {
        override val launcherApps = combine(
            installedAppsFlow,
            pinnedAppsFlow,
            hiddenAppsFlow,
            ::LauncherApps,
        )
        override val isLoading = isLoadingFlow

        override suspend fun pin(componentId: String) {
            pinFailure?.let { throw it }
            pinnedCalls.add(componentId)
        }
        override suspend fun hideApp(componentId: String) {
            visibilityFailure?.let { throw it }
            val app = installedAppsFlow.value.single { it.componentId == componentId }
            hiddenAppsFlow.value = listOf(HiddenApp(app.packageName, app.label))
            installedAppsFlow.value = emptyList()
            pinnedAppsFlow.value = emptyList()
        }
        override suspend fun showApp(packageName: String) {
            visibilityFailure?.let { throw it }
            hiddenAppsFlow.value = emptyList()
            installedAppsFlow.value = listOf(AppInfo("$packageName/Activity", "Reader"))
        }
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `search filters apps when search is active`() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val vm = AppsViewModel(fakeRepo, handle)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }

        installedAppsFlow.value = listOf(
            AppInfo("com.koreader/MainActivity", "KOReader"),
            AppInfo("com.android.settings/Settings", "Settings"),
            AppInfo("org.ebook.reader/ReaderActivity", "EBook Reader"),
        )
        pinnedAppsFlow.value = listOf(PinnedApp("com.koreader/MainActivity", "KOReader"))
        isLoadingFlow.value = false
        runCurrent()

        assertEquals(3, vm.uiState.value.allApps.size)
        assertTrue(vm.uiState.value.allApps[0].isPinned)
        assertFalse(vm.uiState.value.allApps[1].isPinned)

        // Activate search and query
        vm.onSearchActiveChanged(true)
        vm.onSearchQueryChanged("reader")
        runCurrent()

        val filtered = vm.uiState.value.allApps
        assertEquals(2, filtered.size)
        assertTrue(filtered.any { it.label == "KOReader" })
        assertTrue(filtered.any { it.label == "EBook Reader" })

        // Deactivating search clears query and restores full list
        vm.onSearchActiveChanged(false)
        runCurrent()
        assertEquals(3, vm.uiState.value.allApps.size)
        assertEquals("", vm.uiState.value.searchQuery)
    }

    @Test
    fun `sort changes app and search order and preserves the Home pin order`() =
        runTest(dispatcher) {
            val handle = SavedStateHandle()
            val vm = AppsViewModel(fakeRepo, handle)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
            installedAppsFlow.value = listOf(
                AppInfo("alpha/Main", "Alpha Tool", firstInstallTime = 10),
                AppInfo("beta/Main", "Beta", firstInstallTime = 1),
                AppInfo("gamma/Main", "Gamma Tool", firstInstallTime = 10),
            )
            pinnedAppsFlow.value =
                listOf(PinnedApp("beta/Main", "Beta"), PinnedApp("alpha/Main", "Alpha Tool"))
            runCurrent()
            assertEquals(
                listOf("Alpha Tool", "Beta", "Gamma Tool"),
                vm.uiState.value.allApps.map {
                    it.label
                },
            )

            vm.sortBy(AppsSort.NameDescending)
            runCurrent()
            assertEquals(
                listOf("Gamma Tool", "Beta", "Alpha Tool"),
                vm.uiState.value.allApps.map {
                    it.label
                },
            )
            assertEquals(listOf("Beta", "Alpha Tool"), vm.uiState.value.pinnedApps.map { it.label })

            vm.sortBy(AppsSort.RecentlyInstalled)
            runCurrent()
            assertEquals(
                listOf("Alpha Tool", "Gamma Tool", "Beta"),
                vm.uiState.value.allApps.map {
                    it.label
                },
            )
            vm.onSearchActiveChanged(true)
            vm.onSearchQueryChanged("tool")
            vm.toggleViewMode()

            val restored = AppsViewModel(
                fakeRepo,
                SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) }),
            )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                restored.uiState.collect()
            }
            runCurrent()
            assertEquals(AppsSort.RecentlyInstalled, restored.uiState.value.sort)
            assertEquals(AppsViewMode.List, restored.uiState.value.viewMode)
            assertEquals(
                listOf("Alpha Tool", "Gamma Tool"),
                restored.uiState.value.allApps.map {
                    it.label
                },
            )
        }

    @Test
    fun `failed write keeps current apps and can be retried without crashing`() =
        runTest(dispatcher) {
            val vm = AppsViewModel(fakeRepo, SavedStateHandle())
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
            installedAppsFlow.value = listOf(AppInfo("pkg.a/A", "Alpha"))
            isLoadingFlow.value = false
            pinFailure = IOException("Disk full")
            vm.pin("pkg.a/A")
            runCurrent()
            assertNotNull(vm.uiState.value.error)
            assertEquals(1, vm.uiState.value.allApps.size)
            assertTrue(vm.uiState.value.canDismissError)
            vm.dismissActionError()
            runCurrent()
            assertNull(vm.uiState.value.error)
            pinFailure = null
            vm.pin("pkg.a/A")
            runCurrent()
            assertEquals(listOf("pkg.a/A"), pinnedCalls)
            assertNull(vm.uiState.value.error)
        }

    @Test
    fun `cancelled pin operation does not become an error`() = runTest(dispatcher) {
        val vm = AppsViewModel(fakeRepo, SavedStateHandle())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        pinFailure = CancellationException("cancelled")
        vm.pin("pkg.a/A")
        runCurrent()
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `visibility errors stay in the dialog and successful show does not restore a pin`() =
        runTest(dispatcher) {
            val vm = AppsViewModel(fakeRepo, SavedStateHandle())
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
            installedAppsFlow.value = listOf(AppInfo("reader/Activity", "Reader"))
            pinnedAppsFlow.value = listOf(PinnedApp("reader/Activity", "Reader"))
            isLoadingFlow.value = false
            vm.onSearchActiveChanged(true)
            vm.onSearchQueryChanged("reader")
            runCurrent()
            val app = vm.uiState.value.allApps.single()
            vm.visibility.hide.request(app.componentId, app.label)
            visibilityFailure = IOException("Disk full")
            vm.visibility.hide.confirm()
            runCurrent()
            assertTrue(vm.uiState.value.visibility.saveFailed)
            assertTrue(vm.uiState.value.allApps.single().isPinned)

            visibilityFailure = null
            vm.visibility.hide.confirm()
            runCurrent()
            assertNull(vm.uiState.value.visibility.hideTarget)
            assertTrue(vm.uiState.value.allApps.isEmpty())
            assertTrue(vm.uiState.value.pinnedApps.isEmpty())
            assertTrue(vm.uiState.value.hasHiddenApps)

            val settings = HiddenAppsSettingsStateHolder(fakeRepo, backgroundScope)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                settings.state.collect()
            }
            runCurrent()
            val hidden = settings.state.value.apps.single()
            visibilityFailure = IOException("Disk full")
            settings.actions.showApp(hidden)
            runCurrent()
            assertTrue(settings.state.value.visibility.saveFailed)
            assertEquals(listOf(hidden), settings.state.value.apps)

            visibilityFailure = null
            settings.actions.showApp(hidden)
            runCurrent()
            assertFalse(vm.uiState.value.allApps.single().isPinned)
            assertTrue(settings.state.value.apps.isEmpty())
            assertFalse(vm.uiState.value.hasHiddenApps)
        }

    @Test
    fun `visibility settings deduplicate packages and move an app only after a successful hide`() =
        runTest(dispatcher) {
            val app = AppInfo("reader/Main", "Reader")
            installedAppsFlow.value = listOf(app, app.copy(componentId = "reader/Shortcut"))
            val settings = HiddenAppsSettingsStateHolder(fakeRepo, backgroundScope)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                settings.state.collect()
            }
            runCurrent()
            assertEquals(listOf(app), settings.state.value.availableApps)
            visibilityFailure = IOException("Disk full")
            settings.actions.hideApp(app.componentId)
            runCurrent()
            assertNull(settings.state.value.visibility.hideTarget)
            assertTrue(settings.state.value.visibility.saveFailed)
            assertEquals(listOf(app), settings.state.value.availableApps)
            assertTrue(settings.state.value.apps.isEmpty())

            visibilityFailure = null
            settings.actions.hideApp(app.componentId)
            runCurrent()
            assertNull(settings.state.value.visibility.hideTarget)
            assertFalse(settings.state.value.visibility.saveFailed)
            assertTrue(settings.state.value.availableApps.isEmpty())
            assertEquals(listOf("reader"), settings.state.value.apps.map { it.packageName })
        }
}
