package dev.twotechy.inknest.ui.appearance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.twotechy.inknest.data.repository.apps.InstalledAppsRepository
import dev.twotechy.inknest.data.repository.icons.IconPackRepository
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.IconTheme
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class AppAppearanceViewModel(
    private val repo: IconPackRepository,
    apps: InstalledAppsRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val editor = MutableStateFlow(AppAppearanceUiState())
    val state = editor.asStateFlow()
    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            repo.theme.filterNotNull().collect(::acceptTheme)
        }
        viewModelScope.launch {
            repo.readError.collect { error -> editor.update { it.copy(readError = error) } }
        }
        viewModelScope.launch {
            apps.launcherApps.collect { list ->
                val visible = list.visible.associateBy { it.componentId }
                val pins = list.pinned.mapNotNull { visible[it.componentId] }
                val samples = (pins + list.visible).distinctBy { it.componentId }.take(16)
                editor.update { it.copy(samples = samples) }
            }
        }
    }

    private fun acceptTheme(theme: IconTheme) {
        val current = state.value
        if (current.saving || current.complete) return
        val restored = saved.get<String>(DRAFT)?.let(AppAppearance::decode)
        val draft = restored ?: theme.appearance
        editor.update {
            it.copy(
                applied = theme.appearance,
                draft = draft,
                packs = theme.packs,
                customCount = theme.saved.size,
            )
        }
        preview(theme)
    }

    fun change(draft: AppAppearance) {
        val current = state.value
        if (current.applied == null) return
        if (current.saving || current.complete) return
        saved[DRAFT] = draft.encode()
        editor.update {
            it.copy(
                draft = draft,
                preview = it.preview?.copy(appearance = draft),
                saveError = false,
            )
        }
        if (draft.packId != current.draft.packId || draft.switchMode != current.draft.switchMode) {
            repo.theme.value?.let(::preview)
        }
    }

    fun retry() {
        repo.refresh()
        repo.theme.value?.let(::preview)
    }

    private fun preview(applied: IconTheme) {
        previewJob?.cancel()
        val draft = state.value.draft
        if (draft.packId == applied.activeId && draft.switchMode == applied.appearance.switchMode) {
            show(applied)
            return
        }
        editor.update { it.copy(loading = true, preview = null, previewError = false) }
        previewJob = viewModelScope.launch {
            try {
                val result = repo.preview(draft)
                ensureActive()
                show(result)
            } catch (_: IOException) {
                ensureActive()
                editor.update { it.copy(loading = false, previewError = true) }
            }
        }
    }

    private fun show(theme: IconTheme) {
        editor.update {
            it.copy(
                loading = false,
                preview = theme.copy(appearance = it.draft),
                previewError =
                    theme.failed || (it.draft.packId.isNotEmpty() && theme.active == null),
            )
        }
    }

    fun apply() {
        val value = state.value
        if (!value.canApply) return
        editor.update { it.copy(saving = true, saveError = false) }
        viewModelScope.launch {
            try {
                repo.apply(value.draft)
                saved.remove<String>(DRAFT)
                editor.update { it.copy(saving = false, complete = true) }
            } catch (_: IOException) {
                editor.update { it.copy(saving = false, saveError = true) }
                repo.theme.value?.let(::acceptTheme)
            }
        }
    }

    private companion object {
        const val DRAFT = "appearance_draft"
    }
}
