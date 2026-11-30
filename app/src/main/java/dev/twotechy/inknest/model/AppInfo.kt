package dev.twotechy.inknest.model

data class AppInfo(
    val componentId: String,
    val label: String,
    val iconVersion: Long = 0,
    val firstInstallTime: Long = 0,
) {
    val packageName: String get() = componentId.substringBefore('/')
}
