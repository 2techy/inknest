package dev.twotechy.inknest.platform.icons

import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import dev.twotechy.inknest.model.IconShape
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAppIconRasterizerTest {
    @Test fun adaptiveLayersKeepTheirColorsAndUseTheSelectedMask() {
        val icon = AdaptiveIconDrawable(
            ColorDrawable(Color.RED),
            InsetDrawable(ColorDrawable(Color.BLUE), 0.4f),
        )

        val circle = AndroidAppIconRasterizer.render(icon, IconShape.Circle)
        val rounded = AndroidAppIconRasterizer.render(icon, IconShape.RoundedSquare)
        val square = AndroidAppIconRasterizer.render(icon, IconShape.Square)

        for (bitmap in listOf(circle, rounded, square)) {
            assertEquals(Color.RED, bitmap.getPixel(64, 8))
            assertEquals(Color.BLUE, bitmap.getPixel(64, 64))
        }
        assertEquals(Color.TRANSPARENT, circle.getPixel(14, 14))
        assertEquals(Color.RED, rounded.getPixel(14, 14))
        assertEquals(Color.TRANSPARENT, rounded.getPixel(0, 0))
        assertEquals(Color.RED, square.getPixel(0, 0))
    }

    @Test fun normalizationCentersOpaqueBoundsWithoutDiscardingThinArt() {
        val icon = InsetDrawable(ColorDrawable(Color.BLUE), 40, 40, 72, 40)
        val normalized = AndroidAppIconRasterizer.render(icon, normalize = true)
        assertEquals(Color.BLUE, normalized.getPixel(64, 64))
        assertEquals(Color.TRANSPARENT, normalized.getPixel(42, 64))
    }

    @Test fun opaqueArtworkUsesSelectedMaskAndSystemPreservesOriginal() {
        val icon = ColorDrawable(Color.GREEN)
        for (shape in IconShape.entries) {
            val bitmap = AndroidAppIconRasterizer.render(icon, shape)
            val square = shape == IconShape.System || shape == IconShape.Square
            assertEquals(if (square) Color.GREEN else Color.TRANSPARENT, bitmap.getPixel(0, 0))
            assertEquals(Color.GREEN, bitmap.getPixel(64, 64))
        }
    }

    @Test fun transparentMarksStayLegibleWithoutAddingASecondOutline() {
        val icon = InsetDrawable(ColorDrawable(Color.WHITE), 32)
        val circle = AndroidAppIconRasterizer.render(icon, IconShape.Circle)
        assertEquals(Color.TRANSPARENT, circle.getPixel(0, 0))
        assertEquals(Color.WHITE, circle.getPixel(64, 64))
        org.junit.Assert.assertTrue(Color.red(circle.getPixel(64, 8)) < 128)
        val outlined = AndroidAppIconRasterizer.render(icon, IconShape.Circle, outlined = true)
        assertEquals(Color.TRANSPARENT, outlined.getPixel(64, 8))
        assertEquals(Color.WHITE, outlined.getPixel(64, 64))
    }
}
