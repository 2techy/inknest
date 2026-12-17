package dev.twotechy.inknest.platform.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import dev.twotechy.inknest.model.PackIcon
import kotlinx.coroutines.CancellationException

internal class AndroidAppIconDecoder(private val context: Context) : AppIconDecoder {
    override fun load(request: AppIconRequest): ImageBitmap? {
        val parts = request.componentId.split("/", limit = 2)
        if (parts.size != 2) return null
        val configuration = Configuration(context.resources.configuration).apply {
            setLocales(LocaleList.forLanguageTags(request.locale))
            densityDpi = request.densityDpi
        }
        val packageManager = context.createConfigurationContext(configuration).packageManager
        return try {
            val custom = request.custom?.let { packed(packageManager, it, request) }
            val themed = custom ?: request.automatic?.let {
                packed(packageManager, it, request)
            }
            if (themed != null) return themed
            val drawable = if (parts[1].isEmpty()) {
                packageManager.getApplicationIcon(parts[0])
            } else {
                val component = ComponentName(parts[0], parts[1])
                packageManager.getActivityInfo(component, 0).loadIcon(packageManager)
            }
            AndroidAppIconRasterizer.render(drawable, request)
                .asImageBitmap()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Package/resource changes can invalidate an icon while the catalog is refreshing.
            null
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
