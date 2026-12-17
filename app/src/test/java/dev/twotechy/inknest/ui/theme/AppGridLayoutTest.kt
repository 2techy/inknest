package dev.twotechy.inknest.ui.theme

import androidx.compose.ui.unit.dp
import dev.twotechy.inknest.model.AppAppearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppGridLayoutTest {
    @Test fun respectsTangoAndRestoresRequestedColumnsAfterResize() {
        val width = InkAppGridTokens.appsWidth(412.dp, 1f)
        val preferences = AppAppearance(columns = 8)
        val compact = InkAppGridTokens.columnsFor(width, 1f, preferences)
        assertEquals(5, compact)
        assertEquals(8, InkAppGridTokens.columnsFor(720.dp, 1f, preferences))
        assertEquals(4, InkAppGridTokens.columnsFor(width, 1f, AppAppearance()))
    }

    @Test fun largeLabelsReduceColumnsOnlyWhenVisible() {
        val requested = AppAppearance(columns = 5)
        val hidden = requested.copy(showLabels = false)
        val withLabels = InkAppGridTokens.columnsFor(380.dp, 2f, requested)
        val withoutLabels = InkAppGridTokens.columnsFor(380.dp, 2f, hidden)
        assertTrue(withLabels < withoutLabels)
        assertEquals(5, withoutLabels)
    }

    @Test fun largestIconsLeaveRoomForPinAndTouchTarget() {
        val appearance = AppAppearance(columns = 8, sizePercent = 130)
        val columns = InkAppGridTokens.columnsFor(296.dp, 1f, appearance)
        val width = (296.dp - appearance.horizontalGap.dp * (columns - 1)) / columns
        assertTrue(width >= InkHeaderTokens.touchTarget)
        assertTrue(width >= InkAppGridTokens.frame(appearance) + InkAppGridTokens.badgeSize * 2)
    }
}
