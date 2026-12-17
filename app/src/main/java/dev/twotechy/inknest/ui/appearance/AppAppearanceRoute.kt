package dev.twotechy.inknest.ui.appearance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.twotechy.inknest.R
import dev.twotechy.inknest.di.AppContainer
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.ui.components.ConfirmationDialog
import dev.twotechy.inknest.ui.components.ConfirmationPrompt

internal data class AppearanceActions(
    val change: (AppAppearance) -> Unit,
    val apply: () -> Unit,
    val cancel: () -> Unit,
    val back: () -> Unit,
    val retry: () -> Unit,
)

@Composable
internal fun AppAppearanceRoute(
    container: AppContainer,
    onBack: () -> Unit,
    padding: PaddingValues,
) {
    val vm: AppAppearanceViewModel = viewModel(
        viewModelStoreOwner = rememberViewModelStoreOwner(),
        factory = container.appearanceFactory,
    )
    val state by vm.state.collectAsStateWithLifecycle()
    DisposableEffect(container.previewIcons) {
        onDispose { container.previewIcons.clear() }
    }
    var discard by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = {
        if (!state.saving) {
            if (state.dirty) discard = true else onBack()
        }
    }
    LaunchedEffect(state.complete) { if (state.complete) onBack() }
    BackHandler(onBack = back)
    AppAppearanceScreen(
        state,
        AppearanceActions(vm::change, vm::apply, onBack, back, vm::retry),
        container.previewIcons,
        padding,
    )
    if (discard) {
        ConfirmationDialog(
            ConfirmationPrompt(
                stringResource(R.string.appearance_discard_title),
                stringResource(R.string.appearance_discard_message),
                stringResource(R.string.appearance_discard),
            ),
            onConfirm = onBack,
            onDismiss = { discard = false },
        )
    }
}
