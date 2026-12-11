package com.example.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private const val TAG = "SplashScreen"
private const val SPLASH_WATCHDOG_TIMEOUT_MS = 1600L

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val strings = LocalAppStrings.current
    val latestOnFinished by rememberUpdatedState(onFinished)
    var hasFinished by remember { mutableStateOf(false) }

    fun finishOnce(reason: String) {
        if (!hasFinished) {
            hasFinished = true
            Log.i(TAG, "Splash transition triggered -> $reason")
            latestOnFinished()
        }
    }

    val logoScale = remember { Animatable(0.65f) }
    val contentAlpha = remember { Animatable(0.15f) }
    var showSubtitle by remember { mutableStateOf(true) }

    val transition = rememberInfiniteTransition(label = "splash_rings")
    val ringRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rot"
    )

    // Independent hard-timeout watchdog guarantees transition even if animations are disabled on Android 14
    LaunchedEffect(Unit) {
        delay(SPLASH_WATCHDOG_TIMEOUT_MS)
        finishOnce("watchdog_timeout")
    }

    LaunchedEffect(Unit) {
        try {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            contentAlpha.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
            showSubtitle = true
            delay(550)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Splash animation error; proceeding immediately", t)
        } finally {
            if (!hasFinished) {
                finishOnce("animation_completed")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("splash_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { finishOnce("user_tap") }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ElectricBlue.copy(alpha = 0.34f),
                        DeepViolet.copy(alpha = 0.22f),
                        DarkBackground
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Futuristic orbital tech rings in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.46f)
            val baseR = size.minDimension * 0.28f
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        ElectricBlue.copy(alpha = 0.35f),
                        Color.Transparent,
                        CyanAccent.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center
                ),
                radius = baseR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = DeepViolet.copy(alpha = 0.22f),
                radius = baseR * 1.38f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            val rad = Math.toRadians(ringRotation.toDouble())
            val sat = Offset(
                center.x + (baseR * 1.38f * kotlin.math.cos(rad)).toFloat(),
                center.y + (baseR * 1.38f * kotlin.math.sin(rad)).toFloat()
            )
            drawCircle(
                color = CyanAccent.copy(alpha = 0.85f),
                radius = 4.dp.toPx(),
                center = sat
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(32.dp)
                .scale(logoScale.value)
        ) {
            InnovaLogoMark(size = 148.dp, animatePulse = true)

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = strings.brandName,
                style = TextStyle(
                    brush = InnovaGradients.PrimaryVivid,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.5.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(contentAlpha.value)
            )

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(
                visible = showSubtitle,
                enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 3 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.brandTagline,
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanAccent,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.splashSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.74f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(26.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .width(136.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50)),
                        color = CyanAccent,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                }
            }
        }
    }
}
