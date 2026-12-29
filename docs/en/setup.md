# Set up InkNest

[Tiếng Việt](../vi/setup.md) · [Documentation](README.md)

Install and configure InkNest, manage updates and recover access to your reading folders.

Download the APK from the [latest release](https://github.com/2techy/inknest/releases/latest), or [build from source](development.md). Open InkNest and choose **Grayscale** or **Color**. Select **Skip setup** to go straight to Home.

In the reading step, InkNest checks for KOReader. When it finds the app, choose its data folder to connect both. You can add just Books folders, set up reading later, and finish with your current launcher. To return, open Settings → About → Review setup.

## Connect KOReader

1. Install KOReader separately and open a book once to create its settings directory.
2. In setup, check for the KOReader status. In Settings → Reading & data, select KOReader if it is available and has not been selected.
3. Select its data folder containing `settings.reader.lua` or `history.lua`.
4. Add one or more book folders. Subfolders are included. Tap a folder and select **Choose folder again** to replace it, or **Remove folder** to remove it from InkNest. Overlapping roots are rejected.
5. Refresh. Library includes recognized books even if never opened; current reading/status comes from KOReader. Statistics requires `settings/statistics.sqlite3`.

Choose folders through Android's picker. Only primary internal storage is supported; do not choose a broad storage root to bypass missing access. Paths vary by installation.

| Problem or action | Result / recovery |
| --- | --- |
| Lost permission | Select the affected folder again. |
| A root cannot refresh | Its cached books remain; other roots continue updating. |
| Failed refresh | Cached content remains available with an error. |
| Clear reading cache | Rebuilds reading data and covers; preserves pins and appearance. |
| Disconnect | Removes source config/cache/grants, without deleting books or KOReader data. |

Library combines Books folders; its folder menu filters one root. Refresh scans all roots. See [Library](library.md) and [Statistics](statistics.md).

## Reading and launcher behavior

- Tap or long-press a Library book to view details, then use the reading button to open KOReader. Home opens the current book directly. Missing files, grants or handlers produce an error; reading state refreshes from KOReader on return.
- Set the default Home app in Settings → Launcher. To switch back, use Android Settings → Apps → Default apps → Home app; names vary by firmware. HOME returns to InkNest Home when it owns that role. Apps/pins work without reading sources.
- In Apps, tap an app to open it or touch and hold it to manage Home pins, open **App info** in Android Settings, or choose **Hide app**. Pinned apps appear first in Home order. Search matches visible apps by name and package.
- In **Apps options**, choose **Layout** to select **Grid** or **List**, choose **Sort by** to order apps by name or installation date, or open **Hidden apps**. The sort order also applies to search results.
- **InkNest Settings** appears in Apps and opens the launcher settings. You can pin it to Home, change its icon or hide it. The Settings button on Home remains available.
- **Settings → Hidden apps** lets you hide apps from the list below the grid and show them again by tapping their icons in the grid. Hiding an app removes all its icons and pins from InkNest. You can pin it again after showing it. Updates keep the app hidden. Uninstalling and reinstalling makes it visible again.
- Home’s **Quick access** shows up to four pinned apps in one row. **See all** next to its title opens Apps, where all pins are listed.
- **Grayscale** uses neutral controls and desaturates app icons and book covers. **Color** adds ink-blue accents and keeps original icon and cover colors. Both use static transitions. New installs default to Grayscale. Saved E-Ink and Standard choices carry over as Grayscale and Color, respectively. Preview both modes in setup or Settings → Appearance → Display mode. Appearance also controls Home sections, including mini stats, reading rhythm and pins; hiding pins does not delete them. Font size follows Android; panel refresh remains controlled by firmware.

## App icons

Open Settings → Appearance → **Icons & layout** to preview changes using installed apps.

- **Icons** selects an installed pack or **System default**, the icon style, shape and size. An explicit shape applies to system, pack and custom icons. **Original** fits transparent artwork on a contrasting background. **Outline** uses a shaped border instead. Choose **System default** to keep the source shape.
- **Layout** controls columns and spacing. If the selected count does not fit, InkNest temporarily shows fewer columns.
- **Labels** controls visibility, size, line count and font weight. List view always shows app names.

Use **Reset** in the header and choose **Reset this tab** or **Reset all tabs**. Both keep manual icon choices. **Apply** saves the preview. **Cancel** discards it.

To change one app, open Settings → Appearance → **Customize icons**. Search **All** by app or package name, or use **Missing** with an active pack to find visible apps without matching or custom icons. You can also touch and hold an app in Apps and choose **Change icon**, or touch and hold a pinned app on Home. Choose an icon from any installed pack and tap **Apply**.

Large packs load in batches. You can apply a visible icon while other names load. Search results expand as more icons become available. InkNest caches validated names locally and rebuilds the list when a pack changes.

**Custom** lists valid manual choices for visible apps. **Reset** in the picker restores automatic selection for one app. **Reset custom icons** clears all choices for the active pack after confirmation. When switching packs with custom icons, **Fill missing icons** (default) reuses previous choices only for unmatched apps. **Keep all custom icons** gives previous choices priority. **Use icon pack only** skips previous choices. Each pack retains its own assignments. **Cancel** returns to the pack list. **Continue** previews the change and **Apply** saves it. InkNest tries the manual icon, the automatic match, then the original app icon. Removing a pack leaves its saved choices intact.

InkNest supports static icons from compatible ADW/Nova-style packs offline. Without a picker list, only names from the pack’s mappings are available.

## App updates

Open Settings → About → App updates to see the last saved result. Automatic checks are off by default. Upgrades keep the saved setting. In release builds, turn on **Automatically check for updates** to check at most once every 24 hours while InkNest is open. Checking and downloading require internet access. Reading and launcher features work offline.

1. Choose **Check for updates**, then **Download update** when available. Choose **Download APK** to download directly from GitHub, bypassing checks by IzzyOnDroid, or **Cancel** to use your store. Expand **What’s new** to read release notes. Links open in your browser.
2. Keep InkNest open until preparation finishes. Leaving cancels an unfinished download; **Cancel** also stops it.
3. Choose **Install update**. If Android requests permission to install from InkNest, grant it, return and choose Install again. Confirm installation in Android.

A completed APK remains available if installation is cancelled and is verified again before retry. Checksum, package, version, Android compatibility and signature must pass. Network errors retain the previous check result/time. The GitHub link opens the release page. For local-build testing, see [development](development.md).

## App language

Settings → Appearance → Language offers System default, English and Tiếng Việt. Unsupported system languages fall back to English. Both languages are available offline; Android 13+ also exposes the choice in system app-language settings.

Changing language retains the current Settings page and closes popups. Dates/numbers follow the UI locale; timezone, reading dates and streak rules do not change. Book metadata, external app names and license text remain as supplied. See [architecture](architecture.md) for locale storage and debug diagnostics.
