package dev.twotechy.inknest.platform.icons

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PickerThumbnailTest {
    @Test fun evictsByAllocatedBytesAndReleasesOnClear() = runBlocking {
        val loader = AppIconLoader(
            AppIconDecoder { ImageBitmap(128, 128) },
            byteLimit = 4 * 1024 * 1024,
        )
        val first = AppIconRequest("app/0", 1, "en", 320)
        repeat(65) { loader.loadIcon(first.copy(componentId = "app/$it")) }
        assertNull(loader.peekIcon(first))
        val last = first.copy(componentId = "app/64")
        assertNotNull(loader.peekIcon(last))
        loader.clear()
        assertNull(loader.peekIcon(last))
    }
}
