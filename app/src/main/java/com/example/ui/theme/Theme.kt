package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val JamaaDarkColorScheme = darkColorScheme(
    primary = JamaaGold,
    onPrimary = Color(0xFF1A1300),
    primaryContainer = Color(0xFF3E2D05),
    onPrimaryContainer = JamaaGold,
    secondary = JamaaTeal,
    onSecondary = Color(0xFF002117),
    secondaryContainer = Color(0xFF0B352A),
    onSecondaryContainer = Color(0xFF8EF4D4),
    tertiary = JamaaAmber,
    onTertiary = Color(0xFF280F00),
    background = MidnightBg,
    onBackground = IvoryText,
    surface = MidnightSurface,
    onSurface = IvoryText,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceHigh,
    surfaceContainerHigh = MidnightSurfaceBright,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF222742),
    error = DangerRed,
    onError = Color.White
)

private val JamaaLightColorScheme = lightColorScheme(
    primary = JamaaAmber,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEAD9),
    onPrimaryContainer = Color(0xFF5A2100),
    secondary = Color(0xFF009B74),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F7EE),
    onSecondaryContainer = Color(0xFF003B2C),
    tertiary = JamaaBerry,
    onTertiary = Color.White,
    background = SandBg,
    onBackground = InkText,
    surface = SandSurface,
    onSurface = InkText,
    surfaceVariant = SandSurfaceHigh,
    onSurfaceVariant = InkMutedText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SandSurface,
    surfaceContainer = SandSurfaceHigh,
    surfaceContainerHigh = Color(0xFFE7E2D6),
    outline = SandOutline,
    outlineVariant = Color(0xFFECE6D9),
    error = DangerRed,
    onError = Color.White
)

val JamaaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun JamaaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) JamaaDarkColorScheme else JamaaLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    // Force authentic Arabic RTL direction across the entire app
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JamaaTypography,
            shapes = JamaaShapes,
            content = content
        )
    }
}
