package dev.twotechy.inknest.ui.apps

import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.twotechy.inknest.R
import dev.twotechy.inknest.platform.apps.AppLauncher
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.components.rememberAppLaunchAction

@Composable
internal fun AppsRoute(
    viewModel: AppsViewModel,
    appLauncher: AppLauncher,
    appIconLoader: AppIconLoader,
    contentPadding: PaddingValues,
    navigation: AppsNavigation,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hide = viewModel.visibility.hide
    DisposableEffect(hide) { onDispose(hide.dismiss) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hide.dismiss() }

    AppsScreen(
        state = state,
        contentPadding = contentPadding,
        iconLoader = appIconLoader,
        actions = AppsActions(
            onSearchQueryChanged = viewModel::onSearchQueryChanged,
            onSearchActiveChanged = viewModel::onSearchActiveChanged,
            onToggleViewMode = viewModel::toggleViewMode,
            onSortBy = viewModel::sortBy,
            onOpenHiddenApps = navigation.openHiddenApps,
            item = AppItemActions(
                launch = rememberAppLaunchAction(
                    appLauncher,
                    viewModel::refresh,
                    navigation.openSettings,
                ),
                openInfo = { componentId ->
                    if (!appLauncher.openAppInfo(componentId)) {
                        Toast.makeText(
                            context,
                            R.string.app_info_unavailable,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                togglePin = { componentId, isPinned ->
                    if (isPinned) {
                        viewModel.unpin(componentId)
                    } else {
                        viewModel.pin(componentId)
                    }
                },
                movePin = viewModel::movePin,
                changeIcon = navigation.changeIcon,
                hide = hide,
            ),
            onRetry = viewModel::refresh,
            onDismissError = viewModel::dismissActionError,
        ),
    )
}
