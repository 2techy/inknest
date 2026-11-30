package dev.twotechy.inknest.ui.apps

import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppInfo

internal enum class AppsSort(val label: Int, val icon: Int) {
    NameAscending(R.string.apps_sort_name_ascending, R.drawable.ic_sort_name_ascending),
    NameDescending(R.string.apps_sort_name_descending, R.drawable.ic_sort_name_descending),
    RecentlyInstalled(R.string.apps_sort_recently_installed, R.drawable.ic_clock),
    ;

    // The installed catalog already supplies locale-aware name order.
    fun order(apps: List<AppInfo>): List<AppInfo> = when (this) {
        NameAscending -> apps
        NameDescending -> apps.asReversed()
        RecentlyInstalled -> apps.sortedByDescending(AppInfo::firstInstallTime)
    }
}
