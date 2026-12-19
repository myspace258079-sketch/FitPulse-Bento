package com.fitpulse.bento.ui.components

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.fitpulse.bento.ui.PlateCalculator
import com.fitpulse.bento.ui.theme.Lime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorSheet(
    usePounds: Boolean,
    onUnitChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val unit = if (usePounds) "lb" else "kg"
    val barChoices = if (usePounds) listOf(35.0, 45.0) else listOf(15.0, 20.0)
    var selectedBar by remember(usePounds) { mutableStateOf(barChoices.last()) }
    var target by remember(usePounds) { mutableStateOf(if (usePounds) "135" else "60") }
    val plates = if (usePounds) {
        listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5, 1.25)
    } else {
        listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25, 1.0, 0.5, 0.25)
    }
    val breakdown = target.replace(',', '.').toDoubleOrNull()
        ?.let { PlateCalculator.breakdown(it, selectedBar, plates) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Plate calculator · प्लेट", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !usePounds, onClick = { onUnitChange(false) }, label = { Text("kg") })
                FilterChip(selected = usePounds, onClick = { onUnitChange(true) }, label = { Text("lbs") })
            }
            Text("STANDARD BAR", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                barChoices.forEach { bar ->
                    FilterChip(
                        selected = selectedBar == bar,
                        onClick = { selectedBar = bar },
                        label = { Text("${formatWeight(bar)} $unit") }
                    )
                }
            }
            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Target total weight ($unit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
            BentoCard {
                Text("LOAD EACH SIDE", color = Lime, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                if (breakdown == null) {
                    Text(
                        "Enter a target at least as heavy as the selected bar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val perSide = breakdown.platesPerSide
                    Text(
                        if (perSide.isEmpty()) "Bar only · ${formatWeight(selectedBar)} $unit"
                        else perSide.joinToString("  ·  ") { "${it.countPerSide} × ${formatWeight(it.weight)} $unit" },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Achieved total · ${formatWeight(breakdown.loadedWeight)} $unit",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (breakdown.loadedWeight + 1e-6 < breakdown.targetWeight) {
                        Text(
                            "Closest load with these plates; target differs by ${formatWeight(breakdown.targetWeight - breakdown.loadedWeight)} $unit.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                Text("DONE", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

private fun formatWeight(weight: Double): String =
    if (weight % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f", weight)
    } else {
        String.format(Locale.US, "%.2f", weight).trimEnd('0').trimEnd('.')
    }
