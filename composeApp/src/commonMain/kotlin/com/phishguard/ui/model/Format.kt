package com.phishguard.ui.model

import kotlin.math.roundToLong

/** One rounding rule for every percentage on screen: standard half-up to one decimal (2 of 7 = 28.6%). */
object Format {
    fun oneDecimal(value: Double): String {
        val tenths = (value * 10).roundToLong()
        val whole = tenths / 10
        val frac = kotlin.math.abs(tenths % 10)
        return "$whole.$frac"
    }

    fun percent(value: Double): String = "${oneDecimal(value)}%"
}
