package vn.banphim.nhe

import kotlin.math.roundToInt

internal fun keyHeightPx(slotWidth: Int, density: Float, heightPercent: Int): Int =
    ((slotWidth - 6f * density) * 1.05f * heightPercent.coerceIn(85, 125) / 100f).roundToInt().coerceAtLeast(1)
