package dev.twotechy.inknest.ui

import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.test.platform.app.InstrumentationRegistry
import dev.twotechy.inknest.InkNestApplication
import dev.twotechy.inknest.MainActivity
import dev.twotechy.inknest.R
import dev.twotechy.inknest.model.AppAppearance
import dev.twotechy.inknest.model.AppInfo
import dev.twotechy.inknest.model.IconPack
import dev.twotechy.inknest.model.IconSwitchMode
import dev.twotechy.inknest.ui.appearance.AppAppearanceUiState
import dev.twotechy.inknest.ui.appearance.AppearanceIcons
import dev.twotechy.inknest.ui.icons.IconActions
import dev.twotechy.inknest.ui.icons.IconPackScreen
import dev.twotechy.inknest.ui.icons.IconPage
import dev.twotechy.inknest.ui.icons.IconUiState
import dev.twotechy.inknest.ui.theme.InkNestTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class IconPackScreenTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private lateinit var activity: MainActivity
    private val pack = IconPack("test.iconpack", "Test pack", 1)
    private val reader = AppInfo("test.reader/Main", "Test Reader")

    @Before fun launch() {
        runBlocking { (context.applicationContext as InkNestApplication).awaitContainer() }
        activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ) as MainActivity
    }

    @After fun close() = instrumentation.runOnMainSync { activity.finish() }

    @Test fun selectingAnIconRequiresApply() {
        val state = mutableStateOf(
            IconUiState(
                page = IconPage.Picker,
                pack = pack,
                packs = listOf(pack),
                app = reader,
                names = listOf("open_book"),
            ),
        )
        var applied: String? = null
        show {
            IconPackScreen(
                state.value,
                actions.copy(
                    select = { name -> state.value = state.value.copy(selected = name) },
                    apply = { applied = state.value.selected },
                ),
            )
        }
        click("open book")
        instrumentation.runOnMainSync { assertEquals(null, applied) }
        click(context.getString(R.string.icon_pack_apply))
        instrumentation.runOnMainSync { assertEquals("open_book", applied) }
    }

    @Test fun resettingAllIconsRequiresConfirmation() {
        var resets = 0
        show {
            IconPackScreen(
                IconUiState(page = IconPage.Custom, active = pack, custom = listOf(reader)),
                actions.copy(resetAll = { resets++ }),
            )
        }
        click(context.getString(R.string.icon_pack_reset_all))
        click(context.getString(R.string.cancel))
        instrumentation.runOnMainSync { assertEquals(0, resets) }
        click(context.getString(R.string.icon_pack_reset_all))
        click(context.getString(R.string.icon_pack_reset))
        instrumentation.runOnMainSync { assertEquals(1, resets) }
    }

    @Test fun allFilterLetsUserChooseAnAppWhenCustomIsEmpty() {
        val state = mutableStateOf(
            IconUiState(page = IconPage.Custom, all = listOf(reader)),
        )
        var edited: AppInfo? = null
        show {
            IconPackScreen(
                state.value,
                actions.copy(
                    page = {
                        state.value = state.value.copy(page = it, matches = listOf(reader))
                    },
                    edit = { edited = it },
                ),
            )
        }
        val all = context.getString(R.string.icon_filter_all)
        click(context.getString(R.string.icon_filter_count, all, 1))
        click(reader.label)
        instrumentation.runOnMainSync { assertEquals(reader, edited) }
    }

    @Test fun cancelSwitchReturnsToPacksAndContinueDefaultsToMissing() {
        val draft = AppAppearance(switchMode = IconSwitchMode.KeepAll)
        val state = AppAppearanceUiState(
            applied = draft,
            draft = draft,
            packs = listOf(pack),
            customCount = 2,
            loading = false,
        )
        var changed: AppAppearance? = null
        show { Column { AppearanceIcons(state, null) { changed = it } } }
        click(context.getString(R.string.appearance_pack))
        click(pack.label)
        click(context.getString(R.string.keep_custom_icons))
        click(context.getString(R.string.cancel))
        instrumentation.runOnMainSync { assertEquals(null, changed) }
        click(pack.label)
        click(context.getString(R.string.switch_continue))
        instrumentation.runOnMainSync {
            assertEquals(AppAppearance(packId = pack.packageName), changed)
        }
    }

    @Test fun switchWithoutCustomIconsSkipsPrompt() {
        val state =
            AppAppearanceUiState(applied = AppAppearance(), packs = listOf(pack), loading = false)
        var changed: AppAppearance? = null
        show { Column { AppearanceIcons(state, null) { changed = it } } }
        click(context.getString(R.string.appearance_pack))
        click(pack.label)
        instrumentation.runOnMainSync { assertEquals(pack.packageName, changed?.packId) }
    }

    private val actions = IconActions(
        back = {},
        page = {},
        edit = {},
        switchPack = {},
        search = {},
        select = {},
        apply = {},
        reset = {},
        resetAll = {},
        retry = {},
    )

    private fun show(content: @Composable () -> Unit) {
        instrumentation.runOnMainSync {
            activity.setContent { InkNestTheme { content() } }
        }
    }

    private fun click(label: String) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        do {
            val node = findNode(label)
            if (node != null && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                instrumentation.waitForIdleSync()
                return
            }
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        fail("Could not click $label")
    }

    private fun findNode(label: String): AccessibilityNodeInfo? {
        val root = instrumentation.uiAutomation.rootInActiveWindow ?: return null
        val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.matches(label)) {
                generateSequence(node) { it.parent }.firstOrNull { it.isClickable }?.let {
                    return it
                }
            }
            repeat(node.childCount) { node.getChild(it)?.let(queue::add) }
        }
        return null
    }

    private fun AccessibilityNodeInfo.matches(label: String): Boolean =
        text?.toString() == label || contentDescription?.toString() == label
}
