package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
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
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.data.local.PreferencesManager
import com.example.data.model.ProfileType
import com.example.data.remote.EmailAuthValidator
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.sendPasswordResetEmail
import com.example.data.remote.signInWithEmailPassword
import com.example.data.remote.signUpWithEmailPassword
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueDeep
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaAmbientBackdrop
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.OfflineStatusBanner
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    preferencesManager: PreferencesManager,
    onAuthSuccess: () -> Unit,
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
    val isDark = LocalIsDarkTheme.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }
            .onFailure { Log.w("AuthScreen", "CredentialManager unavailable on device", it) }
            .getOrNull()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var heroVisible by remember { mutableStateOf(true) }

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
    var university by remember { mutableStateOf("Abbas Laghrour University, Khenchela") }
    var specialization by remember { mutableStateOf("Computer Science & AI") }

    // Recovery tab state
    var recoveryEmail by remember { mutableStateOf("") }

    // Bounded silent auto sign-in attempt on launch (skipped immediately if offline or Firebase unavailable)
    LaunchedEffect(isFirebaseReady, isOnline) {
        if (isFirebaseReady && isOnline && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope,
                isOnline = isOnline
            )
        } else {
            Log.i("AuthScreen", "Skipping silent auto sign-in (ready=$isFirebaseReady, online=$isOnline)")
        }
    }

    InnovaAmbientBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val accentContrast = if (isDark) CyanAccent else ElectricBlueDeep

                // Top Security & Language Switcher Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = strings.authSecurityBadge, color = accentContrast)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val active = currentLang == lang
                            Surface(
                                onClick = { scope.launch { preferencesManager.setLanguage(lang) } },
                                shape = RoundedCornerShape(50),
                                color = if (active) ElectricBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) accentContrast else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (active) {
                                        Icon(
                                            Icons.Filled.Language,
                                            contentDescription = null,
                                            tint = accentContrast,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = lang.nativeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Centered 3D Glassmorphism Graduation Cap Hero Logo & Brand Title
                AnimatedVisibility(
                    visible = heroVisible,
                    enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { -it / 4 }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        InnovaLogoMark(
                            size = 128.dp,
                            animatePulse = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = strings.brandName,
                            style = TextStyle(
                                brush = if (isDark) {
                                    Brush.horizontalGradient(listOf(CyanSoft, Color.White, CyanAccent))
                                } else {
                                    Brush.horizontalGradient(listOf(ElectricBlueDeep, ElectricBlue, DeepViolet))
                                },
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.8.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = strings.authWelcomeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = strings.brandTagline,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentContrast,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        StatusPill(
                            text = "DZ • Global Innovation Network",
                            color = accentContrast
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.authWelcomeSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Animated Sliding Pill Tab Bar
                val tabs = listOf(strings.authTabLogin, strings.authTabRegister, strings.authTabRecovery)
                AuthAnimatedTabSelector(
                    tabs = tabs,
                    selectedIndex = selectedTab,
                    onSelect = {
                        selectedTab = it
                        errorMessage = null
                        successMessage = null
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (!isOnline) {
                    OfflineStatusBanner(modifier = Modifier.padding(bottom = 12.dp))
                }

                if (!isFirebaseReady) {
                    ErrorStateBanner(
                        message = firebaseError ?: strings.guestCloudRequiresSignIn,
                        onRetry = onEnterGuestPreview
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (errorMessage != null) {
                    ErrorStateBanner(message = errorMessage!!, onRetry = { errorMessage = null })
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (successMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSuccess.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = successMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevatedGlow = true,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 5 * dir })
                                .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 5 * dir })
                        },
                        label = "auth_tab_content"
                    ) { tab ->
                        when (tab) {
                            0 -> {
                                // Login Tab: Email & Password + Google Sign-In
                                fun submitEmailLogin() {
                                    focusManager.clearFocus()
                                    val validationError = EmailAuthValidator.validateLogin(loginEmail, loginPassword, authStrings)
                                    if (validationError != null) {
                                        errorMessage = validationError
                                        return
                                    }
                                    isLoading = true
                                    errorMessage = null
                                    successMessage = null
                                    signInWithEmailPassword(
                                        email = loginEmail,
                                        password = loginPassword,
                                        strings = authStrings,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope
                                    )
                                }

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        NeonIconContainer(
                                            icon = Icons.Filled.VerifiedUser,
                                            accent = ElectricBlue,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = strings.authTabLogin,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = strings.authSecurityBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isDark) CyanAccent else ElectricBlueDeep
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AuthFeatureChip(
                                            icon = Icons.Filled.Shield,
                                            label = strings.homeQuickVault,
                                            accent = ElectricBlue
                                        )
                                        AuthFeatureChip(
                                            icon = Icons.Filled.AutoAwesome,
                                            label = strings.homeQuickAi,
                                            accent = DeepViolet
                                        )
                                        AuthFeatureChip(
                                            icon = Icons.Filled.Hub,
                                            label = strings.homeQuickCampus,
                                            accent = CyanAccent
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    OutlinedTextField(
                                        value = loginEmail,
                                        onValueChange = { loginEmail = it; errorMessage = null },
                                        label = { Text(authStrings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = CyanAccent) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_email_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = loginPassword,
                                        onValueChange = { loginPassword = it; errorMessage = null },
                                        label = { Text(authStrings.passwordLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepViolet) },
                                        trailingIcon = {
                                            IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (loginPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = authStrings.passwordLabel
                                                )
                                            }
                                        },
                                        visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { submitEmailLogin() }),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_password_input")
                                    )

                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        TextButton(
                                            onClick = {
                                                if (loginEmail.isNotBlank() && recoveryEmail.isBlank()) {
                                                    recoveryEmail = loginEmail.trim()
                                                }
                                                errorMessage = null
                                                successMessage = null
                                                selectedTab = 2
                                            },
                                            modifier = Modifier.testTag("forgot_password_button")
                                        ) {
                                            Text(
                                                text = authStrings.forgotPasswordLink,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accentContrast
                                            )
                                        }
                                    }

                                    GradientActionButton(
                                        text = if (isLoading) strings.authLoading else authStrings.signInEmailButton,
                                        isLoading = isLoading,
                                        enabled = isFirebaseReady && !isLoading,
                                        onClick = { submitEmailLogin() },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Email, contentDescription = null, tint = Color.White)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("email_sign_in_button")
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                        Text(
                                            text = authStrings.orContinueWithDivider,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedButton(
                                        enabled = isFirebaseReady && !isLoading,
                                        onClick = {
                                            isLoading = true
                                            errorMessage = null
                                            successMessage = null
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope,
                                                onAuthCancelled = {
                                                    isLoading = false
                                                    errorMessage = strings.authCancelledMsg
                                                }
                                            )
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, ElectricBlue.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("google_sign_in_button")
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = accentContrast)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.authGoogleSignIn, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            1 -> {
                                // Registration Tab: Email & Password + Profile Setup + Google
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = regFullName,
                                        onValueChange = { regFullName = it; errorMessage = null },
                                        label = { Text(authStrings.fullNameLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = CyanAccent) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_name_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = regEmail,
                                        onValueChange = { regEmail = it; errorMessage = null },
                                        label = { Text(authStrings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = ElectricBlue) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_email_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = regPassword,
                                        onValueChange = { regPassword = it; errorMessage = null },
                                        label = { Text(authStrings.passwordLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepViolet) },
                                        trailingIcon = {
                                            IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (regPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = authStrings.passwordLabel
                                                )
                                            }
                                        },
                                        visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_password_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = regConfirmPassword,
                                        onValueChange = { regConfirmPassword = it; errorMessage = null },
                                        label = { Text(authStrings.confirmPasswordLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepViolet) },
                                        visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_confirm_password_input")
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = strings.authAccountTypeLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = { Text(roleLabel(role, strings)) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.22f),
                                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                                    selectedLeadingIconColor = CyanAccent
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = university,
                                        onValueChange = { university = it },
                                        label = { Text(strings.authUniversityLabel) },
                                        leadingIcon = { Icon(Icons.Filled.School, contentDescription = null, tint = CyanAccent) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = specialization,
                                        onValueChange = { specialization = it },
                                        label = { Text(strings.authSpecializationLabel) },
                                        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null, tint = DeepViolet) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    GradientActionButton(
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
                                                return@GradientActionButton
                                            }
                                            isLoading = true
                                            errorMessage = null
                                            successMessage = null
                                            scope.launch {
                                                preferencesManager.saveRegistrationSetup(
                                                    displayName = regFullName,
                                                    role = selectedRole,
                                                    university = university.trim().ifEmpty { "Abbas Laghrour University, Khenchela" },
                                                    specialization = specialization.trim().ifEmpty { "Computer Science & AI" }
                                                )
                                                signUpWithEmailPassword(
                                                    displayName = regFullName,
                                                    email = regEmail,
                                                    password = regPassword,
                                                    strings = authStrings,
                                                    onAuthSuccess = { _ ->
                                                        isLoading = false
                                                        onAuthSuccess()
                                                    },
                                                    onAuthError = { msg ->
                                                        isLoading = false
                                                        errorMessage = msg
                                                    },
                                                    scope = scope
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = Color.White)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("email_register_button")
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                        Text(
                                            text = authStrings.orContinueWithDivider,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedButton(
                                        enabled = isFirebaseReady && !isLoading,
                                        onClick = {
                                            isLoading = true
                                            errorMessage = null
                                            successMessage = null
                                            scope.launch {
                                                preferencesManager.saveRegistrationSetup(
                                                    displayName = regFullName,
                                                    role = selectedRole,
                                                    university = university.trim().ifEmpty { "Abbas Laghrour University, Khenchela" },
                                                    specialization = specialization.trim().ifEmpty { "Computer Science & AI" }
                                                )
                                                onGoogleSignInClicked(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = {
                                                        isLoading = false
                                                        onAuthSuccess()
                                                    },
                                                    onAuthError = { msg ->
                                                        isLoading = false
                                                        errorMessage = msg
                                                    },
                                                    scope = scope,
                                                    onAuthCancelled = {
                                                        isLoading = false
                                                        errorMessage = strings.authCancelledMsg
                                                    }
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, ElectricBlue.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("google_register_button")
                                    ) {
                                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = accentContrast)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.authGoogleRegister, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            else -> {
                                // Password Reset via Firebase Auth + Google Identity Recovery fallback
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        NeonIconContainer(
                                            icon = Icons.Filled.LockReset,
                                            accent = CyanAccent,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = authStrings.recoveryEmailSectionTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = authStrings.recoveryEmailSectionDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    OutlinedTextField(
                                        value = recoveryEmail,
                                        onValueChange = { recoveryEmail = it; errorMessage = null },
                                        label = { Text(authStrings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = CyanAccent) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Done
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyanAccent,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("recovery_email_input")
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    GradientActionButton(
                                        text = if (isLoading) strings.authLoading else authStrings.sendResetEmailButton,
                                        isLoading = isLoading,
                                        enabled = isFirebaseReady && !isLoading,
                                        onClick = {
                                            focusManager.clearFocus()
                                            if (!EmailAuthValidator.isValidEmail(recoveryEmail)) {
                                                errorMessage = authStrings.errorInvalidEmail
                                                return@GradientActionButton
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
                                        leadingIcon = {
                                            Icon(Icons.Filled.LockReset, contentDescription = null, tint = Color.White)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("send_password_reset_button")
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                                    Text(
                                        text = authStrings.recoveryGoogleSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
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
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, InnovaGradients.CyanBlue),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("account_recovery_button")
                                    ) {
                                        Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.authRecoveryButton, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Prominent Quick Guest Preview CTA (strictly isolated local preview mode)
                OutlinedButton(
                    onClick = onEnterGuestPreview,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.4.dp, InnovaGradients.CyanBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("guest_preview_button")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = accentContrast, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.authGuestPreviewButton,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AuthAnimatedTabSelector(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) Color(0xFF0E1730).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "auth_tab_offset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(InnovaGradients.ElectricViolet)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedIndex == idx
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "tab_txt_color"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureChip(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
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
