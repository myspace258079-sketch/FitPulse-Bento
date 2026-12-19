package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.WorkoutUiState
import com.fitpulse.bento.ui.components.BentoCard
import com.fitpulse.bento.ui.components.RestTimerHUD
import com.fitpulse.bento.ui.components.PlateCalculatorSheet
import com.fitpulse.bento.ui.components.SetRow
import com.fitpulse.bento.ui.theme.Lime
import com.fitpulse.bento.data.local.ExerciseSeed
import kotlinx.coroutines.delay

@Composable
fun ActiveWorkoutScreen(
    state: WorkoutUiState,
    availableExercises: List<ExerciseSeed>,
    onStart: () -> Unit,
    onSet: (Long, Double, Int, String) -> Unit,
    onSwap: (Long, String) -> Unit,
    onNotes: (String) -> Unit,
    onAddRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onFinish: () -> Unit,
    onUnitChange: (Boolean) -> Unit
) {
    var menuExercise by remember { mutableStateOf<Long?>(null) }
    var plateCalculatorOpen by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(if (state.activeWorkoutId == null) "Ready when you are." else "Stay in your flow.", style = MaterialTheme.typography.headlineMedium)
        Text("ACTIVE SESSION · चालू व्यायाम", color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.TextButton(onClick = { plateCalculatorOpen = true }) { Text("Plate calculator · kg / lbs") }
        if (state.activeWorkoutId == null) {
            BentoCard {
                Text("Your ${state.selectedDay} plan is ready.", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Your last working weights are pre-filled. Sets are saved on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                    Text("START ${state.selectedDay.uppercase()} SESSION", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("WORKING SETS", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                androidx.compose.material3.FilterChip(
                    selected = state.usePounds,
                    onClick = { onUnitChange(!state.usePounds) },
                    label = { Text(if (state.usePounds) "lbs" else "kg") }
                )
            }
            if (state.restSeconds > 0) {
                RestTimerHUD(state.restSeconds, { onAddRest(30) }, onSkipRest)
            }
            state.exercises.forEach { exercise ->
                BentoCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                            Text("${exercise.muscle} · ${exercise.equipment} · ${exercise.completedSets} logged", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.foundation.layout.Box {
                            androidx.compose.material3.TextButton(onClick = { menuExercise = exercise.id }) { Text("Swap") }
                            DropdownMenu(expanded = menuExercise == exercise.id, onDismissRequest = { menuExercise = null }) {
                                availableExercises.filter { it.name != exercise.name && it.cardio == exercise.cardio }.forEach { replacement ->
                                    DropdownMenuItem(text = { Text(replacement.name) }, onClick = { onSwap(exercise.id, replacement.name); menuExercise = null })
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (exercise.cardio) {
                        CardioLogger(
                            onLog = { minutes, interval -> onSet(exercise.id, 0.0, minutes, if (interval) "Interval" else "Duration") }
                        )
                    } else {
                        repeat(3) { setIndex ->
                            SetRow(
                                setNumber = setIndex + 1,
                                previousKg = exercise.previousKg,
                                previousReps = exercise.previousReps,
                                usePounds = state.usePounds,
                                onComplete = { kg, reps, tag -> onSet(exercise.id, kg, reps, tag) }
                            )
                            if (setIndex < 2) Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
            BentoCard {
                Text("SESSION NOTES · नोंदी", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = onNotes,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Energy, form cues, anything to remember…") },
                    minLines = 2
                )
            }
            val completedSets = state.exercises.sumOf { it.completedSets }
            val plannedSets = state.exercises.fold(0) { total, exercise ->
                total + if (exercise.cardio) 1 else 3
            }
            BentoCard {
                Text("WORKOUT SUMMARY", color = Lime, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Text("$completedSets / $plannedSets sets completed", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${state.exercises.count { it.completedSets > 0 }} / ${state.exercises.size} movements started",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                Text("FINISH WORKOUT", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        if (plateCalculatorOpen) {
            PlateCalculatorSheet(
                usePounds = state.usePounds,
                onUnitChange = onUnitChange,
                onDismiss = { plateCalculatorOpen = false }
            )
        }
    }
}

@Composable
private fun CardioLogger(onLog: (Int, Boolean) -> Unit) {
    var minutes by remember { mutableStateOf("20") }
    var interval by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(running) {
        while (running) {
            delay(1_000)
            elapsed++
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("DURATION / INTERVAL · अवधि", color = MaterialTheme.colorScheme.secondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = minutes,
                onValueChange = { minutes = it },
                label = { Text("minutes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            androidx.compose.material3.FilterChip(selected = interval, onClick = { interval = !interval }, label = { Text("HIIT") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(if (running) "Pause · %02d:%02d".format(elapsed / 60, elapsed % 60) else "Start timer")
            }
            Button(onClick = { onLog(minutes.toIntOrNull()?.coerceAtLeast(1) ?: 20, interval) }, colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                Text("Log activity", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}
