package dev.twotechy.inknest.ui.icons

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.icons.IconPackRepository
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.model.PackIcon
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class IconPackViewModel(
    private val repo: IconPackRepository,
    apps: InstalledAppsRepository,
    private val direct: String?,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private fun listDraft(): IconUiState {
        val page = IconPage.entries.firstOrNull { it.name == savedState.get<String>("filter") }
        return IconUiState(page = page ?: IconPage.All, query = savedState["appQuery"] ?: "")
    }

    private fun initialDraft(): IconUiState {
        if (direct == null && !savedState.contains("pickerId")) return listDraft()
        return IconUiState(page = IconPage.Picker)
    }

    private val draft = MutableStateFlow(initialDraft())
    private var reading: Job? = null
    private var searching: Job? = null
    private val visible = apps.launcherApps.map { it.visible }.distinctUntilChanged()
    val state =
        combine(draft, repo.theme, visible, repo.readError) { ui, theme, list, failed ->
            val snapshot = theme ?: IconTheme()
            val current = list.find { it.componentId == (direct ?: ui.app?.componentId) }
            val custom = list.filter { it.componentId in snapshot.overrides }
            val missing = snapshot.missingApps(list)
            ui.copy(
                packs = snapshot.packs,
                active = snapshot.active,
                sources = snapshot.overrides.mapValues { it.value.pack.label },
                app = current,
                all = list,
                custom = custom,
                matches = ui.filteredApps(list, missing, custom),
                missing = missing,
                loading = ui.loading || waitingForTheme(theme, failed),
                error = ui.error || failed || snapshot.failed,
                unavailable = snapshot.activeId.isNotEmpty() && snapshot.active == null,
                hasOverride = current?.componentId in snapshot.saved,
                hasCustomizations = snapshot.saved.isNotEmpty(),
                names = ui.filteredNames(),
            )
        }
            .flowOn(dispatcher)
            .stateIn(viewModelScope, SharingStarted.Eagerly, draft.value.copy(loading = true))

    private fun waitingForTheme(theme: IconTheme?, failed: Boolean) = theme == null && !failed

    private fun IconUiState.filteredNames(): List<String> {
        val term = iconFilter.trim()
        return if (term.isEmpty()) names else names.filter { it.contains(term, true) }
    }

    private fun IconUiState.filteredApps(
        visible: List<AppInfo>,
        unmatched: List<AppInfo>,
        customized: List<AppInfo>,
    ): List<AppInfo> {
        val apps = when (page) {
            IconPage.All -> visible
            IconPage.Missing -> unmatched
            IconPage.Custom -> customized
            IconPage.Picker -> return emptyList()
        }
        val term = query.trim()
        if (term.isEmpty()) return apps
        return apps.filter { app ->
            val matchesLabel = app.label.contains(term, ignoreCase = true)
            matchesLabel || app.packageName.contains(term, ignoreCase = true)
        }
    }

    init {
        viewModelScope.launch {
            combine(repo.theme, visible) { theme, list -> theme to list }
                .collect { (theme, list) ->
                    if (theme != null && draft.value.page == IconPage.Picker) {
                        val id = direct ?: savedState.get<String>("pickerId")
                        val app = list.find { it.componentId == id }
                        if (app != null && needsPicker(theme)) {
                            open(app, theme)
                        }
                    }
                }
        }
    }

    private fun needsPicker(theme: IconTheme): Boolean =
        draft.value.app == null || draft.value.pack !in theme.packs

    private fun open(app: AppInfo, theme: IconTheme) {
        savedState["pickerId"] = app.componentId
        val custom = theme.overrides[app.componentId]
        val choice = custom?.pack ?: theme.active ?: theme.packs.firstOrNull()
        draft.value = IconUiState(page = IconPage.Picker, app = app)
        if (choice != null) load(choice, custom?.name)
    }

    private fun load(pack: IconPack, selected: String? = null) {
        reading?.cancel()
        searching?.cancel()
        draft.update {
            it.copy(
                pack = pack,
                loading = true,
                selected = null,
                names = emptyList(),
                suggested = emptyList(),
                query = "",
                iconFilter = "",
                error = false,
                writeError = false,
            )
        }
        reading =
            viewModelScope.launch {
                try {
                    val names = repo.pickerNames(pack) { batch ->
                        draft.update {
                            it.copy(
                                names = batch,
                                selected = it.selected ?: selected?.takeIf(batch::contains),
                            )
                        }
                    }
                    val app = draft.value.app
                    val suggestions = withContext(dispatcher) { suggestIcons(app, names) }
                    draft.update {
                        it.copy(
                            names = names,
                            suggested = suggestions,
                            selected = (it.selected ?: selected)?.takeIf(names::contains),
                            loading = false,
                        )
                    }
                } catch (_: IOException) {
                    draft.update { it.copy(error = true, loading = false) }
                }
            }
    }

    private fun back(exit: () -> Unit) {
        reading?.cancel()
        searching?.cancel()
        savedState.remove<String>("pickerId")
        if (direct != null || draft.value.page != IconPage.Picker) {
            exit()
        } else {
            draft.value = listDraft()
        }
    }

    private fun search(query: String) {
        if (draft.value.page != IconPage.Picker) savedState["appQuery"] = query
        draft.update { it.copy(query = query) }
        if (draft.value.page != IconPage.Picker) return
        searching?.cancel()
        searching = viewModelScope.launch {
            if (query.isNotBlank()) delay(250)
            draft.update { it.copy(iconFilter = query) }
        }
    }

    fun actions(exit: () -> Unit) = IconActions(
        back = { if (!draft.value.saving) back(exit) },
        page = { page ->
            savedState["filter"] = page.name
            draft.update { it.copy(page = page) }
        },
        edit = { app ->
            repo.theme.value?.let { open(app, it) }
        },
        switchPack = { load(it) },
        search = ::search,
        select = { name -> draft.update { it.copy(selected = name) } },
        apply = { change(false, exit) },
        reset = { change(true, exit) },
        resetAll = { save({}) { repo.reset(it.activeId) } },
        retry = {
            repo.refresh()
            draft.value.pack?.let { load(it) }
        },
    )

    private fun change(reset: Boolean, exit: () -> Unit) {
        val ui = state.value
        val id = ui.app?.componentId ?: return
        val icon = if (reset) null else PackIcon(ui.pack ?: return, ui.selected ?: return)
        save({ back(exit) }) { repo.change(it.activeId, id, icon) }
    }

    private fun save(done: () -> Unit, operation: suspend (IconTheme) -> Unit) {
        val theme = repo.theme.value ?: return
        if (draft.value.saving) return
        draft.update { it.copy(saving = true, error = false, writeError = false) }
        viewModelScope.launch {
            try {
                operation(theme)
                draft.update { it.copy(saving = false) }
                done()
            } catch (_: IOException) {
                draft.update { it.copy(saving = false, error = true, writeError = true) }
            }
        }
    }
}
