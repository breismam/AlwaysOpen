package com.xiuaelectronics.alwaysopen.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = LogoGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color.White,
    secondary = LogoGreen,
    onSecondary = Color.White,
    tertiary = LogoYellow,
    background = DarkBackground,
    surface = DarkBackground, // Mantener azul consistente
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LogoBlue,
    onPrimary = Color.White,
    primaryContainer = LogoBlue.copy(alpha = 0.1f),
    onPrimaryContainer = LogoBlue,
    secondary = LogoGreen,
    onSecondary = Color.White,
    secondaryContainer = LogoGreen.copy(alpha = 0.1f),
    onSecondaryContainer = LogoGreen,
    tertiary = LogoYellow,
    onTertiary = LogoBlue,
    background = Color.White, // Fondo blanco puro como estaba antes
    surface = Color.White,
    onBackground = DarkText,
    onSurface = DarkText,
    error = Color(0xFFB00020),
    onError = Color.White
)

@Composable
fun AlwaysOpenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

