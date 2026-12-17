package dev.twotechy.inknest.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.twotechy.inknest.model.ReadingItemId
import dev.twotechy.inknest.ui.settings.SettingsPage
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class AppNavigationViewModel(private val savedState: SavedStateHandle) : ViewModel() {
    val selected = savedState.getStateFlow("selectedDestination", TopLevelDestination.Home.name)
    val settingsPage = savedState.getStateFlow("settingsPage", SettingsPage.Overview.name)
    val settingsEntryPage = savedState.getStateFlow("settingsEntryPage", SettingsPage.Overview.name)
    private val details = MutableStateFlow(
        savedState.get<ArrayList<String>>("detailStack").orEmpty()
            .chunked(3).mapNotNull(DetailDestination::restore),
    )
    val detailStack = details.asStateFlow()
    val onboardingVisible = savedState.getStateFlow("onboardingVisible", false)
    private val session = MutableStateFlow(0L)
    val gestureSession = session.asStateFlow()
    private var setupOffered = false

    fun openSettingsPage(page: String) {
        savedState["settingsPage"] = page
    }
    fun openHiddenAppsSettings() {
        select(TopLevelDestination.Settings, SettingsPage.HiddenApps)
    }
    fun openStatsDay(day: LocalDate) {
        if (onboardingVisible.value) return
        if (selected.value == TopLevelDestination.Stats.name && details.value.isEmpty()) {
            setDetails(listOf(DetailDestination.StatsDay(day)))
        }
    }

    fun openBook(id: ReadingItemId) {
        if (onboardingVisible.value) return
        val stack = details.value
        val canOpen = when (selected.value) {
            TopLevelDestination.Library.name -> stack.isEmpty()
            TopLevelDestination.Stats.name -> stack.singleOrNull() is DetailDestination.StatsDay
            else -> false
        }
        if (canOpen) setDetails(stack + DetailDestination.Book(id))
    }

    fun openAppAppearance() {
        if (selected.value != TopLevelDestination.Settings.name) return
        if (onboardingVisible.value || details.value.isNotEmpty()) return
        setDetails(listOf(DetailDestination.AppAppearance))
    }

    fun openIconPackSettings() {
        if (selected.value == TopLevelDestination.Settings.name) openIconPack(null)
    }

    fun changeAppIcon(componentId: String) {
        val tab = selected.value
        if (tab == TopLevelDestination.Home.name || tab == TopLevelDestination.Apps.name) {
            openIconPack(componentId)
        }
    }

    private fun openIconPack(componentId: String?) {
        if (onboardingVisible.value || details.value.isNotEmpty()) return
        setDetails(listOf(DetailDestination.IconPack(componentId)))
    }

    fun backFromDetail() {
        setDetails(details.value.dropLast(1))
    }

    private fun setDetails(stack: List<DetailDestination>) {
        savedState["detailStack"] = ArrayList(stack.flatMap(DetailDestination::savedParts))
        details.value = stack
    }

    fun offerSetup(completed: Boolean) {
        val entry = savedState.get<String>("setupEntry") ?: SetupEntry.FirstRun.name
        if (completed && entry == SetupEntry.FirstRun.name) {
            if (onboardingVisible.value) goHome()
        }
        if (setupOffered) return
        setupOffered = true
        if (!completed) {
            savedState["setupEntry"] = SetupEntry.FirstRun.name
            savedState["onboardingVisible"] = true
        }
    }
    fun finishSetup(finished: Boolean) {
        if (finished && onboardingVisible.value) goHome()
    }
    fun restoreLauncherSetup(completed: Boolean, restoreStep: () -> Unit) {
        if (setupOffered) return
        restoreStep()
        savedState["setupEntry"] =
            if (completed) SetupEntry.Review.name else SetupEntry.FirstRun.name
        setupOffered = true
        savedState["onboardingVisible"] = true
    }
    fun reviewSetup() {
        cancelOnboardingLauncherRequest()
        setDetails(emptyList())
        savedState["setupEntry"] = SetupEntry.Review.name
        setupOffered = true
        savedState["settingsPage"] = SettingsPage.Overview.name
        savedState["settingsEntryPage"] = SettingsPage.Overview.name
        savedState["onboardingVisible"] = true
    }
    private var initialLaunchHandled = false

    fun handleInitialLaunch(isHome: Boolean, fromHistory: Boolean, restoring: Boolean = false) {
        if (initialLaunchHandled) return
        initialLaunchHandled = true
        if (restoring) return
        if (isHome && !fromHistory) {
            setDetails(emptyList())
            savedState["selectedDestination"] = TopLevelDestination.Home.name
            savedState["settingsPage"] = SettingsPage.Overview.name
            savedState["settingsEntryPage"] = SettingsPage.Overview.name
            savedState["onboardingVisible"] = false
        }
    }

    fun searchLibrary() {
        select(TopLevelDestination.Library)
        savedState["pendingLibrarySearch"] = true
    }

    fun consumeLibrarySearch(): Boolean {
        val pending = savedState.get<Boolean>("pendingLibrarySearch") == true
        savedState["pendingLibrarySearch"] = false
        return pending
    }

    fun leaveSettings() {
        val previous = savedState.get<String>("settingsReturnDestination")
        select(MainDestinations.find { it.name == previous } ?: TopLevelDestination.Home)
    }

    fun select(destination: TopLevelDestination) = select(destination, SettingsPage.Overview)

    private fun select(destination: TopLevelDestination, settingsEntry: SettingsPage) {
        if (destination == TopLevelDestination.Settings && selected.value != destination.name) {
            savedState["settingsReturnDestination"] = selected.value
        }
        savedState["pendingLibrarySearch"] = false
        setDetails(emptyList())
        cancelOnboardingLauncherRequest()
        session.value++
        savedState["settingsPage"] = settingsEntry.name
        savedState["settingsEntryPage"] = settingsEntry.name
        savedState["onboardingVisible"] = false
        setupOffered = true
        savedState["selectedDestination"] = destination.name
    }

    // HOME updates durable state even before Compose subscribes; no transient event can be lost.
    fun goHome() {
        select(TopLevelDestination.Home)
    }

    fun beginOnboardingLauncherRequest() {
        if (onboardingVisible.value) savedState[ONBOARDING_LAUNCHER_REQUEST] = true
    }

    fun cancelOnboardingLauncherRequest() {
        savedState.remove<Boolean>(ONBOARDING_LAUNCHER_REQUEST)
    }

    fun handleHomeIntent(fromHomeKey: Boolean, isDefaultLauncher: () -> Boolean) {
        // Android can bring the newly selected HOME app forward before its role result arrives.
        val pending = savedState.remove<Boolean>(ONBOARDING_LAUNCHER_REQUEST) == true
        val setupHandoff = pending && onboardingVisible.value
        val automaticHandoff = setupHandoff && !fromHomeKey
        if (!automaticHandoff || !isDefaultLauncher()) goHome()
    }

    companion object {
        private const val ONBOARDING_LAUNCHER_REQUEST = "onboardingLauncherRequest"

        val Factory = viewModelFactory {
            initializer { AppNavigationViewModel(createSavedStateHandle()) }
        }
    }
}
