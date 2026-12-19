package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.data.local.ExerciseSeed
import com.fitpulse.bento.data.local.RoutineTemplateEntity
import com.fitpulse.bento.data.catalog.CatalogSyncStatus
import com.fitpulse.bento.ui.components.BentoCard
import com.fitpulse.bento.ui.theme.Lime

@Composable
fun RoutinesScreen(
    selectedDay: String,
    exercises: List<ExerciseSeed>,
    routineTemplates: List<RoutineTemplateEntity>,
    syncStatus: CatalogSyncStatus,
    syncMessage: String,
    onSelectDay: (String) -> Unit,
    onStart: () -> Unit,
    onDuplicate: () -> Unit,
    onStartTemplate: (RoutineTemplateEntity) -> Unit,
    onSyncCatalog: () -> Unit
) {
    val days = listOf("Mon", "Wed", "Thu", "Fri", "Sat")
    val plan = exercises.filter { selectedDay in it.days.split(" · ") }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Routines & library", style = MaterialTheme.typography.headlineMedium)
        Text("MONDAY—SATURDAY · सोमवार—शनिवार", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { day ->
                TextButton(onClick = { onSelectDay(day) }, modifier = Modifier.weight(1f)) {
                    Text(day, color = if (selectedDay == day) Lime else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        BentoCard {
            Text(
                when (selectedDay) {
                    "Sat" -> "CARDIO & ENDURANCE"
                    "Wed", "Fri" -> "LOWER + SHOULDERS"
                    else -> "UPPER · PUSH + PULL"
                },
                color = Lime,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(8.dp))
            Text("${plan.size} movements · 3 working sets each", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                Text("Start this split", color = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDuplicate,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text("Duplicate this split")
            }
        }
        BentoCard {
            Text(
                when (syncStatus) {
                    CatalogSyncStatus.CACHED -> "CATALOG · CACHED"
                    CatalogSyncStatus.UPDATING -> "CATALOG · UPDATING"
                    CatalogSyncStatus.OFFLINE_FALLBACK -> "CATALOG · OFFLINE FALLBACK"
                },
                color = if (syncStatus == CatalogSyncStatus.UPDATING) MaterialTheme.colorScheme.secondary else Lime,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            Text(syncMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onSyncCatalog,
                enabled = syncStatus != CatalogSyncStatus.UPDATING,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text("Download catalog")
            }
        }
        plan.forEachIndexed { index, exercise ->
            BentoCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                        Text("${exercise.muscle} · ${exercise.equipment}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (exercise.cardio) "CARDIO" else "%02d".format(index + 1), color = Lime)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (exercise.cardio) "Track duration and interval effort"
                    else "Last session · ${exercise.previousKg} kg × ${exercise.previousReps}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (routineTemplates.isNotEmpty()) {
            Text("YOUR DUPLICATES", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            routineTemplates.forEach { template ->
                BentoCard {
                    Text(template.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${template.exerciseNameList().size} movements · copied from ${template.sourceDay}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onStartTemplate(template) },
                        colors = ButtonDefaults.buttonColors(containerColor = Lime)
                    ) {
                        Text("Start this copy", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}
