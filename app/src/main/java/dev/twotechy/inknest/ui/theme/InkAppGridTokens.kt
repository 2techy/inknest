package dev.twotechy.inknest.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.twotechy.inknest.model.AppAppearance

internal object InkAppGridTokens {
    const val HOME_MAX_COLUMNS = 4
    val minCellWidth = 84.dp
    val horizontalGap = InkSpacing.md
    val verticalGap = InkSpacing.md
    val cellPadding = InkSpacing.xs
    val iconFrame = 48.dp
    val iconSize = 36.dp
    val listIconFrame = 40.dp
    val listIconSize = 28.dp
    val pinIconSize = InkSpacing.lg
    val iconLabelGap = InkSpacing.sm

    val badgeSize = 9.dp
    val stroke = InkBorder.thin
    const val ART_FRACTION = .79f
    const val ROUNDED_PERCENT = 20

    fun frame(appearance: AppAppearance) = iconFrame * (appearance.sizePercent / 100f)

    fun appsWidth(windowWidth: Dp, fontScale: Float): Dp {
        val rail = if (windowWidth >= InkLayoutTokens.railBreakpoint) {
            (InkNavigationTokens.railWidth * fontScale).coerceIn(
                InkNavigationTokens.railMinWidth,
                InkNavigationTokens.railMaxWidth,
            ) + InkBorder.thin
        } else {
            0.dp
        }
        val content = (windowWidth - rail).coerceAtMost(InkLayoutTokens.maxContentWidth)
        val gutter = when {
            content < InkLayoutTokens.narrowBreakpoint -> InkLayoutTokens.narrowGutter
            content < InkLayoutTokens.railBreakpoint -> InkLayoutTokens.compactGutter
            else -> InkLayoutTokens.expandedGutter
        }
        return content - gutter * 2
    }

    fun columnsFor(
        availableWidth: Dp,
        fontScale: Float,
        appearance: AppAppearance = AppAppearance(),
    ): Int {
        val auto = appearance.columns == 0
        val labelScale = fontScale.coerceAtLeast(1f) * appearance.labelSize / 100f
        val labelWidth = if (appearance.showLabels) 60.dp * labelScale else 0.dp
        val gap = appearance.horizontalGap.dp
        val cell = maxOf(
            InkHeaderTokens.touchTarget,
            labelWidth,
            frame(appearance) + badgeSize * 2,
            if (auto) minCellWidth else 0.dp,
        )
        val capacity = ((availableWidth + gap) / (cell + gap)).toInt().coerceAtLeast(1)
        return minOf(if (auto) 8 else appearance.columns, capacity)
    }
}
