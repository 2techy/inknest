package dev.twotechy.inknest.ui.icons

import dev.twotechy.inknest.model.AppInfo

internal fun suggestIcons(app: AppInfo?, names: List<String>): List<String> {
    if (app == null) return emptyList()
    val words =
        (app.label + " " + app.packageName)
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 }
            .toMutableSet()
    if (words.any { it.contains("reader") || it.contains("book") }) {
        words.addAll(listOf("reader", "book", "library"))
    }
    return names
        .asSequence()
        .filter { name -> words.any { name.contains(it, true) } }
        .take(4)
        .toList()
}
