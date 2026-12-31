package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Official INNOVA LINK Next-Gen Futuristic Identity:
// Deep Blue + Sky Cyan + Turquoise + Refined Violet accents
val DeepBluePrimary = Color(0xFF0B4DB8)
val DeepBlueDark = Color(0xFF07317B)
val SkyCyan = Color(0xFF0EA5E9)
val SkyCyanLight = Color(0xFF38BDF8)
val TurquoiseAccent = Color(0xFF14B8A6)
val TurquoiseLight = Color(0xFF2DD4BF)
val VioletAccent = Color(0xFF6D5EF6)
val VioletLight = Color(0xFF9A8CFF)

// Backward-compatible semantic aliases used across existing screens
val CalmBlue = DeepBluePrimary
val CalmBlueDeep = DeepBlueDark
val CalmBlueLight = SkyCyanLight
val CalmBlueSoft = Color(0xFFE5F1FF)
val BrandBlack = Color(0xFF0C1B33)
val CalmTextSecondary = Color(0xFF4E627F)

val CrystalBlue = SkyCyan
val ElectricBlue = DeepBluePrimary
val ElectricBlueLight = SkyCyanLight
val ElectricBlueDeep = DeepBlueDark
val EmeraldBrand = TurquoiseAccent
val EmeraldBrandLight = TurquoiseLight
val EmeraldBrandDeep = Color(0xFF0D9488)
val DeepViolet = VioletAccent
val DeepVioletLight = VioletLight
val CyanAccent = TurquoiseAccent
val CyanSoft = Color(0xFFD9F7F4)

// Light Surfaces (Crisp Airy White & Ice Tint — distinct from social media gray)
val LightBackground = Color(0xFFF5F9FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAF1FC)
val LightOutline = Color(0xFFD2E0F2)

// Dark Surfaces (Refined Deep Slate / Navy Glass)
val DarkBackground = Color(0xFF07111F)
val DarkSurface = Color(0xFF0E1C30)
val DarkSurfaceVariant = Color(0xFF152842)
val DarkSurfaceElevated = Color(0xFF1A3150)
val DarkOutline = Color(0xFF254063)

// Semantic Status Colors
val EmeraldSuccess = Color(0xFF0EA57A)
val AmberWarning = Color(0xFFD98A06)
val RoseError = Color(0xFFD93848)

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
        colors = listOf(DeepBluePrimary, SkyCyan, TurquoiseAccent)
    )
    val PrimaryVivid = Brush.horizontalGradient(
        colors = listOf(DeepBlueDark, DeepBluePrimary, SkyCyan, TurquoiseAccent)
    )
    val ElectricViolet = Brush.linearGradient(
        colors = listOf(DeepBluePrimary, VioletAccent)
    )
    val CyanBlue = Brush.linearGradient(
        colors = listOf(SkyCyan, TurquoiseAccent)
    )
    val VioletCyan = Brush.linearGradient(
        colors = listOf(VioletAccent, SkyCyan, TurquoiseAccent)
    )
    val CertificateDark = Brush.linearGradient(
        colors = listOf(Color(0xFF061529), Color(0xFF0B254A), Color(0xFF0C3A5B), Color(0xFF1C295F))
    )
    val GlassBorderDark = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.16f),
            SkyCyanLight.copy(alpha = 0.24f),
            VioletLight.copy(alpha = 0.18f)
        )
    )
    val GlassBorderLight = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.94f),
            SkyCyan.copy(alpha = 0.16f),
            VioletAccent.copy(alpha = 0.12f)
        )
    )
    val SpecularSheenDark = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.06f),
            Color.Transparent
        )
    )
    val SpecularSheenLight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.72f),
            Color.White.copy(alpha = 0.0f)
        )
    )
    val SplashDark = Brush.verticalGradient(
        colors = listOf(Color(0xFF061224), Color(0xFF0B2142), Color(0xFF0A2E4C))
    )
    val SplashLight = Brush.verticalGradient(
        colors = listOf(Color(0xFFF6FAFF), Color(0xFFE7F2FF), Color(0xFFDCF5F2))
    )
}

