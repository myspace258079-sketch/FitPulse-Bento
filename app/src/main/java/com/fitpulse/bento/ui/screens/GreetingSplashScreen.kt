package com.fitpulse.bento.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.fitpulse.bento.ui.GreetingResolver
import com.fitpulse.bento.ui.theme.Border
import com.fitpulse.bento.ui.theme.Canvas
import com.fitpulse.bento.ui.theme.Lime
import com.fitpulse.bento.ui.theme.TabularNumerals
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
fun GreetingSplashScreen(name: String, onDismiss: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(3_000)
        onDismiss()
    }
    val localTime = LocalTime.now()
    val greeting = GreetingResolver.resolve(localTime.hour, localTime.minute)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas)
            .clickable(role = Role.Button, onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, Border),
            modifier = Modifier.padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 38.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("FITPULSE / BENTO", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                Text(
                    greeting.english,
                    color = Lime,
                    style = MaterialTheme.typography.headlineMedium.merge(TabularNumerals)
                )
                Text(greeting.marathi, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                Text("Tap anywhere to continue", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
