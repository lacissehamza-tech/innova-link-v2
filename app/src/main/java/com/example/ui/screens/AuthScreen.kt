package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.data.local.PreferencesManager
import com.example.data.model.ProfileType
import com.example.data.remote.EmailAuthValidator
import com.example.data.remote.GOOGLE_PENDING_REGISTRATION_MARKER
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.sendPasswordResetEmail
import com.example.data.remote.signInWithEmailPassword
import com.example.data.remote.signUpWithEmailPassword
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlueDeep
import com.example.ui.theme.ElectricBluePrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassWhite
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightOutline
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceVariant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LuminousOrange
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseError
import com.example.ui.theme.SpaceBlack
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    preferencesManager: PreferencesManager,
    onAuthSuccess: (verificationSent: Boolean?) -> Unit,
    onAuthInProgressChanged: (Boolean) -> Unit = {},
    onEnterGuestPreview: () -> Unit = {},
    onRetryFirebase: () -> Unit = {},
    isFirebaseReady: Boolean = true,
    isOnline: Boolean = true,
    firebaseError: String? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val authStrings = remember(currentLang) { authAccountStringsFor(currentLang) }
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }
            .onFailure { Log.w("AuthScreen", "CredentialManager unavailable on device", it) }
            .getOrNull()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Login, 1 = Register, 2 = Recovery
    var isEmailSubmitting by remember { mutableStateOf(false) }
    var isGoogleSubmitting by remember { mutableStateOf(false) }
    var isResetSubmitting by remember { mutableStateOf(false) }
    val isBusy = isEmailSubmitting || isGoogleSubmitting || isResetSubmitting

    // Errors are shown strictly after an explicit user submission fails (never automatically on open).
    var bannerError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // Login tab state
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }
    var loginEmailError by remember { mutableStateOf<String?>(null) }
    var loginPasswordError by remember { mutableStateOf<String?>(null) }

    // Register tab state
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var regConfirmPasswordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(ProfileType.STUDENT) }
    var university by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("") }
    var regNameError by remember { mutableStateOf<String?>(null) }
    var regEmailError by remember { mutableStateOf<String?>(null) }
    var regPasswordError by remember { mutableStateOf<String?>(null) }
    var regConfirmError by remember { mutableStateOf<String?>(null) }

    // Recovery tab state
    var recoveryEmail by remember { mutableStateOf("") }
    var recoveryEmailError by remember { mutableStateOf<String?>(null) }

    fun clearFeedback() {
        bannerError = null
        successMessage = null
        loginEmailError = null
        loginPasswordError = null
        regNameError = null
        regEmailError = null
        regPasswordError = null
        regConfirmError = null
        recoveryEmailError = null
    }

    // Bounded silent auto sign-in attempt on launch (never blocks UI or surfaces errors on failure)
    LaunchedEffect(isFirebaseReady, isOnline) {
        if (isFirebaseReady && isOnline && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { onAuthSuccess(null) },
                onUnauthenticated = {},
                scope = scope,
                isOnline = isOnline
            )
        } else {
            Log.i("AuthScreen", "Skipping silent auto sign-in (ready=$isFirebaseReady, online=$isOnline)")
        }
    }

    val primaryAccent = if (isDark) NeonCyan else colorScheme.primary
    val primaryStrong = if (isDark) ElectricBluePrimary else ElectricBlueDeep
    val titleColor = if (isDark) GlassWhite else colorScheme.onBackground
    val subtitleColor = if (isDark) GlassWhiteMuted else colorScheme.onSurfaceVariant
    val guestAccent = if (isDark) LuminousOrange else Color(0xFFC84B00)
    val errorColor = if (isDark) RoseError else colorScheme.error
    val successColor = if (isDark) EmeraldSuccess else Color(0xFF0A7D56)
    val cardBackground = if (isDark) DeepNavy.copy(alpha = 0.72f) else LightSurface.copy(alpha = 0.94f)
    val cardBorder = if (isDark) NeonCyan.copy(alpha = 0.16f) else LightOutline.copy(alpha = 0.85f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        0.0f to SpaceBlack,
                        0.45f to DeepNavy,
                        1.0f to SpaceBlack
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to LightBackground,
                        0.5f to Color(0xFFEAF2FD),
                        1.0f to LightSurface
                    )
                }
            )
    ) {
        if (isDark) {
            Image(
                painter = painterResource(id = R.drawable.auth_campus_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.14f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to SpaceBlack.copy(alpha = 0.78f),
                            0.5f to DeepNavy.copy(alpha = 0.76f),
                            1.0f to SpaceBlack.copy(alpha = 0.95f)
                        )
                    )
            )
        } else {
            // Soft atmospheric brand light-mode glows (clean, calm, modern)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2979FF).copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.10f),
                        radius = size.maxDimension * 0.42f
                    ),
                    radius = size.maxDimension * 0.42f,
                    center = Offset(size.width * 0.85f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF00B8D4).copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.86f),
                        radius = size.maxDimension * 0.38f
                    ),
                    radius = size.maxDimension * 0.38f,
                    center = Offset(size.width * 0.12f, size.height * 0.86f)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            val minScreenHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minScreenHeight)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top language switcher (AR / FR / EN) with 48.dp touch targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDark) DeepNavy.copy(alpha = 0.65f) else LightSurface.copy(alpha = 0.9f),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) GlassWhite.copy(alpha = 0.10f) else LightOutline
                        ),
                        shadowElevation = if (isDark) 0.dp else 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val active = currentLang == lang
                                val chipBg by animateColorAsState(
                                    targetValue = if (active) {
                                        if (isDark) ElectricBluePrimary.copy(alpha = 0.28f) else colorScheme.primaryContainer
                                    } else {
                                        Color.Transparent
                                    },
                                    animationSpec = tween(180),
                                    label = "lang_chip_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(chipBg)
                                        .clickable { scope.launch { preferencesManager.setLanguage(lang) } }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Filled.Language,
                                                contentDescription = null,
                                                tint = primaryAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = lang.nativeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) {
                                                if (isDark) NeonCyan else colorScheme.onPrimaryContainer
                                            } else subtitleColor,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))

                // Centered Identity Header
                Column(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(78.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            (if (isDark) NeonCyan else ElectricBluePrimary).copy(alpha = if (isDark) 0.28f else 0.16f),
                                            Color.Transparent
                                        )
                                    ),
                                    shape = CircleShape
                                )
                        )
                        Surface(
                            modifier = Modifier.size(62.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDark) DeepNavy else LightSurface,
                            shadowElevation = if (isDark) 0.dp else 6.dp,
                            border = BorderStroke(
                                1.dp,
                                if (isDark) NeonCyan.copy(alpha = 0.22f) else LightOutline
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.innova_link_fg),
                                    contentDescription = "INNOVA LINK",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = titleColor, fontWeight = FontWeight.ExtraBold)) {
                                append("INNOVA ")
                            }
                            withStyle(SpanStyle(color = primaryAccent, fontWeight = FontWeight.ExtraBold)) {
                                append("LINK")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when (selectedTab) {
                            0 -> strings.authTabLogin
                            1 -> strings.authTabRegister
                            else -> strings.authTabRecovery
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = when (selectedTab) {
                            0 -> strings.authWelcomeTitle
                            1 -> strings.brandTagline
                            else -> authStrings.recoveryEmailSectionTitle
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = subtitleColor,
                        textAlign = TextAlign.Center
                    )
                }

                // Clean elevated auth form surface
                Surface(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cardBackground,
                    border = BorderStroke(1.dp, cardBorder),
                    shadowElevation = if (isDark) 0.dp else 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Error banner ONLY after an actual failed user request
                        AnimatedVisibility(
                            visible = bannerError != null,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(150)) + shrinkVertically()
                        ) {
                            bannerError?.let { msg ->
                                AuthFeedbackBanner(
                                    message = msg,
                                    isError = true,
                                    isDark = isDark,
                                    accentColor = errorColor,
                                    onDismiss = { bannerError = null },
                                    modifier = Modifier
                                        .padding(bottom = 16.dp)
                                        .testTag("auth_error_banner")
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = successMessage != null,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(150)) + shrinkVertically()
                        ) {
                            successMessage?.let { msg ->
                                AuthFeedbackBanner(
                                    message = msg,
                                    isError = false,
                                    isDark = isDark,
                                    accentColor = successColor,
                                    onDismiss = { successMessage = null },
                                    modifier = Modifier
                                        .padding(bottom = 16.dp)
                                        .testTag("auth_success_banner")
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 6 * dir })
                                    .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 6 * dir })
                            },
                            label = "auth_tab_content"
                        ) { tab ->
                            when (tab) {
                                0 -> {
                                    // LOGIN FORM
                                    fun submitEmailLogin() {
                                        if (isBusy) return
                                        focusManager.clearFocus()
                                        bannerError = null
                                        successMessage = null
                                        val cleanEmail = loginEmail.trim()
                                        val eErr = if (!EmailAuthValidator.isValidEmail(cleanEmail)) authStrings.errorInvalidEmail else null
                                        val pErr = if (!EmailAuthValidator.isValidPassword(loginPassword)) authStrings.errorWeakPassword else null
                                        loginEmailError = eErr
                                        loginPasswordError = pErr
                                        if (eErr != null || pErr != null) return

                                        if (!isFirebaseReady) {
                                            onRetryFirebase()
                                        }
                                        isEmailSubmitting = true
                                        onAuthInProgressChanged(true)
                                        scope.launch {
                                            preferencesManager.clearPendingRegistrationSetup()
                                            signInWithEmailPassword(
                                                email = cleanEmail,
                                                password = loginPassword,
                                                strings = authStrings,
                                                onAuthSuccess = {
                                                    isEmailSubmitting = false
                                                    onAuthInProgressChanged(false)
                                                    onAuthSuccess(null)
                                                },
                                                onAuthError = { msg ->
                                                    isEmailSubmitting = false
                                                    onAuthInProgressChanged(false)
                                                    bannerError = msg
                                                },
                                                scope = scope,
                                                context = context
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AuthInputField(
                                            value = loginEmail,
                                            onValueChange = {
                                                loginEmail = it
                                                loginEmailError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.emailLabel,
                                            leadingIcon = Icons.Filled.Email,
                                            errorText = loginEmailError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier.testTag("login_email_input")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        AuthInputField(
                                            value = loginPassword,
                                            onValueChange = {
                                                loginPassword = it
                                                loginPasswordError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.passwordLabel,
                                            leadingIcon = Icons.Filled.Lock,
                                            isPassword = true,
                                            passwordVisible = loginPasswordVisible,
                                            showPasswordContentDesc = authStrings.showPasswordLabel,
                                            hidePasswordContentDesc = authStrings.hidePasswordLabel,
                                            onTogglePasswordVisibility = {
                                                loginPasswordVisible = !loginPasswordVisible
                                            },
                                            errorText = loginPasswordError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(onDone = { submitEmailLogin() }),
                                            modifier = Modifier.testTag("login_password_input")
                                        )

                                        Spacer(modifier = Modifier.height(20.dp))

                                        AuthPillGradientButton(
                                            text = if (isEmailSubmitting) strings.authLoading else authStrings.signInEmailButton,
                                            isLoading = isEmailSubmitting,
                                            enabled = !isBusy,
                                            isDark = isDark,
                                            onClick = { submitEmailLogin() },
                                            trailingArrow = true,
                                            modifier = Modifier.testTag("email_sign_in_button")
                                        )

                                        Spacer(modifier = Modifier.height(16.dp))

                                        AuthOrDivider(
                                            label = authStrings.orContinueWithDivider,
                                            isDark = isDark
                                        )

                                        Spacer(modifier = Modifier.height(16.dp))

                                        AuthGooglePillButton(
                                            text = if (isGoogleSubmitting) strings.authLoading else strings.authGoogleSignIn,
                                            isLoading = isGoogleSubmitting,
                                            enabled = !isBusy,
                                            isDark = isDark,
                                            onClick = {
                                                if (isBusy) return@AuthGooglePillButton
                                                focusManager.clearFocus()
                                                clearFeedback()
                                                if (!isFirebaseReady) {
                                                    onRetryFirebase()
                                                }
                                                isGoogleSubmitting = true
                                                onAuthInProgressChanged(true)
                                                scope.launch {
                                                    preferencesManager.clearPendingRegistrationSetup()
                                                    onGoogleSignInClicked(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        strings = authStrings,
                                                        onAuthSuccess = {
                                                            isGoogleSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            onAuthSuccess(null)
                                                        },
                                                        onAuthError = { msg ->
                                                            isGoogleSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            bannerError = msg
                                                        },
                                                        scope = scope,
                                                        onAuthCancelled = {
                                                            isGoogleSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            bannerError = strings.authCancelledMsg
                                                        }
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("google_sign_in_button")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    if (isBusy) return@TextButton
                                                    if (loginEmail.isNotBlank() && recoveryEmail.isBlank()) {
                                                        recoveryEmail = loginEmail.trim()
                                                    }
                                                    clearFeedback()
                                                    scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                    selectedTab = 2
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("forgot_password_button")
                                            ) {
                                                Icon(
                                                    Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = primaryAccent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = authStrings.forgotPasswordLink,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = titleColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Text(
                                                text = "•",
                                                color = subtitleColor.copy(alpha = 0.6f),
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )

                                            TextButton(
                                                onClick = {
                                                    if (isBusy) return@TextButton
                                                    clearFeedback()
                                                    selectedTab = 1
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("switch_to_register_button")
                                            ) {
                                                Icon(
                                                    Icons.Filled.PersonAdd,
                                                    contentDescription = null,
                                                    tint = primaryAccent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = strings.authTabRegister,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = primaryAccent,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // REGISTRATION FORM
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AuthInputField(
                                            value = regFullName,
                                            onValueChange = {
                                                regFullName = it
                                                regNameError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.fullNameLabel,
                                            leadingIcon = Icons.Filled.Person,
                                            errorText = regNameError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            modifier = Modifier.testTag("register_name_input")
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        AuthInputField(
                                            value = regEmail,
                                            onValueChange = {
                                                regEmail = it
                                                regEmailError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.emailLabel,
                                            leadingIcon = Icons.Filled.Email,
                                            errorText = regEmailError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier.testTag("register_email_input")
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        AuthInputField(
                                            value = regPassword,
                                            onValueChange = {
                                                regPassword = it
                                                regPasswordError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.passwordLabel,
                                            leadingIcon = Icons.Filled.Lock,
                                            isPassword = true,
                                            passwordVisible = regPasswordVisible,
                                            showPasswordContentDesc = authStrings.showPasswordLabel,
                                            hidePasswordContentDesc = authStrings.hidePasswordLabel,
                                            onTogglePasswordVisibility = {
                                                regPasswordVisible = !regPasswordVisible
                                            },
                                            errorText = regPasswordError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier.testTag("register_password_input")
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        AuthInputField(
                                            value = regConfirmPassword,
                                            onValueChange = {
                                                regConfirmPassword = it
                                                regConfirmError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.confirmPasswordLabel,
                                            leadingIcon = Icons.Filled.Lock,
                                            isPassword = true,
                                            passwordVisible = regConfirmPasswordVisible,
                                            showPasswordContentDesc = authStrings.showPasswordLabel,
                                            hidePasswordContentDesc = authStrings.hidePasswordLabel,
                                            onTogglePasswordVisibility = {
                                                regConfirmPasswordVisible = !regConfirmPasswordVisible
                                            },
                                            errorText = regConfirmError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier.testTag("register_confirm_password_input")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Text(
                                            text = strings.authAccountTypeLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = titleColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            listOf(
                                                ProfileType.STUDENT,
                                                ProfileType.RESEARCHER,
                                                ProfileType.DEVELOPER,
                                                ProfileType.ENTREPRENEUR,
                                                ProfileType.INVESTOR
                                            ).forEach { role ->
                                                val isSelected = selectedRole == role
                                                val chipBg = if (isSelected) {
                                                    if (isDark) ElectricBluePrimary.copy(alpha = 0.28f) else colorScheme.primaryContainer
                                                } else {
                                                    if (isDark) DeepNavy.copy(alpha = 0.55f) else LightSurfaceVariant
                                                }
                                                val chipBorder = if (isSelected) primaryAccent.copy(alpha = 0.7f) else Color.Transparent
                                                Row(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(50))
                                                        .background(chipBg)
                                                        .border(1.dp, chipBorder, RoundedCornerShape(50))
                                                        .clickable(enabled = !isBusy) { selectedRole = role }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = roleIcon(role),
                                                        contentDescription = null,
                                                        tint = if (isSelected) primaryAccent else subtitleColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = roleLabel(role, strings),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSelected) {
                                                            if (isDark) NeonCyan else colorScheme.onPrimaryContainer
                                                        } else titleColor,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        AuthInputField(
                                            value = university,
                                            onValueChange = { university = it },
                                            placeholder = strings.authUniversityLabel,
                                            leadingIcon = Icons.Filled.School,
                                            isDark = isDark,
                                            enabled = !isBusy
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        AuthInputField(
                                            value = specialization,
                                            onValueChange = { specialization = it },
                                            placeholder = strings.authSpecializationLabel,
                                            leadingIcon = Icons.Outlined.Badge,
                                            isDark = isDark,
                                            enabled = !isBusy
                                        )

                                        Spacer(modifier = Modifier.height(18.dp))

                                        AuthPillGradientButton(
                                            text = if (isEmailSubmitting) strings.authLoading else authStrings.registerEmailButton,
                                            isLoading = isEmailSubmitting,
                                            enabled = !isBusy,
                                            isDark = isDark,
                                            onClick = {
                                                if (isBusy) return@AuthPillGradientButton
                                                focusManager.clearFocus()
                                                bannerError = null
                                                successMessage = null
                                                val nErr = if (!EmailAuthValidator.isValidDisplayName(regFullName)) authStrings.errorInvalidName else null
                                                val eErr = if (!EmailAuthValidator.isValidEmail(regEmail)) authStrings.errorInvalidEmail else null
                                                val pErr = if (!EmailAuthValidator.isValidPassword(regPassword)) authStrings.errorWeakPassword else null
                                                val cErr = if (regPassword != regConfirmPassword) authStrings.errorPasswordMismatch else null
                                                regNameError = nErr
                                                regEmailError = eErr
                                                regPasswordError = pErr
                                                regConfirmError = cErr
                                                if (nErr != null || eErr != null || pErr != null || cErr != null) return@AuthPillGradientButton

                                                if (!isFirebaseReady) {
                                                    onRetryFirebase()
                                                }
                                                isEmailSubmitting = true
                                                onAuthInProgressChanged(true)
                                                scope.launch {
                                                    preferencesManager.saveRegistrationSetup(
                                                        displayName = regFullName,
                                                        role = selectedRole,
                                                        university = university.trim(),
                                                        specialization = specialization.trim(),
                                                        email = regEmail.trim().lowercase()
                                                    )
                                                    signUpWithEmailPassword(
                                                        displayName = regFullName,
                                                        email = regEmail,
                                                        password = regPassword,
                                                        strings = authStrings,
                                                        onAuthSuccess = { verificationSent ->
                                                            isEmailSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            onAuthSuccess(verificationSent)
                                                        },
                                                        onAuthError = { msg ->
                                                            scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                            isEmailSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            bannerError = msg
                                                        },
                                                        scope = scope,
                                                        context = context
                                                    )
                                                }
                                            },
                                            trailingArrow = true,
                                            modifier = Modifier.testTag("email_register_button")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        AuthOrDivider(
                                            label = authStrings.orContinueWithDivider,
                                            isDark = isDark
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        AuthGooglePillButton(
                                            text = if (isGoogleSubmitting) strings.authLoading else strings.authGoogleRegister,
                                            isLoading = isGoogleSubmitting,
                                            enabled = !isBusy,
                                            isDark = isDark,
                                            onClick = {
                                                if (isBusy) return@AuthGooglePillButton
                                                focusManager.clearFocus()
                                                clearFeedback()
                                                if (!isFirebaseReady) {
                                                    onRetryFirebase()
                                                }
                                                isGoogleSubmitting = true
                                                onAuthInProgressChanged(true)
                                                scope.launch {
                                                    preferencesManager.saveRegistrationSetup(
                                                        displayName = regFullName,
                                                        role = selectedRole,
                                                        university = university.trim(),
                                                        specialization = specialization.trim(),
                                                        email = GOOGLE_PENDING_REGISTRATION_MARKER
                                                    )
                                                    onGoogleSignInClicked(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        strings = authStrings,
                                                        onAuthSuccess = {
                                                            isGoogleSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            onAuthSuccess(null)
                                                        },
                                                        onAuthError = { msg ->
                                                            scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                            isGoogleSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            bannerError = msg
                                                        },
                                                        scope = scope,
                                                        onAuthCancelled = {
                                                            scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                            isGoogleSubmitting = false
                                                            onAuthInProgressChanged(false)
                                                            bannerError = strings.authCancelledMsg
                                                        }
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("google_register_button")
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        TextButton(
                                            onClick = {
                                                if (isBusy) return@TextButton
                                                clearFeedback()
                                                scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                selectedTab = 0
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("back_to_login_from_register")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = null,
                                                tint = primaryAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.authTabLogin,
                                                color = titleColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    // PASSWORD RECOVERY FORM
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = authStrings.recoveryEmailSectionDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subtitleColor,
                                            textAlign = TextAlign.Center
                                        )

                                        Spacer(modifier = Modifier.height(16.dp))

                                        AuthInputField(
                                            value = recoveryEmail,
                                            onValueChange = {
                                                recoveryEmail = it
                                                recoveryEmailError = null
                                                bannerError = null
                                            },
                                            placeholder = authStrings.emailLabel,
                                            leadingIcon = Icons.Filled.Email,
                                            errorText = recoveryEmailError,
                                            isDark = isDark,
                                            enabled = !isBusy,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                imeAction = ImeAction.Done
                                            ),
                                            modifier = Modifier.testTag("recovery_email_input")
                                        )

                                        Spacer(modifier = Modifier.height(18.dp))

                                        AuthPillGradientButton(
                                            text = if (isResetSubmitting) strings.authLoading else authStrings.sendResetEmailButton,
                                            isLoading = isResetSubmitting,
                                            enabled = !isBusy,
                                            isDark = isDark,
                                            onClick = {
                                                if (isBusy) return@AuthPillGradientButton
                                                focusManager.clearFocus()
                                                bannerError = null
                                                successMessage = null
                                                if (!EmailAuthValidator.isValidEmail(recoveryEmail)) {
                                                    recoveryEmailError = authStrings.errorInvalidEmail
                                                    return@AuthPillGradientButton
                                                }
                                                if (!isFirebaseReady) {
                                                    onRetryFirebase()
                                                }
                                                isResetSubmitting = true
                                                sendPasswordResetEmail(
                                                    email = recoveryEmail,
                                                    strings = authStrings,
                                                    onSuccess = {
                                                        isResetSubmitting = false
                                                        successMessage = authStrings.resetEmailSentSuccess
                                                    },
                                                    onError = { msg ->
                                                        isResetSubmitting = false
                                                        bannerError = msg
                                                    },
                                                    scope = scope,
                                                    context = context
                                                )
                                            },
                                            trailingArrow = true,
                                            modifier = Modifier.testTag("send_password_reset_button")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Text(
                                            text = authStrings.recoveryGoogleSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subtitleColor,
                                            textAlign = TextAlign.Center
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        TextButton(
                                            onClick = {
                                                val intent = Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://accounts.google.com/signin/recovery")
                                                )
                                                try {
                                                    context.startActivity(intent)
                                                } catch (_: ActivityNotFoundException) {
                                                    bannerError = strings.noBrowserError
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("account_recovery_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.LockReset,
                                                contentDescription = null,
                                                tint = guestAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.authRecoveryButton,
                                                color = guestAccent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        TextButton(
                                            onClick = {
                                                if (isBusy) return@TextButton
                                                clearFeedback()
                                                selectedTab = 0
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("back_to_login_from_recovery")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = null,
                                                tint = primaryAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.authTabLogin,
                                                color = titleColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Always-enabled Guest Preview button
                TextButton(
                    onClick = onEnterGuestPreview,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("guest_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = guestAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = strings.authGuestPreviewButton,
                        style = MaterialTheme.typography.labelLarge,
                        color = guestAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))
            }
        }
    }
}

@Composable
private fun AuthFeedbackBanner(
    message: String,
    isError: Boolean,
    isDark: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isError) {
        if (isDark) accentColor.copy(alpha = 0.14f) else Color(0xFFFFEFF2)
    } else {
        if (isDark) accentColor.copy(alpha = 0.14f) else Color(0xFFE9FBF3)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.4f else 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) GlassWhite else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AuthInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    showPasswordContentDesc: String = placeholder,
    hidePasswordContentDesc: String = placeholder,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val hasError = !errorText.isNullOrBlank()
    val colorScheme = MaterialTheme.colorScheme

    val primaryAccent = if (isDark) NeonCyan else colorScheme.primary
    val errorColor = if (isDark) RoseError else colorScheme.error
    val targetBorderColor = when {
        hasError -> errorColor
        isFocused -> primaryAccent
        value.isNotEmpty() -> primaryAccent.copy(alpha = if (isDark) 0.5f else 0.45f)
        else -> if (isDark) GlassWhite.copy(alpha = 0.16f) else LightOutline
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(180),
        label = "field_border_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused || hasError) 1.5.dp else 1.dp,
        animationSpec = tween(160),
        label = "field_border_width"
    )
    val fieldBg by animateColorAsState(
        targetValue = when {
            isDark && isFocused -> DeepNavy.copy(alpha = 0.92f)
            isDark -> Color.White.copy(alpha = 0.05f)
            isFocused -> LightSurface
            else -> LightSurfaceVariant.copy(alpha = 0.65f)
        },
        animationSpec = tween(180),
        label = "field_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            hasError -> errorColor
            isFocused || value.isNotEmpty() -> primaryAccent
            else -> if (isDark) GlassWhiteMuted else colorScheme.onSurfaceVariant
        },
        animationSpec = tween(160),
        label = "field_icon_tint"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(fieldBg)
                .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
                .padding(start = 14.dp, end = if (onTogglePasswordVisibility != null) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = (if (isDark) GlassWhiteMuted else colorScheme.onSurfaceVariant).copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    interactionSource = interactionSource,
                    textStyle = TextStyle(
                        color = if (isDark) GlassWhite else colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(primaryAccent),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (onTogglePasswordVisibility != null) {
                IconButton(
                    onClick = onTogglePasswordVisibility,
                    enabled = enabled
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) hidePasswordContentDesc else showPasswordContentDesc,
                        tint = if (isDark) GlassWhiteMuted else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = hasError,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = errorColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun AuthPillGradientButton(
    text: String,
    onClick: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    trailingArrow: Boolean = true
) {
    val shape = RoundedCornerShape(16.dp)
    val gradientBrush = if (isDark) {
        Brush.horizontalGradient(listOf(ElectricBluePrimary, NeonCyan))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF1558B0), Color(0xFF1E6FD9), Color(0xFF2979FF)))
    }
    val contentTint = if (isDark) SpaceBlack else Color.White

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled || isLoading) {
                        gradientBrush
                    } else {
                        Brush.horizontalGradient(
                            if (isDark) {
                                listOf(GlassWhite.copy(alpha = 0.14f), GlassWhite.copy(alpha = 0.14f))
                            } else {
                                listOf(Color(0xFFCFDCEF), Color(0xFFCFDCEF))
                            }
                        )
                    },
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        color = contentTint,
                        strokeWidth = 2.4.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled || isLoading) contentTint else (if (isDark) GlassWhiteMuted else Color(0xFF5A708D)),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isLoading && trailingArrow) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (enabled) contentTint else (if (isDark) GlassWhiteMuted else Color(0xFF5A708D)),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthGooglePillButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDark) GlassWhite.copy(alpha = 0.10f) else LightSurface
    val borderColor = if (isDark) GlassWhite.copy(alpha = 0.18f) else LightOutline
    val textColor = if (isDark) GlassWhite else MaterialTheme.colorScheme.onSurface
    val spinnerTint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled && !isLoading, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled || isLoading) bgColor else bgColor.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    color = spinnerTint,
                    strokeWidth = 2.2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                GoogleColorMark(modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled || isLoading) textColor else textColor.copy(alpha = 0.55f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthOrDivider(label: String, isDark: Boolean) {
    val lineColor = if (isDark) GlassWhite.copy(alpha = 0.14f) else LightOutline
    val textColor = if (isDark) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(lineColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(lineColor)
        )
    }
}

@Composable
private fun GoogleColorMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.22f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 35f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -2f,
            sweepAngle = 44f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.6f, size.height * 0.50f),
            strokeWidth = stroke
        )
    }
}

fun roleIcon(role: ProfileType): ImageVector = when (role) {
    ProfileType.STUDENT -> Icons.Filled.School
    ProfileType.RESEARCHER -> Icons.Filled.Science
    ProfileType.DEVELOPER -> Icons.Filled.Code
    ProfileType.ENTREPRENEUR -> Icons.Filled.RocketLaunch
    ProfileType.INVESTOR -> Icons.Filled.TrendingUp
    ProfileType.INSTITUTION -> Icons.Filled.Hub
}

fun roleLabel(role: ProfileType, strings: AppStrings): String = when (role) {
    ProfileType.STUDENT -> strings.roleStudent
    ProfileType.RESEARCHER -> strings.roleResearcher
    ProfileType.DEVELOPER -> strings.roleDeveloper
    ProfileType.ENTREPRENEUR -> strings.roleEntrepreneur
    ProfileType.INVESTOR -> strings.roleInvestor
    ProfileType.INSTITUTION -> strings.roleInstitution
}
