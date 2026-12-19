package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.data.local.DailyActivityEntity
import com.fitpulse.bento.ui.WorkoutUiState
import com.fitpulse.bento.ui.components.BentoCard
import com.fitpulse.bento.ui.components.WaterQuickTile
import com.fitpulse.bento.ui.theme.Cyan
import com.fitpulse.bento.ui.theme.Lime
import com.fitpulse.bento.ui.theme.TabularNumerals
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    state: WorkoutUiState,
    onSelectDay: (String) -> Unit,
    onAddWater: (Int) -> Unit,
    onStartWorkout: () -> Unit,
    onConnectHealth: () -> Unit,
    onOpenRoutines: () -> Unit
) {
    val days = listOf("Mon", "Wed", "Thu", "Fri", "Sat")
    val dayName = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM"))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("FITPULSE / BENTO", color = Lime, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Today, stronger.", style = MaterialTheme.typography.headlineLarge)
                Text("$dayName · आजचा दिवस", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("01", color = Cyan, style = MaterialTheme.typography.titleLarge)
        }
        BentoCard {
            Text("YOUR TRAINING SPLIT · आजचा प्लॅन", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                days.forEach { day ->
                    val selected = state.selectedDay == day
                    TextButton(
                        onClick = { onSelectDay(day) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (selected) Lime else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    ) { Text(day) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                when (state.selectedDay) {
                    "Sat" -> "Cardio & endurance · 4 activities"
                    "Wed", "Fri" -> "Lower body + shoulders · 4 movements"
                    else -> "Upper push & pull · 4 movements"
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onStartWorkout,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Lime)
            ) { Text("START WORKOUT  →", color = MaterialTheme.colorScheme.onPrimary) }
            TextButton(onClick = onOpenRoutines, modifier = Modifier.fillMaxWidth()) { Text("Explore exercise library") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BentoCard(Modifier.weight(1f)) {
                Text("STEPS · पावले", color = Cyan, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(12.dp))
                Text("%,d".format(state.activity.steps), style = MaterialTheme.typography.headlineMedium.merge(TabularNumerals))
                Text("of 8,000 goal", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            BentoCard(Modifier.weight(1f)) {
                Text("ACTIVE KCAL", color = Lime, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(12.dp))
                Text("%.0f".format(state.activity.activeCalories), style = MaterialTheme.typography.headlineMedium.merge(TabularNumerals))
                Text(state.activity.source, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
        TextButton(onClick = onConnectHealth, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.healthConnected) "Health Connect synced · Refresh" else "Connect Health Connect · Sync activity")
        }
        WaterQuickTile(state.activity.waterMl, 2_500, onAddWater)
        state.workouts.firstOrNull()?.let { workout ->
            BentoCard {
                Text("LAST SESSION", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(6.dp))
                Text(workout.title, style = MaterialTheme.typography.titleMedium)
                Text(if (workout.finishedAt == null) "In progress" else "Session saved offline", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview
@Composable
private fun TodayPreview() {
    com.fitpulse.bento.ui.theme.FitPulseTheme {
        TodayScreen(
            state = WorkoutUiState(activity = DailyActivityEntity(day = "today", steps = 5_240, activeCalories = 286.0, waterMl = 1_000)),
            onSelectDay = {}, onAddWater = {}, onStartWorkout = {}, onConnectHealth = {}, onOpenRoutines = {}
        )
    }
}
