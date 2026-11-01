package com.example.dictionary.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

import androidx.compose.material3.ColorScheme

fun getAppColorScheme(
    themeMode: String,
    colorAccent: String,
    isSystemDark: Boolean
): ColorScheme {
    val isDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemDark
    }

    val primaryColor = when (colorAccent) {
        "EMERALD_GREEN" -> Color(0xFF58CC02)
        "SUNSET_ORANGE" -> Color(0xFFFF6B00)
        "BERRY_VIOLET" -> Color(0xFF8B5CF6)
        else -> Color(0xFF5B5FEF)
    }

    val containerColor = when (colorAccent) {
        "EMERALD_GREEN" -> if (isDark) Color(0xFF064E3B) else Color(0xFFECFDF5)
        "SUNSET_ORANGE" -> if (isDark) Color(0xFF7C2D12) else Color(0xFFFFF7ED)
        "BERRY_VIOLET" -> if (isDark) Color(0xFF4C1D95) else Color(0xFFF5F3FF)
        else -> if (isDark) Color(0xFF312E81) else Color(0xFFEEF2FF)
    }

    return if (isDark) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = containerColor,
            onPrimaryContainer = Color.White,
            secondary = Secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF78350F),
            onSecondaryContainer = Color(0xFFFEF3C7),
            tertiary = Color(0xFF10B981),
            tertiaryContainer = Color(0xFF065F46),
            onTertiaryContainer = Color(0xFFD1FAE5),
            background = DarkBackground,
            onBackground = DarkTextMain,
            surface = DarkSurface,
            onSurface = DarkTextMain,
            surfaceVariant = Color(0xFF334155),
            onSurfaceVariant = DarkTextSecondary,
            outline = Color(0xFF475569)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = containerColor,
            onPrimaryContainer = primaryColor,
            secondary = Secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFEF3C7),
            onSecondaryContainer = Color(0xFF78350F),
            tertiary = Color(0xFF10B981),
            tertiaryContainer = Color(0xFFD1FAE5),
            onTertiaryContainer = Color(0xFF065F46),
            background = Background,
            onBackground = TextMain,
            surface = Surface,
            onSurface = TextMain,
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = TextSecondary,
            outline = Color(0xFFE2E8F0)
        )
    }
}

@Composable
fun DictionaryTheme(
    themeMode: String = "SYSTEM",
    colorAccent: String = "INDIGO",
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> darkTheme
    }

    val colorScheme = getAppColorScheme(themeMode, colorAccent, darkTheme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
