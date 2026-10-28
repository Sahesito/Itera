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
    primary = Color(0xFFA58BFF),
    onPrimary = Color(0xFF2A1A7A),
    primaryContainer = Color(0xFF3B2A8F),
    onPrimaryContainer = Color(0xFFE4DBFF),
    secondary = Color(0xFFB3ACCB),
    onSecondary = Color(0xFF241F36),
    secondaryContainer = Color(0xFF262038),
    onSecondaryContainer = Color(0xFFD9D0FF),
    background = Color(0xFF110E1B),
    onBackground = Color(0xFFEDE9FA),
    surface = Color(0xFF1B1728),
    onSurface = Color(0xFFEDE9FA),
    surfaceVariant = Color(0xFF262038),
    onSurfaceVariant = Color(0xFFB3ACCB),
    surfaceContainerLowest = Color(0xFF0D0A16),
    surfaceContainerLow = Color(0xFF161224),
    surfaceContainer = Color(0xFF1B1728),
    surfaceContainerHigh = Color(0xFF221D33),
    surfaceContainerHighest = Color(0xFF2B2540),
    outline = Color(0xFF7F7A96),
    outlineVariant = Color(0xFF3A3350),
    error = Color(0xFFFF8A9B),
    onError = Color(0xFF4A0A18),
    errorContainer = Color(0xFF6B1A2B),
    onErrorContainer = Color(0xFFFFD9DF),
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