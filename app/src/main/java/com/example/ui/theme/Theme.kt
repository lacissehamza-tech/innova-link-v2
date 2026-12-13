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
    primaryContainer = Color(0xFF09366B),
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = EmeraldBrandLight,
    onSecondary = Color(0xFF002612),
    secondaryContainer = Color(0xFF074224),
    onSecondaryContainer = Color(0xFFC5FBE0),
    tertiary = CyanAccent,
    onTertiary = Color(0xFF002429),
    tertiaryContainer = Color(0xFF064650),
    onTertiaryContainer = CyanSoft,
    background = DarkBackground,
    onBackground = Color(0xFFF3FAF7),
    surface = DarkSurface,
    onSurface = Color(0xFFF3FAF7),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5CEC6),
    outline = DarkOutline,
    outlineVariant = Color(0xFF19303D),
    error = RoseError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = CrystalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF002B66),
    secondary = EmeraldBrand,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F7E5),
    onSecondaryContainer = Color(0xFF003819),
    tertiary = CyanAccent,
    onTertiary = Color(0xFF00252A),
    tertiaryContainer = Color(0xFFCFF7FB),
    onTertiaryContainer = Color(0xFF003840),
    background = LightBackground,
    onBackground = BrandBlack,
    surface = LightSurface,
    onSurface = BrandBlack,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF3E564F),
    outline = LightOutline,
    outlineVariant = Color(0xFFDCECE5),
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
