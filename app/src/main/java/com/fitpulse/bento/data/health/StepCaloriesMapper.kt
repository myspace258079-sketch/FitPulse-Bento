package com.fitpulse.bento.data.health

import kotlin.math.roundToInt

object StepCaloriesMapper {
    fun estimateActiveCalories(steps: Long, weightKg: Double, heightCm: Double): Int {
        val normalizedBodyFactor = (weightKg / 70.0 * heightCm / 170.0).coerceIn(0.55, 1.8)
        return (steps.coerceAtLeast(0) * 0.04 * normalizedBodyFactor).roundToInt()
    }
}
