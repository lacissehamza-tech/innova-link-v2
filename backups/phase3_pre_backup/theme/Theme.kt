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
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalRemoteUiConfig
import com.example.core.config.RemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor

val LocalIsDarkTheme = compositionLocalOf { false }

private fun buildDarkColorScheme(primaryBlue: Color, softBlue: Color, accentBlue: Color) = darkColorScheme(
    primary = accentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF153459),
    onPrimaryContainer = softBlue,
    secondary = primaryBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1A3A63),
    onSecondaryContainer = CyanSoft,
    tertiary = CalmBlueLight,
    onTertiary = Color(0xFF061B36),
    tertiaryContainer = Color(0xFF133055),
    onTertiaryContainer = CyanSoft,
    background = DarkBackground,
    onBackground = Color(0xFFEFF3F8),
    surface = DarkSurface,
    onSurface = Color(0xFFEFF3F8),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF9FB0C3),
    outline = DarkOutline,
    outlineVariant = Color(0xFF233242),
    error = RoseError,
    onError = Color.White
)

private fun buildLightColorScheme(primaryBlue: Color, primaryDark: Color, softBlue: Color, accentBlue: Color) = lightColorScheme(
    primary = primaryBlue,
    onPrimary = Color.White,
    primaryContainer = softBlue,
    onPrimaryContainer = primaryDark,
    secondary = accentBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDF4FE),
    onSecondaryContainer = primaryDark,
    tertiary = CalmBlueLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEBFF),
    onTertiaryContainer = primaryDark,
    background = LightBackground,
    onBackground = BrandBlack,
    surface = LightSurface,
    onSurface = BrandBlack,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = CalmTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE4E6EB),
    error = RoseError,
    onError = Color.White
)

val InnovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun InnovaLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    language: AppLanguage = AppLanguage.AR,
    remoteUiConfig: RemoteUiConfig = RemoteUiConfig.default(),
    content: @Composable () -> Unit
) {
    val primaryBlue = remember(remoteUiConfig.primaryBlueHex) {
        parseHexColorOrDefault(remoteUiConfig.primaryBlueHex, CalmBlue)
    }
    val primaryDark = remember(remoteUiConfig.primaryDarkHex) {
        parseHexColorOrDefault(remoteUiConfig.primaryDarkHex, CalmBlueDeep)
    }
    val softBlue = remember(remoteUiConfig.softBlueSurfaceHex) {
        parseHexColorOrDefault(remoteUiConfig.softBlueSurfaceHex, CalmBlueSoft)
    }
    val accentBlue = remember(remoteUiConfig.accentBlueHex) {
        parseHexColorOrDefault(remoteUiConfig.accentBlueHex, CalmBlueLight)
    }

    val colorScheme = remember(darkTheme, primaryBlue, primaryDark, softBlue, accentBlue) {
        if (darkTheme) {
            buildDarkColorScheme(primaryBlue, softBlue, accentBlue)
        } else {
            buildLightColorScheme(primaryBlue, primaryDark, softBlue, accentBlue)
        }
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalIsDarkTheme provides darkTheme,
        LocalRemoteUiConfig provides remoteUiConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = innovaTypography(language == AppLanguage.AR),
            shapes = InnovaShapes,
            content = content
        )
    }
}
