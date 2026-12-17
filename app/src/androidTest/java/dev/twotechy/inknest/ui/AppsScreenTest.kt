package dev.twotechy.inknest.ui

import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import dev.twotechy.inknest.InkNestApplication
import dev.twotechy.inknest.MainActivity
import dev.twotechy.inknest.R
import dev.twotechy.inknest.data.source.apps.impl.AndroidInstalledAppsDataSource
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.platform.apps.AppLauncher
import dev.twotechy.inknest.platform.icons.AppIconLoader
import dev.twotechy.inknest.ui.apps.AppItemActions
import dev.twotechy.inknest.ui.apps.AppItemUiModel
import dev.twotechy.inknest.ui.apps.AppsActions
import dev.twotechy.inknest.ui.apps.AppsNavigation
import dev.twotechy.inknest.ui.apps.AppsRoute
import dev.twotechy.inknest.ui.apps.AppsScreen
import dev.twotechy.inknest.ui.apps.AppsSort
import dev.twotechy.inknest.ui.apps.AppsUiState
import dev.twotechy.inknest.ui.apps.AppsViewMode
import dev.twotechy.inknest.ui.apps.AppsViewModel
import dev.twotechy.inknest.ui.shared.HideAppActions
import dev.twotechy.inknest.ui.theme.InkNestTheme
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppsScreenTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private lateinit var activity: MainActivity
    private val noHideActions = HideAppActions({ _, _ -> }, {}, {})

    @Before fun launch() {
        runBlocking { (context.applicationContext as InkNestApplication).awaitContainer() }
        activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ) as MainActivity
        instrumentation.waitForIdleSync()
    }

    @After fun close() = instrumentation.runOnMainSync { activity.finish() }

    @Test fun appsShowEachAppOnceAndLongPressTargetsItsMenu() {
        val alpha = AppItemUiModel("test.alpha/Main", "Alpha app", true, canMoveLater = true)
        val beta = AppItemUiModel("test.beta/Main", "Beta app", false)
        val apps = listOf(alpha, beta)
        val state = mutableStateOf(AppsUiState(allApps = apps, isLoading = false))
        val launches = mutableListOf<String>()
        val appInfo = mutableListOf<String>()
        val iconChanges = mutableListOf<String>()
        val pinChanges = mutableListOf<Pair<String, Boolean>>()
        val moves = mutableListOf<Pair<String, Int>>()
        val infoLabel = context.getString(R.string.app_info)
        val pinnedLabel = context.getString(R.string.pinned_apps)
        val otherLabel = context.getString(R.string.other_apps)
        for (mode in AppsViewMode.entries) {
            state.value =
                state.value.copy(viewMode = mode, pinnedApps = listOf(alpha), allApps = apps)
            showApps(
                state,
                AppItemActions(
                    launch = { launches.add(it) },
                    openInfo = { appInfo.add(it) },
                    togglePin = { id, pinned -> pinChanges.add(id to pinned) },
                    movePin = { id, offset -> moves.add(id to offset) },
                    hide = noHideActions,
                    changeIcon = { iconChanges.add(it) },
                ),
            )
            awaitText(pinnedLabel, true)
            awaitText(otherLabel, true)
            assertEquals(1, nodes().count { it.text?.toString() == alpha.label })
            touchApp(alpha.label)
            assertEquals(alpha.componentId, launches.last())
            val launchCount = launches.size
            touchApp(alpha.label, hold = true)
            awaitText(infoLabel, true)
            assertEquals(launchCount, launches.size)
            assertTrue(!actionNode(context.getString(R.string.move_earlier)).isEnabled)
            click(context.getString(R.string.move_later))
            awaitText(infoLabel, false)
            assertEquals(alpha.componentId to 1, moves.last())
            chooseAppAction(beta, R.string.pin_app)
            assertEquals(beta.componentId to false, pinChanges.last())
            chooseAppAction(beta, R.string.app_info)
            assertEquals(beta.componentId, appInfo.last())
            chooseAppAction(beta, R.string.app_change_icon)
            assertEquals(beta.componentId, iconChanges.last())
            assertEquals(launchCount, launches.size)
            touchApp(alpha.label, hold = true)
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            awaitText(infoLabel, false)

            checkAppsSections(state, alpha, beta)
        }
    }

    private fun chooseAppAction(app: AppItemUiModel, action: Int) {
        val actionLabel = context.getString(action)
        touchApp(app.label, hold = true)
        click(actionLabel)
        awaitText(actionLabel, false)
    }

    private fun showApps(state: MutableState<AppsUiState>, item: AppItemActions) {
        show(320f, 2f) {
            AppsScreen(
                state = state.value,
                actions = AppsActions(
                    onSearchQueryChanged = { state.value = state.value.copy(searchQuery = it) },
                    onSearchActiveChanged = {},
                    onToggleViewMode = {},
                    onSortBy = {},
                    onOpenHiddenApps = {},
                    item = item,
                    onRetry = {},
                    onDismissError = {},
                ),
            )
        }
    }

    private fun checkAppsSections(
        state: MutableState<AppsUiState>,
        alpha: AppItemUiModel,
        beta: AppItemUiModel,
    ) {
        val pinnedLabel = context.getString(R.string.pinned_apps)
        val otherLabel = context.getString(R.string.other_apps)
        instrumentation.runOnMainSync {
            val unpinned = alpha.copy(isPinned = false)
            state.value =
                state.value.copy(pinnedApps = emptyList(), allApps = listOf(unpinned, beta))
        }
        awaitText(context.getString(R.string.all_apps), true)
        awaitText(pinnedLabel, false)
        instrumentation.runOnMainSync {
            val allPinned = listOf(beta.copy(isPinned = true), alpha)
            state.value = state.value.copy(pinnedApps = allPinned, allApps = allPinned)
        }
        awaitText(pinnedLabel, true)
        awaitText(otherLabel, false)
        val labels = nodes().mapNotNull { it.text?.toString() }.filter {
            it == alpha.label ||
                it == beta.label
        }
        assertEquals(listOf(beta.label, alpha.label), labels)
    }

    private fun touchApp(label: String, hold: Boolean = false) {
        val bounds = bounds(actionNode(label))
        val downTime = SystemClock.uptimeMillis()
        fun send(action: Int) {
            val event = MotionEvent.obtain(
                downTime,
                SystemClock.uptimeMillis(),
                action,
                bounds.exactCenterX(),
                bounds.exactCenterY(),
                0,
            )
            instrumentation.sendPointerSync(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN)
        if (hold) SystemClock.sleep(ViewConfiguration.getLongPressTimeout().toLong() + 150)
        send(MotionEvent.ACTION_UP)
        instrumentation.waitForIdleSync()
    }

    @Test fun appsClearSearchKeepsSearchOpenAndShowsPinnedMatches() {
        val app = AppItemUiModel("test.reader/Main", "Reader app", true)
        val query = mutableStateOf("no-match")
        val clear = context.getString(R.string.clear_search_query)
        val info = context.getString(R.string.app_info)
        show(320f, 2f) {
            AppsScreen(
                state = AppsUiState(
                    searchQuery = query.value,
                    isSearchActive = true,
                    viewMode = AppsViewMode.List,
                    allApps = if (query.value.isEmpty()) listOf(app) else emptyList(),
                    pinnedApps = listOf(app),
                    isLoading = false,
                ),
                actions = AppsActions(
                    onSearchQueryChanged = { query.value = it },
                    onSearchActiveChanged = {},
                    onToggleViewMode = {},
                    onSortBy = {},
                    onOpenHiddenApps = {},
                    item = AppItemActions(
                        launch = {},
                        openInfo = {},
                        togglePin = { _, _ -> },
                        movePin = { _, _ -> },
                        hide = noHideActions,
                        changeIcon = {},
                    ),
                    onRetry = {},
                    onDismissError = {},
                ),
            )
        }
        awaitText(context.getString(R.string.no_apps_match, query.value), true)
        click(clear)
        awaitText(clear, false)
        awaitText(context.getString(R.string.close_search), true)
        awaitText(app.label, true)
        assertEquals("", query.value)
        assertEquals(1, nodes().count { it.text?.toString() == app.label })
        touchApp(app.label, hold = true)
        awaitText(info, true)
    }

    @Test fun inkNestSettingsAppearsOnceAndOpensInAppSettings() {
        val shortcut = runBlocking {
            AndroidInstalledAppsDataSource(context).loadInstalledApps()
                .single { it.packageName == context.packageName }
        }
        val label = activity.getString(R.string.inknest_settings_shortcut)
        assertEquals(label, shortcut.label)
        val viewModel = AppsViewModel(VisibilityTestAppsRepository(shortcut), SavedStateHandle())
        var openedSettings = false
        show(360f, 1f) {
            AppsRoute(
                viewModel,
                AppLauncher(context),
                AppIconLoader({ null }),
                PaddingValues(),
                navigation = AppsNavigation(
                    openSettings = { openedSettings = true },
                    openHiddenApps = {},
                    changeIcon = {},
                ),
            )
        }
        awaitText(label, true)
        touchApp(label)
        instrumentation.waitForIdleSync()
        assertTrue(openedSettings)
    }

    @Test fun hidingCanBeCancelledAndRetriedWhenAllAppsAreHidden() {
        val app = AppInfo("test.reader/Main", "Reader app")
        val viewModel = AppsViewModel(VisibilityTestAppsRepository(app), SavedStateHandle())
        val launcher = AppLauncher(context)
        val icons = AppIconLoader({ null })
        show(320f, 1.5f) {
            AppsRoute(
                viewModel,
                launcher,
                icons,
                PaddingValues(),
                navigation = AppsNavigation(openSettings = {
                }, openHiddenApps = {}, changeIcon = {}),
            )
        }
        val hide = context.getString(R.string.hide_app)
        val title = context.getString(R.string.hide_app_title, app.label)
        val confirm = context.getString(R.string.hide_app_confirm)
        val problem = context.getString(R.string.apps_visibility_save_failed)
        awaitText(app.label, true)
        touchApp(app.label, hold = true)
        click(hide)
        awaitText(title, true)
        awaitText(context.getString(R.string.hide_app_description), true)
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitText(title, false)
        awaitText(app.label, true)

        touchApp(app.label, hold = true)
        click(hide)
        awaitText(title, true)
        awaitText(context.getString(R.string.cancel), true)
        click(confirm)
        awaitText(problem, true)
        click(confirm)
        awaitText(context.getString(R.string.no_visible_apps), true)
        awaitText(app.label, false)

        awaitText(context.getString(R.string.apps_options), true)
        awaitText(context.getString(R.string.no_visible_apps_detail), true)
    }

    @Test fun optionsOffersSortingLayoutAndHiddenAppsAtLargeFont() {
        val app = AppInfo("test.reader/Main", "Reader app")
        val viewModel = AppsViewModel(VisibilityTestAppsRepository(app), SavedStateHandle())
        val launcher = AppLauncher(context)
        val icons = AppIconLoader({ null })
        var openedHiddenApps = false
        show(320f, 1.5f) {
            AppsRoute(
                viewModel,
                launcher,
                icons,
                PaddingValues(),
                navigation = AppsNavigation(
                    openSettings = {},
                    openHiddenApps = { openedHiddenApps = true },
                    changeIcon = {},
                ),
            )
        }

        val options = context.getString(R.string.apps_options)
        val sort = context.getString(R.string.sort_by)
        val descending = context.getString(R.string.apps_sort_name_descending)
        val layout = context.getString(R.string.apps_menu_layout)
        val list = context.getString(R.string.layout_list)
        val grid = context.getString(R.string.layout_grid)
        val back = context.getString(R.string.back)
        val hidden = context.getString(R.string.hidden_apps)

        click(options)
        awaitText(sort, true)
        click(sort)
        awaitText(descending, true)
        click(descending)
        awaitText(descending, false)
        click(options)
        awaitText(sort, true)
        click(sort)
        awaitText(descending, true)
        assertEquals(AppsSort.NameDescending, viewModel.uiState.value.sort)
        click(back)
        awaitText(layout, true)
        awaitText(list, false)
        click(layout)
        awaitText(list, true)
        click(grid)
        awaitText(list, false)
        assertEquals(AppsViewMode.Grid, viewModel.uiState.value.viewMode)
        click(options)
        awaitText(layout, true)
        click(layout)
        awaitText(list, true)
        click(list)
        awaitText(list, false)
        assertEquals(AppsViewMode.List, viewModel.uiState.value.viewMode)
        click(options)
        awaitText(hidden, true)
        click(hidden)
        awaitText(hidden, false)
        assertTrue(openedHiddenApps)
    }

    private fun bounds(node: AccessibilityNodeInfo): Rect = Rect().also(node::getBoundsInScreen)

    private fun show(width: Float, font: Float, content: @Composable () -> Unit) {
        val composed = CountDownLatch(1)
        instrumentation.runOnMainSync {
            val density = activity.resources.displayMetrics.widthPixels / width
            activity.setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(density, font),
                ) {
                    InkNestTheme {
                        key(width, font) {
                            Column(Modifier.fillMaxWidth()) { content() }
                        }
                        SideEffect { composed.countDown() }
                    }
                }
            }
        }
        assertTrue("fixture composed", composed.await(5, TimeUnit.SECONDS))
        instrumentation.waitForIdleSync()
        instrumentation.uiAutomation.waitForIdle(200, 5_000)
    }

    private fun nodes(): List<AccessibilityNodeInfo> {
        val deadline = SystemClock.uptimeMillis() + 2_000
        var root = instrumentation.uiAutomation.rootInActiveWindow
        while (root == null && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(50)
            root = instrumentation.uiAutomation.rootInActiveWindow
        }
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        val result = mutableListOf<AccessibilityNodeInfo>()
        queue.add(checkNotNull(root))
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            node.refresh()
            result.add(node)
            repeat(node.childCount) { index -> node.getChild(index)?.let(queue::add) }
        }
        return result
    }

    private fun awaitText(text: String, present: Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (hasText(text) != present && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(50)
        }
        assertEquals(text, present, hasText(text))
    }

    private fun hasText(text: String) = nodes().any {
        it.text?.toString()?.contains(text) == true ||
            it.contentDescription?.toString()?.contains(text) == true
    }

    private fun actionNode(text: String): AccessibilityNodeInfo {
        val candidates = nodes()
        var node = candidates.firstOrNull {
            it.text?.toString() == text || it.contentDescription?.toString() == text
        } ?: candidates.first {
            it.text?.toString()?.contains(text) == true ||
                it.contentDescription?.toString()?.contains(text) == true
        }
        while (!node.isClickable && node.isEnabled) node = checkNotNull(node.parent)
        return node
    }

    private fun click(text: String) {
        assertTrue(actionNode(text).performAction(AccessibilityNodeInfo.ACTION_CLICK))
        instrumentation.waitForIdleSync()
        instrumentation.uiAutomation.waitForIdle(100, 5_000)
    }
}
