package dev.twotechy.inknest.ui.library

internal data class LibrarySeries(
    val key: String,
    val name: String?,
    val count: Int,
    val coverUris: List<String?> = emptyList(),
)
