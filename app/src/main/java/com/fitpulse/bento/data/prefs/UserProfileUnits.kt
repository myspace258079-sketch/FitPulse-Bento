package com.fitpulse.bento.data.prefs

import kotlin.math.floor

data class FeetAndInches(val feet: Int, val inches: Double)

object UserProfileUnits {
    private const val PoundsPerKilogram = 2.2046226218
    private const val CentimetersPerInch = 2.54

    fun kilogramsToPounds(kilograms: Double): Double {
        require(kilograms.isFinite() && kilograms >= 0.0)
        return kilograms * PoundsPerKilogram
    }

    fun poundsToKilograms(pounds: Double): Double {
        require(pounds.isFinite() && pounds >= 0.0)
        return pounds / PoundsPerKilogram
    }

    fun centimetersToFeetAndInches(centimeters: Double): FeetAndInches {
        require(centimeters.isFinite() && centimeters > 0.0)
        val totalInches = centimeters / CentimetersPerInch
        val feet = floor(totalInches / 12).toInt()
        return FeetAndInches(feet, totalInches - feet * 12)
    }

    fun feetAndInchesToCentimeters(feet: Int, inches: Double): Double {
        require(feet >= 0)
        require(inches.isFinite() && inches in 0.0..<12.0)
        return (feet * 12 + inches) * CentimetersPerInch
    }
}
