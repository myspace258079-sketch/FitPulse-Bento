package com.fitpulse.bento.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.fitpulse.bento.data.format.BackupActivity
import com.fitpulse.bento.data.format.BackupBodyMetric
import com.fitpulse.bento.data.format.BackupExercise
import com.fitpulse.bento.data.format.BackupSet
import com.fitpulse.bento.data.format.BackupWorkout
import com.fitpulse.bento.data.format.WorkoutBackup
import com.fitpulse.bento.data.format.WorkoutBackupCodec
import com.fitpulse.bento.data.local.FitPulseDao
import kotlinx.coroutines.flow.first
import java.io.File

object ExportManager {
    suspend fun share(context: Context, dao: FitPulseDao, format: String) {
        val workouts = dao.workouts().first()
        val exercises = dao.allWorkoutExercises().first()
        val sets = dao.allSets().first()
        val activities = dao.allActivity().first()
        val bodyMetrics = dao.allBodyMetrics().first()
        val backup = WorkoutBackup(
            workouts = workouts.map { workout ->
                BackupWorkout(
                    id = workout.id,
                    title = workout.title,
                    startedAt = workout.startedAt,
                    finishedAt = workout.finishedAt,
                    notes = workout.notes,
                    exercises = exercises.filter { it.workoutId == workout.id }.map { exercise ->
                        BackupExercise(
                            name = exercise.exerciseName,
                            sets = sets.filter { it.workoutExerciseId == exercise.id }.map { set ->
                                BackupSet(set.setNumber, set.weightKg, set.reps, set.tag)
                            }
                        )
                    }
                )
            },
            dailyActivity = activities.map {
                BackupActivity(it.day, it.steps, it.activeCalories, it.waterMl, it.source)
            },
            bodyMetrics = bodyMetrics.map {
                BackupBodyMetric(it.recordedAt, it.weightKg, it.heightCm)
            }
        )
        val content = if (format == "CSV") WorkoutBackupCodec.toCsv(backup) else WorkoutBackupCodec.toJson(backup)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "fitpulse-export.${format.lowercase()}")
        file.writeText(content)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (format == "CSV") "text/csv" else "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export FitPulse data").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

}
