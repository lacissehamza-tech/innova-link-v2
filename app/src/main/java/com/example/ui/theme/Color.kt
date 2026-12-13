package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Official INNOVA LINK Brand Palette (Emerald Green, Crystal Blue, Sleek Black & White)
val EmeraldBrand = Color(0xFF00A84F)
val EmeraldBrandLight = Color(0xFF22D37A)
val EmeraldBrandDeep = Color(0xFF007A38)
val CrystalBlue = Color(0xFF006EE6)
val BrandBlack = Color(0xFF0B1117)

// Semantic Brand Accents (aligned across existing UI callers)
val ElectricBlue = CrystalBlue
val DeepViolet = Color(0xFF009B5A) // Harmonized Emerald-Teal bridge
val CyanAccent = Color(0xFF0FBED8)

val ElectricBlueLight = Color(0xFF3898FF)
val ElectricBlueDeep = Color(0xFF004BB5)
val DeepVioletLight = EmeraldBrandLight
val CyanSoft = Color(0xFF7CEBF7)

// Dark Surfaces (Sleek Obsidian Tech Glass)
val DarkBackground = Color(0xFF050D12)
val DarkSurface = Color(0xFF0A161E)
val DarkSurfaceVariant = Color(0xFF11222D)
val DarkSurfaceElevated = Color(0xFF172E3C)
val DarkOutline = Color(0xFF224052)

// Light Surfaces (Crisp Pure White & Cool Mint-Ice Glass)
val LightBackground = Color(0xFFF6FBF9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAF5F1)
val LightOutline = Color(0xFFC8E2D7)

// Semantic Status Colors
val EmeraldSuccess = Color(0xFF10B981)
val AmberWarning = Color(0xFFF59E0B)
val RoseError = Color(0xFFEF4444)

object InnovaGradients {
    val Primary = Brush.linearGradient(
        colors = listOf(EmeraldBrand, CyanAccent, ElectricBlue)
    )
    val PrimaryVivid = Brush.horizontalGradient(
        colors = listOf(EmeraldBrand, CyanAccent, ElectricBlue)
    )
    val ElectricViolet = Brush.linearGradient(
        colors = listOf(ElectricBlue, EmeraldBrand)
    )
    val CyanBlue = Brush.linearGradient(
        colors = listOf(CyanAccent, ElectricBlue)
    )
    val VioletCyan = Brush.linearGradient(
        colors = listOf(EmeraldBrand, CyanAccent)
    )
    val CertificateDark = Brush.linearGradient(
        colors = listOf(Color(0xFF06131C), Color(0xFF092A32), Color(0xFF08213D))
    )
    val GlassBorderDark = Brush.linearGradient(
        colors = listOf(
            EmeraldBrandLight.copy(alpha = 0.36f),
            CyanAccent.copy(alpha = 0.36f),
            ElectricBlue.copy(alpha = 0.34f)
        )
    )
    val GlassBorderLight = Brush.linearGradient(
        colors = listOf(
            EmeraldBrand.copy(alpha = 0.24f),
            CyanAccent.copy(alpha = 0.24f),
            ElectricBlue.copy(alpha = 0.24f)
        )
    )
    val SpecularSheenDark = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.08f),
            Color.Transparent
        )
    )
    val SpecularSheenLight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.56f),
            Color.White.copy(alpha = 0.0f)
        )
    )
}
