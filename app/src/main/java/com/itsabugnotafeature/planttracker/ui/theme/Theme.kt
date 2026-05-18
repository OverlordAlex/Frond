package com.itsabugnotafeature.planttracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

private val errorColor = TealGreen
private val errorContainerColor = TealGreenContainer

private fun springLight() = lightColorScheme(
    primary = SpringPrimary, onPrimary = Color.White,
    primaryContainer = SpringPrimaryLight, onPrimaryContainer = SpringPrimaryDark,
    secondary = SpringSecondary, onSecondary = Color.White,
    secondaryContainer = SpringSecondaryContainer, onSecondaryContainer = Color(0xFF33691E),
    tertiary = SpringTertiary, onTertiary = Color.White,
    tertiaryContainer = SpringTertiaryContainer, onTertiaryContainer = Color(0xFF4A0072),
    background = SpringBackground, onBackground = Color(0xFF1B1B1F),
    surface = SpringSurface, onSurface = Color(0xFF1B1B1F),
    surfaceVariant = SpringSurfaceVariant, onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFF8FCF3), surfaceContainerLow = Color(0xFFF2F8ED),
    surfaceContainer = Color(0xFFEDF4E8), surfaceContainerHigh = Color(0xFFE7F0E2),
    surfaceContainerHighest = Color(0xFFE1ECDC),
    error = errorColor, onError = Color.White,
    errorContainer = errorContainerColor, onErrorContainer = Color(0xFF00413B),
    outline = Color(0xFF79747E), outlineVariant = Color(0xFFC4C7C5),
)

private fun springDark() = darkColorScheme(
    primary = SpringDarkPrimary, onPrimary = Color(0xFF003300),
    primaryContainer = Color(0xFF2E7D32), onPrimaryContainer = SpringPrimaryLight,
    secondary = SpringDarkSecondary, onSecondary = Color(0xFF1E3620),
    secondaryContainer = Color(0xFF354B38), onSecondaryContainer = Color(0xFFCDE9CF),
    tertiary = SpringDarkTertiary, onTertiary = Color(0xFF3B0054),
    tertiaryContainer = Color(0xFF6A1B9A), onTertiaryContainer = SpringTertiaryContainer,
    error = Color(0xFF00796B), onError = Color.White,
    errorContainer = Color(0xFF004D40), onErrorContainer = TealGreenContainer,
)

private fun summerLight() = lightColorScheme(
    primary = SummerPrimary, onPrimary = Color.White,
    primaryContainer = SummerPrimaryLight, onPrimaryContainer = Color(0xFF5D4200),
    secondary = SummerSecondary, onSecondary = Color.White,
    secondaryContainer = SummerSecondaryContainer, onSecondaryContainer = Color(0xFF3B4A1E),
    tertiary = SummerTertiary, onTertiary = Color.White,
    tertiaryContainer = SummerTertiaryContainer, onTertiaryContainer = Color(0xFF33691E),
    background = SummerBackground, onBackground = Color(0xFF1B1B1F),
    surface = SummerSurface, onSurface = Color(0xFF1B1B1F),
    surfaceVariant = SummerSurfaceVariant, onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFFFFDF5), surfaceContainerLow = Color(0xFFFFFBEE),
    surfaceContainer = Color(0xFFFFF9E7), surfaceContainerHigh = Color(0xFFFFF7E0),
    surfaceContainerHighest = Color(0xFFFFF5D9),
    error = errorColor, onError = Color.White,
    errorContainer = errorContainerColor, onErrorContainer = Color(0xFF00413B),
    outline = Color(0xFF79747E), outlineVariant = Color(0xFFC4C7C5),
)

private fun summerDark() = darkColorScheme(
    primary = SummerDarkPrimary, onPrimary = Color(0xFF3E2E00),
    primaryContainer = Color(0xFF8D6708), onPrimaryContainer = SummerPrimaryLight,
    secondary = SummerDarkSecondary, onSecondary = Color(0xFF1E3620),
    secondaryContainer = Color(0xFF3B4A1E), onSecondaryContainer = SummerSecondaryContainer,
    tertiary = SummerDarkTertiary, onTertiary = Color(0xFF003300),
    tertiaryContainer = Color(0xFF33691E), onTertiaryContainer = SummerTertiaryContainer,
    error = Color(0xFF00796B), onError = Color.White,
    errorContainer = Color(0xFF004D40), onErrorContainer = TealGreenContainer,
)

private fun autumnLight() = lightColorScheme(
    primary = AutumnPrimary, onPrimary = Color.White,
    primaryContainer = AutumnPrimaryLight, onPrimaryContainer = AutumnPrimaryDark,
    secondary = AutumnSecondary, onSecondary = Color.White,
    secondaryContainer = AutumnSecondaryContainer, onSecondaryContainer = Color(0xFF4E2600),
    tertiary = AutumnTertiary, onTertiary = Color.White,
    tertiaryContainer = AutumnTertiaryContainer, onTertiaryContainer = Color(0xFF3E2723),
    background = AutumnBackground, onBackground = Color(0xFF1B1B1F),
    surface = AutumnSurface, onSurface = Color(0xFF1B1B1F),
    surfaceVariant = AutumnSurfaceVariant, onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFFFFCF8), surfaceContainerLow = Color(0xFFFFF8F0),
    surfaceContainer = Color(0xFFFFF4E8), surfaceContainerHigh = Color(0xFFFFF0E0),
    surfaceContainerHighest = Color(0xFFFFECD8),
    error = errorColor, onError = Color.White,
    errorContainer = errorContainerColor, onErrorContainer = Color(0xFF00413B),
    outline = Color(0xFF79747E), outlineVariant = Color(0xFFC4C7C5),
)

private fun autumnDark() = darkColorScheme(
    primary = AutumnDarkPrimary, onPrimary = Color(0xFF4E1600),
    primaryContainer = Color(0xFFBF360C), onPrimaryContainer = AutumnPrimaryLight,
    secondary = AutumnDarkSecondary, onSecondary = Color(0xFF4E2600),
    secondaryContainer = Color(0xFF7B4F00), onSecondaryContainer = AutumnSecondaryContainer,
    tertiary = AutumnDarkTertiary, onTertiary = Color(0xFF2C1810),
    tertiaryContainer = Color(0xFF5D4037), onTertiaryContainer = AutumnTertiaryContainer,
    error = Color(0xFF00796B), onError = Color.White,
    errorContainer = Color(0xFF004D40), onErrorContainer = TealGreenContainer,
)

private fun winterLight() = lightColorScheme(
    primary = WinterPrimary, onPrimary = Color.White,
    primaryContainer = WinterPrimaryLight, onPrimaryContainer = WinterPrimaryDark,
    secondary = WinterSecondary, onSecondary = Color.White,
    secondaryContainer = WinterSecondaryContainer, onSecondaryContainer = Color(0xFF263238),
    tertiary = WinterTertiary, onTertiary = Color.White,
    tertiaryContainer = WinterTertiaryContainer, onTertiaryContainer = Color(0xFF37474F),
    background = WinterBackground, onBackground = Color(0xFF1B1B1F),
    surface = WinterSurface, onSurface = Color(0xFF1B1B1F),
    surfaceVariant = WinterSurfaceVariant, onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFF5FAFA), surfaceContainerLow = Color(0xFFECF5F4),
    surfaceContainer = Color(0xFFE3F0EF), surfaceContainerHigh = Color(0xFFDAEBEA),
    surfaceContainerHighest = Color(0xFFD1E6E5),
    error = errorColor, onError = Color.White,
    errorContainer = errorContainerColor, onErrorContainer = Color(0xFF00413B),
    outline = Color(0xFF79747E), outlineVariant = Color(0xFFC4C7C5),
)

private fun winterDark() = darkColorScheme(
    primary = WinterDarkPrimary, onPrimary = Color(0xFF00332E),
    primaryContainer = Color(0xFF004D40), onPrimaryContainer = WinterPrimaryLight,
    secondary = WinterDarkSecondary, onSecondary = Color(0xFF1C313A),
    secondaryContainer = Color(0xFF37474F), onSecondaryContainer = WinterSecondaryContainer,
    tertiary = WinterDarkTertiary, onTertiary = Color(0xFF263238),
    tertiaryContainer = Color(0xFF455A64), onTertiaryContainer = WinterTertiaryContainer,
    error = Color(0xFF00796B), onError = Color.White,
    errorContainer = Color(0xFF004D40), onErrorContainer = TealGreenContainer,
)

fun seasonColorScheme(season: Season, dark: Boolean): ColorScheme = when (season) {
    Season.SPRING -> if (dark) springDark() else springLight()
    Season.SUMMER -> if (dark) summerDark() else summerLight()
    Season.AUTUMN -> if (dark) autumnDark() else autumnLight()
    Season.WINTER -> if (dark) winterDark() else winterLight()
}

fun currentSeason(hemisphere: String): Season {
    val month = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
    val northSeason = when (month) {
        in 2..4 -> Season.SPRING
        in 5..7 -> Season.SUMMER
        in 8..10 -> Season.AUTUMN
        else -> Season.WINTER
    }
    return if (hemisphere == "south") {
        when (northSeason) {
            Season.SPRING -> Season.AUTUMN
            Season.SUMMER -> Season.WINTER
            Season.AUTUMN -> Season.SPRING
            Season.WINTER -> Season.SUMMER
        }
    } else northSeason
}

@Composable
fun PlantTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    season: Season = Season.SPRING,
    content: @Composable () -> Unit
) {
    val colorScheme = seasonColorScheme(season, darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
