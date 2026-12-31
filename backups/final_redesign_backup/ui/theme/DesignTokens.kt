package com.example.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings

/**
 * Centralized INNOVA LINK spacing scale.
 * Keep every screen aligned on a 4.dp baseline grid and enforce >= 48.dp touch targets.
 */
object InnovaSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val section: Dp = 28.dp
    val screenHorizontal: Dp = 16.dp
    val touchMin: Dp = 48.dp
    val maxContentWidth: Dp = 680.dp
}

/**
 * Unified corner radius system for balanced Glassmorphism and card hierarchy.
 */
object InnovaRadius {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 28.dp
    val pill: Dp = 50.dp
}

/**
 * Battery-conscious elevation tiers for surfaces and floating chrome.
 */
object InnovaElevation {
    val none: Dp = 0.dp
    val subtle: Dp = 2.dp
    val card: Dp = 6.dp
    val elevated: Dp = 12.dp
    val floating: Dp = 16.dp
}

/**
 * Smooth, lightweight motion constants (no continuous idle loops).
 */
object InnovaMotion {
    const val FAST_MS: Int = 180
    const val STANDARD_MS: Int = 260
    const val EMPHASIZED_MS: Int = 360

    val pressSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val gentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Standard 5-state contract supported across INNOVA LINK screens.
 */
enum class ScreenContentStatus {
    LOADING,
    EMPTY,
    SUCCESS,
    ERROR,
    OFFLINE
}

/**
 * Reusable 5-state container with smooth fade transitions and localized AR/FR/EN fallbacks.
 * Ensures every screen renders clear feedback for Loading, Empty, Success, Error, and Offline.
 */
@Composable
fun InnovaScreenStateContainer(
    status: ScreenContentStatus,
    modifier: Modifier = Modifier,
    emptyTitle: String? = null,
    emptyBody: String? = null,
    emptyActionText: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    loadingMessage: String? = null,
    cachedContentOnOffline: (@Composable () -> Unit)? = null,
    successContent: @Composable () -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    val defaultEmptyTitle = when (language) {
        AppLanguage.AR -> "لا يوجد محتوى حالياً"
        AppLanguage.FR -> "Aucun contenu pour le moment"
        AppLanguage.EN -> "No content yet"
    }
    val defaultEmptyBody = when (language) {
        AppLanguage.AR -> "عند إضافة بيانات جديدة ستظهر هنا مباشرة."
        AppLanguage.FR -> "Les nouvelles données apparaîtront ici automatiquement."
        AppLanguage.EN -> "New records will appear here automatically."
    }
    val defaultError = when (language) {
        AppLanguage.AR -> "تعذّر تحميل البيانات. حاول مرة أخرى."
        AppLanguage.FR -> "Impossible de charger les données. Réessayez."
        AppLanguage.EN -> "Unable to load data. Please try again."
    }

    AnimatedContent(
        targetState = status,
        transitionSpec = {
            fadeIn(animationSpec = tween(InnovaMotion.FAST_MS)) togetherWith
                fadeOut(animationSpec = tween(InnovaMotion.FAST_MS))
        },
        modifier = modifier,
        label = "screen_content_state"
    ) { currentState ->
        when (currentState) {
            ScreenContentStatus.LOADING -> {
                LoadingStatePanel(
                    message = loadingMessage ?: strings.loadingText,
                    modifier = Modifier.padding(vertical = InnovaSpacing.lg)
                )
            }
            ScreenContentStatus.EMPTY -> {
                EmptyStatePanel(
                    title = emptyTitle ?: defaultEmptyTitle,
                    body = emptyBody ?: defaultEmptyBody,
                    actionText = emptyActionText,
                    onAction = onEmptyAction,
                    modifier = Modifier.padding(horizontal = InnovaSpacing.screenHorizontal, vertical = InnovaSpacing.sm)
                )
            }
            ScreenContentStatus.ERROR -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = InnovaSpacing.screenHorizontal, vertical = InnovaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
                ) {
                    ErrorStateBanner(
                        message = errorMessage ?: defaultError,
                        onRetry = onRetry
                    )
                }
            }
            ScreenContentStatus.OFFLINE -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
                ) {
                    OfflineStatusBanner(
                        modifier = Modifier.padding(horizontal = InnovaSpacing.screenHorizontal)
                    )
                    if (cachedContentOnOffline != null) {
                        cachedContentOnOffline()
                    } else {
                        successContent()
                    }
                }
            }
            ScreenContentStatus.SUCCESS -> {
                successContent()
            }
        }
    }
}
