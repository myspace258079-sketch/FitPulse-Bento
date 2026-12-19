package com.fitpulse.bento.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.HealthConnectionStatus
import com.fitpulse.bento.ui.theme.Cyan
import com.fitpulse.bento.ui.theme.Lime

@Composable
fun HealthConnectStatusCard(
    status: HealthConnectionStatus,
    onConnectOrRefresh: () -> Unit
) {
    val (title, detail, accent) = when (status) {
        HealthConnectionStatus.CONNECTED -> Triple(
            "Connected · Health Connect",
            "Steps and active calories sync on request.",
            Cyan
        )
        HealthConnectionStatus.PERMISSION_NEEDED -> Triple(
            "Permission Needed",
            "Allow Steps and Active Calories access to sync activity.",
            Lime
        )
        HealthConnectionStatus.FALLBACK_FORMULA_ACTIVE -> Triple(
            "Fallback Formula Active",
            "Calories use steps with your saved weight and height when Health Connect data is unavailable.",
            Lime
        )
    }
    BentoCard {
        Text(title, color = accent, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = onConnectOrRefresh,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(if (status == HealthConnectionStatus.CONNECTED) "Refresh" else "Connect Health Connect")
            }
        }
    }
}
