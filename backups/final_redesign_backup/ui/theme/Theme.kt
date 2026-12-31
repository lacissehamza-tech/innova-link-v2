package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.core.config.LocalRemoteUiConfig
import com.example.core.config.RemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor

val LocalIsDarkTheme = compositionLocalOf { false }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun buildDarkColorScheme(primaryBlue: Color, softBlue: Color, accentBlue: Color) = darkColorScheme(
    primary = Color(0xFF4DA3FF),
    onPrimary = Color(0xFF041C3E),
    primaryContainer = Color(0xFF103463),
    onPrimaryContainer = softBlue,
    secondary = TurquoiseLight,
    onSecondary = Color(0xFF032A27),
    secondaryContainer = Color(0xFF0F3840),
    onSecondaryContainer = CyanSoft,
    tertiary = VioletLight,
    onTertiary = Color(0xFF1B104E),
    tertiaryContainer = Color(0xFF28205C),
    onTertiaryContainer = Color(0xFFE7E2FF),
    background = DarkBackground,
    onBackground = Color(0xFFEEF5FF),
    surface = DarkSurface,
    onSurface = Color(0xFFEEF5FF),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF9CB2CC),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E3452),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3A000C)
)

private fun buildLightColorScheme(primaryBlue: Color, primaryDark: Color, softBlue: Color, accentBlue: Color) = lightColorScheme(
    primary = primaryBlue,
    onPrimary = Color.White,
    primaryContainer = softBlue,
    onPrimaryContainer = primaryDark,
    secondary = TurquoiseAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = Color(0xFF064E49),
    tertiary = VioletAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECE9FF),
    onTertiaryContainer = Color(0xFF3424A6),
    background = LightBackground,
    onBackground = BrandBlack,
    surface = LightSurface,
    onSurface = BrandBlack,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = CalmTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2EBF8),
    error = RoseError,
    onError = Color.White
)

val InnovaShapes = Shapes(
    small = RoundedCornerShape(InnovaRadius.sm),
    medium = RoundedCornerShape(InnovaRadius.md),
    large = RoundedCornerShape(InnovaRadius.lg),
    extraLarge = RoundedCornerShape(InnovaRadius.xxl)
)

@Composable
fun InnovaLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    language: AppLanguage = AppLanguage.AR,
    remoteUiConfig: RemoteUiConfig = RemoteUiConfig.default(),
    content: @Composable () -> Unit
) {
    val primaryBlue = remember(remoteUiConfig.primaryBlueHex) {
        parseHexColorOrDefault(remoteUiConfig.primaryBlueHex, DeepBluePrimary)
    }
    val primaryDark = remember(remoteUiConfig.primaryDarkHex) {
        parseHexColorOrDefault(remoteUiConfig.primaryDarkHex, DeepBlueDark)
    }
    val softBlue = remember(remoteUiConfig.softBlueSurfaceHex) {
        parseHexColorOrDefault(remoteUiConfig.softBlueSurfaceHex, CalmBlueSoft)
    }
    val accentBlue = remember(remoteUiConfig.accentBlueHex) {
        parseHexColorOrDefault(remoteUiConfig.accentBlueHex, SkyCyan)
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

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
