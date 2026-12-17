package dev.twotechy.inknest.ui.appearance

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.IconShape
import dev.twotechy.inknest.model.IconStyle
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.components.iconContainerShape
import dev.twotechy.inknest.ui.settings.SettingsChoice
import dev.twotechy.inknest.ui.settings.SettingsRow
import dev.twotechy.inknest.ui.settings.SettingsSelectionDialog
import dev.twotechy.inknest.ui.settings.SettingsToggle
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun AppearanceIcons(
    state: AppAppearanceUiState,
    loader: AppIconLoader?,
    change: (AppAppearance) -> Unit,
) {
    val draft = state.draft
    PackSelection(state, loader, change)
    val preview = ChoicePreview(state)
    preview.AppearanceChoice(
        stringResource(R.string.appearance_style),
        IconStyle.entries.map {
            it.label() to draft.copy(style = it)
        },
        change,
    )
    preview.AppearanceChoice(
        stringResource(R.string.icon_shape),
        IconShape.entries.map {
            it.label() to draft.copy(shape = it)
        },
        change,
        shapes = true,
    )
    Stepper(R.string.appearance_size, draft.sizePercent, 80..130 step 5) {
        change(draft.copy(sizePercent = it))
    }
    SettingsToggle(
        stringResource(R.string.appearance_normalize),
        stringResource(R.string.appearance_normalize_hint),
        draft.normalize,
        !state.saving,
    ) { change(draft.copy(normalize = it)) }
}

private class ChoicePreview(val state: AppAppearanceUiState)

@Composable
private fun Sample(option: AppAppearance, shapes: Boolean) {
    val shape = iconContainerShape(option.shape)
    val colors = MaterialTheme.colorScheme
    val frame = Modifier.size(InkAppGridTokens.iconFrame)
    val surface = when {
        shapes || option.style == IconStyle.Outline -> frame.border(
            InkAppGridTokens.stroke,
            colors.outline,
            shape,
        )

        else -> frame
    }
    Box(surface, contentAlignment = Alignment.Center) {
        Icon(
            painterResource(R.drawable.ic_inknest_logo),
            null,
            Modifier.fillMaxSize(InkAppGridTokens.ART_FRACTION),
            tint = colors.onSurface,
        )
    }
}

@Composable
private fun ChoicePreview.AppearanceChoice(
    title: String,
    options: List<Pair<Int, AppAppearance>>,
    change: (AppAppearance) -> Unit,
    shapes: Boolean = false,
) {
    var choosing by rememberSaveable(title) { mutableStateOf(false) }
    val currentLabel = options.first { it.second == state.draft }.first
    SettingsRow(title, stringResource(currentLabel), enabled = !state.saving) {
        choosing = true
    }
    if (choosing) {
        SettingsSelectionDialog(title, { choosing = false }) {
            options.forEach { (label, option) ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(InkSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Sample(option, shapes)
                    SettingsChoice(stringResource(label), state.draft == option) {
                        choosing = false
                        change(option)
                    }
                }
            }
        }
    }
}

internal fun IconStyle.label() = when (this) {
    IconStyle.Original -> R.string.appearance_original
    IconStyle.Outline -> R.string.appearance_outline
}

private fun IconShape.label() = when (this) {
    IconShape.Circle -> R.string.icon_shape_circle
    IconShape.Square -> R.string.icon_shape_square
    IconShape.RoundedSquare -> R.string.icon_shape_rounded
    IconShape.Squircle -> R.string.appearance_squircle
    IconShape.System -> R.string.icon_pack_system
}
