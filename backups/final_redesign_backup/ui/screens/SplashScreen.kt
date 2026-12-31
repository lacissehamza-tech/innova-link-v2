package com.example.ui.screens

import android.util.Log
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.config.LocalRemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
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
        animationSpec = tween(durationMillis = 220),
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

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val primaryAccent = if (isDark) com.example.ui.theme.SkyCyanLight else com.example.ui.theme.DeepBluePrimary
    val secondaryAccent = if (isDark) com.example.ui.theme.TurquoiseLight else com.example.ui.theme.TurquoiseAccent
    val badgeBg = if (isDark) Color(0xFF0C203D) else Color(0xFF081B36)
    val titleColor = if (isDark) Color(0xFFEEF5FF) else Color(0xFF081B36)
    val statusColor = if (isDark) Color(0xFF9FB8D6) else Color(0xFF3E5A7B)
    val bgBrush = if (isDark) {
        com.example.ui.theme.InnovaGradients.SplashDark
    } else {
        com.example.ui.theme.InnovaGradients.SplashLight
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("splash_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { finishOnce("user_tap") },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = primaryAccent.copy(alpha = 0.28f),
                        spotColor = secondaryAccent.copy(alpha = 0.30f)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(badgeBg)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                primaryAccent.copy(alpha = 0.55f),
                                secondaryAccent.copy(alpha = 0.45f),
                                com.example.ui.theme.VioletAccent.copy(alpha = 0.35f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.innova_link_fg),
                    contentDescription = "INNOVA LINK",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "INNOVA LINK",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = statusColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(124.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50)),
                color = primaryAccent,
                trackColor = secondaryAccent.copy(alpha = 0.22f)
            )
        }
    }
}
