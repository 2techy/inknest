package dev.twotechy.inknest.data.repository.apps.impl

import dev.twotechy.inknest.data.repository.TestUserPreferencesRepository
import dev.twotechy.inknest.data.repository.preferences.UserPreferencesRepository
import dev.twotechy.inknest.data.repository.preferences.impl.DataStoreUserPreferencesRepository
import dev.twotechy.inknest.data.repository.testPreferencesDataStore
import dev.twotechy.inknest.data.source.apps.InstalledAppsDataSource
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.HiddenApp
import dev.twotechy.inknest.model.LauncherAppPreferences
import dev.twotechy.inknest.model.PinnedApp
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class AndroidInstalledAppsRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val sampleApps = listOf(
        AppInfo("pkg.a/ActivityA", "Alpha"),
        AppInfo("pkg.b/ActivityB", "Beta"),
        AppInfo("pkg.c/ActivityC", "Gamma"),
    )

    private class FakePreferencesRepository :
        UserPreferencesRepository by
        TestUserPreferencesRepository() {
        val pins = MutableStateFlow<List<String>>(emptyList())
        override val launcherAppPreferences = pins.map { LauncherAppPreferences(it) }
        var prunedValidIds: Set<String>? = null
        override suspend fun reconcileLauncherApps(
            validComponentIds: Set<String>,
            installedAt: Map<String, Long>,
            removedPackages: Set<String>,
        ) {
            prunedValidIds = validComponentIds
            pins.value = pins.value.filter { validComponentIds.contains(it) }
        }
    }

    private class FakeDataSource(var apps: List<AppInfo>) : InstalledAppsDataSource {
        var fail = false
        override suspend fun loadInstalledApps(): List<AppInfo> {
            if (fail) throw IOException("Package query failed")
            return apps
        }
    }

    @Test
    fun `resolves pinned apps using installed apps and auto-prunes stale pins`() =
        testScope.runTest {
            val prefsRepo = FakePreferencesRepository()
            prefsRepo.pins.value =
                listOf("pkg.a/ActivityA", "pkg.uninstalled/Activity", "pkg.b/ActivityB")

            val dataSource = FakeDataSource(sampleApps)
            val repo = AndroidInstalledAppsRepository(
                dataSource = dataSource,
                preferencesRepository = prefsRepo,
                applicationScope = backgroundScope,
            )

            // Initial reload was triggered in init
            val pinned = repo.pinnedApps.first()
            assertEquals(
                listOf(
                    PinnedApp("pkg.a/ActivityA", "Alpha"),
                    PinnedApp("pkg.b/ActivityB", "Beta"),
                ),
                pinned,
            )

            // Check that stale pin "pkg.uninstalled/Activity" was pruned
            assertEquals(listOf("pkg.a/ActivityA", "pkg.b/ActivityB"), prefsRepo.pins.value)
        }

    @Test
    fun `query failure retains catalog and persisted pins then recovers`() = testScope.runTest {
        val prefs = FakePreferencesRepository().apply { pins.value = listOf("pkg.a/ActivityA") }
        val source = FakeDataSource(sampleApps)
        val repo = AndroidInstalledAppsRepository(source, prefs, backgroundScope)
        val originalPins = prefs.pins.value
        source.fail = true
        repo.reload()
        assertEquals(sampleApps, repo.installedApps.first())
        assertEquals(originalPins, prefs.pins.value)
        assertNotNull(repo.error.first())
        source.fail = false
        repo.reload()
        assertNull(repo.error.first())
    }

    @Test
    fun `first query failure does not prune any saved pins`() = testScope.runTest {
        val prefs = FakePreferencesRepository().apply { pins.value = listOf("pkg.a/ActivityA") }
        val source = FakeDataSource(emptyList()).apply { fail = true }
        val repo = AndroidInstalledAppsRepository(source, prefs, backgroundScope)
        assertEquals(listOf("pkg.a/ActivityA"), prefs.pins.value)
        assertNull(prefs.prunedValidIds)
        assertNotNull(repo.error.first())
    }

    @Test
    fun `empty successful query prunes genuinely removed apps`() = testScope.runTest {
        val prefs = FakePreferencesRepository().apply { pins.value = listOf("pkg.a/ActivityA") }
        val source = FakeDataSource(sampleApps)
        val repo = AndroidInstalledAppsRepository(source, prefs, backgroundScope)
        source.apps = emptyList()
        repo.reload()
        assertEquals(emptyList<String>(), prefs.pins.value)
        assertNull(repo.error.first())
    }

    @Test
    fun `replacing package is retained until final package query completes`() = testScope.runTest {
        val prefs = FakePreferencesRepository().apply { pins.value = listOf("pkg.a/ActivityA") }
        val source = FakeDataSource(sampleApps)
        val repo = AndroidInstalledAppsRepository(source, prefs, backgroundScope)
        source.apps = sampleApps.drop(1)
        repo.reload(setOf("pkg.a"))
        assertEquals(listOf("pkg.a/ActivityA"), prefs.pins.value)
        assertEquals("Alpha", repo.pinnedApps.first().single().label)
        source.apps =
            sampleApps.map {
                if (it.componentId ==
                    "pkg.a/ActivityA"
                ) {
                    it.copy(label = "Updated", iconVersion = 2)
                } else {
                    it
                }
            }
        repo.reload()
        assertEquals(PinnedApp("pkg.a/ActivityA", "Updated", 2), repo.pinnedApps.first().single())
    }

    @Test
    fun `hiding affects every entry in the launcher but preserves the installed catalog`() =
        testScope.runTest {
            val prefs = realPreferences()
            val reader = AppInfo("org.koreader.launcher/Reader", "KOReader", firstInstallTime = 10)
            val shortcut = reader.copy(componentId = "org.koreader.launcher/Shortcut")
            val all = sampleApps + listOf(reader, shortcut)
            val source = FakeDataSource(all)
            val repo = AndroidInstalledAppsRepository(source, prefs, backgroundScope)
            repo.launcherApps.first { it.visible == all }
            repo.pin(reader.componentId)
            repo.pin(shortcut.componentId)
            repo.launcherApps.first { it.pinned.size == 2 }

            repo.hideApp(reader.componentId)
            val hidden = repo.launcherApps.first { it.hidden.isNotEmpty() }
            assertEquals(sampleApps, hidden.visible)
            assertEquals(emptyList<PinnedApp>(), hidden.pinned)
            assertEquals(hidden.pinned, repo.pinnedApps.first())
            assertEquals(listOf(HiddenApp(reader.packageName, reader.label, reader)), hidden.hidden)
            assertEquals(all, repo.installedApps.first())

            source.fail = true
            repo.reload()
            assertEquals(hidden, repo.launcherApps.first())
            repo.showApp(reader.packageName)
            assertEquals(
                emptyList<PinnedApp>(),
                repo.launcherApps.first {
                    it.visible == all
                }.pinned,
            )
        }

    @Test
    fun `updates and temporary absence preserve hiding but a new installation clears it`() =
        testScope.runTest {
            val prefs = realPreferences()
            val app = sampleApps.first().copy(firstInstallTime = 10)
            val source = FakeDataSource(listOf(app))
            val repo = AndroidInstalledAppsRepository(source, prefs, backgroundScope)
            repo.launcherApps.first { it.visible.isNotEmpty() }
            repo.hideApp(app.componentId)
            repo.launcherApps.first { it.hidden.isNotEmpty() }

            source.apps = emptyList()
            repo.reload(setOf(app.packageName))
            assertEquals(app.label, repo.launcherApps.first().hidden.single().label)
            repo.reload()
            val missing = HiddenApp(app.packageName, app.packageName)
            repo.launcherApps.first { it.hidden == listOf(missing) }

            val updated = app.copy(iconVersion = 20)
            source.apps = listOf(updated)
            repo.reload()
            repo.launcherApps.first {
                it.hidden ==
                    listOf(HiddenApp(app.packageName, app.label, updated))
            }
            assertEquals(emptyList<AppInfo>(), repo.launcherApps.first().visible)

            val reinstalled = app.copy(firstInstallTime = 30)
            source.apps = listOf(reinstalled)
            repo.reload()
            assertEquals(
                emptyList<HiddenApp>(),
                repo.launcherApps.first {
                    it.visible.isNotEmpty()
                }.hidden,
            )
            assertEquals(
                emptyMap<String, Long>(),
                prefs.launcherAppPreferences.first().hiddenInstallTimes,
            )
        }

    @Test
    fun `recorded removal is retried if writing reconciliation fails`() = testScope.runTest {
        val prefs = realPreferences()
        var failReconciliation = false
        val store = object : UserPreferencesRepository by prefs {
            override suspend fun reconcileLauncherApps(
                validComponentIds: Set<String>,
                installedAt: Map<String, Long>,
                removedPackages: Set<String>,
            ) {
                if (failReconciliation) throw IOException("Disk full")
                prefs.reconcileLauncherApps(validComponentIds, installedAt, removedPackages)
            }
        }
        val app = sampleApps.first()
        val source = FakeDataSource(listOf(app))
        val repo = AndroidInstalledAppsRepository(source, store, backgroundScope)
        repo.launcherApps.first { it.visible.isNotEmpty() }
        repo.hideApp(app.componentId)
        repo.launcherApps.first { it.hidden.isNotEmpty() }
        repo.recordPackageRemoval(app.packageName)

        source.apps = emptyList()
        failReconciliation = true
        repo.reload()
        assertNotNull(repo.error.first())
        assertEquals(
            mapOf(app.packageName to app.firstInstallTime),
            prefs.launcherAppPreferences.first().hiddenInstallTimes,
        )

        failReconciliation = false
        repo.reload()
        repo.launcherApps.first { it.hidden.isEmpty() }
        assertEquals(
            emptyMap<String, Long>(),
            prefs.launcherAppPreferences.first().hiddenInstallTimes,
        )
    }

    private fun TestScope.realPreferences() = DataStoreUserPreferencesRepository(
        testPreferencesDataStore(File(tempFolder.root, "apps.preferences_pb"), backgroundScope),
    )
}
