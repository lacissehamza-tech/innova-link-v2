package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.LocalAppStrings

@Composable
fun InnovaAmbientBackdrop(
    modifier: Modifier = Modifier,
    animateOrbs: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val baseBg = MaterialTheme.colorScheme.background
    val transition = rememberInfiniteTransition(label = "ambient_aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift"
    )
    val t = if (animateOrbs) drift else 0.4f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Electric Blue orb (top-start)
                val blueCenter = Offset(w * (0.15f + 0.12f * t), h * (0.12f + 0.05f * t))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricBlue.copy(alpha = if (isDark) 0.24f else 0.12f),
                            Color.Transparent
                        ),
                        center = blueCenter,
                        radius = w * 0.72f
                    ),
                    center = blueCenter,
                    radius = w * 0.72f
                )

                // Emerald Green orb (mid-end)
                val emeraldCenter = Offset(w * (0.88f - 0.10f * t), h * (0.34f + 0.06f * t))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EmeraldBrand.copy(alpha = if (isDark) 0.20f else 0.10f),
                            Color.Transparent
                        ),
                        center = emeraldCenter,
                        radius = w * 0.68f
                    ),
                    center = emeraldCenter,
                    radius = w * 0.68f
                )

                // Cyan orb (lower-start)
                val cyanCenter = Offset(w * (0.25f + 0.15f * t), h * (0.84f - 0.06f * t))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanAccent.copy(alpha = if (isDark) 0.16f else 0.09f),
                            Color.Transparent
                        ),
                        center = cyanCenter,
                        radius = w * 0.65f
                    ),
                    center = cyanCenter,
                    radius = w * 0.65f
                )

                // Subtle futuristic geometric arc
                drawArc(
                    color = (if (isDark) CyanAccent else ElectricBlue).copy(alpha = if (isDark) 0.06f else 0.05f),
                    startAngle = -35f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.25f, h * 0.04f),
                    size = androidx.compose.ui.geometry.Size(w * 1.25f, w * 1.25f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    elevatedGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "card_press_scale"
    )

    val surfaceColor = if (isDark) {
        DarkSurface.copy(alpha = if (elevatedGlow) 0.90f else 0.80f)
    } else {
        LightSurface.copy(alpha = if (elevatedGlow) 0.94f else 0.88f)
    }
    val borderBrush = if (isDark) InnovaGradients.GlassBorderDark else InnovaGradients.GlassBorderLight
    val sheenBrush = if (isDark) InnovaGradients.SpecularSheenDark else InnovaGradients.SpecularSheenLight

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (elevatedGlow) 14.dp else 8.dp,
                shape = shape,
                ambientColor = ElectricBlue.copy(alpha = if (isDark) 0.28f else 0.16f),
                spotColor = CyanAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = shape,
        color = surfaceColor,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = if (elevatedGlow) 4.dp else 2.dp
    ) {
        Box(
            modifier = Modifier
                .drawBehind {
                    // Subtle 3D top specular highlight
                    drawRoundRect(
                        brush = sheenBrush,
                        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                        size = size.copy(height = size.height * 0.42f)
                    )
                }
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btn_press_scale"
    )

    val transition = rememberInfiniteTransition(label = "btn_shimmer")
    val shimmerOffset by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = ElectricBlue.copy(alpha = 0.42f),
                spotColor = DeepViolet.copy(alpha = 0.42f)
            ),
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) InnovaGradients.PrimaryVivid else Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    ),
                    shape = shape
                )
                .drawBehind {
                    if (enabled && !isLoading) {
                        // Softened 3D glass rim
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.18f), Color.Transparent)
                            ),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            size = size.copy(height = size.height * 0.42f)
                        )
                        // Subtle moving sheen highlight
                        val sheenX = size.width * shimmerOffset
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.11f),
                                    Color.Transparent
                                ),
                                startX = sheenX - size.width * 0.25f,
                                endX = sheenX + size.width * 0.25f
                            )
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    if (leadingIcon != null) {
                        leadingIcon()
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun NeonIconContainer(
    icon: ImageVector,
    accent: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 22.dp
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.35f),
                spotColor = accent.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.10f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.45f), shape),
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

@Composable
fun InnovaLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animatePulse: Boolean = true,
    showWordmark: Boolean = size >= 72.dp
) {
    val transition = rememberInfiniteTransition(label = "logo_pulse")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val effectiveAlpha = if (animatePulse) glowAlpha else 0.40f
    val logoShape = RoundedCornerShape(percent = 22)
    val innerPad = if (size >= 80.dp) 6.dp else 3.dp
    val resId = if (showWordmark) R.drawable.innova_link_logo else R.drawable.innova_link_fg

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (size >= 80.dp) 12.dp else 4.dp,
                shape = logoShape,
                ambientColor = EmeraldBrand.copy(alpha = 0.28f * effectiveAlpha),
                spotColor = ElectricBlue.copy(alpha = 0.32f * effectiveAlpha)
            )
            .clip(logoShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = LocalAppStrings.current.brandName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad)
        )
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = LocalAppStrings.current.exploreVerified,
        tint = CyanAccent,
        modifier = modifier.size(18.dp)
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.40f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_innovation),
                contentDescription = title,
                modifier = Modifier
                    .size(144.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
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
                Spacer(modifier = Modifier.height(18.dp))
                GradientActionButton(
                    text = actionText,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(0.84f)
                )
            }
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
            color = CyanAccent,
            trackColor = ElectricBlue.copy(alpha = 0.2f),
            strokeWidth = 3.dp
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = RoseError.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, RoseError.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = RoseError
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(strings.retryText, color = RoseError, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AmberWarning.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = null,
                tint = AmberWarning,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.offlineBannerText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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
            .shadow(4.dp, CircleShape, ambientColor = ElectricBlue.copy(alpha = 0.3f))
            .clip(CircleShape)
            .background(InnovaGradients.ElectricViolet)
            .border(1.5.dp, CyanAccent.copy(alpha = 0.65f), CircleShape),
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
    darkColor: Color = Color(0xFF0A161E),
    lightColor: Color = Color.White
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = lightColor,
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f))
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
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
                            size = androidx.compose.ui.geometry.Size(moduleSize + 0.35f, moduleSize + 0.35f)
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
        percent >= 90 -> EmeraldSuccess
        percent >= 60 -> CyanAccent
        else -> AmberWarning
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
                color = MaterialTheme.colorScheme.onSurface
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
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(ElectricBlue, accent))
                    )
            )
        }
    }
}

