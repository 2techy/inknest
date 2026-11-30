package dev.twotechy.inknest.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.shared.AppVisibilityState
import dev.twotechy.inknest.ui.shared.HideAppActions

@Composable
internal fun HideAppDialog(state: AppVisibilityState, actions: HideAppActions) {
    val app = state.hideTarget ?: return
    ConfirmationDialog(
        prompt = ConfirmationPrompt(
            title = stringResource(R.string.hide_app_title, app.label),
            message = stringResource(R.string.hide_app_description),
            confirmLabel = stringResource(R.string.hide_app_confirm),
            confirmEnabled = !state.saving,
            error = if (state.saveFailed) {
                stringResource(R.string.apps_visibility_save_failed)
            } else {
                null
            },
        ),
        onConfirm = actions.confirm,
        onDismiss = actions.dismiss,
    )
}
