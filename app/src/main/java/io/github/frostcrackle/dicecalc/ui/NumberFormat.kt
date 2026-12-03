package io.github.frostcrackle.dicecalc.ui

import java.math.BigDecimal
import java.math.RoundingMode

fun formatNumber(value: Double): String {
    if (!value.isFinite()) return value.toString()
    return BigDecimal.valueOf(value)
        .setScale(10, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
}
