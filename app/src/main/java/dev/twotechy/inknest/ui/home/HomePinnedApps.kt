package dev.twotechy.inknest.ui.home

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.components.AppGridCell
import dev.twotechy.inknest.ui.components.AppIcon
import dev.twotechy.inknest.ui.components.LocalAppAppearance
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun HomePinnedApps(
    pins: List<HomePinUiModel>,
    iconLoader: AppIconLoader?,
    onAppClick: (String) -> Unit,
    onChangeIcon: ((String) -> Unit)?,
) {
    val layout = LocalAppAppearance.current
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = InkAppGridTokens.columnsFor(maxWidth, fontScale, layout)
            .coerceAtMost(InkAppGridTokens.HOME_MAX_COLUMNS)
        val row = pins.take(columns)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(layout.horizontalGap.dp),
        ) {
            row.forEach { pin ->
                key(pin.componentId) {
                    HomePinItem(
                        pin,
                        iconLoader,
                        onClick = { onAppClick(pin.componentId) },
                        onChangeIcon = onChangeIcon?.let { change -> { change(pin.componentId) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            // Keep a short row aligned with the responsive app grid.
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun HomePinItem(
    pin: HomePinUiModel,
    iconLoader: AppIconLoader?,
    onClick: () -> Unit,
    onChangeIcon: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val pinned = stringResource(R.string.pinned)
    AppGridCell(
        AppInfo(pin.componentId, pin.label, pin.iconVersion),
        iconLoader,
        modifier.semantics { stateDescription = pinned }.combinedClickable(
            interactionSource = null,
            indication = null,
            role = Role.Button,
            onLongClickLabel = stringResource(R.string.app_change_icon),
            onLongClick = onChangeIcon,
            onClick = onClick,
        ).padding(bottom = InkSpacing.sm),
    )
}
