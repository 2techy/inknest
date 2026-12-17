package dev.twotechy.inknest.data.source.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.twotechy.inknest.model.IconCatalog
import dev.twotechy.inknest.model.IconPack
import java.io.IOException
import java.text.Collator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class AndroidIconPackDataSource(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun discover(): List<IconPack> = withContext(ioDispatcher) {
        val localized = ContextCompat.getContextForLanguage(context)
        val manager = localized.packageManager
        val collator = Collator.getInstance(localized.resources.configuration.locales[0]).apply {
            strength = Collator.PRIMARY
        }
        try {
            val packages = PACK_ACTIONS.flatMap { action ->
                ensureActive()
                manager.queryIntentActivities(Intent(action), 0)
                    .mapNotNull { it.activityInfo?.packageName }
            }.distinct()
            packages.mapNotNull { packageName ->
                ensureActive()
                packInfo(manager, packageName)
            }.sortedWith(compareBy(collator, IconPack::label).thenBy(IconPack::packageName))
        } catch (error: SecurityException) {
            throw IOException("Unable to discover icon packs", error)
        }
    }

    private fun packInfo(manager: PackageManager, packageName: String): IconPack? = try {
        val info = manager.getPackageInfo(packageName, 0)
        val label = info.applicationInfo?.loadLabel(manager)?.toString()?.trim().orEmpty()
        IconPack(packageName, label.ifEmpty { packageName }, info.lastUpdateTime)
    } catch (_: PackageManager.NameNotFoundException) {
        // The package was removed after the query.
        null
    }

    private val mappingsStore by lazy { IconMappingsStore(context.cacheDir) }

    suspend fun read(pack: IconPack, packages: Set<String>? = null): IconCatalog =
        resources(pack) { reader ->
            if (packages?.isEmpty() == true) {
                return@resources IconCatalog(pack, emptyMap(), emptyList())
            }
            val key = packages?.let { mappingsStore.key(pack, it) }
            key?.let { mappingsStore.load(it) }?.let {
                return@resources IconCatalog(pack, it, emptyList())
            }
            val result = parseCatalog(pack, reader, packages)
            if (key != null) mappingsStore.save(key, result.mappings)
            result
        }

    // A cancelled preview must never replace the launcher's persisted index.
    suspend fun preview(pack: IconPack, packages: Set<String>?): IconCatalog =
        resources(pack) { reader -> parseCatalog(pack, reader, packages) }

    suspend fun persist(catalog: IconCatalog, packages: Set<String>) = withContext(ioDispatcher) {
        mappingsStore.save(mappingsStore.key(catalog.pack, packages), catalog.mappings)
    }

    private suspend fun parseCatalog(
        pack: IconPack,
        reader: IconPackResources,
        packages: Set<String>?,
    ): IconCatalog {
        val parser = IconPackParser(reader::drawableValue, reader::hasDrawable, packages)
        val mappings = reader.readXml("appfilter", parser::readMappings)
        if (packages != null && mappings != null) return IconCatalog(pack, mappings, emptyList())
        val fallback = mappings.orEmpty().values.distinct()
        return IconCatalog(pack, mappings.orEmpty(), readNames(reader, parser, fallback))
    }

    private val pickerStore by lazy { IconPickerStore(context.cacheDir) }

    suspend fun pickerNames(pack: IconPack, publish: (List<String>) -> Unit = {}): List<String> =
        resources(pack) { reader ->
            pickerStore.read(pack)?.let { return@resources it }
            val names = readPicker(reader, publish)
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            pickerStore.save(pack, names)
            names
        }

    private suspend fun readPicker(
        reader: IconPackResources,
        publish: (List<String>) -> Unit,
    ): List<String> {
        val parser = IconPackParser(reader::drawableValue, reader::hasDrawable)
        val names = try {
            reader.readXml("drawable") { parser.pickerNames(it, publish) }
        } catch (_: IOException) {
            null
        }
        return names.orEmpty().ifEmpty {
            reader.readXml("appfilter") { parser.pickerNames(it, publish) }.orEmpty().ifEmpty {
                throw IOException("Icon pack contains no selectable icons")
            }
        }
    }

    suspend fun available(pack: IconPack, name: String): Boolean =
        resources(pack) { it.hasDrawable(name) }

    private suspend fun <T> resources(pack: IconPack, block: suspend (IconPackResources) -> T): T =
        withContext(ioDispatcher) {
            try {
                val resources = context.packageManager.getResourcesForApplication(pack.packageName)
                block(IconPackResources(resources, pack.packageName))
            } catch (error: PackageManager.NameNotFoundException) {
                throw IOException("Icon pack is unavailable", error)
            } catch (error: SecurityException) {
                throw IOException("Unable to read icon pack", error)
            }
        }

    private suspend fun readNames(
        reader: IconPackResources,
        parser: IconPackParser,
        fallback: List<String>,
    ): List<String> {
        val names = try {
            reader.readXml("drawable", parser::readNames).orEmpty().ifEmpty { fallback }
        } catch (error: IOException) {
            if (fallback.isEmpty()) throw error
            fallback
        }
        if (names.isEmpty()) throw IOException("Icon pack contains no available icons")
        return names
    }

    private companion object {
        val PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "org.adw.ActivityStarter.THEMES",
            "com.novalauncher.THEME",
        )
    }
}
