package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.net.Uri
import android.util.Log
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.core.network.NetworkMonitor
import com.example.core.network.NetworkState
import com.example.core.security.BiometricHelper
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.StartupDestination
import com.example.core.security.StartupRouteResolver
import com.example.data.local.AppPreferences
import com.example.data.local.InnovaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.NotificationDeepLink
import com.example.data.model.ReportTargetType
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.VaultProject
import com.example.data.remote.InnovaRepository
import com.example.data.remote.isEmailPasswordProviderUser
import com.example.data.remote.reloadAndCheckEmailVerified
import com.example.data.remote.sendEmailVerificationLink
import com.example.data.remote.signOutUser
import com.example.ui.components.Hub3DCarouselOverlay
import com.example.ui.components.HubMenuDestination
import com.example.ui.components.HubMenuPalette
import com.example.ui.components.SignatureHubButton
import com.example.ui.components.contentReportCopyFor
import com.example.ui.screens.profile.PublicProfileScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.SkyCyanLight
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaAmbientBackdrop
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLinkTheme
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LocalIsDarkTheme
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import com.example.core.config.RemoteUiConfigRepository
import com.example.data.sync.OutboxSyncScheduler
import com.example.ui.theme.OfflineStatusBanner
import com.example.ui.theme.RoseError
import com.example.ui.theme.SyncChipStatus
import com.example.ui.theme.SyncStatusChip
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ProvisioningState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private const val TAG = "InnovaApp"

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val PUBLISH = "publish"
    const val MESSAGES = "messages"
    const val PROFILE = "profile"
    const val PUBLIC_PROFILE = "public_profile/{uid}"
    fun publicProfile(uid: String): String = "public_profile/${Uri.encode(uid)}"
}

private data class NavDestination(
    val route: String,
    val label: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDestination(Routes.HOME, { it.navHome }, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(Routes.EXPLORE, { it.navExplore }, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    NavDestination(Routes.PUBLISH, { it.navPublish }, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_publish"),
    NavDestination(Routes.MESSAGES, { it.navMessages }, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    NavDestination(Routes.PROFILE, { it.navProfile }, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun InnovaLinkRootApp(
    deepLink: NotificationDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val preferencesManager = remember(context) { PreferencesManager(context.applicationContext) }
    val prefs by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val healthState by FirebaseBootstrap.healthState.collectAsStateWithLifecycle()
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val networkState by networkMonitor.networkState.collectAsStateWithLifecycle(
        initialValue = networkMonitor.currentNetworkState()
    )
    val isOnline = networkState.isOnline

    val darkTheme = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val rootScope = rememberCoroutineScope()
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(FirebaseBootstrap.safeCurrentUser()) }
    var isGuestPreview by remember { mutableStateOf(false) }
    var forceLocalFallback by remember { mutableStateOf(false) }
    var explicitAuthRequested by remember { mutableStateOf(false) }
    var enteredAuthFlow by remember { mutableStateOf(false) }
    var isAuthCompleting by remember { mutableStateOf(false) }
    val currentIsAuthCompleting by rememberUpdatedState(isAuthCompleting)
    var pendingVerificationMsg by remember { mutableStateOf<String?>(null) }
    var biometricUnlocked by remember(currentUser?.uid) { mutableStateOf(enteredAuthFlow) }
    val rootAuthStrings = remember(prefs.language) { authAccountStringsFor(prefs.language) }

    LaunchedEffect(healthState.isFirebaseReady, isOnline, networkState.transport) {
        if (!healthState.isFirebaseReady) {
            FirebaseBootstrap.initialize(context, null)
        }
    }

    DisposableEffect(healthState.isFirebaseReady) {
        val auth = if (healthState.isFirebaseReady) FirebaseBootstrap.safeFirebaseAuth() else null
        if (auth == null) {
            Log.w(TAG, "AuthStateListener skipped: FirebaseAuth unavailable (standalone local mode ready)")
            onDispose {}
        } else {
            currentUser = runCatching { auth.currentUser }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                val user = runCatching { firebaseAuth.currentUser }.getOrNull()
                currentUser = user
                if (user != null) {
                    isGuestPreview = false
                    forceLocalFallback = false
                    if (!currentIsAuthCompleting) {
                        explicitAuthRequested = false
                    }
                } else {
                    biometricUnlocked = false
                    isAuthCompleting = false
                }
            }
            runCatching { auth.addAuthStateListener(listener) }
                .onFailure { Log.e(TAG, "Failed attaching AuthStateListener", it) }
            onDispose {
                runCatching { auth.removeAuthStateListener(listener) }
            }
        }
    }

    val remoteUiConfig = remember(context) {
        RemoteUiConfigRepository.loadCachedOrFallback(context.applicationContext)
    }

    InnovaLinkTheme(
        darkTheme = darkTheme,
        language = prefs.language,
        remoteUiConfig = remoteUiConfig
    ) {
        if (showSplash) {
            SplashScreen(
                isBootstrapReady = healthState.isFirebaseReady || !isOnline || !healthState.errorMessage.isNullOrBlank(),
                onFinished = {
                    Log.i(
                        TAG,
                        "Entry finished -> firebaseReady=${healthState.isFirebaseReady}, hasUser=${currentUser != null}, online=$isOnline"
                    )
                    showSplash = false
                }
            )
        } else {
            val requiresBiometric = prefs.biometricEnabled && BiometricHelper.isBiometricAvailable(context)
            val destination = if ((explicitAuthRequested && currentUser == null) || isAuthCompleting) {
                StartupDestination.AUTH
            } else {
                StartupRouteResolver.resolvePostSplashDestination(
                    isFirebaseReady = healthState.isFirebaseReady,
                    hasSignedInUser = currentUser != null,
                    isGuestPreview = isGuestPreview,
                    forceLocalFallback = forceLocalFallback,
                    requiresBiometricUnlock = requiresBiometric,
                    isBiometricUnlocked = biometricUnlocked || enteredAuthFlow
                )
            }

            when (destination) {
                StartupDestination.STANDALONE_LOCAL_HOME -> {
                    GuestPreviewShell(
                        preferencesManager = preferencesManager,
                        onExitGuestPreview = {
                            FirebaseBootstrap.initialize(context, null)
                            isGuestPreview = false
                            forceLocalFallback = false
                            enteredAuthFlow = true
                            explicitAuthRequested = true
                        }
                    )
                }

                StartupDestination.AUTH,
                StartupDestination.SPLASH -> {
                    LaunchedEffect(Unit) {
                        enteredAuthFlow = true
                    }
                    AuthScreen(
                        preferencesManager = preferencesManager,
                        isFirebaseReady = healthState.isFirebaseReady,
                        isOnline = isOnline,
                        firebaseError = healthState.errorMessage,
                        onAuthInProgressChanged = { inProgress ->
                            isAuthCompleting = inProgress
                        },
                        onAuthSuccess = { verificationSent ->
                            pendingVerificationMsg = when (verificationSent) {
                                true -> rootAuthStrings.verificationEmailSentMsg
                                false -> rootAuthStrings.verificationEmailFailedMsg
                                null -> null
                            }
                            isAuthCompleting = false
                            enteredAuthFlow = true
                            biometricUnlocked = true
                            isGuestPreview = false
                            forceLocalFallback = false
                            explicitAuthRequested = false
                            currentUser = FirebaseBootstrap.safeCurrentUser()
                        },
                        onEnterGuestPreview = {
                            isAuthCompleting = false
                            explicitAuthRequested = false
                            isGuestPreview = true
                        },
                        onRetryFirebase = {
                            networkMonitor.refresh()
                            FirebaseBootstrap.initialize(context, null)
                            isGuestPreview = false
                            forceLocalFallback = false
                        }
                    )
                }

                StartupDestination.BIOMETRIC_LOCK -> {
                    val user = currentUser
                    if (user == null) {
                        LaunchedEffect(Unit) {
                            enteredAuthFlow = true
                            explicitAuthRequested = true
                        }
                    } else {
                        BiometricLockGateScreen(
                            firebaseUser = user,
                            onUnlocked = { biometricUnlocked = true },
                            onSignOutSwitchAccount = {
                                rootScope.launch { preferencesManager.clearSessionScopedPreferences() }
                                isAuthCompleting = false
                                pendingVerificationMsg = null
                                biometricUnlocked = false
                                enteredAuthFlow = true
                                explicitAuthRequested = true
                                currentUser = null
                            }
                        )
                    }
                }

                StartupDestination.AUTHENTICATED_HOME -> {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            preferencesManager = preferencesManager,
                            isFirebaseReady = healthState.isFirebaseReady,
                            isOnline = isOnline,
                            firebaseError = healthState.errorMessage,
                            onAuthInProgressChanged = { inProgress ->
                                isAuthCompleting = inProgress
                            },
                            onAuthSuccess = { verificationSent ->
                                pendingVerificationMsg = when (verificationSent) {
                                    true -> rootAuthStrings.verificationEmailSentMsg
                                    false -> rootAuthStrings.verificationEmailFailedMsg
                                    null -> null
                                }
                                isAuthCompleting = false
                                enteredAuthFlow = true
                                biometricUnlocked = true
                                isGuestPreview = false
                                forceLocalFallback = false
                                explicitAuthRequested = false
                                currentUser = FirebaseBootstrap.safeCurrentUser()
                            },
                            onEnterGuestPreview = {
                                isAuthCompleting = false
                                explicitAuthRequested = false
                                isGuestPreview = true
                            },
                            onRetryFirebase = {
                                networkMonitor.refresh()
                                FirebaseBootstrap.initialize(context, null)
                                isGuestPreview = false
                                forceLocalFallback = false
                            }
                        )
                    } else {
                        key(user.uid) {
                            AuthenticatedInnovaShell(
                                firebaseUser = user,
                                preferencesManager = preferencesManager,
                                networkMonitor = networkMonitor,
                                networkState = networkState,
                                firebaseError = healthState.errorMessage,
                                deepLink = deepLink,
                                initialStatusMessage = pendingVerificationMsg,
                                onConsumeInitialStatusMessage = { pendingVerificationMsg = null },
                                onConsumeDeepLink = onConsumeDeepLink,
                                onSignedOut = {
                                    rootScope.launch { preferencesManager.clearSessionScopedPreferences() }
                                    isAuthCompleting = false
                                    pendingVerificationMsg = null
                                    biometricUnlocked = false
                                    enteredAuthFlow = true
                                    explicitAuthRequested = true
                                    currentUser = null
                                },
                                onRetryCloud = {
                                    networkMonitor.refresh()
                                    FirebaseBootstrap.initialize(context, null)
                                    forceLocalFallback = false
                                },
                                onEnterGuestPreview = {
                                    isGuestPreview = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricLockGateScreen(
    firebaseUser: FirebaseUser,
    onUnlocked: () -> Unit,
    onSignOutSwitchAccount: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val authStrings = remember(currentLang) { authAccountStringsFor(currentLang) }
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun launchPrompt() {
        errorMessage = null
        BiometricHelper.authenticate(
            context = context,
            title = strings.biometricPromptTitle,
            subtitle = authStrings.biometricGateSubtitle,
            negativeButtonText = strings.cancelText,
            onSuccess = onUnlocked,
            onError = { err -> errorMessage = err }
        )
    }

    LaunchedEffect(firebaseUser.uid) {
        launchPrompt()
    }

    InnovaAmbientBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                elevatedGlow = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    InnovaLogoMark(size = 112.dp, animatePulse = true, showWordmark = true)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = authStrings.biometricGateTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                            ?: firebaseUser.email
                            ?: authStrings.biometricGateSubtitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanAccent,
                        textAlign = TextAlign.Center
                    )
                    if (!firebaseUser.email.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = firebaseUser.email!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = authStrings.biometricGateSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ErrorStateBanner(message = errorMessage!!, onRetry = ::launchPrompt)
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    GradientActionButton(
                        text = authStrings.biometricGateUnlockButton,
                        onClick = ::launchPrompt,
                        leadingIcon = {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = Color.White)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_gate_unlock_button")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignOutSwitchAccount
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_gate_switch_account_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(authStrings.biometricGateSwitchAccountButton, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedInnovaShell(
    firebaseUser: FirebaseUser,
    preferencesManager: PreferencesManager,
    networkMonitor: NetworkMonitor,
    networkState: NetworkState,
    firebaseError: String? = null,
    deepLink: NotificationDeepLink? = null,
    initialStatusMessage: String? = null,
    onConsumeInitialStatusMessage: () -> Unit = {},
    onConsumeDeepLink: () -> Unit = {},
    onSignedOut: () -> Unit = {},
    onRetryCloud: () -> Unit = {},
    onEnterGuestPreview: () -> Unit = {}
) {
    val uid = firebaseUser.uid
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isOnline = networkState.isOnline
    var firestoreRetryNonce by remember(uid) { mutableIntStateOf(0) }

    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val firestore = remember(uid, databaseId, firestoreRetryNonce) {
        FirebaseBootstrap.safeFirestore(databaseId)
    }
    if (firestore == null) {
        InnovaAmbientBackdrop {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                    elevatedGlow = true
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InnovaLogoMark(size = 88.dp, animatePulse = false, showWordmark = true)
                        if (!isOnline) {
                            OfflineStatusBanner(
                                onRetry = {
                                    networkMonitor.refresh()
                                    onRetryCloud()
                                    firestoreRetryNonce += 1
                                }
                            )
                        }
                        // Clearly separate internet absence from Firebase initialization failure.
                        ErrorStateBanner(
                            message = if (!isOnline) {
                                strings.offlineBannerText
                            } else {
                                firebaseError?.takeIf { it.isNotBlank() } ?: strings.guestCloudRequiresSignIn
                            },
                            onRetry = {
                                networkMonitor.refresh()
                                onRetryCloud()
                                firestoreRetryNonce += 1
                            }
                        )
                        GradientActionButton(
                            text = strings.retryText,
                            onClick = {
                                networkMonitor.refresh()
                                onRetryCloud()
                                firestoreRetryNonce += 1
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_unavailable_retry_button")
                        )
                        OutlinedButton(
                            onClick = onEnterGuestPreview,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cloud_unavailable_guest_button")
                        ) {
                            Text(strings.authGuestPreviewButton)
                        }
                    }
                }
            }
        }
        return
    }

    val mainViewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val localDb = InnovaDatabase.getInstance(app)
                val repository = InnovaRepository(
                    db = firestore,
                    vaultReceiptDao = localDb.vaultReceiptDao(),
                    notificationDao = localDb.notificationDao(),
                    auth = FirebaseBootstrap.safeFirebaseAuth(),
                    storage = FirebaseBootstrap.safeStorage(),
                    functions = FirebaseBootstrap.safeFunctions(),
                    userProfileDao = localDb.userProfileDao(),
                    postDao = localDb.postDao(),
                    outboxDao = localDb.outboxDao()
                )
                MainViewModel(
                    repository = repository,
                    preferencesManager = preferencesManager,
                    currentUserId = uid,
                    firebaseUser = firebaseUser
                )
            }
        }
    )

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val userAccountState by mainViewModel.userAccount.collectAsStateWithLifecycle()
    val publicProfilesState by mainViewModel.publicProfiles.collectAsStateWithLifecycle()
    val vaultProjectsState by mainViewModel.vaultProjects.collectAsStateWithLifecycle()
    val localReceipts by mainViewModel.localReceipts.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val postsState by mainViewModel.posts.collectAsStateWithLifecycle()
    val commentsState by mainViewModel.selectedPostComments.collectAsStateWithLifecycle()
    val collaborationsState by mainViewModel.collaborations.collectAsStateWithLifecycle()
    val institutionsState by mainViewModel.institutions.collectAsStateWithLifecycle()
    val conversationsState by mainViewModel.conversations.collectAsStateWithLifecycle()
    val selectedConversationId by mainViewModel.selectedConversationId.collectAsStateWithLifecycle()
    val messagesState by mainViewModel.selectedMessages.collectAsStateWithLifecycle()
    val callSessionsState by mainViewModel.selectedCallSessions.collectAsStateWithLifecycle()
    val approvedViewersState by mainViewModel.selectedVaultApprovedViewers.collectAsStateWithLifecycle()
    val mySubscriptionRequestState by mainViewModel.mySubscriptionRequest.collectAsStateWithLifecycle()
    val draftTitle by mainViewModel.draftTitle.collectAsStateWithLifecycle()
    val draftDescription by mainViewModel.draftDescription.collectAsStateWithLifecycle()
    val draftCategory by mainViewModel.draftCategory.collectAsStateWithLifecycle()
    val isUploadingMedia by mainViewModel.isUploadingMedia.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val pendingVerificationsState by mainViewModel.pendingVerifications.collectAsStateWithLifecycle()
    val pendingSubscriptionRequestsState by mainViewModel.pendingSubscriptionRequests.collectAsStateWithLifecycle()

    val postsLimit by mainViewModel.postsLimit.collectAsStateWithLifecycle()
    val messagesLimit by mainViewModel.messagesLimit.collectAsStateWithLifecycle()
    val blockedUsers by mainViewModel.blockedUsers.collectAsStateWithLifecycle()
    val mutedUsers by mainViewModel.mutedUsers.collectAsStateWithLifecycle()
    val myFollowing by mainViewModel.myFollowing.collectAsStateWithLifecycle()
    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val mutedUids = remember(mutedUsers) { mutedUsers.map { it.blockedUid }.toSet() }
    val linkedProviders by mainViewModel.linkedProviders.collectAsStateWithLifecycle()
    val requiresReauthPrompt by mainViewModel.requiresReauthPrompt.collectAsStateWithLifecycle()
    val usernameCheckState by mainViewModel.usernameCheckState.collectAsStateWithLifecycle()
    val vaultVersionsState by mainViewModel.selectedVaultVersions.collectAsStateWithLifecycle()
    val vaultAuditLogsState by mainViewModel.selectedVaultAuditLogs.collectAsStateWithLifecycle()
    val selectedPublicProfile by mainViewModel.selectedPublicProfile.collectAsStateWithLifecycle()
    val selectedProfileFollowers by mainViewModel.selectedProfileFollowers.collectAsStateWithLifecycle()
    val selectedProfileFollowing by mainViewModel.selectedProfileFollowing.collectAsStateWithLifecycle()
    val selectedProfilePublicVaults by mainViewModel.selectedProfilePublicVaults.collectAsStateWithLifecycle()
    val selectedCollabApplicants by mainViewModel.selectedCollabApplicants.collectAsStateWithLifecycle()
    val selectedInstitutionDiscussions by mainViewModel.selectedInstitutionDiscussions.collectAsStateWithLifecycle()
    val selectedInstitutionMentorshipRequests by mainViewModel.selectedInstitutionMentorshipRequests.collectAsStateWithLifecycle()
    val provisioningState by mainViewModel.provisioningState.collectAsStateWithLifecycle()

    LaunchedEffect(initialStatusMessage) {
        if (!initialStatusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(initialStatusMessage)
            onConsumeInitialStatusMessage()
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.statusMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    var exploreInitialTab by remember { mutableIntStateOf(0) }
    var exploreTabTrigger by remember { mutableIntStateOf(0) }
    var exploreSearchQuery by remember { mutableStateOf("") }
    var exploreSearchTrigger by remember { mutableIntStateOf(0) }
    var publishInitialMode by remember { mutableIntStateOf(1) }
    var publishModeTrigger by remember { mutableIntStateOf(0) }
    var showAiSheet by remember { mutableStateOf(false) }
    var aiInitialDraft by remember { mutableStateOf("") }
    var showHubMenu by remember { mutableStateOf(false) }
    var publicNdaVaultProject by remember { mutableStateOf<VaultProject?>(null) }

    val vaultCount = (vaultProjectsState as? UiState.Success)?.data?.size ?: localReceipts.size
    val institutionsCount = (institutionsState as? UiState.Success)?.data?.size ?: 0
    val activeConversationsCount = (conversationsState as? UiState.Success)?.data?.size ?: 0

    fun openHubMenu() {
        val nextIndex = HubMenuPalette.nextIndex(preferences.hubColorIndex)
        scope.launch { preferencesManager.setHubColorIndex(nextIndex) }
        showHubMenu = true
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openPublicProfile(targetUid: String) {
        if (targetUid.isBlank()) return
        if (targetUid == uid) {
            navigateToTab(Routes.PROFILE)
        } else {
            mainViewModel.selectPublicProfile(targetUid)
            navController.navigate(Routes.publicProfile(targetUid)) {
                launchSingleTop = true
            }
        }
    }

    fun openHashtagSearch(tag: String) {
        exploreSearchQuery = tag
        exploreSearchTrigger += 1
        exploreInitialTab = 0
        exploreTabTrigger += 1
        navigateToTab(Routes.EXPLORE)
    }

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            when (deepLink.targetRoute.lowercase()) {
                "profile" -> {
                    val targetUid = deepLink.targetId
                    if (!targetUid.isNullOrBlank() && targetUid != uid) {
                        openPublicProfile(targetUid)
                    } else {
                        navigateToTab(Routes.PROFILE)
                    }
                }
                Routes.EXPLORE, Routes.PUBLISH, Routes.MESSAGES -> {
                    if (!deepLink.conversationId.isNullOrBlank()) {
                        mainViewModel.selectConversation(deepLink.conversationId)
                    }
                    if (!deepLink.vaultId.isNullOrBlank()) {
                        publishInitialMode = 1
                        publishModeTrigger += 1
                        mainViewModel.selectVaultForReviewers(deepLink.vaultId)
                    }
                    navigateToTab(deepLink.targetRoute.lowercase())
                }
                else -> navigateToTab(Routes.HOME)
            }
            onConsumeDeepLink()
        }
    }

    val currentLang = LocalAppLanguage.current
    val authStrings = remember(currentLang) { authAccountStringsFor(currentLang) }
    val isEmailPasswordUser = remember(uid) { isEmailPasswordProviderUser(firebaseUser) }
    var isEmailVerified by remember(uid) { mutableStateOf(firebaseUser.isEmailVerified) }
    var verifyBannerDismissed by remember(uid) { mutableStateOf(false) }

    LaunchedEffect(uid) {
        if (isEmailPasswordUser && !isEmailVerified) {
            reloadAndCheckEmailVerified(firebaseUser).onSuccess { verified ->
                isEmailVerified = verified
            }
        }
    }

    var wasOffline by remember(uid) { mutableStateOf(!isOnline) }
    var lastTransport by remember(uid) { mutableStateOf(networkState.transport) }
    LaunchedEffect(isOnline, networkState.transport) {
        if (isOnline) {
            val transportChanged = lastTransport != networkState.transport
            lastTransport = networkState.transport
            OutboxSyncScheduler.enqueue(context)
            if (wasOffline || transportChanged) {
                wasOffline = false
                mainViewModel.retryProvisioning()
            }
        } else {
            wasOffline = true
            lastTransport = networkState.transport
        }
    }

    BackHandler(enabled = showHubMenu || showAiSheet || publicNdaVaultProject != null || currentRoute != Routes.HOME) {
        when {
            showHubMenu -> showHubMenu = false
            showAiSheet -> showAiSheet = false
            publicNdaVaultProject != null -> {
                mainViewModel.selectVaultForReviewers(null)
                publicNdaVaultProject = null
            }
            currentRoute == Routes.PUBLIC_PROFILE -> navController.popBackStack()
            currentRoute != Routes.HOME -> navigateToTab(Routes.HOME)
        }
    }

    val currentSyncChipStatus = when {
        !isOnline -> SyncChipStatus.OFFLINE_CACHE
        provisioningState is ProvisioningState.Loading -> SyncChipStatus.SYNCING
        provisioningState is ProvisioningState.Error -> SyncChipStatus.OFFLINE_CACHE
        else -> SyncChipStatus.SYNCED
    }

    InnovaAmbientBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isDark) InnovaGradients.FloatingBottomBar
                                    else InnovaGradients.FloatingBottomBarLight
                                )
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    windowInsets = WindowInsets(0, 0, 0, 0),
                                    tonalElevation = 0.dp
                                ) {
                                    mainDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (selected) 1.16f else 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                            label = "nav_icon_scale"
                                        )
                                        val isPublish = dest.route == Routes.PUBLISH
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(dest.route) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = if (isPublish) (if (isDark) com.example.ui.theme.SpaceBlack else Color.White) else if (isDark) com.example.ui.theme.NeonCyan else MaterialTheme.colorScheme.primary,
                                                selectedTextColor = if (isDark) com.example.ui.theme.NeonCyan else MaterialTheme.colorScheme.primary,
                                                indicatorColor = if (isPublish) (if (isDark) com.example.ui.theme.NeonCyan else MaterialTheme.colorScheme.primary) else Color.Transparent,
                                                unselectedIconColor = if (isDark) com.example.ui.theme.GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = if (isDark) com.example.ui.theme.GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            icon = {
                                                if (dest.route == Routes.MESSAGES && activeConversationsCount > 0 && !selected) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(containerColor = com.example.ui.theme.LuminousOrange) {
                                                                Text(
                                                                    activeConversationsCount.toString(),
                                                                    color = if (isDark) com.example.ui.theme.SpaceBlack else Color.White,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = dest.unselectedIcon,
                                                            contentDescription = dest.label(strings),
                                                            modifier = Modifier.scale(iconScale)
                                                        )
                                                    }
                                                } else if (isPublish && selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(
                                                                if (isDark) InnovaGradients.Primary
                                                                else androidx.compose.ui.graphics.Brush.linearGradient(
                                                                    listOf(Color(0xFF1E6FD9), Color(0xFF4295F5))
                                                                )
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = dest.selectedIcon,
                                                            contentDescription = dest.label(strings),
                                                            tint = if (isDark) com.example.ui.theme.SpaceBlack else Color.White,
                                                            modifier = Modifier.scale(iconScale)
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label(strings),
                                                        modifier = Modifier.scale(iconScale)
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label(strings),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }

                            SignatureHubButton(
                                colorIndex = preferences.hubColorIndex,
                                isMenuOpen = showHubMenu,
                                onClick = ::openHubMenu
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = Color.Transparent
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.16f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "rail_icon_scale"
                                )
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = if (isDark) com.example.ui.theme.NeonCyan else DeepBluePrimary,
                                        selectedTextColor = if (isDark) com.example.ui.theme.NeonCyan else DeepBluePrimary,
                                        indicatorColor = Color.Transparent,
                                        unselectedIconColor = if (isDark) com.example.ui.theme.GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = if (isDark) com.example.ui.theme.GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label(strings),
                                            modifier = Modifier.scale(iconScale)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label(strings),
                                            maxLines = 1,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            SignatureHubButton(
                                colorIndex = preferences.hubColorIndex,
                                isMenuOpen = showHubMenu,
                                onClick = ::openHubMenu,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        if (!isOnline) {
                            OfflineStatusBanner(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                onRetry = {
                                    onRetryCloud()
                                    OutboxSyncScheduler.enqueue(context)
                                    mainViewModel.retryProvisioning()
                                }
                            )
                        }
                        if (isEmailPasswordUser && !isEmailVerified && !verifyBannerDismissed) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("email_verification_banner")
                            ) {
                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.MarkEmailUnread, contentDescription = null, tint = AmberWarning)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = authStrings.emailVerifyPromptTitle,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = authStrings.emailVerifyPromptBody,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        TextButton(onClick = { verifyBannerDismissed = true }) {
                                            Text(strings.closeText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    val res = sendEmailVerificationLink(firebaseUser)
                                                    snackbarHostState.showSnackbar(
                                                        if (res.isSuccess) authStrings.verificationLinkResent
                                                        else (res.exceptionOrNull()?.localizedMessage ?: authStrings.errorNetworkUnavailable)
                                                    )
                                                }
                                            }
                                        ) {
                                            Text(authStrings.resendVerificationButton)
                                        }
                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    val res = reloadAndCheckEmailVerified(firebaseUser)
                                                    val verified = res.getOrDefault(false)
                                                    isEmailVerified = verified
                                                    snackbarHostState.showSnackbar(
                                                        if (verified) authStrings.verificationConfirmedMsg
                                                        else authStrings.verificationStillPendingMsg
                                                    )
                                                }
                                            }
                                        ) {
                                            Text(authStrings.refreshVerificationButton)
                                        }
                                    }
                                }
                            }
                        }
                        val provError = provisioningState as? ProvisioningState.Error
                        if (provError != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                SyncStatusChip(
                                    status = SyncChipStatus.OFFLINE_CACHE,
                                    customLabel = provError.message,
                                    onRetry = {
                                        OutboxSyncScheduler.enqueue(context)
                                        mainViewModel.retryProvisioning()
                                    },
                                    modifier = Modifier.testTag("provisioning_error_banner")
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                enterTransition = { fadeIn(tween(240)) },
                                exitTransition = { fadeOut(tween(180)) }
                            ) {
                                composable(Routes.HOME) {
                                    val openCollabsCount = (collaborationsState as? UiState.Success)?.data
                                        ?.count { it.status.equals("OPEN", ignoreCase = true) } ?: 0
                                    val savedPostIds by remember(uid) {
                                        preferencesManager.savedPostIdsFlow(uid)
                                    }.collectAsStateWithLifecycle(initialValue = emptySet())
                                    val homeCopy = remember(preferences.language) {
                                        com.example.ui.screens.home.homeCopyFor(preferences.language)
                                    }

                                    HomeScreen(
                                        currentUserId = uid,
                                        userAccountState = userAccountState,
                                        postsState = postsState,
                                        commentsState = commentsState,
                                        notifications = notifications,
                                        vaultCount = vaultCount,
                                        institutionsCount = institutionsCount,
                                        openCollaborationsCount = openCollabsCount,
                                        isOnline = isOnline,
                                        savedPostIds = savedPostIds,
                                        blockedUids = blockedUids,
                                        mutedUids = mutedUids,
                                        postsLimit = postsLimit,
                                        onLoadMorePosts = mainViewModel::loadMorePosts,
                                        onOpenVault = {
                                            publishInitialMode = 1
                                            publishModeTrigger += 1
                                            navigateToTab(Routes.PUBLISH)
                                        },
                                        onOpenComposer = {
                                            publishInitialMode = 0
                                            publishModeTrigger += 1
                                            navigateToTab(Routes.PUBLISH)
                                        },
                                        onOpenAiAssistant = {
                                            aiInitialDraft = "$draftTitle\n$draftDescription".trim()
                                            showAiSheet = true
                                        },
                                        onOpenCampus = {
                                            exploreInitialTab = 3
                                            exploreTabTrigger += 1
                                            navigateToTab(Routes.EXPLORE)
                                        },
                                        onOpenCampusWithQuery = { query ->
                                            exploreSearchQuery = query
                                            exploreSearchTrigger += 1
                                            exploreInitialTab = 3
                                            exploreTabTrigger += 1
                                            navigateToTab(Routes.EXPLORE)
                                        },
                                        onOpenSearch = {
                                            exploreInitialTab = 0
                                            exploreTabTrigger += 1
                                            navigateToTab(Routes.EXPLORE)
                                        },
                                        onOpenProfileTab = {
                                            navigateToTab(Routes.PROFILE)
                                        },
                                        onOpenOpportunities = {
                                            exploreInitialTab = 2
                                            exploreTabTrigger += 1
                                            navigateToTab(Routes.EXPLORE)
                                        },
                                        onOpenProjects = {
                                            exploreInitialTab = 0
                                            exploreTabTrigger += 1
                                            navigateToTab(Routes.EXPLORE)
                                        },
                                        onOpenProfile = ::openPublicProfile,
                                        onOpenHashtag = ::openHashtagSearch,
                                        onNotificationClick = { notif ->
                                            when (notif.targetRoute.lowercase()) {
                                                "profile" -> openPublicProfile(notif.targetId)
                                                Routes.MESSAGES -> {
                                                    if (notif.targetId.isNotBlank()) mainViewModel.selectConversation(notif.targetId)
                                                    navigateToTab(Routes.MESSAGES)
                                                }
                                                Routes.PUBLISH -> {
                                                    publishInitialMode = 1
                                                    publishModeTrigger += 1
                                                    navigateToTab(Routes.PUBLISH)
                                                }
                                                Routes.EXPLORE -> {
                                                    exploreInitialTab = 2
                                                    exploreTabTrigger += 1
                                                    navigateToTab(Routes.EXPLORE)
                                                }
                                                else -> Unit
                                            }
                                        },
                                        onToggleLike = mainViewModel::toggleLikePost,
                                        onToggleSavePost = { post ->
                                            scope.launch {
                                                val saved = preferencesManager.toggleSavedPost(uid, post.id)
                                                snackbarHostState.showSnackbar(
                                                    if (saved) homeCopy.postSavedToast else homeCopy.postUnsavedToast
                                                )
                                            }
                                        },
                                        onSelectPostForComments = mainViewModel::selectPostForComments,
                                        onAddComment = mainViewModel::addComment,
                                        onUpdatePost = mainViewModel::updatePost,
                                        onDeletePost = mainViewModel::deletePost,
                                        onReportPost = { post, reason, details ->
                                            val copy = contentReportCopyFor(preferences.language)
                                            mainViewModel.submitContentReport(
                                                context = context,
                                                targetType = ReportTargetType.POST,
                                                targetId = post.id,
                                                targetOwnerUid = post.authorId,
                                                reason = reason,
                                                details = details,
                                                successMessage = copy.submittedMessage,
                                                queuedOfflineMessage = copy.queuedOfflineMessage,
                                                errorMessage = copy.errorMessage
                                            )
                                        },
                                        onMarkNotificationsRead = mainViewModel::markNotificationsRead,
                                        onSeedEcosystem = mainViewModel::seedUniversityEcosystem,
                                        onRetryFeed = {
                                            onRetryCloud()
                                            OutboxSyncScheduler.enqueue(context)
                                            mainViewModel.retryProvisioning()
                                        },
                                        syncChipStatus = currentSyncChipStatus,
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }

                                composable(Routes.EXPLORE) {
                                    ExploreScreen(
                                        currentUserId = uid,
                                        initialTab = exploreInitialTab,
                                        tabTrigger = exploreTabTrigger,
                                        initialSearchQuery = exploreSearchQuery,
                                        searchTrigger = exploreSearchTrigger,
                                        blockedUids = blockedUids,
                                        postsState = postsState,
                                        commentsState = commentsState,
                                        profilesState = publicProfilesState,
                                        collaborationsState = collaborationsState,
                                        institutionsState = institutionsState,
                                        selectedCollabApplicants = selectedCollabApplicants,
                                        selectedInstitutionDiscussions = selectedInstitutionDiscussions,
                                        selectedInstitutionMentorshipRequests = selectedInstitutionMentorshipRequests,
                                        isAdmin = isAdmin,
                                        defaultUserUniversity = (userAccountState as? UiState.Success)?.data?.university.orEmpty(),
                                        defaultUserSpecialization = (userAccountState as? UiState.Success)?.data?.specialization.orEmpty(),
                                        onOpenProfile = ::openPublicProfile,
                                        onOpenHashtag = ::openHashtagSearch,
                                        onToggleFollowProfile = mainViewModel::toggleFollowProfile,
                                        onApplyCollaboration = mainViewModel::applyToCollaboration,
                                        onSelectCollabForApplicants = mainViewModel::selectCollabForApplicants,
                                        onReviewCollabApplicant = mainViewModel::reviewCollabApplicant,
                                        onSelectInstitutionForDiscussion = mainViewModel::selectInstitutionForDiscussion,
                                        onPostInstitutionDiscussion = mainViewModel::postInstitutionDiscussion,
                                        onDeleteInstitutionDiscussion = mainViewModel::deleteInstitutionDiscussion,
                                        onSubmitMentorshipRequest = mainViewModel::submitMentorshipRequest,
                                        onReviewMentorshipRequest = mainViewModel::reviewMentorshipRequest,
                                        onCancelMentorshipRequest = mainViewModel::cancelMentorshipRequest,
                                        onToggleFollowInstitution = mainViewModel::toggleFollowInstitution,
                                        onStartChatWithProfile = { profile ->
                                            if (!profile.allowMessages) {
                                                scope.launch { snackbarHostState.showSnackbar(strings.exploreMessagesDisabled) }
                                                return@ExploreScreen
                                            }
                                            mainViewModel.startConversation(
                                                title = profile.displayName,
                                                type = "PRIVATE",
                                                otherMemberUids = listOf(profile.userId),
                                                otherMemberNames = listOf(profile.displayName)
                                            ) {
                                                navigateToTab(Routes.MESSAGES)
                                            }
                                        },
                                        onToggleLikePost = mainViewModel::toggleLikePost,
                                        onSelectPostForComments = mainViewModel::selectPostForComments,
                                        onAddComment = mainViewModel::addComment,
                                        onUpdatePost = mainViewModel::updatePost,
                                        onDeletePost = mainViewModel::deletePost,
                                        onSeedEcosystem = mainViewModel::seedUniversityEcosystem,
                                        onRetrySync = mainViewModel::refreshAllStreams,
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }

                                composable(Routes.PUBLISH) {
                                    PublishScreen(
                                        initialMode = publishInitialMode,
                                        modeTrigger = publishModeTrigger,
                                        currentUserId = uid,
                                        biometricEnabled = preferences.biometricEnabled,
                                        isUploadingMedia = isUploadingMedia,
                                        draftTitle = draftTitle,
                                        draftDescription = draftDescription,
                                        draftCategory = draftCategory,
                                        institutionsState = institutionsState,
                                        vaultProjectsState = vaultProjectsState,
                                        publicProfilesState = publicProfilesState,
                                        approvedViewersState = approvedViewersState,
                                        vaultVersionsState = vaultVersionsState,
                                        vaultAuditLogsState = vaultAuditLogsState,
                                        onSelectVaultForReviewers = mainViewModel::selectVaultForReviewers,
                                        onAddApprovedViewer = mainViewModel::addApprovedViewer,
                                        onRemoveApprovedViewer = mainViewModel::removeApprovedViewer,
                                        onCreateVaultVersion = mainViewModel::createVaultVersion,
                                        onVerifyVault = mainViewModel::verifyVaultCertificate,
                                        onDraftChange = mainViewModel::updateDraftFields,
                                        onOpenAiAssistant = { draft ->
                                            aiInitialDraft = draft
                                            showAiSheet = true
                                        },
                                        onCreatePost = mainViewModel::createPost,
                                        onCreateVaultProject = mainViewModel::submitVaultProject,
                                        onUpdateVaultAccess = mainViewModel::updateVaultAccess,
                                        onCreateCollaboration = mainViewModel::createCollaboration,
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }

                                composable(Routes.MESSAGES) {
                                    MessagesScreen(
                                        currentUserId = uid,
                                        isUploadingMedia = isUploadingMedia,
                                        blockedUids = blockedUids,
                                        messagesLimit = messagesLimit,
                                        conversationsState = conversationsState,
                                        selectedConversationId = selectedConversationId,
                                        messagesState = messagesState,
                                        callSessionsState = callSessionsState,
                                        publicProfilesState = publicProfilesState,
                                        onLoadMoreMessages = mainViewModel::loadMoreMessages,
                                        onOpenProfile = ::openPublicProfile,
                                        onSelectConversation = mainViewModel::selectConversation,
                                        onCreateConversation = mainViewModel::startConversation,
                                        onSendMessage = mainViewModel::sendMessage,
                                        onMarkMessageRead = mainViewModel::markMessageRead,
                                        onStartCall = mainViewModel::startCallSession,
                                        onUpdateCallStatus = mainViewModel::updateCallStatus,
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }

                                composable(Routes.PROFILE) {
                                    ProfileScreen(
                                        currentUserId = uid,
                                        userEmail = firebaseUser.email.orEmpty(),
                                        isEmailVerified = isEmailVerified,
                                        isEmailPasswordAccount = isEmailPasswordUser,
                                        preferences = preferences,
                                        isUploadingMedia = isUploadingMedia,
                                        isAdmin = isAdmin,
                                        userAccountState = userAccountState,
                                        postsState = postsState,
                                        collaborationsState = collaborationsState,
                                        vaultProjectsState = vaultProjectsState,
                                        institutionsState = institutionsState,
                                        publicProfilesState = publicProfilesState,
                                        approvedViewersState = approvedViewersState,
                                        vaultVersionsState = vaultVersionsState,
                                        vaultAuditLogsState = vaultAuditLogsState,
                                        pendingVerificationsState = pendingVerificationsState,
                                        mySubscriptionRequestState = mySubscriptionRequestState,
                                        pendingSubscriptionRequestsState = pendingSubscriptionRequestsState,
                                        localReceipts = localReceipts,
                                        blockedUsers = blockedUsers,
                                        mutedUsers = mutedUsers,
                                        followingCount = myFollowing.size.toLong(),
                                        linkedProviders = linkedProviders,
                                        requiresReauthPrompt = requiresReauthPrompt,
                                        usernameCheckState = usernameCheckState,
                                        onLanguageSelected = mainViewModel::setLanguage,
                                        onThemeSelected = mainViewModel::setThemeMode,
                                        onBiometricChanged = mainViewModel::setBiometricEnabled,
                                        onAiConsentChanged = mainViewModel::setAiConsent,
                                        onAnalyticsOptInChanged = mainViewModel::setAnalyticsOptIn,
                                        onPrivacyPublicChanged = mainViewModel::setPrivacyPublicProfile,
                                        onPrivacyMessagesChanged = mainViewModel::setPrivacyAllowMessages,
                                        onShowEmailChanged = mainViewModel::setShowEmailOnProfile,
                                        onShowPublicVaultChanged = mainViewModel::setShowPublicVault,
                                        onShowCareerTimelineChanged = mainViewModel::setShowCareerTimeline,
                                        onShowOnlineStatusChanged = mainViewModel::setShowOnlineStatus,
                                        onWhoCanMessageChanged = mainViewModel::setWhoCanMessage,
                                        onWhoCanMentionChanged = mainViewModel::setWhoCanMention,
                                        onCheckUsername = mainViewModel::checkUsernameAvailability,
                                        onSaveFullProfile = mainViewModel::saveFullProfile,
                                        onUpdateVaultAccess = mainViewModel::updateVaultAccess,
                                        onSelectVaultForReviewers = mainViewModel::selectVaultForReviewers,
                                        onAddApprovedViewer = mainViewModel::addApprovedViewer,
                                        onRemoveApprovedViewer = mainViewModel::removeApprovedViewer,
                                        onCreateVaultVersion = mainViewModel::createVaultVersion,
                                        onVerifyVault = mainViewModel::verifyVaultCertificate,
                                        onSubmitVerification = mainViewModel::submitVerification,
                                        onReviewVerification = mainViewModel::reviewVerification,
                                        onSubmitSubscriptionUpgrade = mainViewModel::submitSubscriptionUpgrade,
                                        onReviewSubscriptionRequest = mainViewModel::reviewSubscriptionRequest,
                                        onLinkGoogle = mainViewModel::linkGoogle,
                                        onLinkEmailPassword = mainViewModel::linkEmailPassword,
                                        onUnlinkProvider = mainViewModel::unlinkProvider,
                                        onChangePassword = mainViewModel::changePassword,
                                        onReauthPassword = mainViewModel::reauthenticateWithPassword,
                                        onReauthGoogle = mainViewModel::reauthenticateWithGoogle,
                                        onDismissReauthPrompt = mainViewModel::dismissReauthPrompt,
                                        onUnblockUser = mainViewModel::unblockUser,
                                        onUnmuteUser = mainViewModel::unmuteUser,
                                        onDeleteAccount = mainViewModel::deleteAccount,
                                        onResendEmailVerification = { onResult ->
                                            scope.launch {
                                                val res = sendEmailVerificationLink(firebaseUser)
                                                onResult(res.isSuccess, res.exceptionOrNull()?.localizedMessage)
                                            }
                                        },
                                        onRefreshEmailVerification = { onResult ->
                                            scope.launch {
                                                val res = reloadAndCheckEmailVerified(firebaseUser)
                                                val verified = res.getOrDefault(false)
                                                isEmailVerified = verified
                                                onResult(verified, res.exceptionOrNull()?.localizedMessage)
                                            }
                                        },
                                        onRetrySync = {
                                            OutboxSyncScheduler.enqueue(context)
                                            mainViewModel.retryProvisioning()
                                        },
                                        onSignedOut = onSignedOut,
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }

                                composable(
                                    route = Routes.PUBLIC_PROFILE,
                                    arguments = listOf(navArgument("uid") { type = NavType.StringType })
                                ) { backStackEntry ->
                                    val targetUid = backStackEntry.arguments?.getString("uid").orEmpty()
                                    LaunchedEffect(targetUid) {
                                        if (targetUid.isNotBlank()) mainViewModel.selectPublicProfile(targetUid)
                                    }
                                    PublicProfileScreen(
                                        currentUserId = uid,
                                        profileState = selectedPublicProfile,
                                        postsState = postsState,
                                        followersState = selectedProfileFollowers,
                                        followingState = selectedProfileFollowing,
                                        publicVaultsState = selectedProfilePublicVaults,
                                        isBlocked = targetUid in blockedUids,
                                        isMuted = targetUid in mutedUids,
                                        onBack = { navController.popBackStack() },
                                        onToggleFollow = mainViewModel::toggleFollowProfile,
                                        onStartChat = { profile ->
                                            mainViewModel.startConversation(
                                                title = profile.displayName,
                                                type = "PRIVATE",
                                                otherMemberUids = listOf(profile.userId),
                                                otherMemberNames = listOf(profile.displayName)
                                            ) {
                                                navigateToTab(Routes.MESSAGES)
                                            }
                                        },
                                        onToggleBlock = { profile, currentlyBlocked ->
                                            if (currentlyBlocked) mainViewModel.unblockUser(profile.userId)
                                            else mainViewModel.blockUser(profile.userId, profile.displayName, profile.photoUrl)
                                        },
                                        onToggleMute = { profile, currentlyMuted ->
                                            if (currentlyMuted) mainViewModel.unmuteUser(profile.userId)
                                            else mainViewModel.muteUser(profile.userId, profile.displayName, profile.photoUrl)
                                        },
                                        onReportProfile = { profile, reason, details ->
                                            val copy = contentReportCopyFor(preferences.language)
                                            mainViewModel.submitContentReport(
                                                context = context,
                                                targetType = ReportTargetType.PROFILE,
                                                targetId = profile.userId,
                                                targetOwnerUid = profile.userId,
                                                reason = reason,
                                                details = details,
                                                successMessage = copy.submittedMessage,
                                                queuedOfflineMessage = copy.queuedOfflineMessage,
                                                errorMessage = copy.errorMessage
                                            )
                                        },
                                        onOpenOtherProfile = ::openPublicProfile,
                                        onOpenVaultWithNda = { proj, ndaAccepted ->
                                            mainViewModel.logVaultAudit(
                                                vaultId = proj.id,
                                                action = if (ndaAccepted) "NDA_ACCEPTED" else "VIEWED",
                                                details = "",
                                                ndaAccepted = ndaAccepted
                                            )
                                            mainViewModel.selectVaultForReviewers(proj.id)
                                            publicNdaVaultProject = proj
                                        },
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Hub3DCarouselOverlay(
                visible = showHubMenu,
                colorIndex = preferences.hubColorIndex,
                onDismiss = { showHubMenu = false },
                onSelectDestination = { destination ->
                    when (destination) {
                        HubMenuDestination.VAULT -> {
                            publishInitialMode = 1
                            publishModeTrigger += 1
                            navigateToTab(Routes.PUBLISH)
                        }
                        HubMenuDestination.FEED -> {
                            navigateToTab(Routes.HOME)
                        }
                        HubMenuDestination.UNIVERSITIES,
                        HubMenuDestination.INCUBATORS -> {
                            exploreInitialTab = 3
                            exploreTabTrigger += 1
                            navigateToTab(Routes.EXPLORE)
                        }
                        HubMenuDestination.TECH_MAKERS -> {
                            exploreInitialTab = 2
                            exploreTabTrigger += 1
                            navigateToTab(Routes.EXPLORE)
                        }
                        HubMenuDestination.INVESTORS -> {
                            exploreInitialTab = 1
                            exploreTabTrigger += 1
                            navigateToTab(Routes.EXPLORE)
                        }
                        HubMenuDestination.MESSAGES -> {
                            navigateToTab(Routes.MESSAGES)
                        }
                        HubMenuDestination.AI_ASSISTANT -> {
                            aiInitialDraft = "$draftTitle\n$draftDescription".trim()
                            showAiSheet = true
                        }
                        HubMenuDestination.VERIFICATION -> {
                            navigateToTab(Routes.PROFILE)
                        }
                    }
                }
            )
        }
    }

    if (showAiSheet) {
        val vaultProjects = (vaultProjectsState as? UiState.Success)?.data ?: emptyList()
        AiAssistantSheet(
            aiConsentGranted = preferences.aiConsentGranted,
            vaultProjects = vaultProjects,
            initialDraft = aiInitialDraft,
            onConsentChange = mainViewModel::setAiConsent,
            onApplyToDraft = { title, desc, cat ->
                mainViewModel.applyAiDraft(title, desc, cat)
                navigateToTab(Routes.PUBLISH)
            },
            onDismiss = { showAiSheet = false }
        )
    }

    if (publicNdaVaultProject != null) {
        val cert = publicNdaVaultProject!!
        VaultCertificateSheet(
            project = cert,
            currentUserId = uid,
            vaultVersionsState = vaultVersionsState,
            onDismiss = {
                mainViewModel.selectVaultForReviewers(null)
                publicNdaVaultProject = null
            }
        )
    }
}
