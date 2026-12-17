package dev.twotechy.inknest.ui.icons

import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconPack

internal data class IconActions(
    val back: () -> Unit,
    val page: (IconPage) -> Unit,
    val edit: (AppInfo) -> Unit,
    val switchPack: (IconPack) -> Unit,
    val search: (String) -> Unit,
    val select: (String) -> Unit,
    val apply: () -> Unit,
    val reset: () -> Unit,
    val resetAll: () -> Unit,
    val retry: () -> Unit,
)
