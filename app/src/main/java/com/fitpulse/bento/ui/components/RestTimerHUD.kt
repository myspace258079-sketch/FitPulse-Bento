package com.fitpulse.bento.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.theme.Elevated
import com.fitpulse.bento.ui.theme.Lime
import com.fitpulse.bento.ui.theme.TabularNumerals

@Composable
fun RestTimerHUD(seconds: Int, onAddThirty: () -> Unit, onDismiss: () -> Unit) {
    val time = "%d:%02d".format(seconds / 60, seconds % 60)
    BentoCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("REST · आराम", color = Lime)
            Text(time, color = Lime, style = androidx.compose.material3.MaterialTheme.typography.headlineMedium.merge(TabularNumerals))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onAddThirty, colors = ButtonDefaults.buttonColors(containerColor = Elevated)) { Text("+30s") }
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Elevated)) { Text("Skip") }
            }
        }
    }
}
