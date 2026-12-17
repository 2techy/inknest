package dev.twotechy.inknest.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppAppearanceTest {
    @Test fun preservesDraftAndSystemPack() {
        val value = AppAppearance(
            style = IconStyle.Original,
            switchMode = IconSwitchMode.PackOnly,
            shape = IconShape.Squircle,
            sizePercent = 115,
            normalize = true,
            columns = 5,
            showLabels = false,
            medium = false,
        )
        assertEquals(value, AppAppearance.decode(value.encode()))
        assertEquals("", AppAppearance.decode(value.encode())?.packId)
    }

    @Test fun legacyFilledBecomesOutlineWithoutLosingLayout() {
        val legacy = "v1|sample|Tile|Circle|110|true|5|12|16|6|true|100|2|true"
        val expected =
            AppAppearance(
                packId = "sample",
                shape = IconShape.Circle,
                sizePercent = 110,
                normalize = true,
                columns = 5,
            )
        assertEquals(expected, AppAppearance.decode(legacy))
    }

    @Test fun invalidFieldsCannotCreateUnsafeGrid() {
        val invalid = AppAppearance(columns = 99, sizePercent = -5, verticalGap = 999)
        val restored = AppAppearance.decode(invalid.encode())
        assertEquals(AppAppearance(sizePercent = 80, verticalGap = 32), restored)
        assertNull(AppAppearance.decode("v1|broken"))
        assertNull(AppAppearance.decode(invalid.encode().replace("Outline", "Other")))
    }
}
