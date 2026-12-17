package dev.twotechy.inknest.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.DisplayMode
import dev.twotechy.inknest.model.IconShape
import dev.twotechy.inknest.model.IconStyle
import dev.twotechy.inknest.model.IconTheme
import dev.twotechy.inknest.model.PackIcon
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.platform.icons.AppIconRequest
import dev.twotechy.inknest.ui.theme.InkAppGridTokens
import dev.twotechy.inknest.ui.theme.LocalDisplayMode

@Composable
internal fun AppIcon(
    componentId: String,
    label: String,
    iconVersion: Long,
    loader: AppIconLoader?,
    modifier: Modifier = Modifier,
) {
    val theme = loader?.theme?.collectAsStateWithLifecycle()?.value
    ThemedAppIcon(AppInfo(componentId, label, iconVersion), loader, modifier, theme ?: IconTheme())
}

@Composable
internal fun AppIcon(app: AppInfo, loader: AppIconLoader?, modifier: Modifier, preview: PackIcon?) {
    val custom = preview?.let { mapOf(app.componentId to it) }.orEmpty()
    val raw = AppAppearance(style = IconStyle.Original, shape = IconShape.System)
    RenderIcon(app, loader, modifier, IconTheme(appearance = raw, overrides = custom))
}

@Composable
internal fun ThemedAppIcon(
    app: AppInfo,
    loader: AppIconLoader?,
    modifier: Modifier,
    theme: IconTheme,
) {
    val appearance = theme.appearance
    val colors = MaterialTheme.colorScheme
    val shape = iconContainerShape(appearance.shape)
    val surface = when (appearance.style) {
        IconStyle.Original -> modifier
        IconStyle.Outline -> modifier.border(InkAppGridTokens.stroke, colors.outline, shape)
    }
    Box(surface, contentAlignment = Alignment.Center) {
        val fraction = if (appearance.style == IconStyle.Original) {
            .92f
        } else {
            InkAppGridTokens.ART_FRACTION
        }
        RenderIcon(app, loader, Modifier.fillMaxSize(fraction), theme)
    }
}

@Composable
private fun RenderIcon(
    app: AppInfo,
    loader: AppIconLoader?,
    modifier: Modifier,
    theme: IconTheme,
) {
    val (componentId, label, iconVersion) = app
    val configuration = LocalConfiguration.current
    val request = AppIconRequest(
        componentId,
        iconVersion,
        configuration.locales.toLanguageTags(),
        configuration.densityDpi,
        theme.overrides[componentId],
        shape = theme.shape,
        outlined = theme.appearance.style == IconStyle.Outline,
        normalize = theme.appearance.normalize,
        automatic = theme.automatic(componentId),
    )
    val icon = remember(loader, request) { mutableStateOf(loader?.peekIcon(request)) }
    val grayscale =
        remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    LaunchedEffect(loader, request) {
        if (icon.value == null) icon.value = loader?.loadIcon(request)
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val current = icon.value
        if (current == null) {
            Text(
                label.take(1),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
            )
        } else {
            Image(
                current,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                colorFilter = if (LocalDisplayMode.current ==
                    DisplayMode.Color
                ) {
                    null
                } else {
                    grayscale
                },
            )
        }
    }
}
