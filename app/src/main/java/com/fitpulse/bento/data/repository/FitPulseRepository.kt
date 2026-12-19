package com.fitpulse.bento.data.repository

import android.content.Context
import com.fitpulse.bento.data.local.DailyActivityEntity
import com.fitpulse.bento.data.local.BodyMetricEntity
import com.fitpulse.bento.data.local.FitPulseDatabase
import com.fitpulse.bento.data.local.FitPulseDao
import com.fitpulse.bento.data.local.SetEntryEntity
import com.fitpulse.bento.data.local.mondayToSaturdaySeeds
import com.fitpulse.bento.data.health.HealthConnectManager
import com.fitpulse.bento.data.health.StepCaloriesMapper
import com.fitpulse.bento.data.catalog.DataSyncManager
import com.fitpulse.bento.data.prefs.UserProfile
import com.fitpulse.bento.data.prefs.UserProfileStore
import java.time.LocalDate

class FitPulseRepository(
    context: Context,
    database: FitPulseDatabase,
    private val userProfileStore: UserProfileStore
) {
    val dao: FitPulseDao = database.dao()
    val healthConnect = HealthConnectManager(context)
    val dataSyncManager = DataSyncManager(context)
    private val preferences = context.getSharedPreferences("fitpulse_settings", Context.MODE_PRIVATE)

    fun todayKey(): String = LocalDate.now().toString()

    val userProfile = userProfileStore.profile

    suspend fun saveUserProfile(profile: UserProfile) {
        dao.addBodyMetric(
            BodyMetricEntity(
                recordedAt = System.currentTimeMillis(),
                weightKg = profile.weightKg,
                heightCm = profile.heightCm
            )
        )
        preferences.edit().putFloat("weight_kg", profile.weightKg.toFloat())
            .putFloat("height_cm", profile.heightCm.toFloat()).apply()
        userProfileStore.save(profile.copy(name = profile.name.trim()))
    }

    suspend fun ensureToday() {
        dao.insertActivity(DailyActivityEntity(day = todayKey()))
    }

    suspend fun todayActivity(): DailyActivityEntity? = dao.activityForDay(todayKey())

    suspend fun addWater(ml: Int) {
        ensureToday()
        dao.addWater(todayKey(), ml)
    }

    suspend fun refreshFromHealthConnect(): Boolean {
        val health = healthConnect.readToday()
        dao.insertActivity(DailyActivityEntity(day = todayKey()))
        val calories = if (health.hasActiveCaloriesRecords) {
            health.activeCalories
        } else {
            val (weight, height) = bodyMetrics()
            StepCaloriesMapper.estimateActiveCalories(health.steps, weight, height).toDouble()
        }
        val source = if (health.hasActiveCaloriesRecords) "Health Connect" else "Estimated"
        dao.updateHealth(todayKey(), health.steps, calories, source)
        return !health.hasActiveCaloriesRecords
    }

    suspend fun useFallbackActivity() {
        val activity = todayActivity() ?: DailyActivityEntity(day = todayKey())
        dao.insertActivity(activity)
        val weight = preferences.getFloat("weight_kg", 70f).toDouble()
        val height = preferences.getFloat("height_cm", 170f).toDouble()
        dao.updateHealth(
            todayKey(),
            activity.steps,
            StepCaloriesMapper.estimateActiveCalories(activity.steps, weight, height).toDouble(),
            "Estimated"
        )
    }

    suspend fun addSet(
        workoutExerciseId: Long,
        setNumber: Int,
        weightKg: Double,
        reps: Int,
        tag: String
    ) {
        dao.addSet(
            SetEntryEntity(
                workoutExerciseId = workoutExerciseId,
                setNumber = setNumber,
                weightKg = weightKg,
                reps = reps,
                tag = tag,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveBodyMetrics(weightKg: Double, heightCm: Double) {
        preferences.edit().putFloat("weight_kg", weightKg.toFloat()).putFloat("height_cm", heightCm.toFloat()).apply()
        dao.addBodyMetric(BodyMetricEntity(recordedAt = System.currentTimeMillis(), weightKg = weightKg, heightCm = heightCm))
    }

    fun bodyMetrics(): Pair<Double, Double> =
        preferences.getFloat("weight_kg", 70f).toDouble() to preferences.getFloat("height_cm", 170f).toDouble()

    fun exercisesForToday() = mondayToSaturdaySeeds
}
