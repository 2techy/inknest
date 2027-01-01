package dev.twotechy.inknest.model

data class LibraryBrowsingPreferences(
    val browse: String = "Books",
    val layout: String = "Grid",
    val sort: String = "Recent",
    val authorKey: String? = null,
    val authorName: String? = null,
    val seriesKey: String? = null,
    val seriesName: String? = null,
)
