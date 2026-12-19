package com.fitpulse.bento.ui

import kotlin.math.floor

data class PlateCount(val weight: Double, val countPerSide: Int)

data class PlateBreakdown(
    val targetWeight: Double,
    val barWeight: Double,
    val platesPerSide: List<PlateCount>
) {
    val loadedWeight: Double
        get() = barWeight + platesPerSide.sumOf { it.weight * it.countPerSide * 2 }
}

object PlateCalculator {
    fun breakdown(
        targetWeight: Double,
        barWeight: Double,
        availablePlates: List<Double>
    ): PlateBreakdown? {
        if (!targetWeight.isFinite() || !barWeight.isFinite() || targetWeight < barWeight || barWeight <= 0.0) {
            return null
        }
        if (availablePlates.isEmpty() || availablePlates.any { !it.isFinite() || it <= 0.0 }) return null

        var remainingPerSide = (targetWeight - barWeight) / 2.0
        val counts = availablePlates.distinct().sortedDescending().mapNotNull { plate ->
            val count = floor((remainingPerSide + 1e-9) / plate).toInt()
            if (count > 0) {
                remainingPerSide -= count * plate
                PlateCount(plate, count)
            } else {
                null
            }
        }
        return PlateBreakdown(targetWeight, barWeight, counts)
    }
}
