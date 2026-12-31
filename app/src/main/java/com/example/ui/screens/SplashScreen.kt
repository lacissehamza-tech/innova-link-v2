package com.example.ui.screens

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.config.LocalRemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBluePrimary
import com.example.ui.theme.GlassWhite
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LuminousOrange
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceBlack
import com.example.ui.theme.SubtleViolet
import kotlinx.coroutines.delay

private const val TAG = "EntryScreen"
private const val ENTRY_SAFETY_TIMEOUT_MS = 1100L
private const val ENTRY_MIN_DISPLAY_MS = 320L

@Composable
fun SplashScreen(
    isBootstrapReady: Boolean = true,
    onFinished: () -> Unit
) {
    val language = LocalAppLanguage.current
    val remoteConfig = LocalRemoteUiConfig.current
    val latestOnFinished by rememberUpdatedState(onFinished)
    var hasFinished by remember { mutableStateOf(false) }
    var contentVisible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (contentVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "entry_alpha"
    )

    fun finishOnce(reason: String) {
        if (!hasFinished) {
            hasFinished = true
            Log.i(TAG, "Entry transition -> $reason")
            latestOnFinished()
        }
    }

    val statusText = remember(language, isBootstrapReady, remoteConfig) {
        if (!isBootstrapReady) {
            remoteConfig.entryStatusFor(language)
        } else {
            when (language) {
                AppLanguage.AR -> "جاهز للاتصال الآمن..."
                AppLanguage.FR -> "Prêt pour une connexion sécurisée..."
                AppLanguage.EN -> "Ready for secure connection..."
            }
        }
    }

    LaunchedEffect(Unit) {
        contentVisible = true
        // Safety deadline guarantees the entry screen never blocks startup.
        delay(ENTRY_SAFETY_TIMEOUT_MS)
        finishOnce("safety_timeout")
    }

    LaunchedEffect(isBootstrapReady) {
        if (isBootstrapReady) {
            delay(ENTRY_MIN_DISPLAY_MS)
            finishOnce("bootstrap_ready")
        }
    }

    // Continuous borderless cosmic backdrop: Space Black -> Deep Navy with soft ambient light blooms
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SpaceBlack, DeepNavy, Color(0xFF07132B), SpaceBlack)
                )
            )
            .testTag("splash_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { finishOnce("user_tap") },
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial ambient blooms floating behind the emblem
        Box(
            modifier = Modifier
                .size(320.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ElectricBluePrimary.copy(alpha = 0.20f),
                            NeonCyan.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(210.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            SubtleViolet.copy(alpha = 0.10f),
                            LuminousOrange.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Pure floating emblem (NO box, NO border, NO rounded frame)
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    NeonCyan.copy(alpha = 0.28f),
                                    ElectricBluePrimary.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.innova_link_fg),
                    contentDescription = "INNOVA LINK",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(68.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = GlassWhite, fontWeight = FontWeight.ExtraBold)) {
                        append("INNOVA ")
                    }
                    withStyle(SpanStyle(color = NeonCyan, fontWeight = FontWeight.ExtraBold)) {
                        append("LINK")
                    }
                },
                style = MaterialTheme.typography.headlineMedium,
                letterSpacing = 2.4.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = GlassWhiteMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Ultra-thin luminous progress line floating directly on space black
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(GlassWhite.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .width(if (isBootstrapReady) 148.dp else 92.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(ElectricBluePrimary, NeonCyan, LuminousOrange)
                            )
                        )
                )
            }
        }
    }
}
