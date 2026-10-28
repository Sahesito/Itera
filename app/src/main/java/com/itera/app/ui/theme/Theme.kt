package com.itera.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6C47FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4DBFF),
    onPrimaryContainer = Color(0xFF2A1A7A),
    secondary = Color(0xFF5E5875),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFEBFF),
    onSecondaryContainer = Color(0xFF3B2A8F),
    background = Color(0xFFF7F5FF),
    onBackground = Color(0xFF1B1530),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1530),
    surfaceVariant = Color(0xFFEFEBFF),
    onSurfaceVariant = Color(0xFF5E5875),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF9FF),
    surfaceContainer = Color(0xFFF3F0FF),
    surfaceContainerHigh = Color(0xFFEFEBFF),
    surfaceContainerHighest = Color(0xFFE9E4FB),
    outline = Color(0xFF8A84A3),
    outlineVariant = Color(0xFFD9D3F2),
    error = Color(0xFFD93654),
    onError = Color.White,
    errorContainer = Color(0xFFFFE1E6),
    onErrorContainer = Color(0xFF7A1025),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB8B5FF),
    onPrimary = Color(0xFF25234A),
    primaryContainer = Color(0xFF343760),
    onPrimaryContainer = Color(0xFFDCDBFF),
    secondary = Color(0xFFB4BAC6),
    onSecondary = Color(0xFF1E2128),
    secondaryContainer = Color(0xFF2A2D36),
    onSecondaryContainer = Color(0xFFDDE1EA),
    background = Color(0xFF121316),
    onBackground = Color(0xFFE6E8EE),
    surface = Color(0xFF1A1C20),
    onSurface = Color(0xFFE6E8EE),
    surfaceVariant = Color(0xFF262930),
    onSurfaceVariant = Color(0xFFA9AFBD),
    surfaceContainerLowest = Color(0xFF0E0F12),
    surfaceContainerLow = Color(0xFF16181C),
    surfaceContainer = Color(0xFF1A1C20),
    surfaceContainerHigh = Color(0xFF22252B),
    surfaceContainerHighest = Color(0xFF2B2E36),
    outline = Color(0xFF767C8A),
    outlineVariant = Color(0xFF363A44),
    error = Color(0xFFF2A0AB),
    onError = Color(0xFF4A1620),
    errorContainer = Color(0xFF4D2128),
    onErrorContainer = Color(0xFFFFD9DE),
)
@Composable
fun IteraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkIteraColors else LightIteraColors
    val reducedMotion = rememberReducedMotion()

    CompositionLocalProvider(
        LocalIteraColors provides extraColors,
        LocalSpacing provides Spacing(),
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IteraTypography,
            shapes = IteraMaterialShapes,
            content = content,
        )
    }
}

/** Access to Itera's extra tokens, next to MaterialTheme. */
object IteraTheme {
    val colors: IteraColors
        @Composable @ReadOnlyComposable
        get() = LocalIteraColors.current

    val spacing: Spacing
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current
}