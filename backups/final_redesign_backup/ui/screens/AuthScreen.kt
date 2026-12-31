package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.EmeraldBrandLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.OfflineStatusBanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    preferencesManager: PreferencesManager,
    onAuthSuccess: (verificationSent: Boolean?) -> Unit,
    onAuthInProgressChanged: (Boolean) -> Unit = {},
    onEnterGuestPreview: () -> Unit = {},
    isFirebaseReady: Boolean = true,
    isOnline: Boolean = true,
    firebaseError: String? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val authStrings = remember(currentLang) { authAccountStringsFor(currentLang) }
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }
            .onFailure { Log.w("AuthScreen", "CredentialManager unavailable on device", it) }
            .getOrNull()
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Login, 1 = Register, 2 = Recovery
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // Login tab state
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Register tab state
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(ProfileType.STUDENT) }
    var university by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("") }

    // Recovery tab state
    var recoveryEmail by remember { mutableStateOf("") }

    // Bounded silent auto sign-in attempt on launch (skipped immediately if offline or Firebase unavailable)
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

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Live University Campus Background (sky, trees, Université Abbas Laghrour Khenchela)
        Image(
            painter = painterResource(id = R.drawable.auth_campus_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Futuristic Deep Blue -> Turquoise -> subtle Violet atmospheric depth overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to Color(0xFF071B3B).copy(alpha = 0.16f),
                        0.72f to Color(0xFF07324F).copy(alpha = 0.44f),
                        1.0f to Color(0xFF0A2444).copy(alpha = 0.66f)
                    )
                )
        )

        // 2. Responsive Safe-Drawing Container with centered frosted glass card & keyboard insets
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Minimal unobtrusive top-end language switcher so AR / FR / EN stays accessible
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val active = currentLang == lang
                            Surface(
                                onClick = { scope.launch { preferencesManager.setLanguage(lang) } },
                                shape = RoundedCornerShape(50),
                                color = if (active) {
                                    CrystalBlue.copy(alpha = 0.72f)
                                } else {
                                    Color(0xFF06253A).copy(alpha = 0.48f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (active) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.36f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (active) {
                                        Icon(
                                            Icons.Filled.Language,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = lang.nativeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))

                // 3. Centered Frosted Glass Login / Register / Recovery Card with overlapping glowing blue circle badge
                Box(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .padding(top = 38.dp, bottom = 12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val cardShape = RoundedCornerShape(28.dp)

                    // Frosted translucent blue-emerald glass card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 24.dp,
                                shape = cardShape,
                                ambientColor = CrystalBlue.copy(alpha = 0.42f),
                                spotColor = EmeraldBrand.copy(alpha = 0.42f)
                            )
                            .clip(cardShape),
                        shape = cardShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = 1.6.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF38BDF8).copy(alpha = 0.85f),
                                    Color(0xFF67E8F9).copy(alpha = 0.65f),
                                    Color(0xFF34D399).copy(alpha = 0.88f)
                                )
                            )
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF063259).copy(alpha = 0.62f),
                                            Color(0xFF0A4A5A).copy(alpha = 0.54f),
                                            Color(0xFF064E3B).copy(alpha = 0.58f)
                                        )
                                    )
                                )
                                .drawBehind {
                                    // Soft upper glass sheen
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.22f),
                                                Color.Transparent
                                            )
                                        ),
                                        cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                                        size = size.copy(height = size.height * 0.30f)
                                    )
                                }
                                .padding(top = 48.dp, bottom = 20.dp, start = 20.dp, end = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Dynamic Card Heading & Welcome Subtitle
                                Text(
                                    text = when (selectedTab) {
                                        0 -> strings.authTabLogin
                                        1 -> strings.authTabRegister
                                        else -> strings.authTabRecovery
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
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
                                    color = Color.White.copy(alpha = 0.86f),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                if (!isOnline) {
                                    OfflineStatusBanner(modifier = Modifier.padding(bottom = 10.dp))
                                }

                                if (!isFirebaseReady) {
                                    ErrorStateBanner(
                                        message = firebaseError ?: strings.guestCloudRequiresSignIn,
                                        onRetry = onEnterGuestPreview
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                if (errorMessage != null) {
                                    ErrorStateBanner(
                                        message = errorMessage!!,
                                        onRetry = { errorMessage = null }
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                if (successMessage != null) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = EmeraldSuccess.copy(alpha = 0.24f),
                                        border = BorderStroke(1.dp, EmeraldBrandLight.copy(alpha = 0.72f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldBrandLight)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = successMessage!!,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        val dir = if (targetState > initialState) 1 else -1
                                        (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 5 * dir })
                                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 5 * dir })
                                    },
                                    label = "auth_glass_card_content"
                                ) { tab ->
                                    when (tab) {
                                        0 -> {
                                            // LOGIN FORM
                                            fun submitEmailLogin() {
                                                focusManager.clearFocus()
                                                val validationError = EmailAuthValidator.validateLogin(
                                                    loginEmail,
                                                    loginPassword,
                                                    authStrings
                                                )
                                                if (validationError != null) {
                                                    errorMessage = validationError
                                                    return
                                                }
                                                isLoading = true
                                                errorMessage = null
                                                successMessage = null
                                                onAuthInProgressChanged(true)
                                                scope.launch {
                                                    preferencesManager.clearPendingRegistrationSetup()
                                                    signInWithEmailPassword(
                                                        email = loginEmail,
                                                        password = loginPassword,
                                                        strings = authStrings,
                                                        onAuthSuccess = {
                                                            isLoading = false
                                                            onAuthInProgressChanged(false)
                                                            onAuthSuccess(null)
                                                        },
                                                        onAuthError = { msg ->
                                                            isLoading = false
                                                            onAuthInProgressChanged(false)
                                                            errorMessage = msg
                                                        },
                                                        scope = scope
                                                    )
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                FrostedPillInputField(
                                                    value = loginEmail,
                                                    onValueChange = { loginEmail = it; errorMessage = null },
                                                    placeholder = authStrings.emailLabel,
                                                    leadingIcon = Icons.Filled.Email,
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Email,
                                                        imeAction = ImeAction.Next
                                                    ),
                                                    modifier = Modifier.testTag("login_email_input")
                                                )

                                                Spacer(modifier = Modifier.height(12.dp))

                                                FrostedPillInputField(
                                                    value = loginPassword,
                                                    onValueChange = { loginPassword = it; errorMessage = null },
                                                    placeholder = authStrings.passwordLabel,
                                                    leadingIcon = Icons.Filled.Lock,
                                                    isPassword = true,
                                                    passwordVisible = loginPasswordVisible,
                                                    onTogglePasswordVisibility = {
                                                        loginPasswordVisible = !loginPasswordVisible
                                                    },
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Password,
                                                        imeAction = ImeAction.Done
                                                    ),
                                                    keyboardActions = KeyboardActions(onDone = { submitEmailLogin() }),
                                                    modifier = Modifier.testTag("login_password_input")
                                                )

                                                Spacer(modifier = Modifier.height(16.dp))

                                                // Primary Blue-to-Emerald Pill CTA Button
                                                AuthPillGradientButton(
                                                    text = if (isLoading) strings.authLoading else authStrings.signInEmailButton,
                                                    isLoading = isLoading,
                                                    enabled = isFirebaseReady && !isLoading,
                                                    onClick = { submitEmailLogin() },
                                                    trailingArrow = true,
                                                    modifier = Modifier.testTag("email_sign_in_button")
                                                )

                                                Spacer(modifier = Modifier.height(14.dp))

                                                AuthGlassOrDivider(label = authStrings.orContinueWithDivider)

                                                Spacer(modifier = Modifier.height(14.dp))

                                                // Frosted Pill Google Sign-In Button
                                                FrostedGooglePillButton(
                                                    text = strings.authGoogleSignIn,
                                                    enabled = isFirebaseReady && !isLoading,
                                                    onClick = {
                                                        isLoading = true
                                                        errorMessage = null
                                                        successMessage = null
                                                        onAuthInProgressChanged(true)
                                                        scope.launch {
                                                            preferencesManager.clearPendingRegistrationSetup()
                                                            onGoogleSignInClicked(
                                                                context = context,
                                                                credentialManager = credentialManager,
                                                                strings = authStrings,
                                                                onAuthSuccess = {
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    onAuthSuccess(null)
                                                                },
                                                                onAuthError = { msg ->
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    errorMessage = msg
                                                                },
                                                                scope = scope,
                                                                onAuthCancelled = {
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    errorMessage = strings.authCancelledMsg
                                                                }
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("google_sign_in_button")
                                                )

                                                Spacer(modifier = Modifier.height(14.dp))

                                                // Bottom Inline Links inside card: Forgot Password | Create Account
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            if (loginEmail.isNotBlank() && recoveryEmail.isBlank()) {
                                                                recoveryEmail = loginEmail.trim()
                                                            }
                                                            errorMessage = null
                                                            successMessage = null
                                                            scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                            selectedTab = 2
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.testTag("forgot_password_button")
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Lock,
                                                            contentDescription = null,
                                                            tint = EmeraldBrandLight,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = authStrings.forgotPasswordLink,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }

                                                    Text(
                                                        text = "|",
                                                        color = Color.White.copy(alpha = 0.55f),
                                                        modifier = Modifier.padding(horizontal = 4.dp)
                                                    )

                                                    TextButton(
                                                        onClick = {
                                                            errorMessage = null
                                                            successMessage = null
                                                            selectedTab = 1
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.testTag("switch_to_register_button")
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.PersonAdd,
                                                            contentDescription = null,
                                                            tint = EmeraldBrandLight,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = strings.authTabRegister,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.SemiBold,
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
                                                FrostedPillInputField(
                                                    value = regFullName,
                                                    onValueChange = { regFullName = it; errorMessage = null },
                                                    placeholder = authStrings.fullNameLabel,
                                                    leadingIcon = Icons.Filled.Person,
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                                    modifier = Modifier.testTag("register_name_input")
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                FrostedPillInputField(
                                                    value = regEmail,
                                                    onValueChange = { regEmail = it; errorMessage = null },
                                                    placeholder = authStrings.emailLabel,
                                                    leadingIcon = Icons.Filled.Email,
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Email,
                                                        imeAction = ImeAction.Next
                                                    ),
                                                    modifier = Modifier.testTag("register_email_input")
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                FrostedPillInputField(
                                                    value = regPassword,
                                                    onValueChange = { regPassword = it; errorMessage = null },
                                                    placeholder = authStrings.passwordLabel,
                                                    leadingIcon = Icons.Filled.Lock,
                                                    isPassword = true,
                                                    passwordVisible = regPasswordVisible,
                                                    onTogglePasswordVisibility = {
                                                        regPasswordVisible = !regPasswordVisible
                                                    },
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Password,
                                                        imeAction = ImeAction.Next
                                                    ),
                                                    modifier = Modifier.testTag("register_password_input")
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                FrostedPillInputField(
                                                    value = regConfirmPassword,
                                                    onValueChange = { regConfirmPassword = it; errorMessage = null },
                                                    placeholder = authStrings.confirmPasswordLabel,
                                                    leadingIcon = Icons.Filled.Lock,
                                                    isPassword = true,
                                                    passwordVisible = regPasswordVisible,
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Password,
                                                        imeAction = ImeAction.Next
                                                    ),
                                                    modifier = Modifier.testTag("register_confirm_password_input")
                                                )

                                                Spacer(modifier = Modifier.height(12.dp))

                                                Text(
                                                    text = strings.authAccountTypeLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                                        FilterChip(
                                                            selected = isSelected,
                                                            onClick = { selectedRole = role },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = roleIcon(role),
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            },
                                                            label = { Text(roleLabel(role, strings), color = Color.White) },
                                                            colors = FilterChipDefaults.filterChipColors(
                                                                containerColor = Color.White.copy(alpha = 0.10f),
                                                                selectedContainerColor = EmeraldBrand.copy(alpha = 0.42f),
                                                                iconColor = Color.White.copy(alpha = 0.85f),
                                                                selectedLeadingIconColor = Color.White
                                                            ),
                                                            border = FilterChipDefaults.filterChipBorder(
                                                                enabled = true,
                                                                selected = isSelected,
                                                                borderColor = Color.White.copy(alpha = 0.30f),
                                                                selectedBorderColor = EmeraldBrandLight
                                                            )
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                FrostedPillInputField(
                                                    value = university,
                                                    onValueChange = { university = it },
                                                    placeholder = strings.authUniversityLabel,
                                                    leadingIcon = Icons.Filled.School
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                FrostedPillInputField(
                                                    value = specialization,
                                                    onValueChange = { specialization = it },
                                                    placeholder = strings.authSpecializationLabel,
                                                    leadingIcon = Icons.Outlined.Badge
                                                )

                                                Spacer(modifier = Modifier.height(14.dp))

                                                AuthPillGradientButton(
                                                    text = if (isLoading) strings.authLoading else authStrings.registerEmailButton,
                                                    isLoading = isLoading,
                                                    enabled = isFirebaseReady && !isLoading,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        val validationError = EmailAuthValidator.validateRegistration(
                                                            displayName = regFullName,
                                                            email = regEmail,
                                                            password = regPassword,
                                                            confirmPassword = regConfirmPassword,
                                                            strings = authStrings
                                                        )
                                                        if (validationError != null) {
                                                            errorMessage = validationError
                                                            return@AuthPillGradientButton
                                                        }
                                                        isLoading = true
                                                        errorMessage = null
                                                        successMessage = null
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
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    onAuthSuccess(verificationSent)
                                                                },
                                                                onAuthError = { msg ->
                                                                    scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    errorMessage = msg
                                                                },
                                                                scope = scope
                                                            )
                                                        }
                                                    },
                                                    trailingArrow = true,
                                                    modifier = Modifier.testTag("email_register_button")
                                                )

                                                Spacer(modifier = Modifier.height(12.dp))

                                                AuthGlassOrDivider(label = authStrings.orContinueWithDivider)

                                                Spacer(modifier = Modifier.height(12.dp))

                                                FrostedGooglePillButton(
                                                    text = strings.authGoogleRegister,
                                                    enabled = isFirebaseReady && !isLoading,
                                                    onClick = {
                                                        isLoading = true
                                                        errorMessage = null
                                                        successMessage = null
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
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    onAuthSuccess(null)
                                                                },
                                                                onAuthError = { msg ->
                                                                    scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    errorMessage = msg
                                                                },
                                                                scope = scope,
                                                                onAuthCancelled = {
                                                                    scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                                    isLoading = false
                                                                    onAuthInProgressChanged(false)
                                                                    errorMessage = strings.authCancelledMsg
                                                                }
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("google_register_button")
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                TextButton(
                                                    onClick = {
                                                        errorMessage = null
                                                        successMessage = null
                                                        scope.launch { preferencesManager.clearPendingRegistrationSetup() }
                                                        selectedTab = 0
                                                    },
                                                    modifier = Modifier.testTag("back_to_login_from_register")
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = null,
                                                        tint = EmeraldBrandLight,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = strings.authTabLogin,
                                                        color = Color.White,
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
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    textAlign = TextAlign.Center
                                                )

                                                Spacer(modifier = Modifier.height(12.dp))

                                                FrostedPillInputField(
                                                    value = recoveryEmail,
                                                    onValueChange = { recoveryEmail = it; errorMessage = null },
                                                    placeholder = authStrings.emailLabel,
                                                    leadingIcon = Icons.Filled.Email,
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Email,
                                                        imeAction = ImeAction.Done
                                                    ),
                                                    modifier = Modifier.testTag("recovery_email_input")
                                                )

                                                Spacer(modifier = Modifier.height(14.dp))

                                                AuthPillGradientButton(
                                                    text = if (isLoading) strings.authLoading else authStrings.sendResetEmailButton,
                                                    isLoading = isLoading,
                                                    enabled = isFirebaseReady && !isLoading,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        if (!EmailAuthValidator.isValidEmail(recoveryEmail)) {
                                                            errorMessage = authStrings.errorInvalidEmail
                                                            return@AuthPillGradientButton
                                                        }
                                                        isLoading = true
                                                        errorMessage = null
                                                        successMessage = null
                                                        sendPasswordResetEmail(
                                                            email = recoveryEmail,
                                                            strings = authStrings,
                                                            onSuccess = {
                                                                isLoading = false
                                                                successMessage = authStrings.resetEmailSentSuccess
                                                            },
                                                            onError = { msg ->
                                                                isLoading = false
                                                                errorMessage = msg
                                                            },
                                                            scope = scope
                                                        )
                                                    },
                                                    trailingArrow = true,
                                                    modifier = Modifier.testTag("send_password_reset_button")
                                                )

                                                Spacer(modifier = Modifier.height(12.dp))

                                                Text(
                                                    text = authStrings.recoveryGoogleSubtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.78f),
                                                    textAlign = TextAlign.Center
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                OutlinedButton(
                                                    onClick = {
                                                        val intent = Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse("https://accounts.google.com/signin/recovery")
                                                        )
                                                        try {
                                                            context.startActivity(intent)
                                                        } catch (_: ActivityNotFoundException) {
                                                            errorMessage = strings.noBrowserError
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("account_recovery_button")
                                                ) {
                                                    Icon(
                                                        Icons.Filled.LockReset,
                                                        contentDescription = null,
                                                        tint = EmeraldBrandLight,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = strings.authRecoveryButton,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                TextButton(
                                                    onClick = {
                                                        errorMessage = null
                                                        successMessage = null
                                                        selectedTab = 0
                                                    },
                                                    modifier = Modifier.testTag("back_to_login_from_recovery")
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = null,
                                                        tint = EmeraldBrandLight,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = strings.authTabLogin,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Quick Guest Preview kept unobtrusively inside the card (zero bottom-of-screen clutter)
                                Surface(
                                    onClick = onEnterGuestPreview,
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .testTag("guest_preview_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Visibility,
                                            contentDescription = null,
                                            tint = EmeraldBrandLight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.authGuestPreviewButton,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.94f),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Overlapping Circular Crystal Blue Group Badge centered on top edge of card
                    Box(
                        modifier = Modifier
                            .offset(y = (-32).dp)
                            .size(64.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = CrystalBlue.copy(alpha = 0.65f),
                                spotColor = CyanAccent.copy(alpha = 0.55f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF1D9BF0),
                                        CrystalBlue,
                                        Color(0xFF004BB5)
                                    )
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        Color(0xFF38BDF8).copy(alpha = 0.65f)
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = strings.authTabLogin,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))
            }
        }
    }
}

@Composable
private fun FrostedPillInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = pillShape,
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.50f),
                    Color.White.copy(alpha = 0.22f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(Color.White.copy(alpha = 0.35f))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(EmeraldBrandLight),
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
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = placeholder,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthPillGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    trailingArrow: Boolean = true
) {
    val shape = RoundedCornerShape(50)
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(
            CrystalBlue,
            Color(0xFF0099D8),
            EmeraldBrand
        )
    )
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = CrystalBlue.copy(alpha = 0.45f),
                spotColor = EmeraldBrand.copy(alpha = 0.45f)
            ),
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.White.copy(alpha = 0.16f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) gradientBrush else Brush.horizontalGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.18f))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.14f))
                    ),
                    shape = shape
                ),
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
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (trailingArrow) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedGooglePillButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = Color(0xFF062F3F).copy(alpha = 0.48f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.24f))
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            GoogleColorMark(modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthGlassOrDivider(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color.White.copy(alpha = 0.36f)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color.White.copy(alpha = 0.36f)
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

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 35f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue right arc + crossbar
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
