package dev.twotechy.inknest.ui.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.ui.components.ActionButton
import dev.twotechy.inknest.ui.settings.SettingsChoice
import dev.twotechy.inknest.ui.settings.SettingsSelectionDialog
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkButtonTokens
import dev.twotechy.inknest.ui.theme.InkIconPackTokens
import dev.twotechy.inknest.ui.theme.InkRadius
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun IconPickerContent(state: IconUiState, actions: IconActions) {
    var choosingPack by rememberSaveable { mutableStateOf(false) }
    IconPickerGrid(state, actions) { choosingPack = true }
    if (choosingPack) {
        IconPickerPackDialog(
            state,
            onDismiss = { choosingPack = false },
            onPick = {
                choosingPack = false
                actions.switchPack(it)
            },
        )
    }
}

@Composable
private fun IconPickerGrid(state: IconUiState, actions: IconActions, onSwitchPack: () -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = InkIconPackTokens.pickerCellWidth),
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(InkSpacing.sm),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            IconPickerPreview(state, onSwitchPack)
        }
        val hasStatus = state.error || state.loading
        if (hasStatus) {
            item(span = { GridItemSpan(maxLineSpan) }) { IconPackStatus(state, actions.retry) }
        }
        if (state.pack != null) {
            iconPickerResults(state, actions)
        }
        if (!hasStatus && state.names.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                PickerEmptyMessage(state)
            }
        }
    }
}

private fun LazyGridScope.iconPickerResults(state: IconUiState, actions: IconActions) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        IconPickerSearch(state.query, !state.saving, actions.search)
    }
    if (state.query.isBlank()) {
        if (state.suggested.isNotEmpty()) {
            pickerHeading(R.string.icon_pack_suggested)
            pickerTiles(state, state.suggested, "suggested", actions.select)
        }
        if (state.names.isNotEmpty()) {
            pickerHeading(R.string.icon_pack_all_icons)
        }
    }
    pickerTiles(state, state.names, "all", actions.select)
}

@Composable
private fun IconPickerPackDialog(
    state: IconUiState,
    onDismiss: () -> Unit,
    onPick: (IconPack) -> Unit,
) {
    SettingsSelectionDialog(stringResource(R.string.icon_pack_choose), onDismiss) {
        for (choice in state.packs) {
            SettingsChoice(
                title = choice.label,
                selected = state.pack?.packageName == choice.packageName,
                enabled = !state.saving,
                onClick = { onPick(choice) },
            )
        }
    }
}

@Composable
private fun IconPickerPreview(state: IconUiState, onSwitchPack: () -> Unit) {
    val app = state.app ?: return
    val preview: @Composable () -> Unit = {
        val pack = state.pack
        val selected = state.selected
        val size = Modifier.size(InkAppGridTokens.iconSize)
        if (pack != null && selected != null) {
            PackPreview(pack, selected, size)
        } else {
            CurrentIcon(app, size)
        }
    }
    IconPackRow(
        title = app.label,
        enabled = state.packs.isNotEmpty() && !state.saving,
        leading = preview,
        preview = {
            val packLabel = state.pack?.label
            if (packLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(InkSpacing.xs),
                ) {
                    Text(packLabel, style = MaterialTheme.typography.bodyMedium)
                    Icon(
                        painterResource(R.drawable.ic_chevron_right),
                        null,
                        Modifier.size(InkSpacing.md).rotate(90f),
                    )
                }
            }
        },
        showChevron = false,
        onClick = onSwitchPack,
    )
}

private fun LazyGridScope.pickerHeading(title: Int) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        Text(
            stringResource(title),
            modifier = Modifier.padding(top = InkSpacing.sm).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

private fun LazyGridScope.pickerTiles(
    state: IconUiState,
    names: List<String>,
    section: String,
    onSelect: (String) -> Unit,
) {
    val pack = state.pack ?: return
    items(names, key = { "$section:${pack.packageName}:$it" }) { name ->
        IconPickerTile(name, state.selected == name, !state.saving, onClick = { onSelect(name) }) {
            PackPreview(pack, name, Modifier.size(InkAppGridTokens.iconSize))
        }
    }
}

@Composable
private fun IconPickerTile(
    name: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(InkRadius.medium)
    val selection = if (selected) {
        Modifier.background(
            colors.surfaceVariant,
            shape,
        ).border(InkBorder.default, colors.onSurface, shape)
    } else {
        Modifier
    }
    Box(
        Modifier.fillMaxWidth()
            .heightIn(min = InkButtonTokens.minHeight)
            .then(selection)
            .selectable(
                selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = name.replace('_', ' ') }
            .padding(InkSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        icon()
        if (selected) {
            Icon(
                painterResource(R.drawable.ic_check),
                null,
                Modifier.align(Alignment.TopEnd).size(InkSpacing.md),
                tint = colors.onSurface,
            )
        }
    }
}

@Composable
private fun PickerEmptyMessage(state: IconUiState) {
    val message = when {
        state.pack == null -> R.string.icon_pack_none_installed
        state.query.isNotBlank() -> R.string.icon_pack_no_search_results
        else -> R.string.icon_pack_no_selectable_icons
    }
    Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun IconPickerActions(state: IconUiState, actions: IconActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(InkSpacing.sm)) {
        ActionButton(
            stringResource(R.string.icon_pack_reset),
            modifier = Modifier.weight(1f),
            enabled = !state.saving && state.hasOverride,
            onClick = actions.reset,
        )
        ActionButton(
            stringResource(R.string.icon_pack_apply),
            modifier = Modifier.weight(1f),
            enabled = !state.saving && state.selected != null,
            primary = true,
            onClick = actions.apply,
        )
    }
}
