package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val paletteTint = HubMenuPalette.colorAt(colorIndex)
    val animatedTint by animateColorAsState(
        targetValue = lerp(Color(0xFF0A6BFF), paletteTint, 0.24f),
        animationSpec = tween(durationMillis = 480),
        label = "cosmic_orb_tint"
    )
    val buttonScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.92f
            isMenuOpen -> 1.08f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cosmic_orb_scale"
    )
    val interactionGlow by animateFloatAsState(
        targetValue = when {
            isPressed -> 1f
            isMenuOpen -> 0.80f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "cosmic_orb_glow"
    )

    // Continuous lightweight animations read strictly in graphicsLayer/Canvas draw phase (zero recomposition per frame)
    val cosmicTransition = rememberInfiniteTransition(label = "cosmic_orb_loop")
    val orbitPhaseState = cosmicTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cosmic_orbit_phase"
    )
    val pulsePhaseState = cosmicTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cosmic_pulse_phase"
    )

    val sphereClipPath = remember { Path() }

    Box(
        modifier = modifier
            .size(54.dp)
            .semantics { contentDescription = strings.hubButtonLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 28.dp, color = Color(0xFF38BDF8)),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("hub_menu_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pulse = pulsePhaseState.value
                    scaleX = buttonScale
                    scaleY = buttonScale
                    // Subtle hover/float displacement inside graphicsLayer so touch bounds never jitter
                    translationY = ((pulse - 0.5f) * 2.6.dp.toPx()) * (1f - interactionGlow * 0.4f)
                }
        ) {
            val phase = orbitPhaseState.value
            val pulse = pulsePhaseState.value
            val glowBoost = interactionGlow

            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val center = Offset(cx, cy)
            val maxR = size.minDimension * 0.5f
            val sphereR = maxR * 0.62f

            val deepBlue = Color(0xFF0052CC)
            val brightAzure = lerp(Color(0xFF2196FF), animatedTint, 0.30f)
            val cyanCore = Color(0xFF67E8F9)
            val emeraldWhisper = Color(0xFF10B981)
            val emeraldGlow = Color(0xFF34D399)

            // 1. Soft Ambient Outer Halo (Deep Cosmic Blue with subtle Emerald edge whisper)
            val auraR = maxR * (0.94f + 0.05f * pulse + 0.05f * glowBoost)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to brightAzure.copy(alpha = 0.42f + 0.24f * glowBoost + 0.08f * pulse),
                        0.55f to deepBlue.copy(alpha = 0.24f + 0.16f * glowBoost),
                        0.82f to emeraldWhisper.copy(alpha = 0.10f + 0.10f * glowBoost + 0.04f * pulse),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = auraR
                ),
                radius = auraR,
                center = center
            )

            // Orbital geometry definitions (tilted 3D planetary ellipses)
            val tilt1 = -25f
            val rx1 = maxR * 0.92f
            val ry1 = maxR * 0.32f
            val orbit1AngleA = (phase * 2.0 * PI)
            val orbit1AngleB = orbit1AngleA + PI

            val tilt2 = 33f
            val rx2 = maxR * 0.85f
            val ry2 = maxR * 0.27f
            val orbit2AngleA = (-phase * 2.0 * PI) + 1.15
            val orbit2AngleB = orbit2AngleA + PI

            // 2. Back Halves of Tilted Planetary Rings (drawn BEHIND the 3D sphere for true depth)
            drawCosmicOrbitArc(
                center = center,
                rx = rx1,
                ry = ry1,
                tiltDegrees = tilt1,
                startAngle = 180f,
                sweepAngle = 180f,
                brush = Brush.horizontalGradient(
                    listOf(
                        brightAzure.copy(alpha = 0.18f),
                        cyanCore.copy(alpha = 0.32f + 0.18f * glowBoost),
                        emeraldGlow.copy(alpha = 0.18f)
                    )
                ),
                strokeWidth = 1.15.dp.toPx()
            )
            drawCosmicOrbitArc(
                center = center,
                rx = rx2,
                ry = ry2,
                tiltDegrees = tilt2,
                startAngle = 180f,
                sweepAngle = 180f,
                brush = Brush.horizontalGradient(
                    listOf(
                        emeraldGlow.copy(alpha = 0.16f),
                        brightAzure.copy(alpha = 0.26f + 0.15f * glowBoost),
                        cyanCore.copy(alpha = 0.18f)
                    )
                ),
                strokeWidth = 0.95.dp.toPx()
            )

            // Back-half orbiting particles (sin < 0 -> behind sphere)
            drawOrbitalParticleIfHalf(
                center = center, rx = rx1, ry = ry1, tiltDegrees = tilt1,
                angleRad = orbit1AngleA, drawFrontHalf = false,
                particleColor = cyanCore, glowBoost = glowBoost
            )
            drawOrbitalParticleIfHalf(
                center = center, rx = rx1, ry = ry1, tiltDegrees = tilt1,
                angleRad = orbit1AngleB, drawFrontHalf = false,
                particleColor = emeraldGlow, glowBoost = glowBoost
            )
            drawOrbitalParticleIfHalf(
                center = center, rx = rx2, ry = ry2, tiltDegrees = tilt2,
                angleRad = orbit2AngleA, drawFrontHalf = false,
                particleColor = Color(0xFF93C5FD), glowBoost = glowBoost
            )
            drawOrbitalParticleIfHalf(
                center = center, rx = rx2, ry = ry2, tiltDegrees = tilt2,
                angleRad = orbit2AngleB, drawFrontHalf = false,
                particleColor = cyanCore, glowBoost = glowBoost
            )

            // 3. Central 3D Volumetric Cosmic Sphere (clipped strictly to sphere circle)
            sphereClipPath.reset()
            sphereClipPath.addOval(
                Rect(
                    left = cx - sphereR,
                    top = cy - sphereR,
                    right = cx + sphereR,
                    bottom = cy + sphereR
                )
            )
            clipPath(sphereClipPath) {
                // Volumetric off-center 3D sphere gradient (upper-left illumination -> deep cosmic shadow limb)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to lerp(Color(0xFFA5F3FC), Color.White, 0.25f + 0.30f * glowBoost),
                            0.24f to brightAzure,
                            0.58f to deepBlue,
                            0.84f to Color(0xFF041D56),
                            1.00f to Color(0xFF020C28)
                        ),
                        center = Offset(cx - sphereR * 0.30f, cy - sphereR * 0.34f),
                        radius = sphereR * 1.46f
                    ),
                    radius = sphereR,
                    center = center
                )

                // Internal cosmic energy core pulse
                val innerCoreR = sphereR * (0.48f + 0.08f * pulse + 0.10f * glowBoost)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cyanCore.copy(alpha = 0.38f + 0.28f * glowBoost + 0.14f * pulse),
                            brightAzure.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx + sphereR * 0.04f, cy + sphereR * 0.05f),
                        radius = innerCoreR
                    ),
                    radius = innerCoreR,
                    center = Offset(cx + sphereR * 0.04f, cy + sphereR * 0.05f)
                )

                // Internal swirling plasma arcs (rotates gently with orbit phase)
                rotate(degrees = phase * 360f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                cyanCore.copy(alpha = 0.42f + 0.22f * glowBoost),
                                emeraldGlow.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = 15f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - sphereR * 0.66f, cy - sphereR * 0.66f),
                        size = Size(sphereR * 1.32f, sphereR * 1.32f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF60A5FA).copy(alpha = 0.36f + 0.20f * glowBoost),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = 200f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(cx - sphereR * 0.44f, cy - sphereR * 0.44f),
                        size = Size(sphereR * 0.88f, sphereR * 0.88f),
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Subtle emerald ambient bounce light along lower-right rim
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            emeraldGlow.copy(alpha = 0.34f + 0.14f * pulse + 0.18f * glowBoost),
                            Color.Transparent
                        ),
                        center = Offset(cx + sphereR * 0.44f, cy + sphereR * 0.42f),
                        radius = sphereR * 0.88f
                    ),
                    radius = sphereR * 0.88f,
                    center = Offset(cx + sphereR * 0.44f, cy + sphereR * 0.42f)
                )

                // Translucent glossy glass top dome specular reflection
                rotate(degrees = -30f, pivot = Offset(cx - sphereR * 0.28f, cy - sphereR * 0.36f)) {
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.56f + 0.16f * glowBoost),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(cx - sphereR * 0.58f, cy - sphereR * 0.72f),
                        size = Size(sphereR * 0.76f, sphereR * 0.42f)
                    )
                }

                // Crisp micro specular glint on glass surface
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f + 0.14f * glowBoost),
                    radius = sphereR * 0.10f,
                    center = Offset(cx - sphereR * 0.36f, cy - sphereR * 0.40f)
                )
            }

            // Glass Fresnel Sphere Rim
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.68f + 0.18f * glowBoost),
                        cyanCore.copy(alpha = 0.38f + 0.22f * glowBoost),
                        emeraldGlow.copy(alpha = 0.44f + 0.18f * glowBoost)
                    )
                ),
                radius = sphereR - 0.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.15.dp.toPx())
            )

            // 4. Front Halves of Tilted Planetary Rings (drawn IN FRONT of the 3D sphere)
            drawCosmicOrbitArc(
                center = center,
                rx = rx1,
                ry = ry1,
                tiltDegrees = tilt1,
                startAngle = 0f,
                sweepAngle = 180f,
                brush = Brush.horizontalGradient(
                    listOf(
                        brightAzure.copy(alpha = 0.62f + 0.22f * glowBoost),
                        cyanCore.copy(alpha = 0.88f + 0.12f * glowBoost),
                        emeraldGlow.copy(alpha = 0.66f + 0.20f * glowBoost)
                    )
                ),
                strokeWidth = 1.35.dp.toPx()
            )
            drawCosmicOrbitArc(
                center = center,
                rx = rx2,
                ry = ry2,
                tiltDegrees = tilt2,
                startAngle = 0f,
                sweepAngle = 180f,
                brush = Brush.horizontalGradient(
                    listOf(
                        emeraldGlow.copy(alpha = 0.52f + 0.22f * glowBoost),
                        cyanCore.copy(alpha = 0.76f + 0.18f * glowBoost),
                        brightAzure.copy(alpha = 0.62f + 0.22f * glowBoost)
                    )
                ),
                strokeWidth = 1.10.dp.toPx()
            )

            // Front-half orbiting particles (sin >= 0 -> in front of sphere with radiant bloom)
            drawOrbitalParticleIfHalf(
                center = center, rx = rx1, ry = ry1, tiltDegrees = tilt1,
                angleRad = orbit1AngleA, drawFrontHalf = true,
                particleColor = cyanCore, glowBoost = glowBoost
            )
            drawOrbitalParticleIfHalf(
                center = center, rx = rx1, ry = ry1, tiltDegrees = tilt1,
                angleRad = orbit1AngleB, drawFrontHalf = true,
                particleColor = emeraldGlow, glowBoost = glowBoost
            )
            drawOrbitalParticleIfHalf(
                center = center, rx = rx2, ry = ry2, tiltDegrees = tilt2,
                angleRad = orbit2AngleA, drawFrontHalf = true,
                particleColor = Color(0xFF93C5FD), glowBoost = glowBoost
            )
            drawOrbitalParticleIfHalf(
                center = center, rx = rx2, ry = ry2, tiltDegrees = tilt2,
                angleRad = orbit2AngleB, drawFrontHalf = true,
                particleColor = cyanCore, glowBoost = glowBoost
            )
        }
    }
}

private fun DrawScope.drawCosmicOrbitArc(
    center: Offset,
    rx: Float,
    ry: Float,
    tiltDegrees: Float,
    startAngle: Float,
    sweepAngle: Float,
    brush: Brush,
    strokeWidth: Float
) {
    rotate(degrees = tiltDegrees, pivot = center) {
        drawArc(
            brush = brush,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawOrbitalParticleIfHalf(
    center: Offset,
    rx: Float,
    ry: Float,
    tiltDegrees: Float,
    angleRad: Double,
    drawFrontHalf: Boolean,
    particleColor: Color,
    glowBoost: Float
) {
    val sinTheta = sin(angleRad).toFloat()
    val isFront = sinTheta >= 0f
    if (isFront != drawFrontHalf) return

    val cosTheta = cos(angleRad).toFloat()
    val localX = rx * cosTheta
    val localY = ry * sinTheta

    val tiltRad = tiltDegrees * (PI / 180.0)
    val cosTilt = cos(tiltRad).toFloat()
    val sinTilt = sin(tiltRad).toFloat()

    val pos = Offset(
        x = center.x + (localX * cosTilt - localY * sinTilt),
        y = center.y + (localX * sinTilt + localY * cosTilt)
    )

    val depthScale = if (isFront) 1f else 0.72f
    val haloRadius = (3.4.dp.toPx() + 0.9.dp.toPx() * glowBoost) * depthScale
    val coreRadius = (1.35.dp.toPx() + 0.25.dp.toPx() * glowBoost) * depthScale
    val baseAlpha = if (isFront) 0.92f else 0.45f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                particleColor.copy(alpha = (0.72f + 0.24f * glowBoost) * baseAlpha),
                Color.Transparent
            ),
            center = pos,
            radius = haloRadius
        ),
        radius = haloRadius,
        center = pos
    )
    drawCircle(
        color = Color.White.copy(alpha = baseAlpha),
        radius = coreRadius,
        center = pos
    )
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
