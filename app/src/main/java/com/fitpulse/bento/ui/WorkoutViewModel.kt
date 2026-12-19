package com.fitpulse.bento.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitpulse.bento.FitPulseApplication
import com.fitpulse.bento.data.local.DailyActivityEntity
import com.fitpulse.bento.data.local.WorkoutEntity
import com.fitpulse.bento.data.local.SetEntryEntity
import com.fitpulse.bento.data.local.WorkoutExerciseEntity
import com.fitpulse.bento.data.local.mondayToSaturdaySeeds
import com.fitpulse.bento.data.repository.FitPulseRepository
import com.fitpulse.bento.data.prefs.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WorkoutExerciseUi(
    val id: Long = 0,
    val name: String,
    val muscle: String,
    val equipment: String,
    val days: String,
    val previousKg: Double,
    val previousReps: Int,
    val completedSets: Int = 0,
    val cardio: Boolean = false
)

data class WorkoutUiState(
    val selectedDay: String = "Mon",
    val activity: DailyActivityEntity = DailyActivityEntity(day = ""),
    val exercises: List<WorkoutExerciseUi> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val sets: List<SetEntryEntity> = emptyList(),
    val workoutExercises: List<WorkoutExerciseEntity> = emptyList(),
    val activeWorkoutId: Long? = null,
    val notes: String = "",
    val restSeconds: Int = 0,
    val usePounds: Boolean = false,
    val healthConnected: Boolean = false,
    val bodyWeightKg: Double = 70.0,
    val bodyHeightCm: Double = 170.0,
    val profile: UserProfile = UserProfile(),
    val profileLoaded: Boolean = false,
    val errorMessage: String? = null
)

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: FitPulseRepository = (application as FitPulseApplication).repository
    private val _state = MutableStateFlow(WorkoutUiState())
    val state: StateFlow<WorkoutUiState> = _state.asStateFlow()
    private var restJob: Job? = null
    private var notesJob: Job? = null

    init {
        val (weight, height) = repository.bodyMetrics()
        _state.value = _state.value.copy(bodyWeightKg = weight, bodyHeightCm = height)
        viewModelScope.launch {
            repository.userProfile.collect { profile ->
                _state.value = _state.value.copy(
                    profile = profile,
                    bodyWeightKg = profile.weightKg,
                    bodyHeightCm = profile.heightCm,
                    profileLoaded = true
                )
            }
        }
        viewModelScope.launch {
            repository.ensureToday()
            repository.todayActivity()?.let { _state.value = _state.value.copy(activity = it) }
            val activeWorkout = repository.dao.activeWorkout()
            if (activeWorkout != null) {
                val restoredExercises = repository.dao.workoutExercisesFor(activeWorkout.id).map { record ->
                    val seed = mondayToSaturdaySeeds.firstOrNull { it.name == record.exerciseName }
                    WorkoutExerciseUi(
                        id = record.id,
                        name = record.exerciseName,
                        muscle = seed?.muscle ?: "Strength",
                        equipment = seed?.equipment ?: "Equipment",
                        days = seed?.days.orEmpty(),
                        previousKg = seed?.previousKg ?: 0.0,
                        previousReps = seed?.previousReps ?: 8,
                        completedSets = repository.dao.setCountForExercise(record.id),
                        cardio = seed?.cardio == true
                    )
                }
                getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                    .edit().putBoolean("workout_active", true).apply()
                _state.value = _state.value.copy(
                    activeWorkoutId = activeWorkout.id,
                    notes = activeWorkout.notes,
                    exercises = restoredExercises
                )
            } else {
                getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                    .edit().putBoolean("workout_active", false).apply()
            }
            repository.dao.workouts().collect { list -> _state.value = _state.value.copy(workouts = list) }
        }
        viewModelScope.launch {
            repository.dao.recentActivity().collect { list ->
                list.firstOrNull()?.let { _state.value = _state.value.copy(activity = it) }
            }
        }
        viewModelScope.launch {
            repository.dao.allSets().collect { _state.value = _state.value.copy(sets = it) }
        }
        viewModelScope.launch {
            repository.dao.allWorkoutExercises().collect { _state.value = _state.value.copy(workoutExercises = it) }
        }
    }

    fun selectDay(day: String) {
        _state.value = _state.value.copy(selectedDay = day)
    }

    fun setUnitPounds(pounds: Boolean) {
        _state.value = _state.value.copy(usePounds = pounds)
    }

    fun updateNotes(notes: String) {
        _state.value = _state.value.copy(notes = notes)
        val workoutId = _state.value.activeWorkoutId ?: return
        notesJob?.cancel()
        notesJob = viewModelScope.launch {
            delay(300)
            try {
                repository.dao.updateWorkoutNotes(workoutId, notes)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not save notes")
            }
        }
    }

    fun startWorkout() {
        if (_state.value.activeWorkoutId != null) return
        val day = _state.value.selectedDay
        val plan = repository.exercisesForToday().filter { day in it.days.split(" · ") }
        viewModelScope.launch {
            try {
                val workoutId = repository.dao.createWorkout("$day training", plan.map { it.name })
                val dbExercises = repository.dao.workoutExercisesFor(workoutId)
                val exerciseUi = plan.mapIndexed { index, seed ->
                    WorkoutExerciseUi(
                        id = dbExercises[index].id,
                        name = seed.name,
                        muscle = seed.muscle,
                        equipment = seed.equipment,
                        days = seed.days,
                        previousKg = seed.previousKg,
                        previousReps = seed.previousReps,
                        cardio = seed.cardio
                    )
                }
                getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                    .edit().putBoolean("workout_active", true).apply()
                _state.value = _state.value.copy(activeWorkoutId = workoutId, exercises = exerciseUi, errorMessage = null)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not start workout")
            }
        }
    }

    fun addSet(exerciseId: Long, weight: Double, reps: Int, tag: String) {
        val exercise = _state.value.exercises.firstOrNull { it.id == exerciseId } ?: return
        viewModelScope.launch {
            try {
                repository.addSet(exerciseId, exercise.completedSets + 1, weight, reps, tag)
                _state.value = _state.value.copy(
                    exercises = _state.value.exercises.map {
                        if (it.id == exerciseId) it.copy(completedSets = it.completedSets + 1) else it
                    },
                    errorMessage = null
                )
                if (!exercise.cardio) startRestTimer(90)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not save set")
            }
        }
    }

    fun swapExercise(exerciseId: Long, newName: String) {
        val seed = mondayToSaturdaySeeds.firstOrNull { it.name == newName } ?: return
        viewModelScope.launch {
            try {
                repository.dao.renameWorkoutExercise(exerciseId, newName)
                _state.value = _state.value.copy(
                    exercises = _state.value.exercises.map {
                        if (it.id == exerciseId) it.copy(
                            name = seed.name,
                            muscle = seed.muscle,
                            equipment = seed.equipment,
                            previousKg = seed.previousKg,
                            previousReps = seed.previousReps,
                            cardio = seed.cardio
                        ) else it
                    },
                    errorMessage = null
                )
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not swap exercise")
            }
        }
    }

    fun startRestTimer(seconds: Int) {
        restJob?.cancel()
        _state.value = _state.value.copy(restSeconds = seconds)
        val app = getApplication<FitPulseApplication>()
        if (seconds > 0) com.fitpulse.bento.workers.RestTimerNotifications.start(app, seconds)
        else com.fitpulse.bento.workers.RestTimerNotifications.stop(app)
        restJob = viewModelScope.launch {
            while (_state.value.restSeconds > 0) {
                delay(1_000)
                _state.value = _state.value.copy(restSeconds = (_state.value.restSeconds - 1).coerceAtLeast(0))
            }
        }
    }

    fun addRestTime(seconds: Int) {
        startRestTimer(_state.value.restSeconds + seconds)
    }

    fun finishWorkout() {
        val id = _state.value.activeWorkoutId ?: return
        viewModelScope.launch {
            try {
                notesJob?.cancel()
                repository.dao.finishWorkout(id, System.currentTimeMillis(), _state.value.notes)
                getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                    .edit().putBoolean("workout_active", false).apply()
                restJob?.cancel()
                com.fitpulse.bento.workers.RestTimerNotifications.stop(getApplication())
                _state.value = _state.value.copy(activeWorkoutId = null, restSeconds = 0, exercises = emptyList(), notes = "")
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not finish workout")
            }
        }
    }

    fun addWater(ml: Int) {
        viewModelScope.launch {
            try {
                repository.addWater(ml)
                repository.todayActivity()?.let { _state.value = _state.value.copy(activity = it) }
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not save water")
            }
        }
    }

    fun saveBodyMetrics(weight: Double, height: Double) {
        viewModelScope.launch {
            try {
                repository.saveBodyMetrics(weight, height)
                _state.value = _state.value.copy(bodyWeightKg = weight, bodyHeightCm = height)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not save metrics")
            }
        }
    }

    fun saveProfile(profile: UserProfile, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.saveUserProfile(profile.copy(name = profile.name.trim(), onboardingComplete = true))
                _state.value = _state.value.copy(
                    profile = profile.copy(name = profile.name.trim(), onboardingComplete = true),
                    bodyWeightKg = profile.weightKg,
                    bodyHeightCm = profile.heightCm,
                    errorMessage = null
                )
                onSaved()
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not save profile")
            }
        }
    }

    fun setHealthConnected(connected: Boolean) {
        _state.value = _state.value.copy(healthConnected = connected)
    }

    fun syncHealthData() {
        viewModelScope.launch {
            try {
                val granted = repository.healthConnect.grantedPermissions()
                if (repository.healthConnect.permissions.all { it in granted }) {
                    repository.refreshFromHealthConnect()
                } else {
                    repository.useFallbackActivity()
                }
                repository.todayActivity()?.let { _state.value = _state.value.copy(activity = it) }
                _state.value = _state.value.copy(errorMessage = null)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Health Connect data unavailable")
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun availableExercises() = mondayToSaturdaySeeds
}
