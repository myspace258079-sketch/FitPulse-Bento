package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.WorkoutUiState
import com.fitpulse.bento.ui.components.BentoCard
import com.fitpulse.bento.ui.theme.Border
import com.fitpulse.bento.ui.theme.Cyan
import com.fitpulse.bento.ui.theme.Lime
import com.fitpulse.bento.data.local.mondayToSaturdaySeeds

@Composable
fun AnalyticsScreen(state: WorkoutUiState) {
    val volumeByDay = state.workouts.take(7).reversed().map { workout ->
        val exerciseIds = state.workoutExercises.filter { it.workoutId == workout.id }.map { it.id }.toSet()
        state.sets.filter { it.workoutExerciseId in exerciseIds }.sumOf { it.weightKg * it.reps }
    }
    val bestSet = state.sets.maxByOrNull { it.weightKg * (1 + it.reps / 30.0) }
    val bestOneRm = bestSet?.let { it.weightKg * (1 + it.reps / 30.0) } ?: 0.0
    val totalVolume = volumeByDay.sum()
    val strengthVolumeByGroup = state.workoutExercises
        .filter { exercise -> state.workouts.take(7).any { it.id == exercise.workoutId } }
        .flatMap { exercise ->
            val seed = mondayToSaturdaySeeds.firstOrNull { it.name == exercise.exerciseName }
            val group = when (seed?.muscle) {
                "Chest", "Back", "Arms", "Shoulders" -> "Upper body"
                "Quads", "Hamstrings" -> "Lower body"
                "Cardio" -> "Cardio"
                else -> exercise.exerciseName
            }
            state.sets.filter { it.workoutExerciseId == exercise.id }.map { set ->
                group to if (group == "Cardio") set.reps.toDouble() else set.weightKg * set.reps
            }
        }.groupBy({ it.first }, { it.second })
        .mapValues { (_, volumes) -> volumes.sum() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Progress, in focus.", style = MaterialTheme.typography.headlineMedium)
        Text("TRAINING SIGNALS · प्रगती", color = MaterialTheme.colorScheme.onSurfaceVariant)
        BentoCard {
            Text("ESTIMATED 1RM", color = Cyan, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text(if (bestOneRm > 0) "%.1f kg".format(bestOneRm) else "—", style = MaterialTheme.typography.headlineLarge)
            Text(
                bestSet?.let { "Based on your best saved set · ${it.weightKg} kg × ${it.reps}" } ?: "Log a working set to start your PR timeline.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        BentoCard {
            Text("WEEKLY VOLUME", color = Lime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Text("%,.0f kg·reps".format(totalVolume), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            VolumeChart(volumeByDay)
            Text("Last ${volumeByDay.size} sessions · working weight × reps", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BentoCard {
            Text("MUSCLE BALANCE", color = Cyan, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            val muscles = listOf("Upper body", "Lower body", "Cardio")
            val maxMuscleVolume = (muscles.maxOfOrNull { strengthVolumeByGroup[it] ?: 0.0 } ?: 0.0).coerceAtLeast(1.0)
            muscles.forEachIndexed { index, muscle ->
                val value = strengthVolumeByGroup[muscle] ?: 0.0
                val ratio = (value / maxMuscleVolume).toFloat().coerceIn(0f, 1f)
                Text(muscle, style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (index == 1) Cyan else Lime,
                    trackColor = Border
                )
                Text(
                    if (muscle == "Cardio") "%.0f min".format(value) else "%,.0f kg·reps".format(value),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        BentoCard {
            Text("SESSION HISTORY", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            if (state.workouts.isEmpty()) Text("Your completed workouts will appear here.")
            state.workouts.take(5).forEach {
                Text("${it.title} · ${if (it.finishedAt == null) "in progress" else "saved offline"}")
                Text(java.text.SimpleDateFormat("EEE, d MMM · HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it.startedAt)), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun VolumeChart(values: List<Double>) {
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
        drawLine(Border, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), strokeWidth = 1.dp.toPx())
        val gap = size.width / (values.size.coerceAtLeast(1) * 2 - 1)
        values.forEachIndexed { index, value ->
            val x = gap * (index * 2)
            val barHeight = (value / max * size.height * 0.9).toFloat()
            drawLine(
                color = if (index == values.lastIndex) Cyan else Lime,
                start = Offset(x, size.height),
                end = Offset(x, size.height - barHeight),
                strokeWidth = 14.dp.toPx()
            )
        }
    }
}
