package dev.twotechy.inknest.platform.icons

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import dev.twotechy.inknest.model.IconShape

internal object AndroidAppIconRasterizer {
    private const val SIZE = 128
    private const val CORNER_RADIUS = SIZE * .2f

    fun render(drawable: Drawable, request: AppIconRequest): Bitmap =
        render(drawable, request.shape, request.normalize, request.outlined)

    fun render(
        drawable: Drawable,
        shape: IconShape = IconShape.System,
        normalize: Boolean = false,
        outlined: Boolean = false,
    ): Bitmap {
        val bitmap = createBitmap(SIZE, SIZE)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, SIZE, SIZE)
        if (drawable !is AdaptiveIconDrawable) {
            drawable.draw(canvas)
            if (shape != IconShape.System && fillsEdges(bitmap)) return mask(bitmap, shape)
            val art = if (normalize) normalizeIcon(bitmap) else bitmap
            if (shape == IconShape.System || outlined) return art
            return fitArtwork(art, shape)
        }
        if (shape == IconShape.System) {
            drawable.draw(canvas)
            return bitmap
        }
        drawable.background?.draw(canvas)
        drawable.foreground?.draw(canvas)
        return mask(bitmap, shape)
    }

    private fun fillsEdges(bitmap: Bitmap): Boolean {
        val end = SIZE - 1
        return listOf(0 to 0, end to 0, 0 to end, end to end).all { (x, y) ->
            Color.alpha(bitmap[x, y]) >= 240
        }
    }

    // Transparent artwork has no silhouette to crop. Fit it inside the selected frame.
    private fun fitArtwork(bitmap: Bitmap, shape: IconShape): Bitmap {
        val result = createBitmap(SIZE, SIZE)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.color = backdrop(bitmap)
        drawShape(canvas, shape, paint)
        val inset = if (shape == IconShape.Circle) 20 else 12
        canvas.drawBitmap(bitmap, null, Rect(inset, inset, SIZE - inset, SIZE - inset), paint)
        return result
    }

    private fun backdrop(bitmap: Bitmap): Int {
        val row = IntArray(SIZE)
        var total = 0L
        var samples = 0
        for (y in 0 until SIZE step 4) {
            bitmap.getPixels(row, 0, SIZE, 0, y, SIZE, 1)
            for (pixel in row) {
                if (Color.alpha(pixel) < 64) continue
                total += Color.red(pixel) + Color.green(pixel) * 2 + Color.blue(pixel)
                samples++
            }
        }
        return if (total > samples * 4L * 150) Color.rgb(51, 51, 51) else Color.rgb(220, 220, 220)
    }

    private fun mask(bitmap: Bitmap, shape: IconShape): Bitmap {
        if (shape == IconShape.Square) return bitmap
        val masked = createBitmap(SIZE, SIZE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        drawShape(Canvas(masked), shape, paint)
        return masked
    }

    private fun drawShape(maskCanvas: Canvas, shape: IconShape, paint: Paint) {
        if (shape == IconShape.Square) {
            maskCanvas.drawPaint(paint)
            return
        }
        if (shape == IconShape.Squircle) {
            maskCanvas.drawPath(squirclePath(SIZE.toFloat()), paint)
        } else if (shape == IconShape.Circle) {
            val radius = SIZE / 2f
            maskCanvas.drawCircle(radius, radius, radius, paint)
        } else {
            val edge = SIZE.toFloat()
            maskCanvas.drawRoundRect(0f, 0f, edge, edge, CORNER_RADIUS, CORNER_RADIUS, paint)
        }
    }
}

// Four identical cubic segments with a longer tangent than a circle.
internal fun squirclePath(edge: Float): Path = Path().apply {
    val mid = edge / 2
    val near = edge * .06f
    val far = edge - near
    moveTo(mid, 0f)
    cubicTo(far, 0f, edge, near, edge, mid)
    cubicTo(edge, far, far, edge, mid, edge)
    cubicTo(near, edge, 0f, far, 0f, mid)
    cubicTo(0f, near, near, 0f, mid, 0f)
    close()
}
