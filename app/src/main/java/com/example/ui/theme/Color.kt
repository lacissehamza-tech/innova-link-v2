package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Official INNOVA LINK Final Cosmic Identity:
// Space Black + Deep Navy + Neon Cyan + Electric Blue + Luminous Orange + Glass White + subtle Violet
val SpaceBlack = Color(0xFF030610)
val DeepNavy = Color(0xFF060E20)
val DeepNavyMid = Color(0xFF0B1833)
val DeepNavyGlow = Color(0xFF10244A)
val ElectricBluePrimary = Color(0xFF2979FF)
val ElectricBlueDeep = Color(0xFF0D47C9)
val NeonCyan = Color(0xFF00E5FF)
val NeonCyanSoft = Color(0xFF69F0FF)
val LuminousOrange = Color(0xFFFF7A2F)
val LuminousOrangeSoft = Color(0xFFFFA56B)
val SubtleViolet = Color(0xFF8A6BFF)
val GlassWhite = Color(0xFFF5F9FF)
val GlassWhiteMuted = Color(0xFF9EB6D6)

// Semantic tokens used across existing screens (mapped seamlessly to Cosmic Identity)
val DeepBluePrimary = ElectricBluePrimary
val DeepBlueDark = ElectricBlueDeep
val SkyCyan = NeonCyan
val SkyCyanLight = NeonCyanSoft
val TurquoiseAccent = NeonCyan
val TurquoiseLight = NeonCyanSoft
val VioletAccent = SubtleViolet
val VioletLight = Color(0xFFA992FF)

val CalmBlue = ElectricBluePrimary
val CalmBlueDeep = ElectricBlueDeep
val CalmBlueLight = NeonCyanSoft
val CalmBlueSoft = Color(0xFF0F264A)
val BrandBlack = GlassWhite
val CalmTextSecondary = GlassWhiteMuted

val CrystalBlue = NeonCyan
val ElectricBlue = ElectricBluePrimary
val ElectricBlueLight = NeonCyanSoft
val EmeraldBrand = NeonCyan
val EmeraldBrandLight = NeonCyanSoft
val EmeraldBrandDeep = ElectricBlueDeep
val DeepViolet = SubtleViolet
val DeepVioletLight = Color(0xFFA992FF)
val CyanAccent = NeonCyan
val CyanSoft = Color(0xFF082D3B)

// Light mode primary surfaces (crisp white with calm blue undertones & subtle frosted tint)
val LightBackground = Color(0xFFF7FAFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECF3FC)
val LightOutline = Color(0xFFD3E1F5)

// Primary Dark Cosmic Surfaces (continuous seamless space black / deep navy)
val DarkBackground = SpaceBlack
val DarkSurface = DeepNavy
val DarkSurfaceVariant = DeepNavyMid
val DarkSurfaceElevated = DeepNavyGlow
val DarkOutline = Color.Transparent

// Semantic Status Colors
val EmeraldSuccess = Color(0xFF2EF2B8)
val AmberWarning = LuminousOrange
val RoseError = Color(0xFFFF5C72)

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
        colors = listOf(ElectricBluePrimary, NeonCyan)
    )
    val PrimaryVivid = Brush.horizontalGradient(
        colors = listOf(ElectricBluePrimary, NeonCyan, LuminousOrange)
    )
    val OrangePulse = Brush.horizontalGradient(
        colors = listOf(LuminousOrange, LuminousOrangeSoft)
    )
    val ElectricViolet = Brush.linearGradient(
        colors = listOf(ElectricBluePrimary, SubtleViolet)
    )
    val CyanBlue = Brush.linearGradient(
        colors = listOf(NeonCyan, ElectricBluePrimary)
    )
    val VioletCyan = Brush.linearGradient(
        colors = listOf(SubtleViolet, NeonCyan, LuminousOrange)
    )
    val CertificateDark = Brush.linearGradient(
        colors = listOf(SpaceBlack, DeepNavy, DeepNavyMid, Color(0xFF141B3E))
    )
    val GlassBorderDark = Brush.linearGradient(
        colors = listOf(Color.Transparent, Color.Transparent)
    )
    val GlassBorderLight = Brush.linearGradient(
        colors = listOf(Color.Transparent, Color.Transparent)
    )
    val SpecularSheenDark = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.03f), Color.Transparent)
    )
    val SpecularSheenLight = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
    )
    val SplashDark = Brush.verticalGradient(
        colors = listOf(SpaceBlack, DeepNavy, Color(0xFF08142B), SpaceBlack)
    )
    val SplashLight = Brush.verticalGradient(
        colors = listOf(Color(0xFF040917), DeepNavy, Color(0xFF071A36))
    )
    val FloatingBottomBar = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            SpaceBlack.copy(alpha = 0.76f),
            SpaceBlack.copy(alpha = 0.94f)
        )
    )
    val FloatingBottomBarLight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.0f),
            Color(0xFFF7FAFF).copy(alpha = 0.88f),
            Color.White.copy(alpha = 0.97f)
        )
    )
}


