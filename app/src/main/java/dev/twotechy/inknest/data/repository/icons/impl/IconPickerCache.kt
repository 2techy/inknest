package dev.twotechy.inknest.data.repository.icons.impl

import dev.twotechy.inknest.model.IconPack
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class IconPickerCache(
    private val scope: CoroutineScope,
    private val read: suspend (IconPack, (List<String>) -> Unit) -> List<String>,
) {
    private class Batch(
        val names: List<String>,
        val complete: Boolean,
        val error: IOException? = null,
    )
    private class Entry(val pack: IconPack) {
        val updates = MutableStateFlow(Batch(emptyList(), false))
        lateinit var job: Job
    }

    private val reader = Mutex()
    private var current: Entry? = null

    suspend fun names(pack: IconPack, publish: (List<String>) -> Unit = {}): List<String> {
        val result = entry(pack).updates.first {
            if (!it.complete && it.names.isNotEmpty()) publish(it.names)
            it.complete
        }
        result.error?.let { throw it }
        return result.names
    }

    // Continue filling one index across consecutive edits, never build two in parallel.
    @Synchronized
    private fun entry(pack: IconPack): Entry {
        current?.takeIf { it.pack == pack && it.updates.value.error == null }?.let { return it }
        clear()
        val entry = Entry(pack)
        entry.job = scope.launch {
            try {
                val names = reader.withLock {
                    read(pack) { entry.updates.value = Batch(it, false) }
                }
                entry.updates.value = Batch(names, true)
            } catch (error: IOException) {
                entry.updates.value = Batch(emptyList(), true, error)
            }
        }
        entry.job.invokeOnCompletion { cause ->
            if (cause != null) entry.updates.value = Batch(emptyList(), true, IOException(cause))
        }
        current = entry
        return entry
    }

    @Synchronized
    fun trim() {
        if (current?.updates?.subscriptionCount?.value == 0) clear()
    }

    @Synchronized
    fun clear() {
        current?.job?.cancel()
        current = null
    }
}
