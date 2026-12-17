package dev.twotechy.inknest.ui.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconSwitchMode
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.components.AppIcon
import dev.twotechy.inknest.ui.settings.SettingsChoice
import dev.twotechy.inknest.ui.settings.SettingsRow
import dev.twotechy.inknest.ui.settings.SettingsSelectionDialog
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun PackSelection(
    state: AppAppearanceUiState,
    loader: AppIconLoader?,
    change: (AppAppearance) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val current = state.draft.packId
    val system = stringResource(R.string.icon_pack_system)
    val options = listOf("" to system) + state.packs.map { it.packageName to it.label }
    val name = options.find { it.first == current }?.second
    SettingsRow(
        stringResource(R.string.appearance_pack),
        name ?: stringResource(R.string.icon_pack_unavailable),
        enabled = !state.saving,
    ) { choosing = true }
    val target = pending
    if (target != null) {
        PackSwitchDialog(
            options.firstOrNull { it.first == target }?.second
                ?: stringResource(R.string.icon_pack_unavailable),
            state.customCount,
            onCancel = { pending = null },
        ) { mode ->
            pending = null
            choosing = false
            change(state.draft.copy(packId = target, switchMode = mode))
        }
    } else if (choosing) {
        SettingsSelectionDialog(stringResource(R.string.icon_pack_choose), { choosing = false }) {
            PackChoices(state, loader, options) { id ->
                val applied = state.applied
                when {
                    id == current -> choosing = false

                    id == applied?.packId -> {
                        choosing = false
                        change(state.draft.copy(packId = id, switchMode = applied.switchMode))
                    }

                    state.customCount > 0 -> pending = id

                    else -> {
                        choosing = false
                        change(
                            state.draft.copy(packId = id, switchMode = IconSwitchMode.FillMissing),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PackChoices(
    state: AppAppearanceUiState,
    loader: AppIconLoader?,
    options: List<Pair<String, String>>,
    select: (String) -> Unit,
) {
    for ((id, label) in options) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(InkSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val logo = Modifier.size(InkAppGridTokens.iconSize)
            val pack = state.packs.find { it.packageName == id }
            if (pack == null) {
                Icon(painterResource(R.drawable.ic_system_pack), null, logo)
            } else {
                AppIcon(
                    AppInfo("$id/", label, pack.version),
                    loader,
                    logo,
                    null,
                )
            }
            SettingsChoice(label, state.draft.packId == id) { select(id) }
        }
    }
    if (state.packs.isEmpty()) Text(stringResource(R.string.icon_pack_none_installed))
}
