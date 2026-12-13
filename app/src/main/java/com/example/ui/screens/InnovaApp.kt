package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import android.util.Log
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.core.network.NetworkMonitor
import com.example.core.security.BiometricHelper
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.StartupDestination
import com.example.core.security.StartupRouteResolver
import com.example.data.local.AppPreferences
import com.example.data.local.InnovaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.NotificationDeepLink
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.remote.InnovaRepository
import com.example.data.remote.isEmailPasswordProviderUser
import com.example.data.remote.reloadAndCheckEmailVerified
import com.example.data.remote.sendEmailVerificationLink
import com.example.data.remote.signOutUser
import com.example.ui.components.Hub3DCarouselOverlay
import com.example.ui.components.HubMenuDestination
import com.example.ui.components.HubMenuPalette
import com.example.ui.components.SignatureHubButton
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaAmbientBackdrop
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLinkTheme
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OfflineStatusBanner
import com.example.ui.viewmodel.MainViewModel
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
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(
        initialValue = networkMonitor.isCurrentlyOnline()
    )

    val darkTheme = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(FirebaseBootstrap.safeCurrentUser()) }
    var isGuestPreview by remember { mutableStateOf(false) }
    var forceLocalFallback by remember { mutableStateOf(false) }
    var explicitAuthRequested by remember { mutableStateOf(false) }
    var enteredAuthFlow by remember { mutableStateOf(false) }
    var biometricUnlocked by remember(currentUser?.uid) { mutableStateOf(enteredAuthFlow) }

    LaunchedEffect(Unit) {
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
                    explicitAuthRequested = false
                } else {
                    biometricUnlocked = false
                }
            }
            runCatching { auth.addAuthStateListener(listener) }
                .onFailure { Log.e(TAG, "Failed attaching AuthStateListener", it) }
            onDispose {
                runCatching { auth.removeAuthStateListener(listener) }
            }
        }
    }

    InnovaLinkTheme(
        darkTheme = darkTheme,
        language = prefs.language
    ) {
        if (showSplash) {
            SplashScreen(
                onFinished = {
                    Log.i(
                        TAG,
                        "Splash finished -> firebaseReady=${healthState.isFirebaseReady}, hasUser=${currentUser != null}, online=$isOnline"
                    )
                    showSplash = false
                }
            )
        } else {
            val requiresBiometric = prefs.biometricEnabled && BiometricHelper.isBiometricAvailable(context)
            val destination = if (explicitAuthRequested && currentUser == null) {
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
                        onAuthSuccess = {
                            enteredAuthFlow = true
                            biometricUnlocked = true
                            isGuestPreview = false
                            forceLocalFallback = false
                            explicitAuthRequested = false
                            currentUser = FirebaseBootstrap.safeCurrentUser()
                        },
                        onEnterGuestPreview = {
                            explicitAuthRequested = false
                            isGuestPreview = true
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
                            onAuthSuccess = {
                                enteredAuthFlow = true
                                biometricUnlocked = true
                                isGuestPreview = false
                                forceLocalFallback = false
                                explicitAuthRequested = false
                                currentUser = FirebaseBootstrap.safeCurrentUser()
                            },
                            onEnterGuestPreview = {
                                explicitAuthRequested = false
                                isGuestPreview = true
                            }
                        )
                    } else {
                        key(user.uid) {
                            AuthenticatedInnovaShell(
                                firebaseUser = user,
                                preferencesManager = preferencesManager,
                                deepLink = deepLink,
                                onConsumeDeepLink = onConsumeDeepLink,
                                onSignedOut = {
                                    biometricUnlocked = false
                                    enteredAuthFlow = true
                                    explicitAuthRequested = true
                                    currentUser = null
                                },
                                onCloudUnavailableFallback = { reason ->
                                    FirebaseBootstrap.reportRuntimeFailure(reason)
                                    forceLocalFallback = true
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
    deepLink: NotificationDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {},
    onSignedOut: () -> Unit = {},
    onCloudUnavailableFallback: (String) -> Unit = {}
) {
    val uid = firebaseUser.uid
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(
        initialValue = networkMonitor.isCurrentlyOnline()
    )

    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val firestore = remember(uid, databaseId) { FirebaseBootstrap.safeFirestore(databaseId) }
    if (firestore == null) {
        LaunchedEffect(uid) {
            Log.e(TAG, "Firestore instance unavailable for uid=$uid; switching to local standalone mode")
            onCloudUnavailableFallback("Cloud database unavailable")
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
                    functions = FirebaseBootstrap.safeFunctions()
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
    var publishInitialMode by remember { mutableIntStateOf(1) }
    var publishModeTrigger by remember { mutableIntStateOf(0) }
    var showAiSheet by remember { mutableStateOf(false) }
    var aiInitialDraft by remember { mutableStateOf("") }
    var showHubMenu by remember { mutableStateOf(false) }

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

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            val safeRoute = when (deepLink.targetRoute) {
                Routes.EXPLORE, Routes.PUBLISH, Routes.MESSAGES, Routes.PROFILE -> deepLink.targetRoute
                else -> Routes.HOME
            }
            if (!deepLink.conversationId.isNullOrBlank()) {
                mainViewModel.selectConversation(deepLink.conversationId)
            }
            if (!deepLink.vaultId.isNullOrBlank()) {
                publishInitialMode = 1
                publishModeTrigger += 1
                mainViewModel.selectVaultForReviewers(deepLink.vaultId)
            }
            navigateToTab(safeRoute)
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

    InnovaAmbientBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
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
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = ElectricBlue.copy(alpha = 0.25f),
                                        spotColor = CyanAccent.copy(alpha = 0.25f)
                                    ),
                                shape = RoundedCornerShape(26.dp),
                                color = if (isDark) DarkSurface.copy(alpha = 0.92f) else LightSurface.copy(alpha = 0.94f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) InnovaGradients.GlassBorderDark else InnovaGradients.GlassBorderLight
                                )
                            ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                tonalElevation = 0.dp
                            ) {
                                mainDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (selected) 1.18f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "nav_icon_scale"
                                    )
                                    val isPublish = dest.route == Routes.PUBLISH
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = if (isPublish) Color.White else CyanAccent,
                                            selectedTextColor = if (isDark) Color.White else ElectricBlue,
                                            indicatorColor = ElectricBlue.copy(alpha = if (isPublish) 0.85f else 0.18f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        icon = {
                                            if (dest.route == Routes.MESSAGES && activeConversationsCount > 0 && !selected) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = CyanAccent) {
                                                            Text(activeConversationsCount.toString())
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
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(InnovaGradients.PrimaryVivid),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = dest.selectedIcon,
                                                        contentDescription = dest.label(strings),
                                                        tint = Color.White,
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
                            containerColor = if (isDark) DarkSurface.copy(alpha = 0.88f) else LightSurface.copy(alpha = 0.90f)
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.18f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "rail_icon_scale"
                                )
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyanAccent,
                                        indicatorColor = ElectricBlue.copy(alpha = 0.22f)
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
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        if (isEmailPasswordUser && !isEmailVerified && !verifyBannerDismissed) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AmberWarning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("email_verification_banner")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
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
                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                enterTransition = { fadeIn(tween(240)) },
                                exitTransition = { fadeOut(tween(180)) }
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        currentUserId = uid,
                                        userAccountState = userAccountState,
                                        postsState = postsState,
                                        commentsState = commentsState,
                                        notifications = notifications,
                                        vaultCount = vaultCount,
                                        institutionsCount = institutionsCount,
                                        onOpenVault = {
                                            publishInitialMode = 1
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
                                        onToggleLike = mainViewModel::toggleLikePost,
                                        onSelectPostForComments = mainViewModel::selectPostForComments,
                                        onAddComment = mainViewModel::addComment,
                                        onUpdatePost = mainViewModel::updatePost,
                                        onDeletePost = mainViewModel::deletePost,
                                        onMarkNotificationsRead = mainViewModel::markNotificationsRead,
                                        onSeedEcosystem = mainViewModel::seedUniversityEcosystem,
                                        onNotifySnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                    )
                                }

                                composable(Routes.EXPLORE) {
                                    ExploreScreen(
                                        currentUserId = uid,
                                        initialTab = exploreInitialTab,
                                        tabTrigger = exploreTabTrigger,
                                        postsState = postsState,
                                        commentsState = commentsState,
                                        profilesState = publicProfilesState,
                                        collaborationsState = collaborationsState,
                                        institutionsState = institutionsState,
                                        onToggleFollowProfile = mainViewModel::toggleFollowProfile,
                                        onApplyCollaboration = mainViewModel::applyToCollaboration,
                                        onToggleFollowInstitution = mainViewModel::toggleFollowInstitution,
                                        onStartChatWithProfile = { profile ->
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
                                        onSelectVaultForReviewers = mainViewModel::selectVaultForReviewers,
                                        onAddApprovedViewer = mainViewModel::addApprovedViewer,
                                        onRemoveApprovedViewer = mainViewModel::removeApprovedViewer,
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
                                        conversationsState = conversationsState,
                                        selectedConversationId = selectedConversationId,
                                        messagesState = messagesState,
                                        callSessionsState = callSessionsState,
                                        publicProfilesState = publicProfilesState,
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
                                        vaultProjectsState = vaultProjectsState,
                                        institutionsState = institutionsState,
                                        publicProfilesState = publicProfilesState,
                                        approvedViewersState = approvedViewersState,
                                        pendingVerificationsState = pendingVerificationsState,
                                        mySubscriptionRequestState = mySubscriptionRequestState,
                                        pendingSubscriptionRequestsState = pendingSubscriptionRequestsState,
                                        localReceipts = localReceipts,
                                        onLanguageSelected = mainViewModel::setLanguage,
                                        onThemeSelected = mainViewModel::setThemeMode,
                                        onBiometricChanged = mainViewModel::setBiometricEnabled,
                                        onAiConsentChanged = mainViewModel::setAiConsent,
                                        onAnalyticsOptInChanged = mainViewModel::setAnalyticsOptIn,
                                        onPrivacyPublicChanged = mainViewModel::setPrivacyPublicProfile,
                                        onPrivacyMessagesChanged = mainViewModel::setPrivacyAllowMessages,
                                        onSaveProfile = mainViewModel::saveProfile,
                                        onUpdateVaultAccess = mainViewModel::updateVaultAccess,
                                        onSelectVaultForReviewers = mainViewModel::selectVaultForReviewers,
                                        onAddApprovedViewer = mainViewModel::addApprovedViewer,
                                        onRemoveApprovedViewer = mainViewModel::removeApprovedViewer,
                                        onSubmitVerification = mainViewModel::submitVerification,
                                        onReviewVerification = mainViewModel::reviewVerification,
                                        onSubmitSubscriptionUpgrade = mainViewModel::submitSubscriptionUpgrade,
                                        onReviewSubscriptionRequest = mainViewModel::reviewSubscriptionRequest,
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
                                        onSignedOut = onSignedOut,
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
}
