package com.developbettersolutions.miqaat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MiqaatColors = darkColorScheme(
    primary = Gold,
    onPrimary = Background,
    secondary = GoldSoft,
    background = Background,
    onBackground = Ink,
    surface = Panel,
    onSurface = Ink,
    surfaceVariant = Panel,
    onSurfaceVariant = Muted,
    outline = Line,
)

/** App-wide theme. Dark-only today, matching the brand. */
@Composable
fun MiqaatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MiqaatColors,
        typography = MiqaatTypography,
        content = content,
    )
}
