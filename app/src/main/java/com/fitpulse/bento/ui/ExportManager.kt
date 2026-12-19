package com.fitpulse.bento.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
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
        val content = if (format == "CSV") {
            buildString {
                appendLine("workout_id,started_at,exercise,set,weight_kg,reps,tag")
                sets.forEach { set ->
                    val exercise = exercises.firstOrNull { it.id == set.workoutExerciseId }
                    val workout = workouts.firstOrNull { it.id == exercise?.workoutId }
                    appendLine("${exercise?.workoutId ?: ""},${workout?.startedAt ?: ""},\"${exercise?.exerciseName.orEmpty()}\",${set.setNumber},${set.weightKg},${set.reps},${set.tag}")
                }
            }
        } else {
            buildString {
                appendLine("{")
                appendLine("  \"workouts\": [")
                workouts.forEachIndexed { index, workout ->
                    append("    {\"id\":${workout.id},\"title\":\"${escapeJson(workout.title)}\",\"startedAt\":${workout.startedAt},\"finishedAt\":${workout.finishedAt ?: "null"},\"notes\":\"${escapeJson(workout.notes)}\",\"exercises\":[")
                    val workoutExercises = exercises.filter { it.workoutId == workout.id }
                    workoutExercises.forEachIndexed { exerciseIndex, exercise ->
                        if (exerciseIndex > 0) append(',')
                        append("{\"name\":\"${escapeJson(exercise.exerciseName)}\",\"sets\":[")
                        sets.filter { it.workoutExerciseId == exercise.id }.forEachIndexed { setIndex, set ->
                            if (setIndex > 0) append(',')
                            append("{\"number\":${set.setNumber},\"weightKg\":${set.weightKg},\"reps\":${set.reps},\"tag\":\"${escapeJson(set.tag)}\"}")
                        }
                        append("]}")
                    }
                    append("]}")
                    if (index != workouts.lastIndex) append(',')
                    appendLine()
                }
                appendLine("  ],")
                appendLine("  \"dailyActivity\": [")
                activities.forEachIndexed { index, activity ->
                    append("    {\"day\":\"${escapeJson(activity.day)}\",\"steps\":${activity.steps},\"activeCalories\":${activity.activeCalories},\"waterMl\":${activity.waterMl},\"source\":\"${escapeJson(activity.source)}\"}")
                    if (index != activities.lastIndex) append(',')
                    appendLine()
                }
                appendLine("  ],")
                appendLine("  \"bodyMetrics\": [")
                bodyMetrics.forEachIndexed { index, metric ->
                    append("    {\"recordedAt\":${metric.recordedAt},\"weightKg\":${metric.weightKg},\"heightCm\":${metric.heightCm}}")
                    if (index != bodyMetrics.lastIndex) append(',')
                    appendLine()
                }
                appendLine("  ]")
                appendLine("}")
            }
        }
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

    private fun escapeJson(value: String) = buildString {
        value.forEach { character ->
            when (character) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (character < ' ') append("\\u%04x".format(character.code)) else append(character)
            }
        }
    }
}
