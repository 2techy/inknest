package dev.twotechy.inknest.data.repository.icons.impl

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.twotechy.inknest.data.repository.icons.IconPackRepository
import dev.twotechy.inknest.data.repository.shared.ObservationRetry
import dev.twotechy.inknest.data.repository.shared.recoverObservation
import dev.twotechy.inknest.data.source.icons.AndroidIconPackDataSource
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.IconCatalog
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconShape
import dev.twotechy.inknest.model.IconStyle
import dev.twotechy.inknest.model.IconSwitchMode
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.model.PackIcon
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal class AndroidIconPackRepository(
    private val store: DataStore<Preferences>,
    private val source: AndroidIconPackDataSource,
    private val scope: CoroutineScope,
    installed: Flow<Set<String>?> = flowOf(null),
) : IconPackRepository {
    private val targets = installed.stateIn(scope, SharingStarted.Eagerly, emptySet())
    private val appearanceKey = stringPreferencesKey("app_appearance")
    private val shapeKey = stringPreferencesKey("icon_shape")
    private val selected = stringPreferencesKey("icon_pack")

    private val carried = "icon_carried:"

    private fun prefix(active: String) = "icon_override:$active:"

    private val generation = MutableStateFlow(0)
    private val retry = ObservationRetry()
    override val readError = MutableStateFlow(false)
    private val catalogs = IconCatalogCache(source)
    private val packs = generation.map { source.discover() }
    private val settings = store.data.map { prefs ->
        val appearance = prefs.appearance()
        appearance to prefs.entriesFor(appearance)
    }.distinctUntilChanged()

    override val theme = combine(settings, packs, targets) { (appearance, entries), packs, apps ->
        val pack = packs.find { it.packageName == appearance.packId }
        try {
            resolve(appearance, entries, packs, pack?.let { catalogs.active(it, apps) })
        } catch (_: IOException) {
            resolve(appearance, entries, packs, null).copy(failed = true)
        }
    }.recoverObservation(retry, { readError.value = true }, { readError.value = false })
        .stateIn(scope, SharingStarted.Eagerly, null)

    private fun Preferences.appearance(): AppAppearance {
        this[appearanceKey]?.let { AppAppearance.decode(it) }?.let { return it }
        if (this[selected] == null && this[shapeKey] == null) return AppAppearance()
        return AppAppearance(
            packId = this[selected].orEmpty(),
            style = IconStyle.Original,
            shape = IconShape.entries.find { it.name == this[shapeKey] } ?: IconShape.System,
        )
    }

    private data class Choices(val local: Map<String, String>, val prior: Map<String, String>) {
        fun merged(mode: IconSwitchMode) = when (mode) {
            IconSwitchMode.PackOnly -> local
            IconSwitchMode.KeepAll -> local + prior
            IconSwitchMode.FillMissing -> prior + local
        }

        fun effective(mode: IconSwitchMode, catalog: IconCatalog?): Map<String, String> {
            if (mode != IconSwitchMode.FillMissing) return merged(mode)
            return prior.filterKeys { catalog?.match(it) == null } + local
        }
    }

    private fun Preferences.entriesFor(next: AppAppearance): Choices {
        val local = entriesWithPrefix(prefix(next.packId))
        val old = appearance()
        val prior = entriesWithPrefix(carried)
        if (old.packId == next.packId) return Choices(local, prior)
        val previous = Choices(entriesWithPrefix(prefix(old.packId)), prior)
        return Choices(local, previous.merged(old.switchMode))
    }

    private fun Preferences.entriesWithPrefix(prefix: String): Map<String, String> =
        asMap().entries.mapNotNull { (key, value) ->
            if (key.name.startsWith(prefix) && value is String) {
                key.name.removePrefix(prefix) to value
            } else {
                null
            }
        }.toMap()

    private suspend fun resolve(
        appearance: AppAppearance,
        choices: Choices,
        packs: List<IconPack>,
        catalog: IconCatalog?,
    ): IconTheme {
        val entries = choices.effective(appearance.switchMode, catalog)
        val byId = packs.associateBy(IconPack::packageName)
        val overrides = entries.mapNotNull { (id, value) ->
            val owner = byId[value.substringBefore('/')] ?: return@mapNotNull null
            val name = value.substringAfter('/')
            val icon = PackIcon(owner, name)
            if (available(icon)) id to icon else null
        }.toMap()
        return IconTheme(
            activeId = appearance.packId,
            packs = packs,
            overrides = overrides,
            appearance = appearance,
            saved = choices.merged(appearance.switchMode).keys,
            catalog = catalog,
        )
    }

    private suspend fun available(icon: PackIcon): Boolean = try {
        source.available(icon.pack, icon.name)
    } catch (_: IOException) {
        false
    }

    override fun refresh() {
        retry.retry()
        generation.update { it + 1 }
    }

    private val picker = IconPickerCache(scope, source::pickerNames)

    override suspend fun pickerNames(pack: IconPack, publish: (List<String>) -> Unit) =
        picker.names(pack, publish)

    override fun clearPicker() = picker.trim()

    override suspend fun preview(appearance: AppAppearance): IconTheme {
        val current = theme.filterNotNull().first()
        val pack = current.packs.selectedPack(appearance)
        val entries = store.data.first().entriesFor(appearance)
        val catalog = pack?.let { catalogs.preview(it, targets.value) }
        return resolve(appearance, entries, current.packs, catalog)
    }

    private fun List<IconPack>.selectedPack(appearance: AppAppearance): IconPack? {
        val id = appearance.packId
        if (id.isEmpty()) return null
        return find { it.packageName == id } ?: throw IOException("Icon pack unavailable")
    }

    override suspend fun apply(appearance: AppAppearance) {
        // An explicit Apply survives disposal of the editor when HOME is pressed.
        scope.async { commit(appearance) }.await()
    }

    private suspend fun commit(appearance: AppAppearance) {
        val value = appearance.encode()
        if (AppAppearance.decode(value) != appearance) throw IOException("Invalid appearance")
        if (appearance.packId.isNotEmpty()) {
            source.discover().selectedPack(appearance)?.let { catalogs.preview(it, targets.value) }
        }
        store.edit {
            it.updateCarry(appearance)
            it[appearanceKey] = value
            it[selected] = appearance.packId
            it[shapeKey] = appearance.shape.name
        }
    }

    private fun MutablePreferences.updateCarry(next: AppAppearance) {
        val previous = appearance()
        if (previous.packId == next.packId && next.switchMode != IconSwitchMode.PackOnly) return
        val carry = if (next.switchMode ==
            IconSwitchMode.PackOnly
        ) {
            emptyMap()
        } else {
            entriesFor(next).prior
        }
        entriesWithPrefix(carried).keys.forEach { remove(stringPreferencesKey(carried + it)) }
        carry.forEach { (id, icon) -> this[stringPreferencesKey(carried + id)] = icon }
    }

    override suspend fun change(active: String, component: String, icon: PackIcon?) {
        if (icon != null && !available(icon)) {
            throw IOException("Selected icon is unavailable")
        }
        val key = stringPreferencesKey(prefix(active) + component)
        store.edit {
            if (it.appearance().packId ==
                active
            ) {
                it.remove(stringPreferencesKey(carried + component))
            }
            if (icon == null) it.remove(key) else it[key] = icon.pack.packageName + "/" + icon.name
        }
    }

    override suspend fun reset(active: String) {
        store.edit { prefs ->
            val current = prefs.appearance().packId == active
            prefs
                .asMap()
                .keys
                .filter {
                    it.name.startsWith(prefix(active)) ||
                        (current && it.name.startsWith(carried))
                }
                .forEach { prefs.remove(stringPreferencesKey(it.name)) }
        }
    }
}
