package dev.twotechy.inknest.data.repository.icons.impl

import dev.twotechy.inknest.model.IconPack
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class IconPickerCacheTest {
    private val pack = IconPack("pack", "Pack", 1)

    @Test fun sharesReadsAndInvalidatesUpdatedPacks() = runTest {
        var reads = 0
        val cache = IconPickerCache(this) { _, _ ->
            delay(10)
            listOf("icon_" + ++reads)
        }
        val first = async { cache.names(pack) }
        val second = async { cache.names(pack) }
        assertSame(first.await(), second.await())
        assertSame(first.await(), cache.names(pack))
        assertEquals(listOf("icon_2"), cache.names(pack.copy(version = 2)))
    }

    @Test fun nextEditJoinsInProgressReadAndReceivesCurrentBatch() = runTest {
        var reads = 0
        val cache = IconPickerCache(this) { _, publish ->
            reads++
            publish(listOf("first"))
            delay(100)
            listOf("first", "second")
        }
        val first = async { cache.names(pack) }
        delay(10)
        first.cancel()
        var early = emptyList<String>()
        val complete = cache.names(pack) { early = it }
        assertEquals(listOf("first"), early)
        assertEquals(listOf("first", "second"), complete)
        assertEquals(1, reads)
    }

    @Test fun retriesFailuresAndRetainsOnlyOnePack() = runTest {
        var reads = 0
        val cache = IconPickerCache(this) { pack, _ ->
            if (++reads == 1) throw IOException()
            listOf(pack.packageName)
        }
        val other = pack.copy(packageName = "other")
        val failure = runCatching { cache.names(pack) }.exceptionOrNull()
        assertEquals(IOException::class.java, failure?.javaClass)
        cache.names(pack)
        cache.names(other)
        cache.names(pack)
        assertEquals(4, reads)
        cache.names(pack.copy(packageName = "third"))
        cache.names(other)
        assertEquals(6, reads)
    }
}
