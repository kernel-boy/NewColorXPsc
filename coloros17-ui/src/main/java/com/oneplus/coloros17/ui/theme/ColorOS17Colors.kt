package com.oneplus.coloros17.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * ColorOS 17 (V17.0.0) semantic design tokens for NewColorXPsc.
 */
@Immutable
data class ColorOS17Tokens(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val surfacePage: Color,
    val surfaceCard: Color,
    val surfaceCardElevated: Color,
    val surfaceGlass: Color,
    val surfaceGlassActivePill: Color,
    val glassStrokeTop: Color,
    val glassStrokeBottom: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textSummary: Color,
    val textMuted: Color,
    val heroBlueStart: Color,
    val heroBlueEnd: Color,
    val heroGreenStart: Color,
    val heroGreenEnd: Color,
    val heroGreenAccent: Color,
    val ambientGlowTop: Color,
    val error: Color,
    val errorContainer: Color,
)

val ColorOS17DarkTokens = ColorOS17Tokens(
    isDark = true,
    primary = Color(0xFF247CFF),
    onPrimary = Color.White,
    surfacePage = Color(0xFF000000),              // Pure OLED black
    surfaceCard = Color(0x1AFFFFFF),              // ~10% white over black (~#1A1A1A)
    surfaceCardElevated = Color(0xFF1C1C1E),      // Solid elevated card / bottom bar base
    surfaceGlass = Color(0xCC1C1C1E),             // Frosted dark glass container
    surfaceGlassActivePill = Color(0x26FFFFFF),   // Active pill highlight inside glass bar
    glassStrokeTop = Color(0x38FFFFFF),           // Specular top-edge bloom
    glassStrokeBottom = Color(0x12FFFFFF),        // Subtle bottom-edge rim
    divider = Color(0x1FFFFFFF),                  // Hairline inset divider
    textPrimary = Color(0xE6FFFFFF),              // 90% white
    textSecondary = Color(0x8AFFFFFF),            // 54% white
    textSummary = Color(0x66FFFFFF),              // 40% white
    textMuted = Color(0x4DFFFFFF),                // 30% white
    heroBlueStart = Color(0xFF1677FF),
    heroBlueEnd = Color(0xFF247CFF),
    heroGreenStart = Color(0xFF143822),           // Activated status banner gradient start
    heroGreenEnd = Color(0xFF194B2D),
    heroGreenAccent = Color(0xFF2ED573),
    ambientGlowTop = Color(0xFF0B1437),           // Ambient radial top glow
    error = Color(0xFFFF6C61),
    errorContainer = Color(0x40EB493D),
)

val ColorOS17LightTokens = ColorOS17Tokens(
    isDark = false,
    primary = Color(0xFF0066FF),
    onPrimary = Color.White,
    surfacePage = Color(0xFFF5F6F8),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceCardElevated = Color(0xFFFFFFFF),
    surfaceGlass = Color(0xCCF2F4F7),
    surfaceGlassActivePill = Color(0x1A000000),
    glassStrokeTop = Color(0xCCFFFFFF),
    glassStrokeBottom = Color(0x33FFFFFF),
    divider = Color(0x14000000),
    textPrimary = Color(0xE6000000),
    textSecondary = Color(0x8A000000),
    textSummary = Color(0x66000000),
    textMuted = Color(0x4D000000),
    heroBlueStart = Color(0xFF0066FF),
    heroBlueEnd = Color(0xFF247CFF),
    heroGreenStart = Color(0xFFE6F7ED),
    heroGreenEnd = Color(0xFFD3F2E0),
    heroGreenAccent = Color(0xFF18B857),
    ambientGlowTop = Color(0xFFE6EEFF),
    error = Color(0xFFEB493D),
    errorContainer = Color(0x26EB493D),
)
