package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor

val LocalIsDarkTheme = compositionLocalOf { true }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF14357A),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = DeepVioletLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF341E6B),
    onSecondaryContainer = Color(0xFFEADDFF),
    tertiary = CyanAccent,
    onTertiary = Color(0xFF002429),
    tertiaryContainer = Color(0xFF064852),
    onTertiaryContainer = CyanSoft,
    background = DarkBackground,
    onBackground = Color(0xFFF0F4FF),
    surface = DarkSurface,
    onSurface = Color(0xFFF0F4FF),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5C2E3),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D2B4C),
    error = RoseError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF072B75),
    secondary = DeepViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE4FF),
    onSecondaryContainer = Color(0xFF2E106E),
    tertiary = CyanAccent,
    onTertiary = Color(0xFF00252A),
    tertiaryContainer = Color(0xFFCFF7FB),
    onTertiaryContainer = Color(0xFF003840),
    background = LightBackground,
    onBackground = Color(0xFF0C142B),
    surface = LightSurface,
    onSurface = Color(0xFF0C142B),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF445375),
    outline = LightOutline,
    outlineVariant = Color(0xFFE0E8FA),
    error = RoseError,
    onError = Color.White
)

val InnovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun InnovaLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = innovaTypography(language == AppLanguage.AR),
            shapes = InnovaShapes,
            content = content
        )
    }
}
