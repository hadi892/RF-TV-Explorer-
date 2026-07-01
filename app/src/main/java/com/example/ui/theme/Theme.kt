package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RadioSdrColorScheme = darkColorScheme(
    primary = SignalGreen,
    secondary = RfCyan,
    tertiary = TelemetryAmber,
    background = DarkSlateBg,
    surface = DarkPanelSurface,
    surfaceVariant = DarkCardVariant,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onBackground = TextOffWhite,
    onSurface = Color.White,
    onSurfaceVariant = TextOffWhite,
    error = SignalRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark spectrum theme for specialized lab styling
    dynamicColor: Boolean = false, // Disable dynamic colors to keep precise instrument design
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RadioSdrColorScheme,
        typography = Typography,
        content = content
    )
}
