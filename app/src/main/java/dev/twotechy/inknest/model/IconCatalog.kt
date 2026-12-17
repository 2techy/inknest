package dev.twotechy.inknest.model

internal class IconCatalog(
    val pack: IconPack,
    val mappings: Map<String, String>,
    val names: List<String>,
) {
    private val unique = mappings.entries.groupBy {
        it.key.substringBefore('/')
    }.mapValues { (_, entries) -> entries.map { it.value }.distinct().singleOrNull() }
    fun match(componentId: String): String? =
        mappings[componentId] ?: unique[componentId.substringBefore('/')]
}
