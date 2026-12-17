package dev.twotechy.inknest.ui.appearance

import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconTheme

internal data class AppAppearanceUiState(
    val draft: AppAppearance = AppAppearance(),
    val applied: AppAppearance? = null,
    val preview: IconTheme? = null,
    val packs: List<IconPack> = emptyList(),
    val samples: List<AppInfo> = emptyList(),
    val customCount: Int = 0,
    val loading: Boolean = true,
    val previewError: Boolean = false,
    val readError: Boolean = false,
    val saving: Boolean = false,
    val saveError: Boolean = false,
    val complete: Boolean = false,
) {
    val dirty get() = applied != null && applied != draft
    val canApply get() = dirty && !saving && !loading && !readError && !previewError && !complete
}
