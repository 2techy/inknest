package dev.twotechy.inknest.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.components.ScreenHeader
import dev.twotechy.inknest.ui.components.ScreenScaffold
import dev.twotechy.inknest.ui.theme.InkSettingsTokens

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    page: SettingsPage,
    environment: SettingsEnvironment,
    actions: SettingsActions,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    ScreenScaffold(
        modifier = modifier,
        contentPadding = contentPadding,
        header = {
            ScreenHeader(
                stringResource(page.title),
                onBack = actions.back,
                isDetail = true,
            )
        },
    ) {
        if (page == SettingsPage.HiddenApps) {
            HiddenAppsSettingsContent(
                state.hiddenApps,
                environment.appIconLoader,
                actions.hiddenApps,
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(InkSettingsTokens.sectionGap),
            ) {
                settingsPageItems(page, state, environment, actions)
            }
        }
    }
}

private fun LazyListScope.settingsPageItems(
    page: SettingsPage,
    state: SettingsUiState,
    environment: SettingsEnvironment,
    actions: SettingsActions,
) {
    state.error?.let { error ->
        item { SettingsErrorPanel(error, actions.retry, actions.dismiss) }
    }
    if (state.preferences == null) {
        item { Text(stringResource(R.string.loading_settings)) }
        return
    }
    when (page) {
        SettingsPage.Overview -> item { SettingsOverview(actions.openPage) }

        SettingsPage.Appearance -> item {
            AppearanceSettingsContent(state, actions)
        }

        SettingsPage.ReadingData -> readingDataSettings(state, actions)

        SettingsPage.Launcher -> item {
            LauncherSettingsContent(
                environment.isDefaultLauncher,
                actions.requestLauncher,
                actions.systemSettings,
            )
        }

        SettingsPage.About -> item { AboutSettingsContent(state.appUpdate, actions) }

        SettingsPage.HiddenApps -> Unit

        SettingsPage.Updates -> item {
            AppUpdatesContent(state.appUpdate, state.releaseNotes, actions.updates)
        }

        SettingsPage.Notices,
        SettingsPage.LuaJLicense,
        SettingsPage.MaterialSymbolsLicense,
        SettingsPage.CommonMarkLicense,
        -> item {
            LicenseSettingsContent(page, state, actions)
        }
    }
}
