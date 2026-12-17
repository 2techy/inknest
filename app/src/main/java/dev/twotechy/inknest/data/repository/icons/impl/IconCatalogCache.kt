package dev.twotechy.inknest.data.repository.icons.impl

import dev.twotechy.inknest.data.source.icons.AndroidIconPackDataSource
import dev.twotechy.inknest.model.IconCatalog
import dev.twotechy.inknest.model.IconPack
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class IconCatalogCache(private val source: AndroidIconPackDataSource) {
    private data class Entry(val apps: Set<String>?, val catalog: IconCatalog) {
        fun matches(pack: IconPack, packages: Set<String>?) =
            catalog.pack == pack && apps == packages
    }

    private val activeLock = Mutex()
    private val previewLock = Mutex()

    @Volatile private var applied: Entry? = null

    @Volatile private var candidate: Entry? = null

    suspend fun active(pack: IconPack, apps: Set<String>?): IconCatalog = activeLock.withLock {
        applied?.takeIf { it.matches(pack, apps) }?.let { return it.catalog }
        val draft = candidate?.takeIf { it.matches(pack, apps) }
        val result = draft?.catalog ?: source.read(pack, apps)
        if (draft != null && !apps.isNullOrEmpty()) source.persist(result, apps)
        applied = Entry(apps, result)
        result
    }

    suspend fun preview(pack: IconPack, apps: Set<String>?): IconCatalog = previewLock.withLock {
        applied?.takeIf { it.matches(pack, apps) }?.let { return it.catalog }
        candidate?.takeIf { it.matches(pack, apps) }?.let { return it.catalog }
        source.preview(pack, apps).also { candidate = Entry(apps, it) }
    }
}
