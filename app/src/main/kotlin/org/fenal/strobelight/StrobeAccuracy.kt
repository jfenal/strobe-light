package org.fenal.strobelight

import kotlin.math.abs

enum class StrobeAccuracy { GOOD, OK, POOR }

fun strobeAccuracy(targetHz: Double, measuredHz: Double): StrobeAccuracy {
    val diff = abs(measuredHz - targetHz)
    return when {
        diff <= 1.0 -> StrobeAccuracy.GOOD
        diff <= 2.0 -> StrobeAccuracy.OK
        else -> StrobeAccuracy.POOR
    }
}
