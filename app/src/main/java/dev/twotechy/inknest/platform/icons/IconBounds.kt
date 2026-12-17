package dev.twotechy.inknest.platform.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.createBitmap

// Called only during IO decode. The resulting bitmap is cached by AppIconRequest.
internal fun normalizeIcon(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val pixels = IntArray(width * bitmap.height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, bitmap.height)
    val bounds = Rect()
    pixels.forEachIndexed { index, pixel ->
        if ((pixel ushr 24) != 0) {
            val x = index % width
            val y = index / width
            bounds.union(x, y, x + 1, y + 1)
        }
    }
    if (bounds.isEmpty) return bitmap
    val extent = maxOf(bounds.width(), bounds.height())
    val scale = (width * .92f / extent).coerceAtMost(1.25f)
    val result = createBitmap(width, bitmap.height)
    Canvas(result).apply {
        translate(width / 2f, bitmap.height / 2f)
        scale(scale, scale)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        drawBitmap(bitmap, -bounds.exactCenterX(), -bounds.exactCenterY(), paint)
    }
    return result
}
