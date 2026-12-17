package dev.twotechy.inknest.ui.icons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkSettingsTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun IconPackRow(
    title: String,
    enabled: Boolean = true,
    trailing: String? = null,
    icon: Int? = null,
    leading: (@Composable () -> Unit)? = null,
    preview: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    Column {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = InkSettingsTokens.rowMinHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(vertical = InkSettingsTokens.rowPadding),
            horizontalArrangement = Arrangement.spacedBy(InkSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
            } else if (icon != null) {
                Box(
                    Modifier.size(InkSettingsTokens.leadingSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(icon), null, Modifier.size(InkSettingsTokens.iconSize))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(InkSpacing.sm)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                preview?.invoke()
            }
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.bodyMedium)
            }
            if (showChevron) {
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    null,
                    Modifier.size(InkSettingsTokens.chevronSize),
                )
            }
        }
        IconPackDivider()
    }
}

@Composable
internal fun IconPackDivider() {
    HorizontalDivider(thickness = InkBorder.thin, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
internal fun IconPackAppThumbnail(app: AppInfo) {
    CurrentIcon(app, Modifier.size(InkAppGridTokens.listIconFrame))
}
