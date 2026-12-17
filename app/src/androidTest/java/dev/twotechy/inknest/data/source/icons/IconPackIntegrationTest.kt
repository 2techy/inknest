package dev.twotechy.inknest.data.source.icons

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.platform.app.InstrumentationRegistry
import dev.twotechy.inknest.data.repository.icons.impl.AndroidIconPackRepository
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.IconShape
import dev.twotechy.inknest.model.IconStyle
import dev.twotechy.inknest.model.IconSwitchMode
import dev.twotechy.inknest.model.PackIcon
import dev.twotechy.inknest.platform.icons.AndroidAppIconDecoder
import dev.twotechy.inknest.platform.icons.AppIconRequest
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconPackIntegrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val source = AndroidIconPackDataSource(instrumentation.targetContext)
    private val fixturePackage = instrumentation.context.packageName

    @Test fun discoversPackOnceAndLoadsCompiledMappingsAndRawCatalog() = runBlocking {
        val pack = source.discover().single { it.packageName == fixturePackage }
        val catalog = source.read(pack)

        assertEquals("icon_pack_test_reading", catalog.match(READER))
        assertEquals(
            "icon_pack_test_library",
            catalog.match("dev.inknest.fixture/dev.inknest.fixture.Library"),
        )
        assertEquals(
            "icon_pack_test_reading",
            catalog.match("dev.inknest.shared/dev.inknest.shared.Alternate"),
        )
        assertNull(catalog.match("dev.inknest.fixture/dev.inknest.fixture.Alternate"))
        assertNull(catalog.match("dev.inknest.missing/dev.inknest.missing.Main"))
        assertEquals(listOf("icon_pack_test_library", "icon_pack_test_manual"), catalog.names)
    }

    @Test fun filteredCatalogTracksInstalledAppsWithoutRestrictingPicker() = runBlocking {
        val pack = source.discover().single {
            it.packageName == instrumentation.context.packageName
        }
        val selected = setOf("dev.inknest.fixture")
        val catalog = source.read(pack, selected)
        assertEquals("icon_pack_test_reading", catalog.match(READER))
        assertEquals(catalog.mappings, source.read(pack, selected).mappings)
        assertNull(source.read(pack, setOf("dev.other")).match(READER))
        assertEquals(
            listOf("icon_pack_test_library", "icon_pack_test_manual"),
            source.pickerNames(pack),
        )
    }

    @Test fun missingCustomDrawableFallsBackToPackMapping() = runBlocking {
        val pack = source.discover().single {
            it.packageName == instrumentation.context.packageName
        }
        val decoder = AndroidAppIconDecoder(instrumentation.targetContext)
        val request = AppIconRequest(
            READER,
            1,
            "en",
            160,
            custom = PackIcon(pack, "missing"),
            automatic = PackIcon(pack, "icon_pack_test_reading"),
        )
        // The fixture has no installed reader activity, so only the pack can supply an icon.
        assertNull(decoder.load(request.copy(automatic = null)))
        assertEquals(128, decoder.load(request)?.width)
    }

    @Test fun restoresOverridesAndResetsOnlyTheSelectedPack() = runBlocking {
        val pack = source.discover().single { it.packageName == fixturePackage }
        val manual = PackIcon(pack, "icon_pack_test_manual")
        val library = PackIcon(pack, "icon_pack_test_library")
        val directory = Files.createTempDirectory(
            instrumentation.targetContext.cacheDir.toPath(),
            "icons-",
        ).toFile()
        try {
            val file = directory.resolve("settings.preferences_pb")
            withRepository(file) { repository ->
                repository.change("", READER, library)
                val draft =
                    AppAppearance(packId = pack.packageName, shape = IconShape.Circle, columns = 5)
                val missing = "dev.unmatched/dev.unmatched.Main"
                repository.change("", missing, library)
                val fill = repository.preview(draft)
                assertEquals(library, fill.overrides[missing])
                assertNull(
                    repository.preview(
                        draft.copy(switchMode = IconSwitchMode.PackOnly),
                    ).overrides[missing],
                )
                repository.change("", missing, null)
                assertNull(fill.overrides[READER])
                assertEquals("icon_pack_test_reading", fill.automatic(READER)?.name)
                repository.apply(draft)
                repository.change(pack.packageName, READER, manual)
            }
            withRepository(file) { repository ->
                val restored = repository.theme.filterNotNull().first()
                assertEquals(pack.packageName, restored.activeId)
                assertEquals(IconShape.Circle, restored.shape)
                assertEquals(5, restored.appearance.columns)
                val isolated = AppAppearance(switchMode = IconSwitchMode.PackOnly)
                val preview = repository.preview(isolated)
                val keep = AppAppearance(switchMode = IconSwitchMode.KeepAll)
                val kept = repository.preview(keep)
                assertEquals(manual, kept.overrides[READER])
                assertEquals(library, preview.overrides[READER])
                assertEquals(restored, repository.theme.value)
                assertEquals(manual, restored.overrides[READER])
                repository.apply(keep)
                val carried = repository.theme.filterNotNull().first { it.activeId.isEmpty() }
                assertEquals(manual, carried.overrides[READER])
                assertEquals(library, repository.preview(isolated).overrides[READER])
                repository.apply(isolated)
                val local = repository.theme.filterNotNull().first {
                    it.appearance.switchMode ==
                        IconSwitchMode.PackOnly
                }
                assertEquals(library, local.overrides[READER])
                repository.apply(restored.appearance.copy(switchMode = IconSwitchMode.PackOnly))
                repository.theme.filterNotNull().first { it.activeId == pack.packageName }
                repository.reset(pack.packageName)
                val reset = repository.theme.filterNotNull().first {
                    it.activeId == pack.packageName && it.overrides.isEmpty()
                }
                assertEquals("icon_pack_test_reading", reset.automatic(READER)?.name)
                repository.apply(AppAppearance())
                val system = repository.theme.filterNotNull().first { it.activeId.isEmpty() }
                assertEquals(library, system.overrides[READER])
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun migratesLegacyKeysAndRejectsUnavailablePackWithoutChangingSettings() = runBlocking {
        val directory = Files.createTempDirectory(
            instrumentation.targetContext.cacheDir.toPath(),
            "migration-",
        ).toFile()
        val job = SupervisorJob()
        val scope = CoroutineScope(job + Dispatchers.IO)
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope) {
                directory.resolve("legacy.preferences_pb")
            }
            val before = store.edit {
                it[stringPreferencesKey("icon_shape")] = "Square"
                it[stringPreferencesKey("icon_pack")] = fixturePackage
            }
            val repo = AndroidIconPackRepository(store, source, scope)
            val initial = withTimeout(10_000) { repo.theme.filterNotNull().first() }
            assertEquals(IconStyle.Original, initial.appearance.style)
            assertEquals(IconShape.Square, initial.shape)
            try {
                repo.apply(initial.appearance.copy(packId = "invalid.missing.pack"))
                org.junit.Assert.fail("Expected unavailable pack")
            } catch (_: java.io.IOException) {
                assertEquals(before, store.data.first())
            }
        } finally {
            job.cancelAndJoin()
            directory.deleteRecursively()
        }
    }

    private suspend fun withRepository(
        file: File,
        test: suspend (AndroidIconPackRepository) -> Unit,
    ) {
        val job = SupervisorJob()
        val scope = CoroutineScope(job + Dispatchers.IO)
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
            withTimeout(10_000) { test(AndroidIconPackRepository(store, source, scope)) }
        } finally {
            job.cancelAndJoin()
        }
    }

    private companion object {
        const val READER = "dev.inknest.fixture/dev.inknest.fixture.Reader"
    }
}
