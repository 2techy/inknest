package dev.twotechy.inknest.ui.settings

internal data class SettingsNavigation(
    val page: SettingsPage,
    val openPage: (SettingsPage) -> Unit,
    val exit: () -> Unit,
    val openAppAppearance: () -> Unit,
    val openIconPack: () -> Unit,
    val entryPage: SettingsPage = SettingsPage.Overview,
) {
    fun back() {
        if (page == entryPage || page == SettingsPage.Overview) exit() else openPage(page.parent)
    }
}
