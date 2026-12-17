package dev.twotechy.inknest.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkHeaderTokens

internal val LocalAppAppearance = compositionLocalOf { AppAppearance() }
private val LocalPreviewTheme = compositionLocalOf<IconTheme?> { null }

@Composable
internal fun AppGridCell(
    app: AppInfo,
    loader: AppIconLoader?,
    modifier: Modifier,
    pinned: Boolean = false,
) {
    val appearance = LocalAppAppearance.current
    val preview = LocalPreviewTheme.current
    Column(
        modifier.fillMaxWidth().heightIn(min = InkHeaderTokens.touchTarget).semantics {
            if (!appearance.showLabels) contentDescription = app.label
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            appearance.labelGap.dp,
            Alignment.CenterVertically,
        ),
    ) {
        Box(Modifier.fillMaxWidth().clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            val size = Modifier.size(InkAppGridTokens.frame(appearance))
            if (preview != null) {
                ThemedAppIcon(app, loader, size, preview)
            } else {
                AppIcon(app.componentId, app.label, app.iconVersion, loader, size)
            }
            if (pinned) {
                Icon(
                    painterResource(R.drawable.ic_app_pin),
                    null,
                    Modifier.align(Alignment.TopEnd).size(InkAppGridTokens.badgeSize),
                )
            }
        }
        if (appearance.showLabels) AppGridLabel(app.label, appearance)
    }
}

@Composable
private fun AppGridLabel(label: String, appearance: AppAppearance) {
    val base = MaterialTheme.typography.labelMedium
    val scale = appearance.labelSize / 100f
    Text(
        label,
        Modifier.padding(horizontal = InkAppGridTokens.cellPadding),
        textAlign = TextAlign.Center,
        maxLines = appearance.maxLines,
        overflow = TextOverflow.Ellipsis,
        style = base.copy(
            fontSize = base.fontSize * scale,
            lineHeight = base.lineHeight * scale,
            fontWeight = if (appearance.medium) FontWeight.Medium else FontWeight.Normal,
        ),
    )
}

@Composable
internal fun AppGridPreview(
    apps: List<AppInfo>,
    loader: AppIconLoader?,
    theme: IconTheme,
    rows: Int = 2,
) {
    val appearance = theme.appearance
    CompositionLocalProvider(
        LocalAppAppearance provides appearance,
        LocalPreviewTheme provides theme,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            val columns = InkAppGridTokens.columnsFor(
                maxWidth,
                LocalDensity.current.fontScale,
                appearance,
            )
            Column(verticalArrangement = Arrangement.spacedBy(appearance.verticalGap.dp)) {
                apps.take(columns * rows).chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(appearance.horizontalGap.dp)) {
                        row.forEach { AppGridCell(it, loader, Modifier.weight(1f)) }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
