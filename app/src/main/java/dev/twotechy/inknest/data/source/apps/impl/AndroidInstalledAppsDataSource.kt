package dev.twotechy.inknest.data.source.apps.impl

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import androidx.core.content.ContextCompat
import dev.twotechy.inknest.R
import dev.twotechy.inknest.data.source.apps.InstalledAppsDataSource
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.SettingsAppShortcut
import java.text.Collator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AndroidInstalledAppsDataSource(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : InstalledAppsDataSource {

    override suspend fun loadInstalledApps(): List<AppInfo> = withContext(ioDispatcher) {
        val localized = ContextCompat.getContextForLanguage(context)
        val packageManager = localized.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        // A failed query must propagate: an empty successful result authorizes pin pruning.
        val resolveInfos = packageManager.queryIntentActivities(intent, 0)
        val packages = mutableMapOf<String, PackageInfo>()

        val collator = Collator.getInstance(localized.resources.configuration.locales[0]).apply {
            strength = Collator.PRIMARY
        }

        val selfPackage = context.packageName

        val installed = resolveInfos
            .filter { resolveInfo ->
                // The Settings shortcut is the only entry for this package.
                resolveInfo.activityInfo.packageName != selfPackage
            }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val componentId = "${activityInfo.packageName}/${activityInfo.name}"
                val label = resolveInfo.loadLabel(packageManager).toString().trim()
                    .ifEmpty { activityInfo.packageName }
                val info = packages.getOrPut(activityInfo.packageName) {
                    packageManager.getPackageInfo(activityInfo.packageName, 0)
                }
                AppInfo(componentId, label, info.lastUpdateTime, info.firstInstallTime)
            }
        val self = packageManager.getPackageInfo(selfPackage, 0)
        val settings = AppInfo(
            SettingsAppShortcut.componentId(selfPackage),
            localized.getString(R.string.inknest_settings_shortcut),
            self.lastUpdateTime,
            self.firstInstallTime,
        )
        (installed + settings).distinctBy(AppInfo::componentId)
            .sortedWith { a, b ->
                val labelCompare = collator.compare(a.label, b.label)
                if (labelCompare != 0) labelCompare else a.componentId.compareTo(b.componentId)
            }
    }
}
