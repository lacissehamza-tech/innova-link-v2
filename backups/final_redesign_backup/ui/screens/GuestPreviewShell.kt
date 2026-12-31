package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.security.HashUtils
import com.example.core.security.SecurityHashUtils
import com.example.data.local.AppPreferences
import com.example.data.local.InnovaDatabase
import com.example.data.local.NotificationEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.VaultReceiptEntity
import com.example.data.model.AccessLevel
import com.example.data.model.ApprovedViewer
import com.example.data.model.AttachmentType
import com.example.data.model.AudiencePolicy
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.ChatMessage
import com.example.data.model.CollaborationApplicant
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.Conversation
import com.example.data.model.Institution
import com.example.data.model.InstitutionDiscussion
import com.example.data.model.InstitutionType
import com.example.data.model.PostComment
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.SubscriptionRequest
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.VaultProject
import com.example.ui.components.Hub3DCarouselOverlay
import com.example.ui.components.HubMenuDestination
import com.example.ui.components.HubMenuPalette
import com.example.ui.components.SignatureHubButton
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SkyCyanLight
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.InnovaAmbientBackdrop
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LocalIsDarkTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

private const val GUEST_PREVIEW_UID = "guest_preview_uid"

private data class GuestNavItem(
    val route: String,
    val label: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val guestNavItems = listOf(
    GuestNavItem(Routes.HOME, { it.navHome }, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    GuestNavItem(Routes.EXPLORE, { it.navExplore }, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    GuestNavItem(Routes.PUBLISH, { it.navPublish }, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_publish"),
    GuestNavItem(Routes.MESSAGES, { it.navMessages }, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    GuestNavItem(Routes.PROFILE, { it.navProfile }, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

/**
 * Purely local, offline-ready Guest Preview Shell for INNOVA LINK.
 * Uses only in-memory preview state + local Room persistence (zero Firebase Auth or Firestore calls).
 */
@Composable
fun GuestPreviewShell(
    preferencesManager: PreferencesManager,
    onExitGuestPreview: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val localDb = remember(context) { InnovaDatabase.getInstance(context) }
    val localReceipts by localDb.vaultReceiptDao()
        .observeReceipts(GUEST_PREVIEW_UID)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val notifications by localDb.notificationDao()
        .observeNotifications(GUEST_PREVIEW_UID)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Seed one local preview notification on first guest visit if empty
    LaunchedEffect(Unit) {
        val current = localReceipts.size
        if (current >= 0) {
            // Only insert welcome preview notification once
            if (notifications.isEmpty()) {
                localDb.notificationDao().insert(
                    NotificationEntity(
                        userId = GUEST_PREVIEW_UID,
                        title = strings.brandName,
                        body = strings.guestPreviewBanner,
                        type = "VAULT"
                    )
                )
            }
        }
    }

    var guestAccount by remember {
        mutableStateOf(
            UserAccount(
                id = GUEST_PREVIEW_UID,
                userId = GUEST_PREVIEW_UID,
                displayName = "Amira Benali (Preview)",
                email = "preview@innovalink.dz",
                profileType = ProfileType.RESEARCHER.name,
                university = "Abbas Laghrour University, Khenchela",
                specialization = "AI & Smart Embedded Systems",
                bio = "Exploring INNOVA LINK ecosystem: SHA-256 Vault protection, university labs & Decision 1275.",
                skills = listOf("Kotlin", "IoT", "TensorFlow", "LoRaWAN"),
                interests = listOf("AgriTech", "Patent Protection", "Clean Energy"),
                verificationStatus = "UNVERIFIED",
                subscriptionTier = "FREE"
            )
        )
    }

    var posts by remember { mutableStateOf(sampleGuestPosts()) }
    var commentsMap by remember { mutableStateOf(sampleGuestComments()) }
    var selectedPostId by remember { mutableStateOf<String?>(null) }
    var collaborations by remember { mutableStateOf(sampleGuestCollaborations()) }
    var institutions by remember { mutableStateOf(sampleGuestInstitutions()) }
    var publicProfiles by remember { mutableStateOf(sampleGuestProfiles()) }
    var vaultProjects by remember { mutableStateOf(sampleGuestVaultProjects()) }
    var approvedViewersMap by remember { mutableStateOf<Map<String, List<ApprovedViewer>>>(emptyMap()) }
    var selectedVaultIdForReviewers by remember { mutableStateOf<String?>(null) }
    var mySubscriptionRequest by remember { mutableStateOf<SubscriptionRequest?>(null) }

    var conversations by remember { mutableStateOf(sampleGuestConversations()) }
    var selectedConversationId by remember { mutableStateOf<String?>(null) }
    var messagesMap by remember { mutableStateOf(sampleGuestMessages()) }
    var callSessionsMap by remember { mutableStateOf<Map<String, List<CallSession>>>(emptyMap()) }

    var draftTitle by remember { mutableStateOf("") }
    var draftDescription by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf("AI & Robotics") }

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

    var collabApplicantsMap by remember { mutableStateOf<Map<String, List<CollaborationApplicant>>>(emptyMap()) }
    var selectedCollabIdForReview by remember { mutableStateOf<String?>(null) }
    var instDiscussionsMap by remember { mutableStateOf<Map<String, List<InstitutionDiscussion>>>(emptyMap()) }
    var selectedInstIdForDiscussion by remember { mutableStateOf<String?>(null) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openHubMenu() {
        val nextIndex = HubMenuPalette.nextIndex(preferences.hubColorIndex)
        scope.launch { preferencesManager.setHubColorIndex(nextIndex) }
        showHubMenu = true
    }

    fun notifyLocal(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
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
                                    .shadow(16.dp, RoundedCornerShape(26.dp)),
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
                                    guestNavItems.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (selected) 1.16f else 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                            label = "guest_nav_scale"
                                        )
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(dest.route) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = if (isDark) TurquoiseLight else DeepBluePrimary,
                                                selectedTextColor = if (isDark) Color(0xFFEEF5FF) else DeepBluePrimary,
                                                indicatorColor = if (isDark) SkyCyanLight.copy(alpha = 0.18f) else DeepBluePrimary.copy(alpha = 0.12f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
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
                            guestNavItems.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = if (isDark) TurquoiseLight else DeepBluePrimary,
                                        selectedTextColor = if (isDark) Color(0xFFEEF5FF) else DeepBluePrimary,
                                        indicatorColor = if (isDark) SkyCyanLight.copy(alpha = 0.18f) else DeepBluePrimary.copy(alpha = 0.12f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label(strings)
                                        )
                                    },
                                    label = { Text(dest.label(strings), maxLines = 1) },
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
                        // Top Guest Preview Banner with instant Google Sign-In exit
                        Surface(
                            color = ElectricBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("guest_preview_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.guestPreviewBanner,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = onExitGuestPreview,
                                    modifier = Modifier.testTag("guest_exit_to_login_button")
                                ) {
                                    Icon(Icons.Filled.Login, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.guestExitPreviewButton, color = CyanAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                enterTransition = { fadeIn(tween(220)) },
                                exitTransition = { fadeOut(tween(160)) }
                            ) {
                                composable(Routes.HOME) {
                                    var guestSavedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
                                    val openCollabs = collaborations.count { it.status.equals("OPEN", ignoreCase = true) }
                                    val homeCopy = remember(preferences.language) {
                                        com.example.ui.screens.home.homeCopyFor(preferences.language)
                                    }
                                    HomeScreen(
                                        currentUserId = GUEST_PREVIEW_UID,
                                        userAccountState = UiState.Success(guestAccount),
                                        postsState = UiState.Success(posts),
                                        commentsState = UiState.Success(
                                            selectedPostId?.let { commentsMap[it] } ?: emptyList()
                                        ),
                                        notifications = notifications,
                                        vaultCount = maxOf(vaultProjects.size, localReceipts.size),
                                        institutionsCount = institutions.size,
                                        openCollaborationsCount = openCollabs,
                                        isOnline = true,
                                        savedPostIds = guestSavedIds,
                                        onToggleSavePost = { post ->
                                            guestSavedIds = if (post.id in guestSavedIds) {
                                                notifyLocal(homeCopy.postUnsavedToast)
                                                guestSavedIds - post.id
                                            } else {
                                                notifyLocal(homeCopy.postSavedToast)
                                                guestSavedIds + post.id
                                            }
                                        },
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
                                        onOpenProfile = { targetUid ->
                                            if (targetUid == GUEST_PREVIEW_UID) navigateToTab(Routes.PROFILE)
                                            else {
                                                exploreInitialTab = 2
                                                exploreTabTrigger += 1
                                                navigateToTab(Routes.EXPLORE)
                                            }
                                        },
                                        onOpenHashtag = { tag ->
                                            exploreSearchQuery = tag
                                            exploreSearchTrigger += 1
                                            exploreInitialTab = 0
                                            exploreTabTrigger += 1
                                            navigateToTab(Routes.EXPLORE)
                                        },
                                        onToggleLike = { target ->
                                            posts = posts.map { p ->
                                                if (p.id != target.id) p
                                                else if (GUEST_PREVIEW_UID in p.likedByUids) {
                                                    p.copy(
                                                        likedByUids = p.likedByUids - GUEST_PREVIEW_UID,
                                                        likesCount = (p.likesCount - 1L).coerceAtLeast(0L)
                                                    )
                                                } else {
                                                    p.copy(
                                                        likedByUids = p.likedByUids + GUEST_PREVIEW_UID,
                                                        likesCount = p.likesCount + 1L
                                                    )
                                                }
                                            }
                                        },
                                        onSelectPostForComments = { selectedPostId = it },
                                        onAddComment = { postId, text, _, _, onDone ->
                                            val clean = text.trim()
                                            if (clean.isNotEmpty()) {
                                                val comment = PostComment(
                                                    id = "c_${UUID.randomUUID()}",
                                                    postId = postId,
                                                    authorId = GUEST_PREVIEW_UID,
                                                    authorName = guestAccount.displayName,
                                                    text = clean,
                                                    createdAt = Timestamp.now()
                                                )
                                                val updated = (commentsMap[postId] ?: emptyList()) + comment
                                                commentsMap = commentsMap + (postId to updated)
                                                posts = posts.map {
                                                    if (it.id == postId) it.copy(commentsCount = it.commentsCount + 1L) else it
                                                }
                                                onDone()
                                            }
                                        },
                                        onUpdatePost = { postId, title, content, category, hashtagsRaw, onDone ->
                                            val tags = hashtagsRaw.split(" ", ",").map { it.trim() }.filter { it.isNotEmpty() }
                                            posts = posts.map {
                                                if (it.id == postId) {
                                                    it.copy(title = title.trim(), content = content.trim(), category = category.trim(), hashtags = tags)
                                                } else it
                                            }
                                            onDone()
                                        },
                                        onDeletePost = { postId, onDone ->
                                            posts = posts.filterNot { it.id == postId }
                                            onDone()
                                        },
                                        onMarkNotificationsRead = {
                                            scope.launch { localDb.notificationDao().markAllRead(GUEST_PREVIEW_UID) }
                                        },
                                        onSeedEcosystem = { notifyLocal(strings.successSaved) },
                                        onNotifySnackbar = ::notifyLocal
                                    )
                                }

                                composable(Routes.EXPLORE) {
                                    ExploreScreen(
                                        currentUserId = GUEST_PREVIEW_UID,
                                        initialTab = exploreInitialTab,
                                        tabTrigger = exploreTabTrigger,
                                        initialSearchQuery = exploreSearchQuery,
                                        searchTrigger = exploreSearchTrigger,
                                        postsState = UiState.Success(posts),
                                        commentsState = UiState.Success(
                                            selectedPostId?.let { commentsMap[it] } ?: emptyList()
                                        ),
                                        profilesState = UiState.Success(publicProfiles),
                                        collaborationsState = UiState.Success(collaborations),
                                        institutionsState = UiState.Success(institutions),
                                        selectedCollabApplicants = UiState.Success(
                                            selectedCollabIdForReview?.let { collabApplicantsMap[it] } ?: emptyList()
                                        ),
                                        selectedInstitutionDiscussions = UiState.Success(
                                            selectedInstIdForDiscussion?.let { instDiscussionsMap[it] } ?: emptyList()
                                        ),
                                        onOpenHashtag = { tag ->
                                            exploreSearchQuery = tag
                                            exploreSearchTrigger += 1
                                        },
                                        onToggleFollowProfile = { target ->
                                            publicProfiles = publicProfiles.map { p ->
                                                if (p.userId != target.userId) p
                                                else if (GUEST_PREVIEW_UID in p.followerUids) {
                                                    p.copy(followerUids = p.followerUids - GUEST_PREVIEW_UID, followersCount = (p.followersCount - 1).coerceAtLeast(0))
                                                } else {
                                                    p.copy(followerUids = p.followerUids + GUEST_PREVIEW_UID, followersCount = p.followersCount + 1)
                                                }
                                            }
                                        },
                                        onApplyCollaboration = { collabId, msg, onDone ->
                                            collaborations = collaborations.map { c ->
                                                if (c.id == collabId && GUEST_PREVIEW_UID !in c.applicantUids) {
                                                    c.copy(applicantUids = c.applicantUids + GUEST_PREVIEW_UID)
                                                } else c
                                            }
                                            val app = CollaborationApplicant(
                                                id = GUEST_PREVIEW_UID,
                                                collabId = collabId,
                                                applicantUid = GUEST_PREVIEW_UID,
                                                applicantName = guestAccount.displayName,
                                                applicantRole = guestAccount.profileType,
                                                message = msg
                                            )
                                            collabApplicantsMap = collabApplicantsMap + (collabId to ((collabApplicantsMap[collabId] ?: emptyList()) + app))
                                            notifyLocal(strings.exploreAppliedCollab)
                                            onDone()
                                        },
                                        onSelectCollabForApplicants = { selectedCollabIdForReview = it },
                                        onReviewCollabApplicant = { collabId, applicantUid, _, status, onDone ->
                                            val list = collabApplicantsMap[collabId] ?: emptyList()
                                            collabApplicantsMap = collabApplicantsMap + (collabId to list.map {
                                                if (it.applicantUid == applicantUid) it.copy(status = status) else it
                                            })
                                            onDone()
                                        },
                                        onSelectInstitutionForDiscussion = { selectedInstIdForDiscussion = it },
                                        onPostInstitutionDiscussion = { instId, text, onDone ->
                                            val entry = InstitutionDiscussion(
                                                id = "idisc_${UUID.randomUUID()}",
                                                institutionId = instId,
                                                authorId = GUEST_PREVIEW_UID,
                                                authorName = guestAccount.displayName,
                                                authorRole = guestAccount.profileType,
                                                text = text.trim(),
                                                createdAt = Timestamp.now()
                                            )
                                            instDiscussionsMap = instDiscussionsMap + (instId to (listOf(entry) + (instDiscussionsMap[instId] ?: emptyList())))
                                            onDone()
                                        },
                                        onDeleteInstitutionDiscussion = { instId, msgId ->
                                            instDiscussionsMap = instDiscussionsMap + (instId to (instDiscussionsMap[instId] ?: emptyList()).filterNot { it.id == msgId })
                                        },
                                        onToggleFollowInstitution = { inst ->
                                            institutions = institutions.map { i ->
                                                if (i.id != inst.id) i
                                                else if (GUEST_PREVIEW_UID in i.followerUids) {
                                                    i.copy(followerUids = i.followerUids - GUEST_PREVIEW_UID)
                                                } else {
                                                    i.copy(followerUids = i.followerUids + GUEST_PREVIEW_UID)
                                                }
                                            }
                                        },
                                        onStartChatWithProfile = { profile ->
                                            if (!profile.allowMessages) {
                                                notifyLocal(strings.exploreMessagesDisabled)
                                                return@ExploreScreen
                                            }
                                            val conv = Conversation(
                                                id = "guest_conv_${profile.userId}",
                                                title = profile.displayName,
                                                type = "PRIVATE",
                                                memberUids = listOf(GUEST_PREVIEW_UID, profile.userId),
                                                memberNames = listOf(guestAccount.displayName, profile.displayName),
                                                lastMessage = "",
                                                updatedAt = Timestamp.now()
                                            )
                                            if (conversations.none { it.id == conv.id }) {
                                                conversations = listOf(conv) + conversations
                                            }
                                            selectedConversationId = conv.id
                                            navigateToTab(Routes.MESSAGES)
                                        },
                                        onToggleLikePost = { target ->
                                            posts = posts.map { p ->
                                                if (p.id != target.id) p
                                                else if (GUEST_PREVIEW_UID in p.likedByUids) {
                                                    p.copy(likedByUids = p.likedByUids - GUEST_PREVIEW_UID, likesCount = (p.likesCount - 1L).coerceAtLeast(0L))
                                                } else {
                                                    p.copy(likedByUids = p.likedByUids + GUEST_PREVIEW_UID, likesCount = p.likesCount + 1L)
                                                }
                                            }
                                        },
                                        onSelectPostForComments = { selectedPostId = it },
                                        onAddComment = { postId, text, _, _, onDone ->
                                            val clean = text.trim()
                                            if (clean.isNotEmpty()) {
                                                val comment = PostComment(
                                                    id = "c_${UUID.randomUUID()}",
                                                    postId = postId,
                                                    authorId = GUEST_PREVIEW_UID,
                                                    authorName = guestAccount.displayName,
                                                    text = clean,
                                                    createdAt = Timestamp.now()
                                                )
                                                commentsMap = commentsMap + (postId to ((commentsMap[postId] ?: emptyList()) + comment))
                                                posts = posts.map {
                                                    if (it.id == postId) it.copy(commentsCount = it.commentsCount + 1L) else it
                                                }
                                                onDone()
                                            }
                                        },
                                        onUpdatePost = { postId, title, content, category, hashtagsRaw, onDone ->
                                            val tags = hashtagsRaw.split(" ", ",").map { it.trim() }.filter { it.isNotEmpty() }
                                            posts = posts.map {
                                                if (it.id == postId) it.copy(title = title.trim(), content = content.trim(), category = category.trim(), hashtags = tags)
                                                else it
                                            }
                                            onDone()
                                        },
                                        onDeletePost = { postId, onDone ->
                                            posts = posts.filterNot { it.id == postId }
                                            onDone()
                                        },
                                        onSeedEcosystem = { notifyLocal(strings.successSaved) },
                                        onNotifySnackbar = ::notifyLocal
                                    )
                                }

                                composable(Routes.PUBLISH) {
                                    PublishScreen(
                                        initialMode = publishInitialMode,
                                        modeTrigger = publishModeTrigger,
                                        currentUserId = GUEST_PREVIEW_UID,
                                        biometricEnabled = preferences.biometricEnabled,
                                        isUploadingMedia = false,
                                        draftTitle = draftTitle,
                                        draftDescription = draftDescription,
                                        draftCategory = draftCategory,
                                        institutionsState = UiState.Success(institutions),
                                        vaultProjectsState = UiState.Success(vaultProjects),
                                        publicProfilesState = UiState.Success(publicProfiles),
                                        approvedViewersState = UiState.Success(
                                            selectedVaultIdForReviewers?.let { approvedViewersMap[it] } ?: emptyList()
                                        ),
                                        onSelectVaultForReviewers = { selectedVaultIdForReviewers = it },
                                        onAddApprovedViewer = { vaultId, viewerUid, viewerName, viewerRole, onDone ->
                                            val viewer = ApprovedViewer(
                                                id = viewerUid,
                                                viewerUid = viewerUid,
                                                viewerName = viewerName,
                                                viewerRole = viewerRole,
                                                grantedBy = GUEST_PREVIEW_UID,
                                                grantedAt = Timestamp.now()
                                            )
                                            val current = approvedViewersMap[vaultId] ?: emptyList()
                                            approvedViewersMap = approvedViewersMap + (vaultId to (current.filterNot { it.viewerUid == viewerUid } + viewer))
                                            onDone()
                                        },
                                        onRemoveApprovedViewer = { vaultId, viewerUid, onDone ->
                                            val current = approvedViewersMap[vaultId] ?: emptyList()
                                            approvedViewersMap = approvedViewersMap + (vaultId to current.filterNot { it.viewerUid == viewerUid })
                                            onDone()
                                        },
                                        onVerifyVault = { query, cb ->
                                            val clean = query.trim().lowercase()
                                            val found = vaultProjects.firstOrNull {
                                                it.referenceCode.lowercase() == clean ||
                                                    it.effectiveHash.lowercase() == clean ||
                                                    it.latestVersionHash.lowercase() == clean
                                            }
                                            cb(found)
                                        },
                                        onDraftChange = { t, d, c ->
                                            draftTitle = t
                                            draftDescription = d
                                            draftCategory = c
                                        },
                                        onOpenAiAssistant = { draft ->
                                            aiInitialDraft = draft
                                            showAiSheet = true
                                        },
                                        onCreatePost = { _, title, content, category, hashtagsRaw, attachment, onSuccess ->
                                            val tags = hashtagsRaw.split(" ", ",").map { it.trim() }.filter { it.isNotEmpty() }
                                            val newPost = CommunityPost(
                                                id = "guest_post_${UUID.randomUUID()}",
                                                authorId = GUEST_PREVIEW_UID,
                                                authorName = guestAccount.displayName,
                                                authorRole = guestAccount.profileType,
                                                authorInstitution = guestAccount.university,
                                                title = title.trim(),
                                                content = content.trim(),
                                                category = category.trim(),
                                                hashtags = tags,
                                                imageLabel = attachment?.displayName.orEmpty(),
                                                imageUrl = attachment?.uri?.toString().orEmpty(),
                                                createdAt = Timestamp.now()
                                            )
                                            posts = listOf(newPost) + posts
                                            draftTitle = ""
                                            draftDescription = ""
                                            onSuccess()
                                        },
                                        onCreateVaultProject = { ctx, title, description, category, accessLevel, sharedInsts, coInventors, ndaRequired, attachments, disclaimerAccepted, onCreated ->
                                            scope.launch {
                                                val ref = HashUtils.generateVaultReferenceCode()
                                                val hashes = SecurityHashUtils.computeAttachmentHashes(ctx, attachments.map { it.uri })
                                                val names = attachments.map { it.displayName }
                                                val digest = SecurityHashUtils.computePriorArtContentHash(
                                                    ownerUid = GUEST_PREVIEW_UID,
                                                    referenceCode = ref,
                                                    title = title,
                                                    description = description,
                                                    category = category,
                                                    attachmentHashes = hashes,
                                                    attachmentNames = names
                                                )
                                                val nowTs = Timestamp(Date())
                                                val proj = VaultProject(
                                                    id = "guest_vault_${UUID.randomUUID()}",
                                                    ownerUid = GUEST_PREVIEW_UID,
                                                    ownerId = GUEST_PREVIEW_UID,
                                                    ownerName = guestAccount.displayName,
                                                    referenceCode = ref,
                                                    title = title.trim(),
                                                    description = description.trim(),
                                                    category = category.trim(),
                                                    accessLevel = accessLevel.name,
                                                    sharedInstitutionIds = sharedInsts.map { it.id },
                                                    sharedInstitutionNames = sharedInsts.map { it.name },
                                                    coInventorUids = coInventors.map { it.userId },
                                                    coInventorNames = coInventors.map { it.displayName },
                                                    ndaRequired = ndaRequired,
                                                    attachmentNames = names,
                                                    attachmentUrls = attachments.map { it.uri.toString() },
                                                    attachmentHashes = hashes,
                                                    contentHashSha256 = digest,
                                                    sha256Digest = digest,
                                                    disclaimerAccepted = disclaimerAccepted,
                                                    createdAtServer = nowTs,
                                                    createdAt = nowTs
                                                )
                                                vaultProjects = listOf(proj) + vaultProjects
                                                localDb.vaultReceiptDao().upsert(
                                                    VaultReceiptEntity(
                                                        id = proj.id,
                                                        ownerId = GUEST_PREVIEW_UID,
                                                        referenceCode = ref,
                                                        title = proj.title,
                                                        category = proj.category,
                                                        accessLevel = proj.accessLevel,
                                                        sha256Digest = digest,
                                                        sharedInstitutions = proj.sharedInstitutionNames.joinToString(", "),
                                                        timestampMillis = System.currentTimeMillis()
                                                    )
                                                )
                                                localDb.notificationDao().insert(
                                                    NotificationEntity(
                                                        userId = GUEST_PREVIEW_UID,
                                                        title = strings.vaultCertificateTitle,
                                                        body = "${proj.title} ($ref)",
                                                        type = "VAULT",
                                                        targetRoute = Routes.PUBLISH,
                                                        targetId = proj.id
                                                    )
                                                )
                                                draftTitle = ""
                                                draftDescription = ""
                                                onCreated(proj)
                                            }
                                        },
                                        onUpdateVaultAccess = { projectId, accessLevel, sharedInsts, onUpdated ->
                                            vaultProjects = vaultProjects.map {
                                                if (it.id == projectId) {
                                                    it.copy(
                                                        accessLevel = accessLevel.name,
                                                        sharedInstitutionIds = sharedInsts.map { inst -> inst.id },
                                                        sharedInstitutionNames = sharedInsts.map { inst -> inst.name }
                                                    )
                                                } else it
                                            }
                                            scope.launch {
                                                localDb.vaultReceiptDao().updateReceiptAccess(
                                                    id = projectId,
                                                    accessLevel = accessLevel.name,
                                                    sharedInstitutions = sharedInsts.joinToString(", ") { it.name }
                                                )
                                            }
                                            onUpdated()
                                        },
                                        onCreateCollaboration = { projectTitle, summary, rolesRaw, skillsRaw, targetAudience, onSuccess ->
                                            val collab = CollaborationRequest(
                                                id = "guest_collab_${UUID.randomUUID()}",
                                                ownerId = GUEST_PREVIEW_UID,
                                                ownerName = guestAccount.displayName,
                                                ownerInstitution = guestAccount.university,
                                                projectTitle = projectTitle.trim(),
                                                summary = summary.trim(),
                                                neededRoles = rolesRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                                neededSkills = skillsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                                targetAudience = targetAudience,
                                                createdAt = Timestamp.now()
                                            )
                                            collaborations = listOf(collab) + collaborations
                                            draftTitle = ""
                                            draftDescription = ""
                                            onSuccess()
                                        },
                                        onNotifySnackbar = ::notifyLocal
                                    )
                                }

                                composable(Routes.MESSAGES) {
                                    MessagesScreen(
                                        currentUserId = GUEST_PREVIEW_UID,
                                        isUploadingMedia = false,
                                        conversationsState = UiState.Success(conversations),
                                        selectedConversationId = selectedConversationId,
                                        messagesState = UiState.Success(
                                            selectedConversationId?.let { messagesMap[it] } ?: emptyList()
                                        ),
                                        callSessionsState = UiState.Success(
                                            selectedConversationId?.let { callSessionsMap[it] } ?: emptyList()
                                        ),
                                        publicProfilesState = UiState.Success(publicProfiles),
                                        onSelectConversation = { selectedConversationId = it },
                                        onCreateConversation = { title, type, memberUids, memberNames, onCreated ->
                                            val newConv = Conversation(
                                                id = "guest_conv_${UUID.randomUUID()}",
                                                title = title.ifBlank { memberNames.firstOrNull() ?: "Chat" },
                                                type = type,
                                                memberUids = (listOf(GUEST_PREVIEW_UID) + memberUids).distinct(),
                                                memberNames = (listOf(guestAccount.displayName) + memberNames).distinct(),
                                                updatedAt = Timestamp.now()
                                            )
                                            conversations = listOf(newConv) + conversations
                                            selectedConversationId = newConv.id
                                            onCreated(newConv.id)
                                        },
                                        onSendMessage = { _, conversation, text, type, attachmentLabel, attachmentUri, audioFile, onSent ->
                                            val url = audioFile?.toURI()?.toString() ?: attachmentUri?.toString().orEmpty()
                                            val msg = ChatMessage(
                                                id = "guest_msg_${UUID.randomUUID()}",
                                                conversationId = conversation.id,
                                                memberUids = conversation.memberUids,
                                                senderId = GUEST_PREVIEW_UID,
                                                senderName = guestAccount.displayName,
                                                text = text.trim(),
                                                attachmentType = type.name,
                                                attachmentLabel = attachmentLabel.orEmpty(),
                                                attachmentUrl = url,
                                                readByUids = listOf(GUEST_PREVIEW_UID),
                                                createdAt = Timestamp.now()
                                            )
                                            messagesMap = messagesMap + (conversation.id to ((messagesMap[conversation.id] ?: emptyList()) + msg))
                                            conversations = conversations.map {
                                                if (it.id == conversation.id) {
                                                    it.copy(lastMessage = text.ifBlank { attachmentLabel.orEmpty() }, lastSenderId = GUEST_PREVIEW_UID)
                                                } else it
                                            }
                                            onSent()
                                        },
                                        onMarkMessageRead = { _, _ -> },
                                        onStartCall = { conv, callType, onStarted ->
                                            val callId = UUID.randomUUID().toString().take(8)
                                            val slug = "innovalink-${conv.id.take(10)}-$callId"
                                            val session = CallSession(
                                                id = callId,
                                                conversationId = conv.id,
                                                memberUids = conv.memberUids,
                                                initiatorId = GUEST_PREVIEW_UID,
                                                initiatorName = guestAccount.displayName,
                                                callType = callType.name,
                                                status = CallStatus.RINGING.name,
                                                roomSlug = slug,
                                                roomUrl = "https://meet.jit.si/$slug",
                                                createdAt = Timestamp.now()
                                            )
                                            callSessionsMap = callSessionsMap + (conv.id to listOf(session))
                                            onStarted(session)
                                        },
                                        onUpdateCallStatus = { convId, callId, status ->
                                            callSessionsMap = callSessionsMap + (
                                                convId to (callSessionsMap[convId] ?: emptyList()).map {
                                                    if (it.id == callId) it.copy(status = status.name) else it
                                                }
                                            )
                                        },
                                        onNotifySnackbar = ::notifyLocal
                                    )
                                }

                                composable(Routes.PROFILE) {
                                    ProfileScreen(
                                        currentUserId = GUEST_PREVIEW_UID,
                                        isGuestMode = true,
                                        preferences = preferences,
                                        isUploadingMedia = false,
                                        isAdmin = false,
                                        userAccountState = UiState.Success(guestAccount),
                                        postsState = UiState.Success(posts),
                                        collaborationsState = UiState.Success(collaborations),
                                        vaultProjectsState = UiState.Success(vaultProjects),
                                        institutionsState = UiState.Success(institutions),
                                        publicProfilesState = UiState.Success(publicProfiles),
                                        approvedViewersState = UiState.Success(
                                            selectedVaultIdForReviewers?.let { approvedViewersMap[it] } ?: emptyList()
                                        ),
                                        mySubscriptionRequestState = UiState.Success(mySubscriptionRequest),
                                        localReceipts = localReceipts,
                                        onLanguageSelected = { lang -> scope.launch { preferencesManager.setLanguage(lang) } },
                                        onThemeSelected = { mode -> scope.launch { preferencesManager.setThemeMode(mode) } },
                                        onBiometricChanged = { enabled -> scope.launch { preferencesManager.setBiometricEnabled(enabled) } },
                                        onAiConsentChanged = { granted -> scope.launch { preferencesManager.setAiConsentGranted(granted) } },
                                        onAnalyticsOptInChanged = { optIn -> scope.launch { preferencesManager.setAnalyticsOptIn(optIn) } },
                                        onPrivacyPublicChanged = { v -> guestAccount = guestAccount.copy(privacyPublicProfile = v) },
                                        onPrivacyMessagesChanged = { v -> guestAccount = guestAccount.copy(privacyAllowMessages = v) },
                                        onShowEmailChanged = { v -> guestAccount = guestAccount.copy(showEmailOnProfile = v) },
                                        onShowPublicVaultChanged = { v -> guestAccount = guestAccount.copy(showPublicVault = v) },
                                        onShowCareerTimelineChanged = { v -> guestAccount = guestAccount.copy(showCareerTimeline = v) },
                                        onShowOnlineStatusChanged = { v -> guestAccount = guestAccount.copy(showOnlineStatus = v) },
                                        onWhoCanMessageChanged = { p -> guestAccount = guestAccount.copy(whoCanMessage = p.name) },
                                        onWhoCanMentionChanged = { p -> guestAccount = guestAccount.copy(whoCanMention = p.name) },
                                        onSaveFullProfile = { _, displayName, username, profileType, university, specialization, bio, city, country, spokenLanguages, availabilityStatus, skillsRaw, interestsRaw, experience, education, externalLinks, photoUrl, coverUrl, _, _, pub, allowMsg, aiConsent, analytics, bioLock, showEmail, showPubVault, showTimeline, showOnline, whoMsg, whoMention, lang, onSaved ->
                                            guestAccount = guestAccount.copy(
                                                displayName = displayName.trim().ifBlank { guestAccount.displayName },
                                                username = username.trim(),
                                                profileType = profileType.name,
                                                university = university.trim(),
                                                specialization = specialization.trim(),
                                                bio = bio.trim(),
                                                city = city.trim(),
                                                country = country.trim(),
                                                spokenLanguages = spokenLanguages,
                                                availabilityStatus = availabilityStatus.name,
                                                skills = skillsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() },
                                                interests = interestsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() },
                                                experience = experience,
                                                education = education,
                                                externalLinks = externalLinks,
                                                photoUrl = photoUrl,
                                                coverUrl = coverUrl,
                                                privacyPublicProfile = pub,
                                                privacyAllowMessages = allowMsg,
                                                showEmailOnProfile = showEmail,
                                                showPublicVault = showPubVault,
                                                showCareerTimeline = showTimeline,
                                                showOnlineStatus = showOnline,
                                                whoCanMessage = whoMsg.name,
                                                whoCanMention = whoMention.name
                                            )
                                            scope.launch {
                                                preferencesManager.setAiConsentGranted(aiConsent)
                                                preferencesManager.setAnalyticsOptIn(analytics)
                                                preferencesManager.setBiometricEnabled(bioLock)
                                                preferencesManager.setLanguage(lang)
                                            }
                                            onSaved()
                                        },
                                        onVerifyVault = { query, cb ->
                                            val clean = query.trim().lowercase()
                                            val found = vaultProjects.firstOrNull {
                                                it.referenceCode.lowercase() == clean ||
                                                    it.effectiveHash.lowercase() == clean ||
                                                    it.latestVersionHash.lowercase() == clean
                                            }
                                            cb(found)
                                        },
                                        onUpdateVaultAccess = { projectId, accessLevel, sharedInsts, onUpdated ->
                                            vaultProjects = vaultProjects.map {
                                                if (it.id == projectId) {
                                                    it.copy(
                                                        accessLevel = accessLevel.name,
                                                        sharedInstitutionIds = sharedInsts.map { inst -> inst.id },
                                                        sharedInstitutionNames = sharedInsts.map { inst -> inst.name }
                                                    )
                                                } else it
                                            }
                                            onUpdated()
                                        },
                                        onSelectVaultForReviewers = { selectedVaultIdForReviewers = it },
                                        onAddApprovedViewer = { vaultId, viewerUid, viewerName, viewerRole, onDone ->
                                            val viewer = ApprovedViewer(
                                                id = viewerUid,
                                                viewerUid = viewerUid,
                                                viewerName = viewerName,
                                                viewerRole = viewerRole,
                                                grantedBy = GUEST_PREVIEW_UID
                                            )
                                            approvedViewersMap = approvedViewersMap + (vaultId to ((approvedViewersMap[vaultId] ?: emptyList()) + viewer))
                                            onDone()
                                        },
                                        onRemoveApprovedViewer = { vaultId, viewerUid, onDone ->
                                            approvedViewersMap = approvedViewersMap + (vaultId to (approvedViewersMap[vaultId] ?: emptyList()).filterNot { it.viewerUid == viewerUid })
                                            onDone()
                                        },
                                        onSubmitVerification = { _, _, _, onDone ->
                                            notifyLocal(strings.guestCloudRequiresSignIn)
                                            onDone()
                                        },
                                        onSubmitSubscriptionUpgrade = { tier, cycle, inst, notes, onDone ->
                                            mySubscriptionRequest = SubscriptionRequest(
                                                id = GUEST_PREVIEW_UID,
                                                userId = GUEST_PREVIEW_UID,
                                                displayName = guestAccount.displayName,
                                                requestedTier = tier.name,
                                                billingCycle = cycle,
                                                institutionName = inst,
                                                notes = notes,
                                                status = "PENDING"
                                            )
                                            notifyLocal(strings.guestCloudRequiresSignIn)
                                            onDone()
                                        },
                                        onSignedOut = onExitGuestPreview,
                                        onNotifySnackbar = ::notifyLocal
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
                        HubMenuDestination.FEED -> navigateToTab(Routes.HOME)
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
                        HubMenuDestination.MESSAGES -> navigateToTab(Routes.MESSAGES)
                        HubMenuDestination.AI_ASSISTANT -> {
                            aiInitialDraft = "$draftTitle\n$draftDescription".trim()
                            showAiSheet = true
                        }
                        HubMenuDestination.VERIFICATION -> navigateToTab(Routes.PROFILE)
                    }
                }
            )
        }
    }

    if (showAiSheet) {
        AiAssistantSheet(
            aiConsentGranted = preferences.aiConsentGranted,
            vaultProjects = vaultProjects,
            initialDraft = aiInitialDraft,
            onConsentChange = { granted -> scope.launch { preferencesManager.setAiConsentGranted(granted) } },
            onApplyToDraft = { title, desc, cat ->
                if (title.isNotBlank()) draftTitle = title
                if (desc.isNotBlank()) draftDescription = desc
                if (!cat.isNullOrBlank()) draftCategory = cat
                navigateToTab(Routes.PUBLISH)
            },
            onDismiss = { showAiSheet = false }
        )
    }
}

private fun sampleGuestPosts(): List<CommunityPost> = listOf(
    CommunityPost(
        id = "preview_post_1",
        authorId = GUEST_PREVIEW_UID,
        authorName = "Amira Benali (Preview)",
        authorRole = ProfileType.RESEARCHER.name,
        authorInstitution = "Abbas Laghrour University, Khenchela",
        title = "نظام استشعار ذكي لري بساتين الأوراس عبر LoRaWAN",
        content = "نموذج أولي منخفض الطاقة لقياس رطوبة التربة وتوفير 38% من مياه السقي الفلاحي في خنشلة.",
        category = "AgriTech",
        hashtags = listOf("#الجزائر", "#خنشلة", "#IoT", "#Decision1275"),
        likesCount = 24L,
        commentsCount = 2L,
        trendingScore = 30L,
        createdAt = Timestamp.now()
    ),
    CommunityPost(
        id = "preview_post_2",
        authorId = "seed_dr_karim",
        authorName = "Dr. Karim Ziani",
        authorRole = ProfileType.RESEARCHER.name,
        authorInstitution = "CDTA Research Center",
        title = "منصة تشخيص الأعطال الصناعية بالذكاء الاصطناعي التنبؤي",
        content = "نبحث عن مطوري Kotlin وخبراء معالجة الإشارات للانضمام لفريق براءة الاختراع 1275.",
        category = "AI & Robotics",
        hashtags = listOf("#AI", "#DeepTech", "#Algeria"),
        likesCount = 19L,
        commentsCount = 1L,
        trendingScore = 22L,
        createdAt = Timestamp.now()
    )
)

private fun sampleGuestComments(): Map<String, List<PostComment>> = mapOf(
    "preview_post_1" to listOf(
        PostComment(
            id = "pc_1",
            postId = "preview_post_1",
            authorId = "seed_dr_karim",
            authorName = "Dr. Karim Ziani",
            text = "عمل ممتاز! نوصي بإيداع المخططات في خزنة الابتكار قبل العرض على الحاضنة.",
            createdAt = Timestamp.now()
        )
    )
)

private fun sampleGuestCollaborations(): List<CollaborationRequest> = listOf(
    CollaborationRequest(
        id = "preview_collab_1",
        ownerId = "seed_dr_karim",
        ownerName = "Dr. Karim Ziani",
        ownerInstitution = "Aures University Incubator",
        projectTitle = "Autonomous Solar Micro-Grid Controller",
        summary = "تشكيل فريق متكامل لمشروع تخرج مؤسسة ناشئة (القرار 1275) في الطاقة الشمسية الذكية.",
        neededRoles = listOf("Embedded Engineer", "Android Developer"),
        neededSkills = listOf("Kotlin", "ESP32", "MQTT"),
        status = "OPEN"
    )
)

private fun sampleGuestInstitutions(): List<Institution> = listOf(
    Institution(
        id = "univ_abbas_laghrour",
        name = "Abbas Laghrour University, Khenchela",
        nameAr = "جامعة عباس لغرور خنشلة",
        nameFr = "Université Abbas Laghrour, Khenchela",
        type = InstitutionType.UNIVERSITY.name,
        city = "Khenchela",
        country = "Algeria",
        description = "القطب الجامعي للبحث العلمي والابتكار ومشاريع القرار الوزاري 1275.",
        announcement = "فتح باب إيداع مشاريع شهادة مؤسسة ناشئة وبراءة اختراع 2026",
        opportunities = listOf("حاضنة الأعمال الجامعية", "دار الذكاء الاصطناعي", "مخبر الأنظمة المدمجة"),
        verified = true
    ),
    Institution(
        id = "inc_aures",
        name = "Aures DeepTech Incubator",
        nameAr = "حاضنة الأوراس للتكنولوجيا العميقة",
        nameFr = "Incubateur Aurès DeepTech",
        type = InstitutionType.INCUBATOR.name,
        city = "Khenchela / Batna",
        country = "Algeria",
        description = "مرافقة المشاريع الناشئة وتمويل النماذج الأولية (MVP) وتسجيل الملكية الصناعية.",
        announcement = "برنامج التسريع الصيفي للشركات الناشئة المبتكرة",
        opportunities = listOf("تمويل أولي", "مرافقة INAPI", "ربط مع المستثمرين"),
        verified = true
    )
)

private fun sampleGuestProfiles(): List<PublicProfile> = listOf(
    PublicProfile(
        id = "seed_dr_karim",
        userId = "seed_dr_karim",
        displayName = "Dr. Karim Ziani",
        profileType = ProfileType.RESEARCHER.name,
        university = "Abbas Laghrour University, Khenchela",
        specialization = "Embedded AI & Robotics",
        skills = listOf("AI", "Firmware", "Decision 1275"),
        verified = true,
        followersCount = 142L
    ),
    PublicProfile(
        id = "seed_inv_sarah",
        userId = "seed_inv_sarah",
        displayName = "Sarah Mansouri",
        profileType = ProfileType.INVESTOR.name,
        university = "Algeria Venture Partner",
        specialization = "Seed & Pre-Seed DeepTech",
        skills = listOf("Venture Capital", "AgriTech", "SaaS"),
        verified = true,
        followersCount = 310L
    )
)

private fun sampleGuestVaultProjects(): List<VaultProject> = listOf(
    VaultProject(
        id = "preview_vault_1",
        ownerUid = GUEST_PREVIEW_UID,
        ownerId = GUEST_PREVIEW_UID,
        ownerName = "Amira Benali (Preview)",
        referenceCode = "INN-DZ-2026-A1B2C3",
        title = "Solar LoRaWAN Cedar Irrigation Node",
        description = "بصمة أولية لنموذج نظام ري ذكي موفر للمياه خاص بمناطق الأوراس.",
        category = "AgriTech",
        accessLevel = AccessLevel.INSTITUTIONAL.name,
        sharedInstitutionNames = listOf("Abbas Laghrour University, Khenchela"),
        contentHashSha256 = "7d865e959b2466918c9863afca942d0fb89d7c9ac0c99bafc3749504ded97730",
        sha256Digest = "7d865e959b2466918c9863afca942d0fb89d7c9ac0c99bafc3749504ded97730",
        disclaimerAccepted = true,
        createdAtServer = Timestamp.now(),
        createdAt = Timestamp.now()
    )
)

private fun sampleGuestConversations(): List<Conversation> = listOf(
    Conversation(
        id = "preview_conv_1",
        title = "Dr. Karim Ziani",
        type = "PRIVATE",
        memberUids = listOf(GUEST_PREVIEW_UID, "seed_dr_karim"),
        memberNames = listOf("Amira Benali (Preview)", "Dr. Karim Ziani"),
        lastMessage = "مرحباً! هل ملف التصميم جاهز للمراجعة في الخزنة؟",
        lastSenderId = "seed_dr_karim",
        updatedAt = Timestamp.now()
    )
)

private fun sampleGuestMessages(): Map<String, List<ChatMessage>> = mapOf(
    "preview_conv_1" to listOf(
        ChatMessage(
            id = "pm_1",
            conversationId = "preview_conv_1",
            memberUids = listOf(GUEST_PREVIEW_UID, "seed_dr_karim"),
            senderId = "seed_dr_karim",
            senderName = "Dr. Karim Ziani",
            text = "مرحباً! هل ملف التصميم جاهز للمراجعة في الخزنة؟ يمكنك بدء مكالمة WebRTC أو إرسال رسالة صوتية.",
            createdAt = Timestamp.now()
        )
    )
)
