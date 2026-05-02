package com.itsabugnotafeature.planttracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkGreen80,
    onPrimary = Color(0xFF003300),
    primaryContainer = Color(0xFF2E7D32),
    onPrimaryContainer = PastelGreenLight,
    secondary = DarkGreenSecondary80,
    onSecondary = Color(0xFF1E3620),
    secondaryContainer = Color(0xFF354B38),
    onSecondaryContainer = Color(0xFFCDE9CF),
    tertiary = DarkTeal80,
    onTertiary = Color(0xFF003733),
    tertiaryContainer = Color(0xFF00695C),
    onTertiaryContainer = TealGreenContainer,
    error = Color(0xFF00796B),
    onError = Color.White,
    errorContainer = Color(0xFF004D40),
    onErrorContainer = TealGreenContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = PastelGreen,
    onPrimary = Color.White,
    primaryContainer = PastelGreenLight,
    onPrimaryContainer = PastelGreenDark,
    secondary = PastelGreenSecondary,
    onSecondary = Color.White,
    secondaryContainer = PastelGreenSecondaryContainer,
    onSecondaryContainer = Color(0xFF33691E),
    tertiary = TealGreen,
    onTertiary = Color.White,
    tertiaryContainer = TealGreenContainer,
    onTertiaryContainer = Color(0xFF00413B),
    background = LightGreenBackground,
    onBackground = Color(0xFF1B1B1F),
    surface = LightGreenSurface,
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = LightGreenSurfaceVariant,
    onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFF8FCF3),
    surfaceContainerLow = Color(0xFFF2F8ED),
    surfaceContainer = Color(0xFFEDF4E8),
    surfaceContainerHigh = Color(0xFFE7F0E2),
    surfaceContainerHighest = Color(0xFFE1ECDC),
    error = Color(0xFF00796B),
    onError = Color.White,
    errorContainer = Color(0xFFB2DFDB),
    onErrorContainer = Color(0xFF00413B),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFC4C7C5),
)

@Composable
fun PlantTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
