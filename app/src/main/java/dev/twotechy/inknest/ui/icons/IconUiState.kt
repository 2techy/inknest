package dev.twotechy.inknest.ui.icons

import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconPack

internal data class IconUiState(
    val page: IconPage = IconPage.All,
    val packs: List<IconPack> = emptyList(),
    val sources: Map<String, String> = emptyMap(),
    val active: IconPack? = null,
    val missing: List<AppInfo> = emptyList(),
    val custom: List<AppInfo> = emptyList(),
    val matches: List<AppInfo> = emptyList(),
    val all: List<AppInfo> = emptyList(),
    val app: AppInfo? = null,
    val pack: IconPack? = null,
    val names: List<String> = emptyList(),
    val suggested: List<String> = emptyList(),
    val selected: String? = null,
    val query: String = "",
    val iconFilter: String = "",
    val loading: Boolean = false,
    val error: Boolean = false,
    val saving: Boolean = false,
    val unavailable: Boolean = false,
    val hasOverride: Boolean = false,
    val hasCustomizations: Boolean = custom.isNotEmpty(),
    val writeError: Boolean = false,
)
