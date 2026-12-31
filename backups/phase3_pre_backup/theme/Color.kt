package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Official INNOVA LINK 2026 Calm Blue & Light Glass Palette (Facebook-inspired clarity)
val CalmBlue = Color(0xFF1877F2)
val CalmBlueDeep = Color(0xFF1158B5)
val CalmBlueLight = Color(0xFF4A94F6)
val CalmBlueSoft = Color(0xFFE7F0FD)
val BrandBlack = Color(0xFF1C1E21)
val CalmTextSecondary = Color(0xFF65676B)

// Semantic Brand Accents (kept compatible with existing UI callers)
val CrystalBlue = CalmBlue
val ElectricBlue = CalmBlue
val ElectricBlueLight = CalmBlueLight
val ElectricBlueDeep = CalmBlueDeep
val EmeraldBrand = CalmBlue
val EmeraldBrandLight = CalmBlueLight
val EmeraldBrandDeep = CalmBlueDeep
val DeepViolet = Color(0xFF2B6CB0)
val DeepVioletLight = Color(0xFF63A4FF)
val CyanAccent = Color(0xFF1E88E5)
val CyanSoft = Color(0xFFD6E9FF)

// Light Surfaces (Clean White & Soft Gray Facebook-style Hierarchy)
val LightBackground = Color(0xFFF0F2F5)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE4E6EB)
val LightOutline = Color(0xFFCED0D4)

// Dark Surfaces (Calm Slate Navy)
val DarkBackground = Color(0xFF0E1621)
val DarkSurface = Color(0xFF17212B)
val DarkSurfaceVariant = Color(0xFF212E3C)
val DarkSurfaceElevated = Color(0xFF263545)
val DarkOutline = Color(0xFF2F4256)

// Semantic Status Colors
val EmeraldSuccess = Color(0xFF1B8A5A)
val AmberWarning = Color(0xFFD97706)
val RoseError = Color(0xFFD93025)

fun parseHexColorOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length == 6) {
            Color((0xFF000000L or cleaned.toLong(16)).toInt())
        } else fallback
    }.getOrDefault(fallback)
}

object InnovaGradients {
    val Primary = Brush.linearGradient(
        colors = listOf(CalmBlue, CalmBlueLight)
    )
    val PrimaryVivid = Brush.horizontalGradient(
        colors = listOf(CalmBlueDeep, CalmBlue, CalmBlueLight)
    )
    val ElectricViolet = Brush.linearGradient(
        colors = listOf(CalmBlue, Color(0xFF3B82F6))
    )
    val CyanBlue = Brush.linearGradient(
        colors = listOf(CalmBlueLight, CalmBlue)
    )
    val VioletCyan = Brush.linearGradient(
        colors = listOf(CalmBlueDeep, CalmBlueLight)
    )
    val CertificateDark = Brush.linearGradient(
        colors = listOf(Color(0xFF0B1F3A), Color(0xFF102D54), Color(0xFF143C72))
    )
    val GlassBorderDark = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.14f),
            CalmBlueLight.copy(alpha = 0.22f)
        )
    )
    val GlassBorderLight = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.90f),
            CalmBlue.copy(alpha = 0.12f)
        )
    )
    val SpecularSheenDark = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f),
            Color.Transparent
        )
    )
    val SpecularSheenLight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.65f),
            Color.White.copy(alpha = 0.0f)
        )
    )
}
