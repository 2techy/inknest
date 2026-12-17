package dev.twotechy.inknest.ui.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.components.ActionButton
import dev.twotechy.inknest.ui.components.AppGridPreview
import dev.twotechy.inknest.ui.components.ChoiceTabGroup
import dev.twotechy.inknest.ui.components.HeaderIconButton
import dev.twotechy.inknest.ui.components.ScreenHeader
import dev.twotechy.inknest.ui.components.ScreenScaffold
import dev.twotechy.inknest.ui.settings.SettingsRow
import dev.twotechy.inknest.ui.settings.SettingsSelectionDialog
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkHeaderTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun AppAppearanceScreen(
    state: AppAppearanceUiState,
    actions: AppearanceActions,
    loader: AppIconLoader?,
    padding: PaddingValues,
) {
    val selected = rememberSaveable { mutableIntStateOf(0) }
    ScreenScaffold(
        contentPadding = padding,
        gesturesEnabled = false,
        header = {
            ScreenHeader(
                stringResource(R.string.app_appearance_settings_title),
                actions.back,
                true,
            ) {
                ResetMenu(state, actions, selected.intValue)
            }
        },
        footer = { AppearanceFooter(state, actions) },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val window = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
            val width = InkAppGridTokens.appsWidth(window, density.fontScale).coerceIn(
                InkHeaderTokens.touchTarget.coerceAtMost(maxWidth),
                maxWidth,
            )
            val units = maxHeight / (InkHeaderTokens.touchTarget * density.fontScale)
            val rows = if (units >= 11f) 2 else 1
            val compact = units < 7f
            val scroll = if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier
            Column(
                Modifier.fillMaxWidth().then(scroll),
                verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                state.preview?.let {
                    Column(Modifier.width(width)) {
                        AppGridPreview(state.samples, loader, it, rows)
                    }
                    HorizontalDivider()
                }
                AppearanceStatus(state, actions.retry)
                if (state.applied != null) {
                    AppearanceTabs(state, actions, loader, TabSpace(width, compact, selected))
                }
            }
        }
    }
}

@Composable
private fun ResetMenu(state: AppAppearanceUiState, actions: AppearanceActions, tab: Int) {
    var reset by rememberSaveable { mutableStateOf(false) }
    val canReset = state.applied != null && !state.saving
    if (reset && canReset) {
        SettingsSelectionDialog(stringResource(R.string.icon_pack_reset), { reset = false }) {
            SettingsRow(stringResource(R.string.appearance_reset_tab)) {
                reset = false
                actions.change(state.draft.resetTab(tab))
            }
            SettingsRow(stringResource(R.string.appearance_reset_all)) {
                reset = false
                actions.change(AppAppearance())
            }
        }
    }
    HeaderIconButton(R.drawable.ic_icon_reset, stringResource(R.string.icon_pack_reset)) {
        reset = canReset
    }
}

private data class TabSpace(
    val width: androidx.compose.ui.unit.Dp,
    val compact: Boolean,
    val selected: MutableIntState,
)

@Composable
private fun AppearanceTabs(
    state: AppAppearanceUiState,
    actions: AppearanceActions,
    loader: AppIconLoader?,
    space: TabSpace,
) {
    var tab by space.selected
    ChoiceTabGroup(
        listOf(
            stringResource(R.string.appearance_icons),
            stringResource(R.string.appearance_layout),
            stringResource(R.string.appearance_labels),
        ),
        tab,
    ) { tab = it }
    HorizontalDivider()
    key(tab) {
        val scroll = if (space.compact) Modifier else Modifier.verticalScroll(rememberScrollState())
        Column(
            Modifier.fillMaxWidth().then(scroll),
            verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
        ) {
            when (tab) {
                0 -> AppearanceIcons(state, loader, actions.change)
                1 -> AppearanceLayout(state.draft, space.width, actions.change)
                2 -> AppearanceLabels(state.draft, actions.change)
            }
        }
    }
}

internal fun AppAppearance.resetTab(tab: Int): AppAppearance {
    val d = AppAppearance()
    return when (tab) {
        0 -> copy(
            packId = d.packId,
            style = d.style,
            shape = d.shape,
            sizePercent = d.sizePercent,
            normalize = d.normalize,
            switchMode = d.switchMode,
        )

        1 -> copy(
            columns = d.columns,
            horizontalGap = d.horizontalGap,
            verticalGap = d.verticalGap,
            labelGap = d.labelGap,
        )

        else -> copy(
            showLabels = d.showLabels,
            labelSize = d.labelSize,
            maxLines = d.maxLines,
            medium = d.medium,
        )
    }
}

@Composable
private fun AppearanceStatus(state: AppAppearanceUiState, retry: () -> Unit) {
    val message = when {
        state.saveError -> R.string.preferences_save_error
        state.readError || state.previewError -> R.string.icon_pack_read_error
        state.loading -> R.string.icon_pack_loading
        else -> return
    }
    Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
    if (state.readError || state.previewError) {
        ActionButton(stringResource(R.string.retry), onClick = retry)
    }
}

@Composable
private fun AppearanceFooter(state: AppAppearanceUiState, actions: AppearanceActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(InkSpacing.sm)) {
        ActionButton(
            stringResource(R.string.cancel),
            Modifier.weight(1f),
            enabled = !state.saving,
            onClick = actions.cancel,
        )
        ActionButton(
            stringResource(R.string.icon_pack_apply),
            Modifier.weight(1f),
            enabled = state.canApply,
            primary = true,
            onClick = actions.apply,
        )
    }
}
