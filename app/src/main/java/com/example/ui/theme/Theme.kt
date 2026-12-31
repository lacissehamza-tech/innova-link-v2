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
    primary = NeonCyan,
    onPrimary = SpaceBlack,
    primaryContainer = DeepNavyGlow,
    onPrimaryContainer = GlassWhite,
    secondary = LuminousOrange,
    onSecondary = SpaceBlack,
    secondaryContainer = Color(0xFF331B0E),
    onSecondaryContainer = LuminousOrangeSoft,
    tertiary = SubtleViolet,
    onTertiary = GlassWhite,
    tertiaryContainer = Color(0xFF1D1840),
    onTertiaryContainer = Color(0xFFE5DEFF),
    background = SpaceBlack,
    onBackground = GlassWhite,
    surface = DeepNavy,
    onSurface = GlassWhite,
    surfaceVariant = DeepNavyMid,
    onSurfaceVariant = GlassWhiteMuted,
    outline = NeonCyan.copy(alpha = 0.25f),
    outlineVariant = Color.Transparent,
    error = RoseError,
    onError = SpaceBlack
)

private fun buildLightColorScheme(primaryBlue: Color, primaryDark: Color, softBlue: Color, accentBlue: Color) = lightColorScheme(
    primary = Color(0xFF1E6FD9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF0E3D85),
    secondary = LuminousOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE6D6),
    onSecondaryContainer = Color(0xFF7A2E00),
    tertiary = SubtleViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECE8FF),
    onTertiaryContainer = Color(0xFF2B1A80),
    background = LightBackground,
    onBackground = Color(0xFF0F213B),
    surface = LightSurface,
    onSurface = Color(0xFF0F213B),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF4A6282),
    outline = LightOutline,
    outlineVariant = Color(0xFFE3ECF8),
    error = Color(0xFFD92647),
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
    darkTheme: Boolean = false,
    language: AppLanguage = AppLanguage.AR,
    remoteUiConfig: RemoteUiConfig = RemoteUiConfig.default(),
    content: @Composable () -> Unit
) {
    // Light Mode (clean white + calm blue + subtle Glassmorphism) is the default; Dark Mode remains selectable in Settings.
    val effectiveDark = darkTheme
    val primaryBlue = remember(remoteUiConfig.primaryBlueHex) {
        parseHexColorOrDefault(remoteUiConfig.primaryBlueHex, ElectricBluePrimary)
    }
    val primaryDark = remember(remoteUiConfig.primaryDarkHex) {
        parseHexColorOrDefault(remoteUiConfig.primaryDarkHex, ElectricBlueDeep)
    }
    val softBlue = remember(remoteUiConfig.softBlueSurfaceHex) {
        parseHexColorOrDefault(remoteUiConfig.softBlueSurfaceHex, DeepNavyGlow)
    }
    val accentBlue = remember(remoteUiConfig.accentBlueHex) {
        parseHexColorOrDefault(remoteUiConfig.accentBlueHex, NeonCyan)
    }

    val colorScheme = remember(effectiveDark, primaryBlue, primaryDark, softBlue, accentBlue) {
        if (effectiveDark) {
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
                isAppearanceLightStatusBars = !effectiveDark
                isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalIsDarkTheme provides effectiveDark,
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
