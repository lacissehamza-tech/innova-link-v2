package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary INNOVA LINK Futuristic Brand Palette
val ElectricBlue = Color(0xFF1769FF)
val DeepViolet = Color(0xFF7547E8)
val CyanAccent = Color(0xFF16C7D9)

val ElectricBlueLight = Color(0xFF5B96FF)
val ElectricBlueDeep = Color(0xFF0A47CC)
val DeepVioletLight = Color(0xFFA07BFF)
val CyanSoft = Color(0xFF8BEAF3)

// Dark Surfaces (Deep Space Tech Navy)
val DarkBackground = Color(0xFF050814)
val DarkSurface = Color(0xFF0B1224)
val DarkSurfaceVariant = Color(0xFF131E38)
val DarkSurfaceElevated = Color(0xFF1A284A)
val DarkOutline = Color(0xFF283A63)

// Light Surfaces (Crisp Ice Glass)
val LightBackground = Color(0xFFF2F6FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEFF)
val LightOutline = Color(0xFFC7D6F5)

// Semantic Status Colors
val EmeraldSuccess = Color(0xFF10B981)
val AmberWarning = Color(0xFFF59E0B)
val RoseError = Color(0xFFEF4444)

object InnovaGradients {
    val Primary = Brush.linearGradient(
        colors = listOf(ElectricBlue, DeepViolet, CyanAccent)
    )
    val PrimaryVivid = Brush.horizontalGradient(
        colors = listOf(ElectricBlue, DeepViolet, CyanAccent)
    )
    val ElectricViolet = Brush.linearGradient(
        colors = listOf(ElectricBlue, DeepViolet)
    )
    val CyanBlue = Brush.linearGradient(
        colors = listOf(CyanAccent, ElectricBlue)
    )
    val VioletCyan = Brush.linearGradient(
        colors = listOf(DeepViolet, CyanAccent)
    )
    val CertificateDark = Brush.linearGradient(
        colors = listOf(Color(0xFF080F24), Color(0xFF161D46), Color(0xFF0A2742))
    )
    val GlassBorderDark = Brush.linearGradient(
        colors = listOf(
            CyanAccent.copy(alpha = 0.45f),
            ElectricBlue.copy(alpha = 0.35f),
            DeepViolet.copy(alpha = 0.40f)
        )
    )
    val GlassBorderLight = Brush.linearGradient(
        colors = listOf(
            ElectricBlue.copy(alpha = 0.30f),
            CyanAccent.copy(alpha = 0.28f),
            DeepViolet.copy(alpha = 0.22f)
        )
    )
    val SpecularSheenDark = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.11f),
            Color.Transparent
        )
    )
    val SpecularSheenLight = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.72f),
            Color.White.copy(alpha = 0.0f)
        )
    )
}
