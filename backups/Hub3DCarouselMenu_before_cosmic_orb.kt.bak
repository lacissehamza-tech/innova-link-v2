package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

object HubMenuPalette {
    val InnovationAccents: List<Color> = listOf(
        ElectricBlue,           // Electric Blue #1769FF
        CyanAccent,             // Cyan #16C7D9
        Color(0xFF4F46E5),      // Indigo
        Color(0xFF0D9488)       // Teal
    )

    fun colorAt(index: Int): Color {
        if (InnovationAccents.isEmpty()) return ElectricBlue
        val safeIndex = ((index % InnovationAccents.size) + InnovationAccents.size) % InnovationAccents.size
        return InnovationAccents[safeIndex]
    }

    fun nextIndex(currentIndex: Int): Int {
        if (InnovationAccents.isEmpty()) return 0
        return ((currentIndex % InnovationAccents.size) + InnovationAccents.size + 1) % InnovationAccents.size
    }
}

enum class HubMenuDestination {
    VAULT,
    FEED,
    UNIVERSITIES,
    INCUBATORS,
    TECH_MAKERS,
    INVESTORS,
    MESSAGES,
    AI_ASSISTANT,
    VERIFICATION
}

private data class HubCarouselEntry(
    val destination: HubMenuDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val cardAccent: Color
)

@Composable
fun SignatureHubButton(
    colorIndex: Int,
    isMenuOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val targetAccent = HubMenuPalette.colorAt(colorIndex)
    val nextAccent = HubMenuPalette.colorAt(colorIndex + 1)

    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 420),
        label = "hub_accent_color"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = nextAccent,
        animationSpec = tween(durationMillis = 420),
        label = "hub_secondary_color"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (isMenuOpen) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hub_btn_scale"
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (isMenuOpen) 45f else (colorIndex % 4) * 18f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hub_icon_rotation"
    )

    val gradientBrush = Brush.linearGradient(
        colors = listOf(animatedAccent, animatedSecondary)
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .size(54.dp)
            .graphicsLayer {
                scaleX = buttonScale
                scaleY = buttonScale
            }
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = animatedAccent.copy(alpha = 0.55f),
                spotColor = animatedAccent.copy(alpha = 0.65f)
            )
            .testTag("hub_menu_button"),
        shape = CircleShape,
        color = if (isDark) DarkSurface.copy(alpha = 0.96f) else LightSurface.copy(alpha = 0.98f),
        border = BorderStroke(
            width = 2.dp,
            brush = gradientBrush
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = if (isDark) 0.34f else 0.18f),
                            animatedSecondary.copy(alpha = if (isDark) 0.12f else 0.06f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Hub,
                contentDescription = strings.hubButtonLabel,
                tint = animatedAccent,
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        rotationZ = iconRotation
                    }
            )
        }
    }
}

@Composable
fun Hub3DCarouselOverlay(
    visible: Boolean,
    colorIndex: Int,
    onDismiss: () -> Unit,
    onSelectDestination: (HubMenuDestination) -> Unit
) {
    BackHandler(enabled = visible) {
        onDismiss()
    }

    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val activeAccent by animateColorAsState(
        targetValue = HubMenuPalette.colorAt(colorIndex),
        animationSpec = tween(durationMillis = 420),
        label = "hub_overlay_accent"
    )
    val accentCompanion by animateColorAsState(
        targetValue = HubMenuPalette.colorAt(colorIndex + 1),
        animationSpec = tween(durationMillis = 420),
        label = "hub_overlay_companion"
    )

    val items = remember(strings) {
        listOf(
            HubCarouselEntry(
                destination = HubMenuDestination.VAULT,
                title = strings.hubVaultTitle,
                subtitle = strings.hubVaultSubtitle,
                icon = Icons.Filled.Shield,
                cardAccent = HubMenuPalette.colorAt(0)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.FEED,
                title = strings.hubFeedTitle,
                subtitle = strings.hubFeedSubtitle,
                icon = Icons.Filled.DynamicFeed,
                cardAccent = HubMenuPalette.colorAt(1)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.UNIVERSITIES,
                title = strings.hubUniversitiesTitle,
                subtitle = strings.hubUniversitiesSubtitle,
                icon = Icons.Filled.School,
                cardAccent = HubMenuPalette.colorAt(2)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.INCUBATORS,
                title = strings.hubIncubatorsTitle,
                subtitle = strings.hubIncubatorsSubtitle,
                icon = Icons.Filled.RocketLaunch,
                cardAccent = HubMenuPalette.colorAt(3)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.TECH_MAKERS,
                title = strings.hubMakersTitle,
                subtitle = strings.hubMakersSubtitle,
                icon = Icons.Filled.Groups,
                cardAccent = HubMenuPalette.colorAt(0)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.INVESTORS,
                title = strings.hubInvestorsTitle,
                subtitle = strings.hubInvestorsSubtitle,
                icon = Icons.Filled.TrendingUp,
                cardAccent = HubMenuPalette.colorAt(1)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.MESSAGES,
                title = strings.hubMessagesTitle,
                subtitle = strings.hubMessagesSubtitle,
                icon = Icons.Filled.ChatBubble,
                cardAccent = HubMenuPalette.colorAt(2)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.AI_ASSISTANT,
                title = strings.hubAiTitle,
                subtitle = strings.hubAiSubtitle,
                icon = Icons.Filled.AutoAwesome,
                cardAccent = HubMenuPalette.colorAt(3)
            ),
            HubCarouselEntry(
                destination = HubMenuDestination.VERIFICATION,
                title = strings.hubVerificationTitle,
                subtitle = strings.hubVerificationSubtitle,
                icon = Icons.Filled.VerifiedUser,
                cardAccent = HubMenuPalette.colorAt(0)
            )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
    ) {
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { items.size })
        val activeEntry = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
        val scrimColor = if (isDark) {
            DarkBackground.copy(alpha = 0.88f)
        } else {
            Color(0xFF0A1328).copy(alpha = 0.72f)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* Consume taps inside the hub stage so only outer scrim dismisses */ }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header row with title + dismiss button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.hubOverlayTitle,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.hubSwipeHint,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    IconButton(
                        onClick = onDismiss,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_hub_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.closeText
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Interactive 3D Rotatable Carousel / Wheel
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    val cardWidth = 196.dp
                    val sidePadding = ((maxWidth - cardWidth) / 2).coerceAtLeast(24.dp)

                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(cardWidth),
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        pageSpacing = 12.dp,
                        beyondViewportPageCount = 2,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hub_3d_carousel_pager")
                    ) { page ->
                    val entry = items[page]
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = abs(pageOffset).coerceIn(0f, 1.8f)
                    val depthFactor = absOffset.coerceAtMost(1f)
                    val isCenter = page == pagerState.currentPage

                    val rtlSign = if (isRtl) -1f else 1f
                    val cardRotationY = (pageOffset * 34f * rtlSign).coerceIn(-58f, 58f)
                    val cardScale = lerp(1.06f, 0.74f, depthFactor)
                    val cardAlpha = lerp(1.0f, 0.44f, depthFactor)
                    val cardAccentColor = lerp(entry.cardAccent, activeAccent, 0.52f)

                    Surface(
                        onClick = {
                            if (isCenter) {
                                onSelectDestination(entry.destination)
                                onDismiss()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(page) }
                            }
                        },
                        modifier = Modifier
                            .size(width = 196.dp, height = 210.dp)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                rotationY = cardRotationY
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                                translationY = absOffset * absOffset * 18.dp.toPx()
                            }
                            .shadow(
                                elevation = if (isCenter) 22.dp else 6.dp,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = cardAccentColor.copy(alpha = 0.55f),
                                spotColor = cardAccentColor.copy(alpha = 0.65f)
                            )
                            .testTag("hub_carousel_card_${entry.destination.name.lowercase()}"),
                        shape = RoundedCornerShape(30.dp),
                        color = if (isDark) {
                            DarkSurface.copy(alpha = 0.96f)
                        } else {
                            LightSurface.copy(alpha = 0.98f)
                        },
                        border = BorderStroke(
                            width = if (isCenter) 2.2.dp else 1.dp,
                            brush = if (isCenter) {
                                Brush.linearGradient(listOf(activeAccent, accentCompanion))
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        cardAccentColor.copy(alpha = 0.30f),
                                        cardAccentColor.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            cardAccentColor.copy(alpha = if (isDark) 0.24f else 0.12f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(activeAccent, cardAccentColor)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = entry.icon,
                                        contentDescription = entry.title,
                                        tint = Color.White,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                Text(
                                    text = entry.title,
                                    color = if (isDark) Color.White else Color(0xFF0C142B),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                }

                Spacer(Modifier.height(18.dp))

                // Page Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, _ ->
                        val isActiveDot = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (isActiveDot) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActiveDot) activeAccent else Color.White.copy(alpha = 0.35f)
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // High-Contrast Active Card Caption & Primary Action (15sp-18sp SemiBold/Bold)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDark) {
                        DarkSurface.copy(alpha = 0.96f)
                    } else {
                        LightSurface.copy(alpha = 0.98f)
                    },
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = activeAccent.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedContent(
                            targetState = activeEntry,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            },
                            label = "hub_caption_content"
                        ) { focused ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = focused.title,
                                    color = if (isDark) Color.White else Color(0xFF0C142B),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = focused.subtitle,
                                    color = if (isDark) Color(0xFFD6E0F5) else Color(0xFF283759),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 21.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                onSelectDestination(activeEntry.destination)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeAccent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("hub_open_destination_button")
                        ) {
                            Text(
                                text = strings.hubOpenDestination,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
