package com.fitpulse.bento.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.theme.Elevated
import com.fitpulse.bento.ui.theme.Lime

@Composable
fun SetRow(
    setNumber: Int,
    previousKg: Double,
    previousReps: Int,
    usePounds: Boolean,
    onComplete: (Double, Int, String) -> Unit
) {
    var weight by remember { mutableStateOf((if (usePounds) previousKg * 2.20462 else previousKg).let { if (it == 0.0) "" else "%.1f".format(it) }) }
    var reps by remember { mutableStateOf(if (previousReps == 0) "20" else previousReps.toString()) }
    var tag by remember { mutableStateOf("Normal") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$setNumber", modifier = Modifier.width(28.dp))
            OutlinedTextField(
                value = weight, onValueChange = { weight = it }, label = { Text(if (usePounds) "lb" else "kg") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true
            )
            OutlinedTextField(
                value = reps, onValueChange = { reps = it }, label = { Text("reps") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true
            )
            Button(
                onClick = {
                    val entered = weight.toDoubleOrNull() ?: return@Button
                    val kg = if (usePounds) entered / 2.20462 else entered
                    val repsValue = reps.toIntOrNull() ?: return@Button
                    onComplete(kg, repsValue, tag)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Lime)
            ) { Text("Log", color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Warm-up", "Normal", "Drop", "Failure", "Superset").forEach { label ->
                TextButton(
                    onClick = { tag = label },
                    colors = ButtonDefaults.textButtonColors(contentColor = if (tag == label) Lime else Elevated)
                ) { Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelSmall) }
            }
        }
    }
}
