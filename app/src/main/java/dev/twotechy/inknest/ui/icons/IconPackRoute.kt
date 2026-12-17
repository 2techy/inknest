package dev.twotechy.inknest.ui.icons

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.twotechy.inknest.di.AppContainer
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.PackIcon
import dev.twotechy.inknest.ui.components.AppIcon

private val LocalIcons = staticCompositionLocalOf<AppContainer?> { null }

@Composable
internal fun IconPackRoute(
    container: AppContainer,
    componentId: String?,
    onBack: () -> Unit,
    padding: PaddingValues,
) {
    val vm: IconPackViewModel =
        viewModel(
            viewModelStoreOwner = rememberViewModelStoreOwner(),
            factory = container.iconFactory(componentId),
        )
    val ui by vm.state.collectAsStateWithLifecycle()
    if (ui.page == IconPage.Picker) {
        DisposableEffect(container.previewIcons) {
            onDispose { container.previewIcons.clear() }
        }
    }
    val actions = vm.actions(onBack)
    BackHandler(onBack = actions.back)
    CompositionLocalProvider(LocalIcons provides container) { IconPackScreen(ui, actions, padding) }
}

@Composable
internal fun CurrentIcon(app: AppInfo, modifier: Modifier) {
    AppIcon(
        app.componentId,
        app.label,
        app.iconVersion,
        LocalIcons.current?.appIconLoader,
        modifier,
    )
}

@Composable
internal fun PackPreview(pack: IconPack, name: String, modifier: Modifier) {
    val target = AppInfo(pack.packageName + "/", name, pack.version)
    AppIcon(target, LocalIcons.current?.previewIcons, modifier, PackIcon(pack, name))
}
