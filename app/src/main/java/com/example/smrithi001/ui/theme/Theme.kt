package com.example.smrithi001.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.smrithi001.domain.model.AccentOption
import com.example.smrithi001.domain.model.TextScaleOption
import com.example.smrithi001.domain.model.ThemeMode

private fun SmritiPalette.toColorScheme() = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFFF5F7FF),
        secondary = secondary,
        onSecondary = Color(0xFFF5F7FF),
        tertiary = accent,
        background = background,
        onBackground = primaryText,
        surface = surface,
        onSurface = primaryText,
        surfaceVariant = elevatedSurface,
        onSurfaceVariant = secondaryText,
        outline = borderSubtle,
        error = danger,
        onError = Color(0xFFF5F7FF),
        errorContainer = Color(0xFF2B1424),
        onErrorContainer = danger
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        secondary = secondary,
        onSecondary = Color.White,
        tertiary = accent,
        background = background,
        onBackground = primaryText,
        surface = surface,
        onSurface = primaryText,
        surfaceVariant = elevatedSurface,
        onSurfaceVariant = secondaryText,
        outline = borderSubtle,
        error = danger,
        onError = Color.White,
        errorContainer = Color(0xFFFCE7F3),
        onErrorContainer = danger
    )
}

private fun Typography.scaled(factor: Float): Typography =
    if (factor == 1.0f) this else Typography(
        displayLarge = displayLarge.copy(fontSize = displayLarge.fontSize * factor, lineHeight = displayLarge.lineHeight * factor),
        headlineLarge = headlineLarge.copy(fontSize = headlineLarge.fontSize * factor, lineHeight = headlineLarge.lineHeight * factor),
        headlineMedium = headlineMedium.copy(fontSize = headlineMedium.fontSize * factor, lineHeight = headlineMedium.lineHeight * factor),
        titleLarge = titleLarge.copy(fontSize = titleLarge.fontSize * factor, lineHeight = titleLarge.lineHeight * factor),
        titleMedium = titleMedium.copy(fontSize = titleMedium.fontSize * factor, lineHeight = titleMedium.lineHeight * factor),
        bodyLarge = bodyLarge.copy(fontSize = bodyLarge.fontSize * factor, lineHeight = bodyLarge.lineHeight * factor),
        bodyMedium = bodyMedium.copy(fontSize = bodyMedium.fontSize * factor, lineHeight = bodyMedium.lineHeight * factor),
        labelLarge = labelLarge.copy(fontSize = labelLarge.fontSize * factor, lineHeight = labelLarge.lineHeight * factor),
        labelMedium = labelMedium.copy(fontSize = labelMedium.fontSize * factor, lineHeight = labelMedium.lineHeight * factor),
        labelSmall = labelSmall.copy(fontSize = labelSmall.fontSize * factor, lineHeight = labelSmall.lineHeight * factor)
    )

object SmritiTheme {
    val palette: SmritiPalette
        @Composable
        get() = LocalSmritiPalette.current
}

@Composable
fun SmritiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentOption: AccentOption = AccentOption.VIOLET,
    textScaleOption: TextScaleOption = TextScaleOption.DEFAULT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val basePalette = if (useDark) DarkSmritiPalette else LightSmritiPalette
    val accentColor = Color(accentOption.hex)
    val palette = basePalette.copy(
        primary = accentColor,
        borderSubtle = accentColor.copy(alpha = 0.25f)
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalSmritiPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = SmritiTypography.scaled(textScaleOption.factor),
            content = content
        )
    }
}
