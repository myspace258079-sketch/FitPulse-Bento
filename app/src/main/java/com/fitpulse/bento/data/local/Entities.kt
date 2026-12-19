package com.fitpulse.bento.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val notes: String = "",
    val title: String = "Strength session"
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [ForeignKey(
        entity = WorkoutEntity::class,
        parentColumns = ["id"],
        childColumns = ["workoutId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("workoutId")]
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseName: String,
    val orderIndex: Int
)

@Entity(
    tableName = "set_entries",
    foreignKeys = [ForeignKey(
        entity = WorkoutExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["workoutExerciseId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("workoutExerciseId")]
)
data class SetEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutExerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val tag: String = "Normal",
    val completedAt: Long? = null
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val day: String,
    val steps: Long = 0,
    val activeCalories: Double = 0.0,
    val waterMl: Int = 0,
    val source: String = "local"
)

@Entity(tableName = "body_metrics")
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordedAt: Long,
    val weightKg: Double,
    val heightCm: Double
)

@Entity(tableName = "routine_templates")
data class RoutineTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceDay: String,
    val exerciseNames: String,
    val createdAt: Long
) {
    fun exerciseNameList(): List<String> = exerciseNames.split(EXERCISE_NAME_SEPARATOR).filter { it.isNotBlank() }

    companion object {
        const val EXERCISE_NAME_SEPARATOR = "\u001F"
    }
}

data class ExerciseSeed(
    val name: String,
    val muscle: String,
    val equipment: String,
    val days: String,
    val previousKg: Double,
    val previousReps: Int,
    val cardio: Boolean = false
)
