package dev.twotechy.inknest

import android.app.Application
import dev.twotechy.inknest.configureRuntimeDiagnostics
import dev.twotechy.inknest.di.createAppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InkNestApplication : Application() {
    private val graph = lazy { createAppContainer(this) }
    internal val container by graph

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (graph.isInitialized() &&
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            container.previewIcons.clear()
            container.iconPacks?.clearPicker()
        }
    }

    internal suspend fun awaitContainer() = withContext(Dispatchers.Default) { container }

    override fun onCreate() {
        super.onCreate()
        configureRuntimeDiagnostics()
    }
}
