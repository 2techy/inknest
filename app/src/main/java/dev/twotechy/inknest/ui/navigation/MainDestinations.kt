package dev.twotechy.inknest.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.twotechy.inknest.di.AppContainer
import dev.twotechy.inknest.ui.apps.AppsNavigation
import dev.twotechy.inknest.ui.apps.AppsRoute
import dev.twotechy.inknest.ui.apps.AppsViewModel
import dev.twotechy.inknest.ui.home.HomeNavigation
import dev.twotechy.inknest.ui.home.HomeRoute
import dev.twotechy.inknest.ui.home.HomeViewModel
import dev.twotechy.inknest.ui.library.LibraryRoute
import dev.twotechy.inknest.ui.library.LibraryViewModel
import dev.twotechy.inknest.ui.settings.SettingsPage
import dev.twotechy.inknest.ui.stats.StatsRoute
import dev.twotechy.inknest.ui.stats.StatsViewModel

@Composable
internal fun StatsDestination(
    container: AppContainer,
    navigation: AppNavigationViewModel,
    padding: PaddingValues,
) {
    val stats: StatsViewModel = viewModel(factory = container.statsViewModelFactory)
    StatsRoute(
        viewModel = stats,
        openDay = navigation::openStatsDay,
        openSettings = navigation::openReadingDataSettings,
        contentPadding = padding,
    )
}

@Composable
internal fun HomeDestination(
    container: AppContainer,
    navigation: AppNavigationViewModel,
    padding: PaddingValues,
) {
    val home: HomeViewModel = viewModel(factory = container.homeViewModelFactory)
    HomeRoute(
        viewModel = home,
        readingItemDispatcher = container.readingItemDispatcher,
        appLauncher = container.appLauncher,
        appIconLoader = container.appIconLoader,
        modifier = Modifier.fillMaxSize(),
        contentPadding = padding,
        navigation = HomeNavigation(
            searchLibrary = navigation::searchLibrary,
            apps = { navigation.select(TopLevelDestination.Apps) },
            stats = { navigation.select(TopLevelDestination.Stats) },
            settings = { navigation.select(TopLevelDestination.Settings) },
            changeIcon = navigation::changeAppIcon,
        ),
    )
}

@Composable
internal fun AppsDestination(
    container: AppContainer,
    navigation: AppNavigationViewModel,
    padding: PaddingValues,
) {
    val apps: AppsViewModel = viewModel(factory = container.appsViewModelFactory)
    AppsRoute(
        viewModel = apps,
        appLauncher = container.appLauncher,
        appIconLoader = container.appIconLoader,
        contentPadding = padding,
        navigation = AppsNavigation(
            openSettings = { navigation.select(TopLevelDestination.Settings) },
            openHiddenApps = navigation::openHiddenAppsSettings,
            changeIcon = navigation::changeAppIcon,
        ),
    )
}

@Composable
internal fun LibraryDestination(
    container: AppContainer,
    navigation: AppNavigationViewModel,
    padding: PaddingValues,
) {
    val library: LibraryViewModel = viewModel(factory = container.libraryViewModelFactory)
    LaunchedEffect(navigation, library) {
        if (navigation.consumeLibrarySearch()) library.startHomeSearch()
    }
    LibraryRoute(
        viewModel = library,
        onBook = navigation::openBook,
        onSettings = navigation::openReadingDataSettings,
        contentPadding = padding,
    )
}

internal fun AppNavigationViewModel.openReadingDataSettings() {
    select(TopLevelDestination.Settings)
    openSettingsPage(SettingsPage.ReadingData.name)
}
