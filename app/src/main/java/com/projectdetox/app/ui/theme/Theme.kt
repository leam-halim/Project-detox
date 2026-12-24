package com.projectdetox.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TealAccentDark,
    onPrimary = TealAccentOnDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealContainerOnDark,
    secondary = DarkOnSurfaceVariant,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceRaised,
    onSecondaryContainer = DarkOnSurface,
    tertiary = DarkMuted,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkSurfaceRaised,
    onTertiaryContainer = DarkOnSurface,
    error = NegativeDark,
    onError = DarkBackground,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerOnDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceRaised,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = TealAccentDark,
    outline = DarkMuted,
    outlineVariant = DarkHairline,
    inverseSurface = DarkOnSurface,
    inverseOnSurface = DarkBackground,
    inversePrimary = TealAccentLight,
)

private val LightColorScheme = lightColorScheme(
    primary = TealAccentLight,
    onPrimary = TealAccentOnLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealContainerOnLight,
    secondary = LightOnSurfaceVariant,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceRaised,
    onSecondaryContainer = LightOnSurface,
    tertiary = LightMuted,
    onTertiary = LightSurface,
    tertiaryContainer = LightSurfaceRaised,
    onTertiaryContainer = LightOnSurface,
    error = NegativeLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorContainerOnLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceRaised,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = TealAccentLight,
    outline = LightMuted,
    outlineVariant = LightHairline,
    inverseSurface = LightOnSurface,
    inverseOnSurface = LightSurface,
    inversePrimary = TealAccentDark,
)

// Card 14 / control 8 / small 6 — set via RoundedCornerShape where used.
val CardShape = RoundedCornerShape(14.dp)
val ControlShape = RoundedCornerShape(8.dp)
val SmallShape = RoundedCornerShape(6.dp)

@Composable
fun ProjectDetoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
