package dev.twotechy.inknest.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.twotechy.inknest.R
import dev.twotechy.inknest.ui.theme.InkSpacing
import dev.twotechy.inknest.ui.theme.InkTextStyles

@Composable
internal fun ConfirmationDialog(
    prompt: ConfirmationPrompt,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    InkDialog(onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(InkSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(InkSpacing.lg),
        ) {
            Text(
                prompt.title,
                modifier = Modifier.semantics { heading() },
                style = InkTextStyles.subPageTitle,
            )
            Column(verticalArrangement = Arrangement.spacedBy(InkSpacing.sm)) {
                Text(prompt.message, style = MaterialTheme.typography.bodyMedium)
                prompt.error?.let {
                    Text(
                        it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InkSpacing.sm, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(InkSpacing.sm),
            ) {
                ActionButton(stringResource(R.string.cancel), onClick = onDismiss)
                ActionButton(
                    prompt.confirmLabel,
                    enabled = prompt.confirmEnabled,
                    primary = true,
                    onClick = onConfirm,
                )
            }
        }
    }
}
