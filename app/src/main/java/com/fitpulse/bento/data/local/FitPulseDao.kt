package com.fitpulse.bento.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FitPulseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivity(activity: DailyActivityEntity)

    @Query("SELECT * FROM daily_activity WHERE day = :day LIMIT 1")
    suspend fun activityForDay(day: String): DailyActivityEntity?

    @Query("SELECT * FROM daily_activity ORDER BY day DESC LIMIT 7")
    fun recentActivity(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity ORDER BY day DESC")
    fun allActivity(): Flow<List<DailyActivityEntity>>

    @Query("UPDATE daily_activity SET waterMl = waterMl + :amount WHERE day = :day")
    suspend fun addWater(day: String, amount: Int)

    @Query("UPDATE daily_activity SET steps = :steps, activeCalories = :calories, source = :source WHERE day = :day")
    suspend fun updateHealth(day: String, steps: Long, calories: Double, source: String)

    @Query("SELECT * FROM workouts ORDER BY startedAt DESC")
    fun workouts(): Flow<List<WorkoutEntity>>

    @Insert
    suspend fun addWorkout(workout: WorkoutEntity): Long

    @Query("UPDATE workouts SET finishedAt = :finishedAt, notes = :notes WHERE id = :id")
    suspend fun finishWorkout(id: Long, finishedAt: Long, notes: String)

    @Query("UPDATE workouts SET notes = :notes WHERE id = :id AND finishedAt IS NULL")
    suspend fun updateWorkoutNotes(id: Long, notes: String)

    @Insert
    suspend fun addWorkoutExercise(exercise: WorkoutExerciseEntity): Long

    @Query("UPDATE workout_exercises SET exerciseName = :name WHERE id = :id")
    suspend fun renameWorkoutExercise(id: Long, name: String)

    @Insert
    suspend fun addSet(set: SetEntryEntity): Long

    @Query("SELECT * FROM set_entries ORDER BY id DESC")
    fun allSets(): Flow<List<SetEntryEntity>>

    @Query("SELECT * FROM workout_exercises ORDER BY id")
    fun allWorkoutExercises(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY orderIndex")
    suspend fun workoutExercisesFor(workoutId: Long): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM body_metrics ORDER BY recordedAt DESC LIMIT 1")
    suspend fun latestBodyMetric(): BodyMetricEntity?

    @Query("SELECT * FROM body_metrics ORDER BY recordedAt DESC")
    fun allBodyMetrics(): Flow<List<BodyMetricEntity>>

    @Insert
    suspend fun addBodyMetric(metric: BodyMetricEntity)

    @Insert
    suspend fun addRoutineTemplate(template: RoutineTemplateEntity): Long

    @Query("SELECT * FROM routine_templates ORDER BY createdAt DESC")
    fun routineTemplates(): Flow<List<RoutineTemplateEntity>>

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun workout(id: Long): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeWorkout(): WorkoutEntity?

    @Query("SELECT COUNT(*) FROM set_entries WHERE workoutExerciseId = :exerciseId")
    suspend fun setCountForExercise(exerciseId: Long): Int

    @Query("SELECT COUNT(*) FROM workouts")
    suspend fun workoutCount(): Int

    @Transaction
    suspend fun createWorkout(title: String, names: List<String>): Long {
        val workoutId = addWorkout(WorkoutEntity(startedAt = System.currentTimeMillis(), title = title))
        names.forEachIndexed { index, name ->
            addWorkoutExercise(WorkoutExerciseEntity(workoutId = workoutId, exerciseName = name, orderIndex = index))
        }
        return workoutId
    }
}
