package com.fitpulse.bento.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UserProfileUnitsTest {
    @Test
    fun convertsKilogramsAndPoundsWithoutLossAtCommonValues() {
        val pounds = UserProfileUnits.kilogramsToPounds(68.0)
        assertEquals(149.9143, pounds, 0.001)
        assertEquals(68.0, UserProfileUnits.poundsToKilograms(pounds), 0.0001)
        assertEquals(0.0, UserProfileUnits.poundsToKilograms(0.0), 0.0)
    }

    @Test
    fun convertsFeetAndInchesIncludingFractionalInches() {
        val imperial = UserProfileUnits.centimetersToFeetAndInches(170.18)
        assertEquals(5, imperial.feet)
        assertEquals(7.0, imperial.inches, 0.0001)
        assertEquals(170.18, UserProfileUnits.feetAndInchesToCentimeters(5, 7.0), 0.0001)
        assertEquals(0.0, UserProfileUnits.feetAndInchesToCentimeters(0, 0.0), 0.0)
    }

    @Test
    fun rejectsInvalidMeasurements() {
        assertThrows(IllegalArgumentException::class.java) {
            UserProfileUnits.poundsToKilograms(Double.NaN)
        }
        assertThrows(IllegalArgumentException::class.java) {
            UserProfileUnits.feetAndInchesToCentimeters(5, 12.0)
        }
    }
}
