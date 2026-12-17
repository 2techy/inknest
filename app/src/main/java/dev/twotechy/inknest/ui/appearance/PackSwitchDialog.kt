package dev.twotechy.inknest.ui.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.IconSwitchMode
import dev.twotechy.inknest.ui.components.ActionButton
import dev.twotechy.inknest.ui.components.InkDialog
import dev.twotechy.inknest.ui.settings.SelectionFooter
import dev.twotechy.inknest.ui.settings.SettingsChoice
import dev.twotechy.inknest.ui.theme.InkSpacing
import dev.twotechy.inknest.ui.theme.InkTextStyles

@Composable
internal fun PackSwitchDialog(
    target: String,
    count: Int,
    onCancel: () -> Unit,
    onContinue: (IconSwitchMode) -> Unit,
) {
    var mode by rememberSaveable(target) { mutableStateOf(IconSwitchMode.FillMissing) }
    InkDialog(onCancel) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(InkSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
        ) {
            Text(
                stringResource(R.string.switch_pack_title, target),
                modifier = Modifier.semantics { heading() },
                style = InkTextStyles.subPageTitle,
            )
            Text(
                stringResource(R.string.switch_pack_count, count),
                style = MaterialTheme.typography.bodyMedium,
            )
            SettingsChoice(
                stringResource(R.string.fill_missing),
                mode == IconSwitchMode.FillMissing,
                description = stringResource(R.string.fill_missing_help),
            ) {
                mode = IconSwitchMode.FillMissing
            }
            SettingsChoice(
                stringResource(R.string.keep_custom_icons),
                mode == IconSwitchMode.KeepAll,
                description = stringResource(R.string.keep_custom_icons_help),
            ) {
                mode = IconSwitchMode.KeepAll
            }
            SettingsChoice(
                stringResource(R.string.pack_only),
                mode == IconSwitchMode.PackOnly,
                description = stringResource(R.string.pack_only_help),
            ) {
                mode = IconSwitchMode.PackOnly
            }
            SelectionFooter(onCancel) {
                ActionButton(stringResource(R.string.switch_continue), primary = true) {
                    onContinue(mode)
                }
            }
        }
    }
}
