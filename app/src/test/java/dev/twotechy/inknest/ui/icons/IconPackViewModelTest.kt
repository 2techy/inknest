package dev.twotechy.inknest.ui.icons

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.apps.impl.UnconnectedInstalledAppsRepository
import dev.twotechy.inknest.data.repository.icons.IconPackRepository
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconCatalog
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.model.LauncherApps
import dev.twotechy.inknest.model.PackIcon
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IconPackViewModelTest {
    private val reader = AppInfo("dev.reader/Main", "KOReader")
    private val apps = object : InstalledAppsRepository by UnconnectedInstalledAppsRepository() {
        override val launcherApps = flowOf(LauncherApps(visible = listOf(reader)))
    }

    @Test fun failedApplyPreservesSelectionAndDoesNotExit() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val vm = IconPackViewModel(
            TestRepository(failWrites = true),
            apps,
            reader.componentId,
            dispatcher,
            SavedStateHandle(),
        )
        try {
            var exits = 0
            val actions = vm.actions { exits++ }
            advanceUntilIdle()
            assertEquals(listOf(reader), vm.state.value.missing)
            assertEquals(listOf("book"), vm.state.value.suggested)
            actions.search("BOO")
            actions.select("book")
            advanceUntilIdle()
            assertEquals(listOf("book"), vm.state.value.names)
            actions.apply()
            advanceUntilIdle()
            assertEquals(0, exits)
            assertTrue(vm.state.value.writeError)
            assertEquals("book", vm.state.value.selected)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test fun allIncludesMappedAppsAndPreservesSearchAfterApply() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val vm =
            IconPackViewModel(
                TestRepository(mappedApp = reader),
                apps,
                null,
                dispatcher,
                SavedStateHandle(),
            )
        try {
            val actions = vm.actions { error("Unexpected exit") }
            actions.page(IconPage.All)
            advanceUntilIdle()
            assertEquals(emptyList<AppInfo>(), vm.state.value.missing)
            assertEquals(listOf(reader), vm.state.value.matches)
            actions.search("clock")
            advanceUntilIdle()
            assertEquals(emptyList<AppInfo>(), vm.state.value.matches)
            actions.search("DEV.READER")
            advanceUntilIdle()
            assertEquals(listOf(reader), vm.state.value.matches)
            actions.edit(reader)
            advanceUntilIdle()
            actions.back()
            advanceUntilIdle()
            assertEquals(IconPage.All, vm.state.value.page)
            assertEquals("DEV.READER", vm.state.value.query)
            actions.page(IconPage.Missing)
            advanceUntilIdle()
            assertEquals(emptyList<AppInfo>(), vm.state.value.matches)
            actions.page(IconPage.All)
            actions.edit(reader)
            advanceUntilIdle()
            actions.select("book")
            advanceUntilIdle()
            actions.apply()
            advanceUntilIdle()
            assertEquals(IconPage.All, vm.state.value.page)
            assertEquals("DEV.READER", vm.state.value.query)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    private class TestRepository(failWrites: Boolean = false, mappedApp: AppInfo? = null) :
        IconPackRepository {
        private val pack = IconPack("test", "Pack", 1)
        private val names = listOf("clock", "book")
        private val mappings = mappedApp?.let { mapOf(it.componentId to "book") }.orEmpty()
        private val catalog = IconCatalog(pack, mappings, names)
        private val writeFailure = if (failWrites) IOException() else null
        override val theme = MutableStateFlow<IconTheme?>(IconTheme("test", listOf(pack), catalog))
        override val readError = MutableStateFlow(false)
        override fun refresh() = Unit
        override suspend fun pickerNames(pack: IconPack, publish: (List<String>) -> Unit) = names
        override suspend fun preview(appearance: AppAppearance) = requireNotNull(theme.value)
        override suspend fun apply(appearance: AppAppearance) = Unit
        override suspend fun reset(active: String) = Unit
        override suspend fun change(active: String, component: String, icon: PackIcon?) {
            writeFailure?.let { throw it }
        }
    }
}
