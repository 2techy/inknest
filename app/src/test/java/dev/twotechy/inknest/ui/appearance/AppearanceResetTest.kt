package dev.twotechy.inknest.ui.appearance

import dev.twotechy.inknest.model.AppAppearance
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceResetTest {
    @Test
    fun resetPreservesDraftOnOtherTabs() {
        val draft = AppAppearance(packId = "sample", columns = 6, showLabels = false)
        assertEquals(draft.copy(packId = ""), draft.resetTab(0))
        assertEquals(draft.copy(columns = 0), draft.resetTab(1))
        assertEquals(draft.copy(showLabels = true), draft.resetTab(2))
    }
}
