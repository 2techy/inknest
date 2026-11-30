package dev.twotechy.inknest.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.HiddenApp
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.components.ActionButton
import dev.twotechy.inknest.ui.components.AppIcon
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.InkBorder
import dev.twotechy.inknest.ui.theme.InkHeaderTokens
import dev.twotechy.inknest.ui.theme.InkRadius
import dev.twotechy.inknest.ui.theme.InkSpacing

@Composable
internal fun HiddenAppsSettingsContent(
    state: HiddenAppsSettingsState,
    iconLoader: AppIconLoader,
    actions: HiddenAppsSettingsActions,
) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(InkSpacing.lg),
    ) {
        if (state.catalogFailed) {
            Column(verticalArrangement = Arrangement.spacedBy(InkSpacing.sm)) {
                Text(stringResource(R.string.apps_refresh_failed))
                ActionButton(stringResource(R.string.retry), onClick = actions.retry)
            }
        }
        if (state.visibility.saveFailed) {
            Text(
                stringResource(R.string.apps_visibility_save_failed),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (state.initialLoading) {
            Text(stringResource(R.string.loading_apps), style = MaterialTheme.typography.bodyMedium)
        } else {
            AppVisibilityGrid(state, iconLoader, actions)
        }
    }
}

@Composable
private fun AppVisibilityGrid(
    state: HiddenAppsSettingsState,
    iconLoader: AppIconLoader,
    actions: HiddenAppsSettingsActions,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(InkAppGridTokens.columnsFor(maxWidth, fontScale)),
            horizontalArrangement = Arrangement.spacedBy(InkAppGridTokens.horizontalGap),
        ) {
            if (!state.catalogFailed || state.apps.isNotEmpty()) {
                item(key = "hiddenSummary", span = { GridItemSpan(maxLineSpan) }) {
                    val message = if (state.apps.isEmpty()) {
                        R.string.no_hidden_apps
                    } else {
                        R.string.hidden_apps_restore_hint
                    }
                    Text(
                        stringResource(message),
                        Modifier.padding(bottom = InkSpacing.md),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.apps, key = { "hidden:${it.packageName}" }) { app ->
                HiddenAppTile(app, iconLoader, !state.visibility.saving) { actions.showApp(app) }
            }
            if (state.availableApps.isNotEmpty()) {
                item(key = "availableTitle", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        stringResource(R.string.apps_available_to_hide),
                        Modifier.padding(top = InkSpacing.md, bottom = InkSpacing.xs)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                items(
                    state.availableApps,
                    key = { "available:${it.packageName}" },
                    span = { GridItemSpan(maxLineSpan) },
                ) { app ->
                    AvailableAppRow(app, iconLoader, !state.visibility.saving) {
                        actions.hideApp(app.componentId)
                    }
                }
            }
        }
    }
}

@Composable
private fun AvailableAppRow(
    app: AppInfo,
    iconLoader: AppIconLoader,
    enabled: Boolean,
    onHide: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = InkHeaderTokens.touchTarget).clickable(
            interactionSource = null,
            indication = null,
            enabled = enabled,
            onClickLabel = stringResource(R.string.hide_app),
            role = Role.Button,
            onClick = onHide,
        ).padding(vertical = InkSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(InkSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            app.componentId,
            app.label,
            app.iconVersion,
            iconLoader,
            Modifier.size(InkAppGridTokens.listIconSize).clearAndSetSemantics {},
        )
        Text(app.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.hide_app_confirm),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(thickness = InkBorder.thin, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun HiddenAppTile(
    app: HiddenApp,
    iconLoader: AppIconLoader,
    enabled: Boolean,
    onShow: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clickable(
            interactionSource = null,
            indication = null,
            enabled = enabled,
            onClickLabel = stringResource(R.string.show_named_app, app.label),
            role = Role.Button,
            onClick = onShow,
        ).padding(InkAppGridTokens.cellPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(InkAppGridTokens.iconLabelGap),
    ) {
        Box(
            Modifier.size(InkAppGridTokens.iconFrame).border(
                InkBorder.default,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(InkRadius.medium),
            ).clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            val icon = Modifier.size(InkAppGridTokens.iconSize)
            val entry = app.launcherEntry
            if (entry == null) {
                Icon(painterResource(R.drawable.ic_nav_apps_outline), null, icon)
            } else {
                AppIcon(entry.componentId, entry.label, entry.iconVersion, iconLoader, icon)
            }
        }
        Text(
            app.label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
