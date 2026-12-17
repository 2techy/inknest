package dev.twotechy.inknest.model

internal data class IconTheme(
    val activeId: String = "",
    val packs: List<IconPack> = emptyList(),
    val catalog: IconCatalog? = null,
    val overrides: Map<String, PackIcon> = emptyMap(),
    val failed: Boolean = false,
    val appearance: AppAppearance = AppAppearance(packId = activeId),
    val saved: Set<String> = overrides.keys,
) {
    fun missingApps(apps: List<AppInfo>): List<AppInfo> {
        if (active == null || catalog == null) return emptyList()
        return apps.filter { it.componentId !in overrides && automatic(it.componentId) == null }
    }

    val shape get() = appearance.shape
    val active get() = packs.find { it.packageName == activeId }
    fun automatic(id: String) =
        catalog?.let { source -> source.match(id)?.let { PackIcon(source.pack, it) } }
}
