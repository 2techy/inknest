package dev.twotechy.inknest.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.twotechy.inknest.R
import dev.twotechy.inknest.data.repository.sources.SourceFolder
import dev.twotechy.inknest.ui.components.ConfirmationDialog
import dev.twotechy.inknest.ui.components.ConfirmationPrompt

private enum class Confirmation { Disconnect, ClearCache }

@Composable
internal fun SettingsRoute(
    viewModel: SettingsViewModel,
    navigation: SettingsNavigation,
    environment: SettingsEnvironment,
    onReviewSetup: () -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    val page = navigation.page
    val openPage = navigation.openPage
    val context = LocalContext.current
    val state = viewModel.collectPageState(page)
    val language = rememberLanguageSelection(environment.language, page)
    var confirmation by remember(page) { mutableStateOf<Confirmation?>(null) }
    SettingsPageEffects(page, viewModel, state.pendingFolder)
    val back = navigation::back
    BackHandler(onBack = back)
    val actions = SettingsActions(
        openPage = openPage,
        openAppAppearance = navigation.openAppAppearance,
        openIconPack = navigation.openIconPack,
        back = back,
        displayMode = viewModel::setDisplayMode,
        language = language.open,
        showHeatmap = viewModel::showHeatmap,
        showStats = viewModel::showStats,
        showPins = viewModel::showPins,
        connect = viewModel::requestFolder,
        replaceBookFolder = viewModel::replaceBookFolder,
        removeBookFolder = viewModel::removeBookFolder,
        sourceApp = viewModel::selectSourceApp,
        disconnect = { confirmation = Confirmation.Disconnect },
        refresh = viewModel::refresh,
        clearCache = { confirmation = Confirmation.ClearCache },
        requestLauncher = environment.launcher.request,
        systemSettings = environment.launcher.openSettings,
        reviewSetup = onReviewSetup,
        website = { openWebsite(context, "https://2techy.dev") },
        retry = viewModel::retryRead,
        dismiss = viewModel::dismissError,
        retryAcknowledgements = { page.license?.let(viewModel::loadAcknowledgements) },
        hiddenApps = viewModel.hiddenApps.actions,
        updates = rememberUpdateSettingsActions(
            viewModel,
            environment.updateInstaller,
            page,
            state.appUpdate,
        ),
    )
    key(page) {
        SettingsScreen(
            state = state.copy(language = language.current),
            page = page,
            environment = environment,
            actions = actions,
            modifier = modifier,
            contentPadding = contentPadding,
        )
    }
    SettingsConfirmation(confirmation, viewModel::disconnect, viewModel::clearCache) {
        confirmation = null
    }
}

@Composable
private fun SettingsViewModel.collectPageState(page: SettingsPage): SettingsUiState {
    val state by uiState.collectAsStateWithLifecycle()
    if (page == SettingsPage.Appearance) {
        val summary by appearanceSummary.collectAsStateWithLifecycle()
        return state.copy(appearanceSummary = summary)
    }
    if (page != SettingsPage.HiddenApps) return state
    val hidden by hiddenApps.state.collectAsStateWithLifecycle()
    return state.copy(hiddenApps = hidden)
}

@Composable
private fun SettingsPageEffects(
    page: SettingsPage,
    viewModel: SettingsViewModel,
    pendingFolder: SourceFolder?,
) {
    SourceFolderSelection(pendingFolder, viewModel::acceptFolder, viewModel::dismissFolder, page)
    LaunchedEffect(page) {
        page.license?.let(viewModel::loadAcknowledgements)
        if (page == SettingsPage.Updates) viewModel.openUpdates()
    }
}

@Composable
private fun SettingsConfirmation(
    selected: Confirmation?,
    disconnect: () -> Unit,
    clearCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (selected == null) return
    val disconnecting = selected == Confirmation.Disconnect
    ConfirmationDialog(
        prompt = ConfirmationPrompt(
            title = stringResource(
                if (disconnecting) R.string.disconnect_source else R.string.clear_reading_cache,
            ),
            message = stringResource(
                if (disconnecting) {
                    R.string.disconnect_description
                } else {
                    R.string.clear_cache_description
                },
            ),
            confirmLabel = stringResource(
                if (disconnecting) R.string.confirm_disconnect else R.string.confirm_clear_cache,
            ),
        ),
        onConfirm = {
            onDismiss()
            if (disconnecting) disconnect() else clearCache()
        },
        onDismiss = onDismiss,
    )
}

internal fun openWebsite(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.website_unavailable, Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, R.string.website_unavailable, Toast.LENGTH_SHORT).show()
    }
}
