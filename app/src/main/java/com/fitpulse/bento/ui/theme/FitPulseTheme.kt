package com.fitpulse.bento.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FitPulseColors = darkColorScheme(
    primary = Lime,
    onPrimary = Canvas,
    secondary = Cyan,
    background = Canvas,
    onBackground = PrimaryText,
    surface = Card,
    onSurface = PrimaryText,
    surfaceVariant = Elevated,
    onSurfaceVariant = MutedText,
    outline = Border,
    error = Danger
)

@Composable
fun FitPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FitPulseColors,
        typography = FitPulseTypography,
        content = content
    )
}
