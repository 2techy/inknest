package dev.twotechy.inknest.ui.appearance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.twotechy.inknest.data.repository.apps.impl.UnconnectedInstalledAppsRepository
import dev.twotechy.inknest.data.repository.icons.IconPackRepository
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.model.PackIcon
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppAppearanceViewModelTest {
    @Test fun draftSurvivesRecreationAndLayoutChangesReusePackPreview() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = Repository()
        val saved = SavedStateHandle()
        val apps = UnconnectedInstalledAppsRepository()
        val editor = AppAppearanceViewModel(repo, apps, saved)
        try {
            advanceUntilIdle()
            val draft = AppAppearance(packId = "test")
            editor.change(draft)
            advanceUntilIdle()
            val updated = draft.copy(columns = 5, showLabels = false)
            editor.change(updated)
            advanceUntilIdle()
            assertEquals(updated, editor.state.value.preview?.appearance)
            assertEquals(1, repo.previews)
            assertEquals(emptyList<AppAppearance>(), repo.writes)
            editor.viewModelScope.cancel()
            val restored = AppAppearanceViewModel(repo, apps, saved)
            try {
                advanceUntilIdle()
                assertEquals(updated, restored.state.value.draft)
                repo.fail = true
                restored.apply()
                advanceUntilIdle()
                assertTrue(restored.state.value.saveError)
                assertFalse(restored.state.value.complete)
                assertEquals(updated, restored.state.value.draft)
                repo.fail = false
                restored.apply()
                restored.apply()
                advanceUntilIdle()
                assertEquals(listOf(updated), repo.writes)
                assertTrue(restored.state.value.complete)
            } finally {
                restored.viewModelScope.cancel()
            }
        } finally {
            editor.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    private class Repository : IconPackRepository {
        val writes = mutableListOf<AppAppearance>()
        var previews = 0
        var fail = false
        private val pack = IconPack("test", "Pack", 1)
        override val theme = MutableStateFlow<IconTheme?>(IconTheme(packs = listOf(pack)))
        override val readError = MutableStateFlow(false)
        override fun refresh() = Unit
        override suspend fun pickerNames(pack: IconPack, publish: (List<String>) -> Unit) =
            emptyList<String>()
        override suspend fun reset(active: String) = Unit
        override suspend fun change(active: String, component: String, icon: PackIcon?) = Unit
        override suspend fun preview(appearance: AppAppearance): IconTheme {
            previews++
            return IconTheme(appearance.packId, listOf(pack), appearance = appearance)
        }

        override suspend fun apply(appearance: AppAppearance) {
            if (fail) throw IOException()
            writes.add(appearance)
        }
    }
}
