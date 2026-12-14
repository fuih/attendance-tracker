package com.attendance.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// User's custom forest-teal & obsidian-sage palette
object BrandPalette {
    val DeepObsidian = Color(0xFF13140F) // #13140F
    val ForestSlate = Color(0xFF212E2C)  // #212E2C
    val DeepTeal = Color(0xFF254847)     // #254847
    val MutedMoss = Color(0xFF414B41)    // #414B41
    val SageGreen = Color(0xFF6D7F6C)    // #6D7F6C

    // Derived readable foregrounds & light surfaces harmonized with the 5 brand colors
    val SoftMist = Color(0xFFEAF0EB)
    val MutedMist = Color(0xFFB5C4B8)
    val BrightTeal = Color(0xFF4CA39F)
    val LightCanvas = Color(0xFFF3F6F2)
    val LightSurfaceVariant = Color(0xFFE3EAE3)
    val LightPrimaryContainer = Color(0xFFD2E5E4)
    val LightSecondaryContainer = Color(0xFFDDE6DC)
}

private val DarkColors = darkColorScheme(
    primary = BrandPalette.SageGreen,
    onPrimary = BrandPalette.DeepObsidian,
    primaryContainer = BrandPalette.DeepTeal,
    onPrimaryContainer = BrandPalette.SoftMist,
    secondary = BrandPalette.BrightTeal,
    onSecondary = BrandPalette.DeepObsidian,
    secondaryContainer = BrandPalette.MutedMoss,
    onSecondaryContainer = BrandPalette.SoftMist,
    tertiary = BrandPalette.BrightTeal,
    onTertiary = BrandPalette.DeepObsidian,
    tertiaryContainer = BrandPalette.DeepTeal,
    onTertiaryContainer = BrandPalette.SoftMist,
    background = BrandPalette.DeepObsidian,
    onBackground = BrandPalette.SoftMist,
    surface = BrandPalette.ForestSlate,
    onSurface = BrandPalette.SoftMist,
    surfaceVariant = BrandPalette.MutedMoss,
    onSurfaceVariant = BrandPalette.MutedMist,
    surfaceContainerLowest = BrandPalette.DeepObsidian,
    surfaceContainerLow = Color(0xFF1A2220),
    surfaceContainer = BrandPalette.ForestSlate,
    surfaceContainerHigh = Color(0xFF293836),
    surfaceContainerHighest = BrandPalette.MutedMoss,
    outline = BrandPalette.SageGreen.copy(alpha = 0.55f),
    outlineVariant = BrandPalette.MutedMoss
)

private val LightColors = lightColorScheme(
    primary = BrandPalette.DeepTeal,
    onPrimary = Color.White,
    primaryContainer = BrandPalette.LightPrimaryContainer,
    onPrimaryContainer = BrandPalette.DeepObsidian,
    secondary = BrandPalette.SageGreen,
    onSecondary = Color.White,
    secondaryContainer = BrandPalette.LightSecondaryContainer,
    onSecondaryContainer = BrandPalette.DeepObsidian,
    tertiary = BrandPalette.MutedMoss,
    onTertiary = Color.White,
    tertiaryContainer = BrandPalette.LightSecondaryContainer,
    onTertiaryContainer = BrandPalette.DeepObsidian,
    background = BrandPalette.LightCanvas,
    onBackground = BrandPalette.DeepObsidian,
    surface = Color.White,
    onSurface = BrandPalette.DeepObsidian,
    surfaceVariant = BrandPalette.LightSurfaceVariant,
    onSurfaceVariant = BrandPalette.MutedMoss,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = BrandPalette.LightCanvas,
    surfaceContainer = Color(0xFFECF1EC),
    surfaceContainerHigh = BrandPalette.LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFD6E0D7),
    outline = BrandPalette.SageGreen,
    outlineVariant = Color(0xFFC8D4C9)
)

object StatusColors {
    val Attended = Color(0xFF5FA673)
    val Absent = Color(0xFFD9534F)
    val Justified = Color(0xFFD99438)
    val TeacherAbsent = Color(0xFF4CA39F)
    val Cancelled = Color(0xFF839186)
    val TdBadge = Color(0xFF3E9C96)
    val TpBadge = Color(0xFF7D9E78)
}

@Composable
fun AttendanceTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
