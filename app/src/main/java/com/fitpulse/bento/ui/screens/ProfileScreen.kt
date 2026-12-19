package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.WorkoutUiState
import com.fitpulse.bento.ui.components.BentoCard
import com.fitpulse.bento.ui.components.HealthConnectStatusCard
import com.fitpulse.bento.data.prefs.UserProfile
import com.fitpulse.bento.ui.theme.Lime

@Composable
fun ProfileScreen(
    state: WorkoutUiState,
    onEditProfile: () -> Unit,
    onConnectHealth: () -> Unit,
    onExport: (String) -> Unit,
    onVerifyBackup: () -> Unit,
    onReminders: () -> Unit
) {
    val profile: UserProfile = state.profile
    var barWeight by remember { mutableStateOf("20") }
    var targetWeight by remember { mutableStateOf("60") }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Your training setup.", style = MaterialTheme.typography.headlineMedium)
        Text("PROFILE · प्रोफाइल", color = MaterialTheme.colorScheme.onSurfaceVariant)
        BentoCard {
            Text(profile.name, color = Lime, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Weight", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.1f kg · %.1f lbs".format(profile.weightKg, profile.weightKg * 2.20462262))
                }
                Column(Modifier.weight(1f)) {
                    Text("Height", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("%.1f cm".format(profile.heightCm))
                }
            }
            val bmi = profile.bmi
            if (bmi != null) {
                Spacer(Modifier.height(6.dp))
                Text("BMI %.1f · %s".format(bmi, com.fitpulse.bento.data.prefs.BmiCalculator.category(bmi).displayName))
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onEditProfile, colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                Text("Edit profile", color = MaterialTheme.colorScheme.onPrimary)
            }
            Text("Name and body metrics stay on this device. Metrics inform the optional step-calorie estimate.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        HealthConnectStatusCard(state.healthStatus, onConnectHealth)
        BentoCard {
            Text("PLATE CALCULATOR", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(barWeight, { barWeight = it }, label = { Text("Bar kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(targetWeight, { targetWeight = it }, label = { Text("Target kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
            }
            val perSide = ((targetWeight.toDoubleOrNull() ?: 0.0) - (barWeight.toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0) / 2
            Text("Load each side · %.1f kg".format(perSide), style = MaterialTheme.typography.titleMedium)
            val workingWeight = targetWeight.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            Text(
                "Warm-up · सराव",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                "40% × 8  ·  %.1f kg     60% × 5  ·  %.1f kg     75% × 3  ·  %.1f kg".format(
                    workingWeight * 0.4,
                    workingWeight * 0.6,
                    workingWeight * 0.75
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        BentoCard {
            Text("HYDRATION REMINDERS", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Text("Every two hours, 07:00–22:00. Paused automatically during workouts.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onReminders, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Text("Enable reminders") }
        }
        BentoCard {
            Text("YOUR DATA · YOURS", color = Lime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text("Export workout history as CSV or a portable JSON snapshot.")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onExport("CSV") }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Text("Share CSV") }
                Button(onClick = { onExport("JSON") }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Text("Share JSON") }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onVerifyBackup, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text("Verify a backup file")
            }
            Text(
                "Choose a FitPulse CSV or JSON export to validate it locally; no data is uploaded or restored.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
