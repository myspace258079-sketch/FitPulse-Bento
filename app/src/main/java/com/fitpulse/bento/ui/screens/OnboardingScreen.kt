package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.data.prefs.BmiCalculator
import com.fitpulse.bento.data.prefs.UserProfile
import com.fitpulse.bento.data.prefs.UserProfileUnits
import com.fitpulse.bento.ui.components.BentoCard
import com.fitpulse.bento.ui.theme.Lime
import java.util.Locale

@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    isEditing: Boolean = false,
    onSave: (UserProfile) -> Unit,
    onCancel: () -> Unit = {}
) {
    var name by remember(initialProfile) { mutableStateOf(initialProfile.name) }
    var heightUnit by remember(initialProfile) { mutableStateOf(initialProfile.heightUnit) }
    var weightUnit by remember(initialProfile) { mutableStateOf(initialProfile.weightUnit) }
    var heightCmInput by remember(initialProfile) { mutableStateOf(formatNumber(initialProfile.heightCm)) }
    val initialHeightImperial = remember(initialProfile) {
        UserProfileUnits.centimetersToFeetAndInches(initialProfile.heightCm)
    }
    var heightFeetInput by remember(initialProfile) { mutableStateOf(initialHeightImperial.feet.toString()) }
    var heightInchesInput by remember(initialProfile) {
        mutableStateOf(formatNumber(initialHeightImperial.inches))
    }
    var weightKgInput by remember(initialProfile) { mutableStateOf(formatNumber(initialProfile.weightKg)) }
    var weightLbsInput by remember(initialProfile) {
        mutableStateOf(formatNumber(UserProfileUnits.kilogramsToPounds(initialProfile.weightKg)))
    }

    val normalizedHeightCm = if (heightUnit == "cm") {
        parseNumber(heightCmInput)
    } else {
        val feet = heightFeetInput.toIntOrNull()
        val inches = parseNumber(heightInchesInput)
        if (feet == null || feet < 0 || inches == null || inches !in 0.0..<12.0) null
        else UserProfileUnits.feetAndInchesToCentimeters(feet, inches)
    }
    val normalizedWeightKg = if (weightUnit == "kg") {
        parseNumber(weightKgInput)
    } else {
        parseNumber(weightLbsInput)?.takeIf { it >= 0.0 }?.let(UserProfileUnits::poundsToKilograms)
    }
    val bmi = if (normalizedHeightCm != null && normalizedWeightKg != null) {
        BmiCalculator.calculate(normalizedWeightKg, normalizedHeightCm)
    } else null
    val nameValid = name.trim().isNotEmpty()
    val metricsValid = normalizedHeightCm != null && normalizedHeightCm in 50.0..280.0 &&
        normalizedWeightKg != null && normalizedWeightKg in 20.0..500.0
    val canSave = nameValid && metricsValid

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isEditing) {
            TextButton(onClick = onCancel) { Text("← Back to profile") }
        } else {
            Text("FITPULSE / BENTO", color = Lime, style = MaterialTheme.typography.labelLarge)
        }
        Text(
            if (isEditing) "Your profile, your way." else "Let’s make this yours.",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            if (isEditing) "Update your local profile and BMI context."
            else "A few details personalize your training dashboard.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        BentoCard {
            Text("YOUR NAME · नाव", color = Lime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name") },
                placeholder = { Text("What should we call you?") },
                singleLine = true,
                isError = name.isNotEmpty() && !nameValid
            )
        }

        BentoCard {
            Text("HEIGHT · उंची", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UnitChoice("cm", heightUnit == "cm") {
                    if (heightUnit != "cm") {
                        val feet = heightFeetInput.toIntOrNull()
                        val inches = parseNumber(heightInchesInput)
                        if (feet != null && feet >= 0 && inches != null && inches in 0.0..<12.0) {
                            heightCmInput = formatNumber(UserProfileUnits.feetAndInchesToCentimeters(feet, inches))
                        }
                        heightUnit = "cm"
                    }
                }
                UnitChoice("ft / in", heightUnit == "ft/in") {
                    if (heightUnit != "ft/in") {
                        val cm = parseNumber(heightCmInput)?.takeIf { it > 0.0 }
                        if (cm != null) {
                            val height = UserProfileUnits.centimetersToFeetAndInches(cm)
                            heightFeetInput = height.feet.toString()
                            heightInchesInput = formatNumber(height.inches)
                        }
                        heightUnit = "ft/in"
                    }
                }
            }
            if (heightUnit == "cm") {
                OutlinedTextField(
                    value = heightCmInput,
                    onValueChange = { heightCmInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Height in cm") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = heightFeetInput,
                        onValueChange = { heightFeetInput = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Feet") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = heightInchesInput,
                        onValueChange = { heightInchesInput = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Inches") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
        }

        BentoCard {
            Text("WEIGHT · वजन", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UnitChoice("kg", weightUnit == "kg") {
                    if (weightUnit != "kg") {
                        val pounds = parseNumber(weightLbsInput)?.takeIf { it >= 0.0 } ?: 154.3
                        weightKgInput = formatNumber(UserProfileUnits.poundsToKilograms(pounds))
                        weightUnit = "kg"
                    }
                }
                UnitChoice("lbs", weightUnit == "lbs") {
                    if (weightUnit != "lbs") {
                        val kilograms = parseNumber(weightKgInput)?.takeIf { it >= 0.0 } ?: 70.0
                        weightLbsInput = formatNumber(UserProfileUnits.kilogramsToPounds(kilograms))
                        weightUnit = "lbs"
                    }
                }
            }
            OutlinedTextField(
                value = if (weightUnit == "kg") weightKgInput else weightLbsInput,
                onValueChange = { if (weightUnit == "kg") weightKgInput = it else weightLbsInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (weightUnit == "kg") "Weight in kg" else "Weight in lbs") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        }

        BentoCard {
            Text("BMI · BODY MASS INDEX", color = Lime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            if (bmi != null) {
                Text(formatNumber(bmi), style = MaterialTheme.typography.headlineLarge)
                Text(BmiCalculator.category(bmi).displayName, color = MaterialTheme.colorScheme.secondary)
            } else {
                Text("Enter a valid height and weight to see your BMI.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "BMI is a general screening measure, not a diagnosis.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        BentoCard {
            Text(
                "Privacy · गोपनीयता",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Name, height, and weight stay on this device. Age and sex are not collected; " +
                    "they are not needed for the BMI calculation or step-calorie estimate.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Button(
            onClick = {
                if (canSave) {
                    onSave(
                        UserProfile(
                            name = name.trim(),
                            heightCm = normalizedHeightCm!!,
                            weightKg = normalizedWeightKg!!,
                            heightUnit = heightUnit,
                            weightUnit = weightUnit,
                            onboardingComplete = true
                        )
                    )
                }
            },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Lime)
        ) {
            Text(
                if (isEditing) "SAVE PROFILE" else "SAVE & CONTINUE",
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun UnitChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Lime else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(label)
    }
}

private fun parseNumber(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()

private fun formatNumber(value: Double): String = String.format(Locale.US, "%.1f", value)
