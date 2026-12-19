package com.fitpulse.bento.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlateCalculatorTest {
    @Test
    fun calculatesMetricPlatesForEachSide() {
        val result = PlateCalculator.breakdown(
            targetWeight = 100.0,
            barWeight = 20.0,
            availablePlates = listOf(25.0, 20.0, 10.0, 5.0, 2.5)
        )!!

        assertEquals(100.0, result.loadedWeight, 0.0001)
        assertEquals(listOf(PlateCount(25.0, 1), PlateCount(10.0, 1), PlateCount(5.0, 1)), result.platesPerSide)
    }

    @Test
    fun supportsPoundBarsAndCalculatesExactAvailableLoad() {
        val result = PlateCalculator.breakdown(
            targetWeight = 145.0,
            barWeight = 45.0,
            availablePlates = listOf(45.0, 25.0, 10.0, 5.0)
        )!!

        assertEquals(145.0, result.loadedWeight, 0.0001)
        assertEquals(listOf(PlateCount(45.0, 1), PlateCount(5.0, 1)), result.platesPerSide)
    }

    @Test
    fun rejectsInvalidTargetsAndPlateSizes() {
        assertNull(PlateCalculator.breakdown(15.0, 20.0, listOf(5.0)))
        assertNull(PlateCalculator.breakdown(Double.NaN, 20.0, listOf(5.0)))
        assertNull(PlateCalculator.breakdown(60.0, 20.0, listOf(0.0)))
        assertNull(PlateCalculator.breakdown(60.0, 20.0, listOf(Double.POSITIVE_INFINITY)))
        assertNull(PlateCalculator.breakdown(60.0, Double.NEGATIVE_INFINITY, listOf(5.0)))
    }

    @Test
    fun fractionalTargetsReportTheNearestPlateLoadWithoutOverloading() {
        val result = PlateCalculator.breakdown(
            targetWeight = 100.01,
            barWeight = 20.0,
            availablePlates = listOf(25.0, 10.0, 5.0, 2.5, 1.0)
        )!!

        assertEquals(100.0, result.loadedWeight, 0.0001)
        assertEquals(100.01, result.targetWeight, 0.0001)
    }
}
