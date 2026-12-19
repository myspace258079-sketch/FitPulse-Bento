package com.fitpulse.bento.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BmiCalculatorTest {
    @Test
    fun calculatesBmiFromKilogramsAndCentimeters() {
        assertEquals(22.9, BmiCalculator.calculate(70.0, 175.0)!!, 0.1)
    }

    @Test
    fun classifiesBmiAtCategoryBoundaries() {
        assertEquals(BmiCategory.UNDERWEIGHT, BmiCalculator.category(18.49))
        assertEquals(BmiCategory.HEALTHY, BmiCalculator.category(18.5))
        assertEquals(BmiCategory.HEALTHY, BmiCalculator.category(24.99))
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.category(25.0))
        assertEquals(BmiCategory.OVERWEIGHT, BmiCalculator.category(29.99))
        assertEquals(BmiCategory.OBESE, BmiCalculator.category(30.0))
    }

    @Test
    fun invalidMeasurementsDoNotProduceBmi() {
        assertNull(BmiCalculator.calculate(70.0, 0.0))
        assertNull(BmiCalculator.calculate(Double.NaN, 170.0))
    }
}
