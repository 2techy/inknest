package dev.twotechy.inknest.ui.shared

import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.apps.impl.UnconnectedInstalledAppsRepository
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppVisibilityStateHolderTest {
    @Test
    fun `dismissing during a write leaves it running and suppresses its late error`() = runTest {
        val writeFinished = CompletableDeferred<Unit>()
        var writes = 0
        val repository = object : InstalledAppsRepository by UnconnectedInstalledAppsRepository() {
            override suspend fun hideApp(componentId: String) {
                writes++
                writeFinished.await()
                throw IOException("Disk full")
            }
        }
        val visibility = AppVisibilityStateHolder(repository, backgroundScope)
        val hide = visibility.hide

        hide.request("reader/Main", "Reader")
        hide.confirm()
        runCurrent()
        hide.dismiss()
        hide.request("other/Main", "Other")
        hide.confirm()
        assertTrue(visibility.state.value.saving)
        assertNull(visibility.state.value.hideTarget)
        assertEquals(1, writes)

        writeFinished.complete(Unit)
        runCurrent()
        assertEquals(AppVisibilityState(), visibility.state.value)
        hide.request("other/Main", "Other")
        assertEquals("other/Main", visibility.state.value.hideTarget?.componentId)
    }
}
