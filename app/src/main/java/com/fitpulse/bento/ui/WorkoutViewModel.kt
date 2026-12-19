package com.fitpulse.bento.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitpulse.bento.FitPulseApplication
import com.fitpulse.bento.data.local.DailyActivityEntity
import com.fitpulse.bento.data.local.WorkoutEntity
import com.fitpulse.bento.data.local.SetEntryEntity
import com.fitpulse.bento.data.local.WorkoutExerciseEntity
import com.fitpulse.bento.data.local.RoutineTemplateEntity
import com.fitpulse.bento.data.local.mondayToSaturdaySeeds
import com.fitpulse.bento.data.repository.FitPulseRepository
import com.fitpulse.bento.data.prefs.UserProfile
import com.fitpulse.bento.data.catalog.CatalogSyncStatus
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

enum class HealthConnectionStatus {
    CONNECTED,
    PERMISSION_NEEDED,
    FALLBACK_FORMULA_ACTIVE
}

data class WorkoutUiState(
    val selectedDay: String = "Mon",
    val activity: DailyActivityEntity = DailyActivityEntity(day = ""),
    val exercises: List<WorkoutExerciseUi> = emptyList(),
    val catalogExercises: List<com.fitpulse.bento.data.local.ExerciseSeed> = mondayToSaturdaySeeds,
    val catalogSyncStatus: CatalogSyncStatus = CatalogSyncStatus.CACHED,
    val catalogSyncMessage: String = "Bundled catalog ready.",
    val routineTemplates: List<RoutineTemplateEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val sets: List<SetEntryEntity> = emptyList(),
    val workoutExercises: List<WorkoutExerciseEntity> = emptyList(),
    val activeWorkoutId: Long? = null,
    val notes: String = "",
    val restSeconds: Int = 0,
    val usePounds: Boolean = false,
    val healthStatus: HealthConnectionStatus = HealthConnectionStatus.PERMISSION_NEEDED,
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
        viewModelScope.launch { refreshHealthStatus() }
        viewModelScope.launch {
            repository.dataSyncManager.restoreCachedCatalog()
            repository.dataSyncManager.state.collect { catalogState ->
                _state.value = _state.value.copy(
                    catalogExercises = mergeExerciseCatalog(catalogState.remoteExercises),
                    catalogSyncStatus = catalogState.status,
                    catalogSyncMessage = catalogState.message
                )
            }
        }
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
                resumeRestTimer()
            } else {
                restJob?.cancel()
                getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                    .edit().putBoolean("workout_active", false).remove(REST_END_AT).apply()
                com.fitpulse.bento.workers.RestTimerNotifications.stop(getApplication())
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
        viewModelScope.launch {
            repository.dao.routineTemplates().collect { _state.value = _state.value.copy(routineTemplates = it) }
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

    fun startWorkout(template: RoutineTemplateEntity? = null) {
        if (_state.value.activeWorkoutId != null) return
        val day = _state.value.selectedDay
        val catalog = _state.value.catalogExercises
        val plan = if (template == null) {
            catalog.filter { day in it.days.split(" · ") }
        } else {
            val seedsByName = catalog.associateBy { it.name.lowercase() }
            template.exerciseNameList().mapNotNull { seedsByName[it.lowercase()] }
        }
        if (plan.isEmpty() || (template != null && plan.size != template.exerciseNameList().size)) {
            _state.value = _state.value.copy(errorMessage = "This routine contains exercises not available in the current catalog.")
            return
        }
        viewModelScope.launch {
            try {
                val workoutId = repository.dao.createWorkout(template?.title ?: "$day training", plan.map { it.name })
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
        val seed = _state.value.catalogExercises.firstOrNull { it.name == newName } ?: return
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
        val app = getApplication<FitPulseApplication>()
        val settings = app.getSharedPreferences("fitpulse_settings", 0)
        if (seconds <= 0) {
            settings.edit().remove(REST_END_AT).apply()
            _state.value = _state.value.copy(restSeconds = 0)
            com.fitpulse.bento.workers.RestTimerNotifications.stop(app)
            return
        }
        val endAt = System.currentTimeMillis() + seconds * 1_000L
        settings.edit().putLong(REST_END_AT, endAt).apply()
        _state.value = _state.value.copy(restSeconds = seconds)
        com.fitpulse.bento.workers.RestTimerNotifications.start(app, seconds)
        tickRestTimer(endAt)
    }

    fun addRestTime(seconds: Int) {
        if (seconds > 0) startRestTimer(_state.value.restSeconds + seconds)
    }

    fun finishWorkout() {
        val id = _state.value.activeWorkoutId ?: return
        viewModelScope.launch {
            try {
                notesJob?.cancel()
                repository.dao.finishWorkout(id, System.currentTimeMillis(), _state.value.notes)
                getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                    .edit().putBoolean("workout_active", false).remove(REST_END_AT).apply()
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

    fun duplicateSelectedRoutine() {
        val day = _state.value.selectedDay
        val plan = _state.value.catalogExercises.filter { day in it.days.split(" · ") }
        if (plan.isEmpty()) return
        val copyNumber = _state.value.routineTemplates.count { it.sourceDay == day } + 1
        val template = RoutineTemplateEntity(
            title = "$day split copy $copyNumber",
            sourceDay = day,
            exerciseNames = plan.joinToString(RoutineTemplateEntity.EXERCISE_NAME_SEPARATOR) { it.name },
            createdAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            try {
                repository.dao.addRoutineTemplate(template)
                _state.value = _state.value.copy(errorMessage = null)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not duplicate routine")
            }
        }
    }

    fun requestCatalogSync() {
        repository.dataSyncManager.requestSync()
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

    fun setHealthPermissionResult(connected: Boolean) {
        _state.value = _state.value.copy(
            healthStatus = if (connected) HealthConnectionStatus.CONNECTED
            else HealthConnectionStatus.PERMISSION_NEEDED
        )
    }

    fun syncHealthData() {
        viewModelScope.launch {
            try {
                if (repository.healthConnect.availability() !=
                    androidx.health.connect.client.HealthConnectClient.SDK_AVAILABLE
                ) {
                    repository.useFallbackActivity()
                    _state.value = _state.value.copy(healthStatus = HealthConnectionStatus.FALLBACK_FORMULA_ACTIVE)
                } else {
                    val granted = repository.healthConnect.grantedPermissions()
                    if (repository.healthConnect.permissions.all { it in granted }) {
                        val fallbackUsed = repository.refreshFromHealthConnect()
                        _state.value = _state.value.copy(
                            healthStatus = if (fallbackUsed) HealthConnectionStatus.FALLBACK_FORMULA_ACTIVE
                            else HealthConnectionStatus.CONNECTED
                        )
                    } else {
                        repository.useFallbackActivity()
                        _state.value = _state.value.copy(healthStatus = HealthConnectionStatus.PERMISSION_NEEDED)
                    }
                }
                repository.todayActivity()?.let { _state.value = _state.value.copy(activity = it) }
                _state.value = _state.value.copy(errorMessage = null)
            } catch (error: Exception) {
                _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Health Connect data unavailable")
            }
        }
    }

    private suspend fun refreshHealthStatus() {
        try {
            val status = if (repository.healthConnect.availability() !=
                androidx.health.connect.client.HealthConnectClient.SDK_AVAILABLE
            ) {
                HealthConnectionStatus.FALLBACK_FORMULA_ACTIVE
            } else {
                val granted = repository.healthConnect.grantedPermissions()
                if (repository.healthConnect.permissions.all { it in granted }) {
                    HealthConnectionStatus.CONNECTED
                } else {
                    HealthConnectionStatus.PERMISSION_NEEDED
                }
            }
            _state.value = _state.value.copy(healthStatus = status)
        } catch (error: Exception) {
            _state.value = _state.value.copy(errorMessage = error.localizedMessage ?: "Could not check Health Connect status")
        }
    }

    private fun resumeRestTimer() {
        val settings = getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
        val endAt = settings.getLong(REST_END_AT, 0L)
        val remaining = ((endAt - System.currentTimeMillis() + 999L) / 1_000L).toInt().coerceAtLeast(0)
        if (remaining > 0) {
            _state.value = _state.value.copy(restSeconds = remaining)
            tickRestTimer(endAt)
        } else {
            settings.edit().remove(REST_END_AT).apply()
            com.fitpulse.bento.workers.RestTimerNotifications.stop(getApplication())
        }
    }

    private fun tickRestTimer(endAt: Long) {
        restJob = viewModelScope.launch {
            while (true) {
                val remaining = ((endAt - System.currentTimeMillis() + 999L) / 1_000L).toInt().coerceAtLeast(0)
                _state.value = _state.value.copy(restSeconds = remaining)
                if (remaining == 0) {
                    getApplication<FitPulseApplication>().getSharedPreferences("fitpulse_settings", 0)
                        .edit().remove(REST_END_AT).apply()
                    break
                }
                delay(250)
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun availableExercises() = _state.value.catalogExercises

    private fun mergeExerciseCatalog(remote: List<com.fitpulse.bento.data.local.ExerciseSeed>) =
        (mondayToSaturdaySeeds + remote).associateBy { it.name.lowercase() }.values.toList()

    private companion object {
        const val REST_END_AT = "rest_timer_end_at"
    }
}
