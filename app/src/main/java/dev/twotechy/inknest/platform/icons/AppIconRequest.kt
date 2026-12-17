package dev.twotechy.inknest.platform.icons

import dev.twotechy.inknest.model.IconShape
import dev.twotechy.inknest.model.PackIcon

internal data class AppIconRequest(
    val componentId: String,
    val version: Long,
    val locale: String,
    val densityDpi: Int,
    val custom: PackIcon? = null,
    val shape: IconShape = IconShape.System,
    val automatic: PackIcon? = null,
    val normalize: Boolean = false,
    val outlined: Boolean = false,
)
