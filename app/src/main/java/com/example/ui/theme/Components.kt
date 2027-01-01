package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings

/**
 * Full-screen continuous Space Black & Deep Navy cosmic backdrop.
 * Soft balanced glows of Electric Blue, Neon Cyan, Luminous Orange, and subtle Violet.
 * Static by default to preserve battery on mid-range devices.
 */
@Composable
fun InnovaAmbientBackdrop(
    modifier: Modifier = Modifier,
    animateOrbs: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val baseBg = if (isDark) SpaceBlack else LightBackground

    val t = if (animateOrbs) {
        val transition = rememberInfiniteTransition(label = "cosmic_aurora")
        val drift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aurora_drift"
        )
        drift
    } else {
        0.4f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(listOf(SpaceBlack, DeepNavy, Color(0xFF050B18), SpaceBlack))
                } else {
                    Brush.verticalGradient(listOf(Color.White, LightBackground, Color(0xFFEEF4FC), Color.White))
                }
            )
            .drawBehind {
                val w = size.width
                val h = size.height

                // Electric Blue upper cosmic bloom
                val blueCenter = Offset(w * (0.16f + 0.06f * t), h * 0.06f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricBluePrimary.copy(alpha = if (isDark) 0.24f else 0.10f),
                            NeonCyan.copy(alpha = if (isDark) 0.06f else 0.02f),
                            Color.Transparent
                        ),
                        center = blueCenter,
                        radius = w * 0.92f
                    ),
                    center = blueCenter,
                    radius = w * 0.92f
                )

                // Neon Cyan subtle horizon light
                val cyanCenter = Offset(w * (0.86f - 0.05f * t), h * 0.34f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = if (isDark) 0.10f else 0.05f),
                            Color.Transparent
                        ),
                        center = cyanCenter,
                        radius = w * 0.72f
                    ),
                    center = cyanCenter,
                    radius = w * 0.72f
                )

                // Luminous Orange warm lower accent glow (very refined)
                val orangeCenter = Offset(w * 0.12f, h * 0.86f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LuminousOrange.copy(alpha = if (isDark) 0.11f else 0.05f),
                            Color.Transparent
                        ),
                        center = orangeCenter,
                        radius = w * 0.68f
                    ),
                    center = orangeCenter,
                    radius = w * 0.68f
                )

                // Minimal Violet deep-space halo
                val violetCenter = Offset(w * 0.88f, h * 0.12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SubtleViolet.copy(alpha = if (isDark) 0.09f else 0.04f),
                            Color.Transparent
                        ),
                        center = violetCenter,
                        radius = w * 0.50f
                    ),
                    center = violetCenter,
                    radius = w * 0.50f
                )
            }
    ) {
        content()
    }
}

/**
 * Reusable borderless, container-free floating text field palette.
 * Eliminates traditional rectangular boxes so inputs melt seamlessly into the cosmic backdrop.
 */
@Composable
fun innovaFloatingFieldColors(): TextFieldColors {
    val isDark = LocalIsDarkTheme.current
    val textColor = if (isDark) GlassWhite else Color(0xFF0F213B)
    val hintColor = if (isDark) GlassWhiteMuted else Color(0xFF536C8E)
    val activeAccent = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary
    val lightFill = if (isDark) Color.Transparent else Color.White.copy(alpha = 0.82f)
    return TextFieldDefaults.colors(
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        disabledTextColor = hintColor.copy(alpha = 0.6f),
        focusedContainerColor = lightFill,
        unfocusedContainerColor = lightFill,
        disabledContainerColor = lightFill.copy(alpha = 0.4f),
        errorContainerColor = lightFill,
        cursorColor = activeAccent,
        focusedIndicatorColor = activeAccent,
        unfocusedIndicatorColor = activeAccent.copy(alpha = 0.22f),
        disabledIndicatorColor = Color.Transparent,
        focusedLabelColor = activeAccent,
        unfocusedLabelColor = hintColor,
        focusedLeadingIconColor = activeAccent,
        unfocusedLeadingIconColor = hintColor,
        focusedTrailingIconColor = activeAccent,
        unfocusedTrailingIconColor = hintColor,
        focusedPlaceholderColor = hintColor.copy(alpha = 0.72f),
        unfocusedPlaceholderColor = hintColor.copy(alpha = 0.72f)
    )
}

/**
 * Floating borderless layout primitive (replaces legacy boxed cards across all screens).
 * Zero rectangular boxes, zero borders, zero dividers — content floats directly over the cosmic canvas.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
    elevatedGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val effectiveRadius = if (cornerRadius > 0.dp) cornerRadius else InnovaRadius.lg
    val glassShape = RoundedCornerShape(effectiveRadius)

    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = InnovaMotion.pressSpring,
        label = "float_press_scale"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (!isDark) {
                    Modifier
                        .clip(glassShape)
                        .background(Color.White.copy(alpha = 0.76f), glassShape)
                } else Modifier
            )
            .then(
                if (elevatedGlow) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isDark) NeonCyan else ElectricBluePrimary).copy(alpha = if (isDark) 0.08f else 0.05f),
                                    ElectricBluePrimary.copy(alpha = if (isDark) 0.04f else 0.02f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.22f, size.height * 0.3f),
                                radius = maxOf(size.width, size.height) * 0.65f
                            ),
                            center = Offset(size.width * 0.22f, size.height * 0.3f),
                            radius = maxOf(size.width, size.height) * 0.65f
                        )
                    }
                } else Modifier
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(
                            color = (if (isDark) NeonCyan else ElectricBluePrimary).copy(alpha = 0.16f)
                        ),
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Primary luminous floating action button with Electric Blue -> Neon Cyan -> subtle Luminous Orange glow.
 * Battery-friendly (no continuous idle animation).
 */
@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(InnovaRadius.pill)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.968f else 1f,
        animationSpec = InnovaMotion.pressSpring,
        label = "btn_press_scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(listOf(ElectricBluePrimary, NeonCyan))
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                GlassWhiteMuted.copy(alpha = 0.18f),
                                GlassWhiteMuted.copy(alpha = 0.12f)
                            )
                        )
                    },
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = SpaceBlack,
                    strokeWidth = 2.5.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) SpaceBlack else GlassWhiteMuted,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Floating 3D-feel holographic icon with soft radial cosmic light halo — ZERO square box, ZERO border.
 */
@Composable
fun NeonIconContainer(
    icon: ImageVector,
    accent: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.30f),
                            accent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        radius = this.size.minDimension * 0.62f
                    ),
                    radius = this.size.minDimension * 0.62f
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Floating INNOVA LINK emblem with soft Electric Blue / Neon Cyan cosmic glow — NO white box.
 */
@Composable
fun InnovaLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animatePulse: Boolean = false,
    showWordmark: Boolean = size >= 72.dp
) {
    val effectiveAlpha = if (animatePulse) {
        val transition = rememberInfiniteTransition(label = "logo_pulse")
        val glowAlpha by transition.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.58f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        glowAlpha
    } else {
        0.42f
    }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = 0.32f * effectiveAlpha),
                            ElectricBluePrimary.copy(alpha = 0.24f * effectiveAlpha),
                            LuminousOrange.copy(alpha = 0.12f * effectiveAlpha),
                            Color.Transparent
                        ),
                        radius = this.size.maxDimension * 0.72f
                    ),
                    radius = this.size.maxDimension * 0.72f
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.innova_link_fg),
            contentDescription = LocalAppStrings.current.brandName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (size >= 72.dp) 6.dp else 2.dp)
        )
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = LocalAppStrings.current.exploreVerified,
        tint = NeonCyan,
        modifier = modifier.size(18.dp)
    )
}

/**
 * Borderless floating status indicator: luminous micro-dot + crisp text (no rectangular pill box).
 */
@Composable
fun StatusPill(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_innovation),
            contentDescription = title,
            modifier = Modifier
                .size(136.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            GradientActionButton(
                text = actionText,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(0.76f)
            )
        }
    }
}

@Composable
fun LoadingStatePanel(
    message: String = LocalAppStrings.current.loadingText,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = NeonCyan,
            trackColor = ElectricBluePrimary.copy(alpha = 0.22f),
            strokeWidth = 2.5.dp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ErrorStateBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = LuminousOrange,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        if (onRetry != null) {
            TextButton(onClick = onRetry) {
                Text(strings.retryText, color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.CloudOff,
            contentDescription = null,
            tint = LuminousOrange,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = strings.offlineBannerText,
            style = MaterialTheme.typography.labelMedium,
            color = LuminousOrangeSoft,
            modifier = Modifier.weight(1f)
        )
        if (onRetry != null) {
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("offline_retry_button")
            ) {
                Text(strings.retryText, color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AvatarBadge(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(ElectricBluePrimary, SubtleViolet, NeonCyan))
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.take(2).uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun QrMatrixCanvas(
    matrix: com.example.core.security.QrCodeGenerator.QrMatrix,
    modifier: Modifier = Modifier,
    darkColor: Color = SpaceBlack,
    lightColor: Color = Color.White
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(lightColor)
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val moduleCount = matrix.size.coerceAtLeast(1)
            val moduleSize = minOf(size.width, size.height) / moduleCount.toFloat()
            val offsetX = (size.width - moduleSize * moduleCount) / 2f
            val offsetY = (size.height - moduleSize * moduleCount) / 2f
            for (r in 0 until moduleCount) {
                for (c in 0 until moduleCount) {
                    if (matrix.get(r, c)) {
                        drawRect(
                            color = darkColor,
                            topLeft = Offset(offsetX + c * moduleSize, offsetY + r * moduleSize),
                            size = Size(moduleSize + 0.35f, moduleSize + 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileCompletenessBar(
    progress: Float,
    title: String,
    completeLabel: String,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "profile_completeness"
    )
    val percent = (clamped * 100).toInt()
    val accent = when {
        percent >= 90 -> NeonCyan
        percent >= 60 -> ElectricBluePrimary
        else -> LuminousOrange
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (percent >= 100) completeLabel else title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(GlassWhiteMuted.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(ElectricBluePrimary, accent)))
            )
        }
    }
}
