package dev.twotechy.inknest.ui.appearance

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.ui.components.ChoiceTabGroup
import dev.twotechy.inknest.ui.settings.SettingsChoice
import dev.twotechy.inknest.ui.settings.SettingsRow
import dev.twotechy.inknest.ui.settings.SettingsSelectionDialog
import dev.twotechy.inknest.ui.settings.SettingsToggle
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkButtonTokens
import dev.twotechy.inknest.ui.theme.InkRadius
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun AppearanceLayout(value: AppAppearance, width: Dp, change: (AppAppearance) -> Unit) {
    val count = InkAppGridTokens.columnsFor(width, LocalDensity.current.fontScale, value)
    val columns = listOf(0) + (3..8)
    LayoutChoice(
        stringResource(R.string.appearance_columns),
        columns.map { if (it == 0) stringResource(R.string.appearance_auto) else it.toString() },
        columns.indexOf(value.columns),
    ) { change(value.copy(columns = columns[it])) }
    if (value.columns > count) {
        Text(stringResource(R.string.appearance_limited, value.columns, count))
    }
    val presets = listOf(
        value.copy(horizontalGap = 8, verticalGap = 8, labelGap = 4),
        value.copy(horizontalGap = 12, verticalGap = 16, labelGap = 6),
        value.copy(horizontalGap = 16, verticalGap = 24, labelGap = 8),
    )
    LayoutChoice(
        stringResource(R.string.appearance_spacing),
        listOf(
            R.string.appearance_compact,
            R.string.appearance_balanced,
            R.string.appearance_relaxed,
        ).map {
            stringResource(it)
        },
        presets.indexOf(value),
    ) { change(presets[it]) }
    Stepper(R.string.appearance_horizontal, value.horizontalGap, 4..24 step 2) {
        change(value.copy(horizontalGap = it))
    }
    Stepper(R.string.appearance_vertical, value.verticalGap, 4..32 step 2) {
        change(value.copy(verticalGap = it))
    }
    if (value.showLabels) {
        Stepper(R.string.appearance_label_gap, value.labelGap, 4..12 step 2) {
            change(value.copy(labelGap = it))
        }
    }
}

@Composable
private fun LayoutChoice(title: String, choices: List<String>, index: Int, select: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    SettingsRow(title, choices.getOrNull(index) ?: stringResource(R.string.custom_spacing)) {
        open =
            true
    }
    if (open) {
        SettingsSelectionDialog(title, { open = false }) {
            choices.forEachIndexed { i, label ->
                SettingsChoice(label, i == index) {
                    open = false
                    select(i)
                }
            }
        }
    }
}

@Composable
private fun StepButton(title: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.heightIn(min = InkButtonTokens.minHeight)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = InkSpacing.xs)
            .border(InkBorder.default, colors.outlineVariant, RoundedCornerShape(InkRadius.medium))
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            color = if (enabled) colors.onSurface else colors.outline,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
internal fun Stepper(title: Int, value: Int, range: IntProgression, change: (Int) -> Unit) {
    val label = stringResource(title)
    val unit = if (title == R.string.appearance_size) {
        R.string.appearance_percent
    } else {
        R.string.appearance_dp
    }
    val button = Modifier.widthIn(max = InkButtonTokens.minHeight + InkSpacing.md)
    val decrease = stringResource(R.string.appearance_decrease, label)
    val increase = stringResource(R.string.appearance_increase, label)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(InkSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label)
            Text(stringResource(unit, value), style = MaterialTheme.typography.bodyMedium)
        }
        StepButton(
            stringResource(R.string.appearance_minus),
            button.semantics { contentDescription = decrease },
            enabled = value > range.first,
        ) { change((value - range.step).coerceAtLeast(range.first)) }
        StepButton(
            stringResource(R.string.appearance_plus),
            button.semantics { contentDescription = increase },
            enabled = value < range.last,
        ) { change((value + range.step).coerceAtMost(range.last)) }
    }
    HorizontalDivider()
}

@Composable
internal fun AppearanceLabels(value: AppAppearance, change: (AppAppearance) -> Unit) {
    SettingsToggle(
        stringResource(R.string.appearance_show),
        stringResource(R.string.appearance_show_hint),
        value.showLabels,
        enabled = true,
    ) { change(value.copy(showLabels = it)) }
    if (!value.showLabels) return
    Text(stringResource(R.string.appearance_label_size))
    val sizes = listOf(90, 100, 115)
    ChoiceTabGroup(
        listOf(
            stringResource(R.string.appearance_small),
            stringResource(R.string.appearance_default),
            stringResource(R.string.appearance_large),
        ),
        sizes.indexOf(value.labelSize),
    ) { change(value.copy(labelSize = sizes[it])) }
    HorizontalDivider()
    Text(stringResource(R.string.appearance_lines))
    ChoiceTabGroup(listOf("1", "2"), value.maxLines - 1) { change(value.copy(maxLines = it + 1)) }
    HorizontalDivider()
    Text(stringResource(R.string.appearance_weight))
    ChoiceTabGroup(
        listOf(
            stringResource(R.string.appearance_regular),
            stringResource(R.string.appearance_medium),
        ),
        if (value.medium) 1 else 0,
    ) { change(value.copy(medium = it == 1)) }
}
