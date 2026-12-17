package dev.twotechy.inknest.data.source.icons

import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import dev.twotechy.inknest.data.repository.icons.impl.IconPickerCache
import kotlin.time.measureTimedValue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPickerCacheIntegrationTest {
    @Test fun repeatedPickerReadsReuseValidatedNames() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val source = AndroidIconPackDataSource(instrumentation.targetContext)
        val target = InstrumentationRegistry.getArguments().getString("iconPack")
            ?: instrumentation.context.packageName
        val pack = source.discover().first { it.packageName == target }
        val cache = IconPickerCache(this, source::pickerNames)
        val start = kotlin.time.TimeSource.Monotonic.markNow()
        var batch = ""
        val first = measureTimedValue {
            cache.names(pack) { if (batch.isEmpty()) batch = "${it.size} at ${start.elapsedNow()}" }
        }
        assertTrue(first.value.isNotEmpty())
        val repeat = measureTimedValue { cache.names(pack) }
        assertSame(first.value, repeat.value)
        cache.clear()
        val disk = measureTimedValue { cache.names(pack) }
        org.junit.Assert.assertEquals(first.value, disk.value)
        val result = Bundle().apply {
            putString(
                "stream",
                "Batch: $batch, disk: ${disk.duration}, names: ${first.value.size}, initial: ${first.duration}, cached: ${repeat.duration}",
            )
        }
        instrumentation.sendStatus(2, result)
    }
}
