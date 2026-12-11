package com.example.smrithi001.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SmritiPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val pink: Color,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val borderSubtle: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val reminder: Color,
    val voice: Color,
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val priorityUrgent: Color,
    val isDark: Boolean
)

val DarkSmritiPalette = SmritiPalette(
    primary = Color(0xFF8B5CF6),          // Violet
    secondary = Color(0xFF3B82F6),        // Electric Blue
    accent = Color(0xFF22D3EE),           // Cyan highlight
    pink = Color(0xFFEC4899),             // Supporting Pink-Magenta
    background = Color(0xFF070B1A),       // Midnight Navy
    surface = Color(0xFF0F1530),          // Card surface
    elevatedSurface = Color(0xFF151C3D),  // Elevated surface
    borderSubtle = Color(0x408B5CF6),     // rgba(139,92,246,0.25)
    primaryText = Color(0xFFF5F7FF),
    secondaryText = Color(0xFF8A93B8),
    mutedText = Color(0xFF8A93B8),
    success = Color(0xFF22D3EE),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFEC4899),
    reminder = Color(0xFF3B82F6),
    voice = Color(0xFF8B5CF6),
    priorityLow = Color(0xFF8A93B8),
    priorityMedium = Color(0xFF3B82F6),
    priorityHigh = Color(0xFFFBBF24),
    priorityUrgent = Color(0xFFEC4899),
    isDark = true
)

val LightSmritiPalette = SmritiPalette(
    primary = Color(0xFF6D28D9),
    secondary = Color(0xFF2563EB),
    accent = Color(0xFF0891B2),
    pink = Color(0xFFDB2777),
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFEEF1FA),
    borderSubtle = Color(0x338B5CF6),
    primaryText = Color(0xFF0F1530),
    secondaryText = Color(0xFF545E82),
    mutedText = Color(0xFF717B9E),
    success = Color(0xFF0891B2),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDB2777),
    reminder = Color(0xFF2563EB),
    voice = Color(0xFF7C3AED),
    priorityLow = Color(0xFF717B9E),
    priorityMedium = Color(0xFF2563EB),
    priorityHigh = Color(0xFFD97706),
    priorityUrgent = Color(0xFFDB2777),
    isDark = false
)

object SmritiSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val screen = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object SmritiRadius {
    val sm = 12.dp
    val md = 16.dp     // Buttons
    val lg = 24.dp     // Cards
    val pill = 999.dp  // Chips
}

val LocalSmritiPalette = staticCompositionLocalOf { DarkSmritiPalette }
