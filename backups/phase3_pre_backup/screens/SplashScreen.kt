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

    val primaryBlue = MaterialTheme.colorScheme.primary
    val topBg = Color(0xFFF3F7FE)
    val bottomBg = Color(0xFFDCEAFE)
    val darkSquareBg = Color(0xFF0F2544)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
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
                    .size(72.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = primaryBlue.copy(alpha = 0.25f),
                        spotColor = primaryBlue.copy(alpha = 0.28f)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(darkSquareBg)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.innova_link_fg),
                    contentDescription = "INNOVA LINK",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "INNOVA LINK",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = darkSquareBg,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF476282),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(116.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50)),
                color = primaryBlue,
                trackColor = primaryBlue.copy(alpha = 0.16f)
            )
        }
    }
}
