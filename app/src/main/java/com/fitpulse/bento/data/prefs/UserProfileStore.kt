package com.fitpulse.bento.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.pow

private val Context.userProfileDataStore by preferencesDataStore(name = "user_profile")

data class UserProfile(
    val name: String = "",
    val heightCm: Double = 170.0,
    val weightKg: Double = 70.0,
    val heightUnit: String = "cm",
    val weightUnit: String = "kg",
    val onboardingComplete: Boolean = false
) {
    val bmi: Double?
        get() = BmiCalculator.calculate(weightKg, heightCm)
}

enum class BmiCategory(val displayName: String) {
    UNDERWEIGHT("Underweight"),
    HEALTHY("Healthy range"),
    OVERWEIGHT("Overweight"),
    OBESE("Obesity")
}

object BmiCalculator {
    fun calculate(weightKg: Double, heightCm: Double): Double? {
        if (!weightKg.isFinite() || !heightCm.isFinite() || weightKg <= 0.0 || heightCm <= 0.0) return null
        val heightMeters = heightCm / 100.0
        return weightKg / heightMeters.pow(2)
    }

    fun category(bmi: Double): BmiCategory {
        require(bmi.isFinite() && bmi > 0.0) { "BMI must be a positive finite number." }
        return when {
            bmi < 18.5 -> BmiCategory.UNDERWEIGHT
            bmi < 25.0 -> BmiCategory.HEALTHY
            bmi < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }
    }
}

class UserProfileStore(context: Context) {
    private val dataStore = context.applicationContext.userProfileDataStore

    val profile: Flow<UserProfile> = dataStore.data.map { preferences ->
        UserProfile(
            name = preferences[Name] ?: "",
            heightCm = (preferences[HeightCm] ?: 170f).toDouble(),
            weightKg = (preferences[WeightKg] ?: 70f).toDouble(),
            heightUnit = preferences[HeightUnit] ?: "cm",
            weightUnit = preferences[WeightUnit] ?: "kg",
            onboardingComplete = preferences[OnboardingComplete] ?: false
        )
    }

    suspend fun save(profile: UserProfile) {
        val trimmedName = profile.name.trim()
        require(trimmedName.isNotEmpty()) { "Name is required." }
        require(profile.heightCm.isFinite() && profile.heightCm in 50.0..280.0) { "Enter a valid height." }
        require(profile.weightKg.isFinite() && profile.weightKg in 20.0..500.0) { "Enter a valid weight." }
        dataStore.edit { preferences ->
            preferences[Name] = trimmedName
            preferences[HeightCm] = profile.heightCm.toFloat()
            preferences[WeightKg] = profile.weightKg.toFloat()
            preferences[HeightUnit] = if (profile.heightUnit == "ft/in") "ft/in" else "cm"
            preferences[WeightUnit] = if (profile.weightUnit == "lbs") "lbs" else "kg"
            preferences[OnboardingComplete] = profile.onboardingComplete
        }
    }

    companion object {
        private val Name = stringPreferencesKey("name")
        private val HeightCm = floatPreferencesKey("height_cm")
        private val WeightKg = floatPreferencesKey("weight_kg")
        private val HeightUnit = stringPreferencesKey("height_unit")
        private val WeightUnit = stringPreferencesKey("weight_unit")
        private val OnboardingComplete = booleanPreferencesKey("onboarding_complete")
    }
}
