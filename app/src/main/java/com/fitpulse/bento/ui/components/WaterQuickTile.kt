package com.fitpulse.bento.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import com.fitpulse.bento.ui.theme.Cyan
import com.fitpulse.bento.ui.theme.Elevated

@Composable
fun WaterQuickTile(consumedMl: Int, goalMl: Int, onAdd: (Int) -> Unit) {
    val progress = (consumedMl.toFloat() / goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    BentoCard {
        Text("WATER · पाणी", color = Cyan, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = Cyan,
            trackColor = Elevated
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${consumedMl} / ${goalMl} ml", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAdd(250) }, colors = ButtonDefaults.buttonColors(containerColor = Elevated)) { Text("+250") }
                Button(onClick = { onAdd(500) }, colors = ButtonDefaults.buttonColors(containerColor = Elevated)) { Text("+500") }
            }
        }
    }
}
