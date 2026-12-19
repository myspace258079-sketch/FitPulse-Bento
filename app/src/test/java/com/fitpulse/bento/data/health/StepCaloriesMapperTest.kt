package com.fitpulse.bento.data.health

import org.junit.Assert.assertEquals
import org.junit.Test

class StepCaloriesMapperTest {
    @Test
    fun estimatesCaloriesUsingTheBaseStepsFormula() {
        assertEquals(200, StepCaloriesMapper.estimateActiveCalories(5_000, 70.0, 170.0))
    }

    @Test
    fun adjustsFallbackForBodyMetrics() {
        assertEquals(484, StepCaloriesMapper.estimateActiveCalories(10_000, 80.0, 180.0))
    }

    @Test
    fun clampsNegativeStepsToZero() {
        assertEquals(0, StepCaloriesMapper.estimateActiveCalories(-50, 70.0, 170.0))
    }
}
