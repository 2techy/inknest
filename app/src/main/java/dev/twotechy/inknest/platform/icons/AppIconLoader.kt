package dev.twotechy.inknest.platform.icons

import androidx.collection.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import dev.twotechy.inknest.model.IconTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

internal class AppIconLoader(
    private val source: AppIconDecoder,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    val theme: StateFlow<IconTheme?> = MutableStateFlow(null),
    byteLimit: Int? = null,
) {
    private val cache = object : LruCache<AppIconRequest, ImageBitmap>(byteLimit ?: 100) {
        override fun sizeOf(key: AppIconRequest, value: ImageBitmap): Int =
            if (byteLimit == null) 1 else value.asAndroidBitmap().allocationByteCount
    }

    // Only a RAM lookup: safe to use when initializing a composable's state.
    fun peekIcon(request: AppIconRequest): ImageBitmap? = cache[request]

    suspend fun loadIcon(request: AppIconRequest): ImageBitmap? {
        peekIcon(request)?.let { return it }
        return withContext(ioDispatcher) {
            peekIcon(request)?.let { return@withContext it }
            val image = source.load(request)
            currentCoroutineContext().ensureActive()
            image?.also { cache.put(request, it) }
        }
    }

    fun clear() = cache.evictAll()
}
