package dev.twotechy.inknest.ui.components

import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import dev.twotechy.inknest.model.IconShape
import dev.twotechy.inknest.platform.icons.squirclePath
import dev.twotechy.inknest.ui.theme.InkAppGridTokens

private val systemMask = GenericShape { size, _ ->
    val drawable = AdaptiveIconDrawable(ColorDrawable(), ColorDrawable())
    drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
    addPath(drawable.iconMask.asComposePath())
}

private val squircle = GenericShape { size, _ ->
    addPath(squirclePath(size.minDimension).asComposePath())
}

internal fun iconContainerShape(shape: IconShape): Shape = when (shape) {
    IconShape.System -> systemMask
    IconShape.Circle -> CircleShape
    IconShape.Square -> RectangleShape
    IconShape.RoundedSquare -> RoundedCornerShape(InkAppGridTokens.ROUNDED_PERCENT)
    IconShape.Squircle -> squircle
}
