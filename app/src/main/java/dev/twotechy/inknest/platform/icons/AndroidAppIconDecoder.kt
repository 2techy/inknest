package dev.twotechy.inknest.platform.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.os.LocaleList
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.PackIcon
import dev.twotechy.inknest.model.SettingsAppShortcut
import kotlinx.coroutines.CancellationException

internal class AndroidAppIconDecoder(private val context: Context) : AppIconDecoder {
    override fun load(request: AppIconRequest): ImageBitmap? {
        val parts = request.componentId.split("/", limit = 2)
        if (parts.size != 2) return null
        val configuration = Configuration(context.resources.configuration).apply {
            setLocales(LocaleList.forLanguageTags(request.locale))
            densityDpi = request.densityDpi
        }
        val configuredContext = context.createConfigurationContext(configuration)
        val packageManager = configuredContext.packageManager
        return try {
            val custom = request.custom?.let { packed(packageManager, it, request) }
            val themed = custom ?: request.automatic?.let {
                packed(packageManager, it, request)
            }
            if (themed != null) return themed
            val drawable = defaultIcon(configuredContext, request.componentId, parts) ?: return null
            AndroidAppIconRasterizer.render(drawable, request)
                .asImageBitmap()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Package/resource changes can invalidate an icon while the catalog is refreshing.
            null
        }
    }

    private fun defaultIcon(
        configuredContext: Context,
        componentId: String,
        parts: List<String>,
    ): Drawable? {
        if (componentId == SettingsAppShortcut.componentId(context.packageName)) {
            return ResourcesCompat.getDrawable(
                configuredContext.resources,
                R.drawable.ic_settings_outline,
                configuredContext.theme,
            )
        }
        val (packageName, activityName) = parts
        val manager = configuredContext.packageManager
        return if (activityName.isEmpty()) {
            manager.getApplicationIcon(packageName)
        } else {
            manager.getActivityInfo(ComponentName(packageName, activityName), 0).loadIcon(manager)
        }
    }

    private fun packed(
        manager: PackageManager,
        icon: PackIcon,
        request: AppIconRequest,
    ): ImageBitmap? = try {
        val pkg = icon.pack.packageName
        val resources = manager.getResourcesForApplication(pkg)
        val id =
            resources.getIdentifier(icon.name, "drawable", pkg).takeIf { it != 0 }
                ?: resources.getIdentifier(icon.name, "mipmap", pkg)
        if (id == 0 ||
            resources.getResourcePackageName(id) != pkg
        ) {
            null
        } else {
            ResourcesCompat.getDrawable(resources, id, null)?.let {
                AndroidAppIconRasterizer.render(it, request).asImageBitmap()
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}
