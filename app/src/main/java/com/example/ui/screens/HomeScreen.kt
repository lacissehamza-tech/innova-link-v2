package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.ui.components.ContentReportDialog
import com.example.ui.components.contentReportCopyFor
import com.example.ui.screens.home.HomeFeedFilter
import com.example.ui.screens.home.HomeFeedFilterBar
import com.example.ui.screens.home.HomePersonalizer
import com.example.ui.screens.home.HomeSmartTopBar
import com.example.ui.screens.home.HomeWelcomeHero
import com.example.ui.screens.home.InnovaGuideSheet
import com.example.ui.screens.home.SmartServiceHubGrid
import com.example.ui.screens.home.VideoAttachmentCard
import com.example.ui.screens.home.homeCopyFor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.security.HashUtils
import com.example.data.local.NotificationEntity
import com.example.data.model.CommunityPost
import com.example.data.model.PostComment
import com.example.data.model.ProfileType
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import androidx.compose.foundation.lazy.LazyRow
import com.example.core.config.LocalRemoteUiConfig
import com.example.core.config.RemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.FeedPostSkeleton
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.InnovaRadius
import com.example.ui.theme.InnovaSpacing
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MultiImageGrid
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.OfflineStatusBanner
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SyncChipStatus
import com.example.ui.theme.SyncStatusChip
import com.example.ui.theme.TurquoiseAccent
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.VerifiedBadge
import com.example.ui.theme.parsePostImageUrls
import androidx.compose.material3.minimumInteractiveComponentSize

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    currentUserId: String,
    userAccountState: UiState<UserAccount?>,
    postsState: UiState<List<CommunityPost>>,
    commentsState: UiState<List<PostComment>>,
    notifications: List<NotificationEntity>,
    vaultCount: Int = 0,
    institutionsCount: Int = 0,
    openCollaborationsCount: Int = 0,
    isOnline: Boolean = true,
    savedPostIds: Set<String> = emptySet(),
    blockedUids: Set<String> = emptySet(),
    mutedUids: Set<String> = emptySet(),
    postsLimit: Long = 20L,
    onLoadMorePosts: () -> Unit = {},
    onOpenVault: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenCampus: () -> Unit,
    onOpenCampusWithQuery: (String) -> Unit = { onOpenCampus() },
    onOpenSearch: () -> Unit = onOpenCampus,
    onOpenProfileTab: (() -> Unit)? = null,
    onOpenOpportunities: () -> Unit = onOpenCampus,
    onOpenProjects: () -> Unit = onOpenCampus,
    onOpenComposer: () -> Unit = onOpenVault,
    onOpenProfile: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = {},
    onNotificationClick: (NotificationEntity) -> Unit = {},
    onToggleLike: (CommunityPost) -> Unit,
    onToggleSavePost: (CommunityPost) -> Unit = {},
    onSelectPostForComments: (String?) -> Unit,
    onAddComment: (postId: String, text: String, postAuthorId: String, postTitle: String, onDone: () -> Unit) -> Unit,
    onUpdatePost: (postId: String, title: String, content: String, category: String, hashtagsRaw: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onDeletePost: (postId: String, onDone: () -> Unit) -> Unit = { _, _ -> },
    onReportPost: (post: CommunityPost, reason: ReportReason, details: String) -> Unit = { _, _, _ -> },
    onMarkNotificationsRead: () -> Unit,
    onSeedEcosystem: () -> Unit,
    onRetryFeed: () -> Unit = {},
    syncChipStatus: SyncChipStatus = SyncChipStatus.SYNCED,
    onNotifySnackbar: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val remoteConfig = LocalRemoteUiConfig.current
    val extStrings = remember(currentLanguage) { profileExtendedStringsFor(currentLanguage) }
    val copy = remember(currentLanguage) { homeCopyFor(currentLanguage) }
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    var selectedFilter by remember { mutableStateOf(HomeFeedFilter.ALL) }
    var activePostForComments by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToEdit by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToDelete by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToReport by remember { mutableStateOf<CommunityPost?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onNotifySnackbar(strings.permissionNotificationsGranted)
    }

    val user = (userAccountState as? UiState.Success)?.data
    val userRole = ProfileType.safeValueOf(user?.profileType)
    val unreadCount = notifications.count { !it.readFlag }
    val postsCount = (postsState as? UiState.Success)?.data?.size ?: 0

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("home_feed_list"),
            contentPadding = PaddingValues(horizontal = InnovaSpacing.screenHorizontal, vertical = InnovaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(InnovaSpacing.md)
        ) {
            // 1. Smart Top Bar (Logo, Unified Search, AI, Notifications, Profile)
            item(key = "smart_top_bar") {
                HomeSmartTopBar(
                    user = user,
                    unreadCount = unreadCount,
                    showAiShortcut = remoteConfig.showAiShortcut,
                    syncChipStatus = syncChipStatus,
                    strings = strings,
                    copy = copy,
                    onOpenSearch = onOpenSearch,
                    onOpenAiAssistant = onOpenAiAssistant,
                    onOpenNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        showNotificationsSheet = true
                        onMarkNotificationsRead()
                    },
                    onOpenProfileTab = {
                        if (onOpenProfileTab != null) onOpenProfileTab()
                        else if (currentUserId.isNotBlank()) onOpenProfile(currentUserId)
                    },
                    onRetryFeed = onRetryFeed
                )
            }

            // 2. Interactive Personalized Welcome Hero + Live Ecosystem Telemetry
            item(key = "welcome_hero") {
                HomeWelcomeHero(
                    user = user,
                    displayFallbackName = extStrings.defaultInnovatorName,
                    language = currentLanguage,
                    strings = strings,
                    copy = copy,
                    postsCount = postsCount,
                    vaultCount = vaultCount,
                    openOpportunitiesCount = openCollaborationsCount,
                    institutionsCount = institutionsCount,
                    onOpenComposer = onOpenComposer,
                    onOpenVault = onOpenVault,
                    onOpenOpportunities = onOpenOpportunities,
                    onOpenInstitutions = onOpenCampus
                )
            }

            // 3. 6 Role-Ordered Smart Service Cards
            item(key = "smart_service_hub") {
                SmartServiceHubGrid(
                    userRole = userRole,
                    strings = strings,
                    copy = copy,
                    vaultCount = vaultCount,
                    openOpportunitiesCount = openCollaborationsCount,
                    institutionsCount = institutionsCount,
                    onOpenGuide = { showGuideSheet = true },
                    onOpenVault = onOpenVault,
                    onOpenOpportunities = onOpenOpportunities,
                    onOpenInstitutions = onOpenCampus,
                    onOpenAiAssistant = onOpenAiAssistant,
                    onOpenProjects = onOpenProjects
                )
            }

            // 4. Compact Quick Composer Entry
            item(key = "quick_composer") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quick_composer"),
                    cornerRadius = InnovaRadius.lg,
                    contentPadding = PaddingValues(InnovaSpacing.md)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!user?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = user?.photoUrl,
                                contentDescription = user?.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            AvatarBadge(
                                initials = user?.displayName?.ifBlank { "IN" } ?: "IN",
                                size = 38.dp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onOpenComposer)
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = remoteConfig.composerHintFor(currentLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) com.example.ui.theme.GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        if (isDark) com.example.ui.theme.GlassWhite.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    )
                            )
                        }
                    }
                }
            }

            // 5. Feed Section Title & Role/Interest Filter Chips
            item(key = "feed_header") {
                Column(verticalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)) {
                    Text(
                        text = strings.homeFeedTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    HomeFeedFilterBar(
                        selectedFilter = selectedFilter,
                        savedCount = savedPostIds.size,
                        strings = strings,
                        copy = copy,
                        onSelectFilter = { selectedFilter = it }
                    )
                }
            }

            // 6. Explicit 5-State Feed Rendering (Loading / Offline / Error / Empty / Success)
            if (!isOnline && postsState is UiState.Success && postsState.data.isNotEmpty()) {
                item(key = "offline_notice_inline") {
                    OfflineStatusBanner(onRetry = onRetryFeed)
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    items(3) {
                        FeedPostSkeleton()
                    }
                }
                is UiState.Error -> {
                    item(key = "feed_error_state") {
                        ErrorStateBanner(
                            message = postsState.message,
                            onRetry = onRetryFeed
                        )
                    }
                }
                is UiState.Success -> {
                    val list = HomePersonalizer.filterAndSortPosts(
                        posts = postsState.data,
                        filter = selectedFilter,
                        user = user,
                        savedPostIds = savedPostIds,
                        blockedUids = blockedUids,
                        mutedUids = mutedUids
                    )
                    if (list.isEmpty()) {
                        item(key = "feed_empty_state") {
                            when (selectedFilter) {
                                HomeFeedFilter.SAVED -> EmptyStatePanel(
                                    title = copy.emptySavedTitle,
                                    body = copy.emptySavedBody,
                                    actionText = copy.showAllAction,
                                    onAction = { selectedFilter = HomeFeedFilter.ALL }
                                )
                                HomeFeedFilter.MEDIA -> EmptyStatePanel(
                                    title = copy.emptyMediaTitle,
                                    body = copy.emptyMediaBody,
                                    actionText = copy.showAllAction,
                                    onAction = { selectedFilter = HomeFeedFilter.ALL }
                                )
                                else -> EmptyStatePanel(
                                    title = strings.homeEmptyFeedTitle,
                                    body = strings.homeEmptyFeedBody,
                                    actionText = strings.seedDemoEcosystem,
                                    onAction = onSeedEcosystem
                                )
                            }
                        }
                    } else {
                        items(list, key = { it.id }) { post ->
                            CommunityPostCard(
                                post = post,
                                currentUserId = currentUserId,
                                isSaved = post.id in savedPostIds,
                                onToggleSave = { onToggleSavePost(post) },
                                onAuthorClick = { onOpenProfile(post.authorId) },
                                onHashtagClick = onOpenHashtag,
                                onToggleLike = { onToggleLike(post) },
                                onOpenComments = {
                                    activePostForComments = post
                                    onSelectPostForComments(post.id)
                                },
                                onShare = {
                                    HashUtils.shareText(
                                        context,
                                        post.title,
                                        "${post.title}\n\n${post.content}\n\n— ${post.authorName} (${post.authorInstitution}) via INNOVA LINK"
                                    )
                                },
                                onEdit = if (post.authorId == currentUserId) {
                                    { activePostToEdit = post }
                                } else null,
                                onDelete = if (post.authorId == currentUserId) {
                                    { activePostToDelete = post }
                                } else null,
                                onReport = if (post.authorId != currentUserId && post.authorId.isNotBlank()) {
                                    { activePostToReport = post }
                                } else null
                            )
                        }
                        if (postsState.data.size >= postsLimit && selectedFilter == HomeFeedFilter.ALL) {
                            item(key = "load_more_posts") {
                                TextButton(
                                    onClick = onLoadMorePosts,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        extStrings.loadMoreButton,
                                        color = if (isDark) com.example.ui.theme.NeonCyan else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Interactive INNOVA GUIDE Sheet
    if (showGuideSheet) {
        InnovaGuideSheet(
            onDismiss = { showGuideSheet = false },
            onOpenVault = onOpenVault,
            onOpenAiAssistant = onOpenAiAssistant,
            onOpenOpportunities = onOpenOpportunities,
            onOpenInstitutions = onOpenCampus,
            onOpenComposer = onOpenComposer,
            onOpenInstitutionsWithQuery = onOpenCampusWithQuery
        )
    }

    // Comments Bottom Sheet
    if (activePostForComments != null) {
        PostCommentsBottomSheet(
            post = activePostForComments!!,
            commentsState = commentsState,
            onDismiss = {
                activePostForComments = null
                onSelectPostForComments(null)
            },
            onAddComment = onAddComment
        )
    }

    // Edit Post Bottom Sheet
    if (activePostToEdit != null) {
        EditPostBottomSheet(
            post = activePostToEdit!!,
            onSave = { title, content, category, hashtagsRaw ->
                onUpdatePost(activePostToEdit!!.id, title, content, category, hashtagsRaw) {
                    activePostToEdit = null
                    onNotifySnackbar(strings.successSaved)
                }
            },
            onDismiss = { activePostToEdit = null }
        )
    }

    // Delete Post Confirmation Dialog
    if (activePostToDelete != null) {
        DeletePostConfirmDialog(
            onConfirm = {
                onDeletePost(activePostToDelete!!.id) {
                    activePostToDelete = null
                    onNotifySnackbar(strings.successSaved)
                }
            },
            onDismiss = { activePostToDelete = null }
        )
    }

    // Report Post Dialog
    val postToReport = activePostToReport
    if (postToReport != null) {
        ContentReportDialog(
            targetType = ReportTargetType.POST,
            onDismiss = { activePostToReport = null },
            onSubmit = { reason, details ->
                onReportPost(postToReport, reason, details)
                activePostToReport = null
            }
        )
    }

    // In-App Notifications Center Bottom Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.notificationsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = onMarkNotificationsRead) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.notificationsMarkAllRead)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(text = strings.notificationsFcmActiveBadge, color = CyanAccent)
                Spacer(modifier = Modifier.height(12.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = strings.notificationsEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications.take(25), key = { it.id }) { note ->
                            val icon = when (note.type.uppercase()) {
                                "VAULT" -> Icons.Filled.Shield
                                "CALL" -> Icons.Filled.Call
                                "MESSAGE" -> Icons.Filled.ChatBubble
                                else -> Icons.Filled.Notifications
                            }
                            val accent = when (note.type.uppercase()) {
                                "VAULT" -> ElectricBlue
                                "CALL" -> DeepViolet
                                "MESSAGE" -> CyanAccent
                                else -> MaterialTheme.colorScheme.primary
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    showNotificationsSheet = false
                                    onNotificationClick(note)
                                },
                                elevatedGlow = !note.readFlag,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NeonIconContainer(icon = icon, accent = accent, contentDescription = note.type)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(note.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                                .format(Date(note.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCommentsBottomSheet(
    post: CommunityPost,
    commentsState: UiState<List<PostComment>>,
    onDismiss: () -> Unit,
    onAddComment: (postId: String, text: String, postAuthorId: String, postTitle: String, onDone: () -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var commentInput by remember(post.id) { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            when (commentsState) {
                is UiState.Loading -> LoadingStatePanel()
                is UiState.Error -> ErrorStateBanner(message = commentsState.message)
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Text(
                            text = strings.homeAddCommentHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        commentsState.data.forEach { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AvatarBadge(initials = c.authorName, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = c.authorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = c.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = commentInput,
                    onValueChange = { commentInput = it },
                    placeholder = { Text(strings.homeAddCommentHint) },
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        if (commentInput.isNotBlank()) {
                            onAddComment(post.id, commentInput, post.authorId, post.title) {
                                commentInput = ""
                            }
                        }
                    }
                ) {
                    Text(strings.homeSendComment, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DashboardStatTile(
    value: String,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = 20.dp,
        elevatedGlow = true,
        contentPadding = PaddingValues(12.dp)
    ) {
        NeonIconContainer(
            icon = icon,
            accent = accent,
            contentDescription = title,
            size = 38.dp,
            iconSize = 20.dp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPostBottomSheet(
    post: CommunityPost,
    onSave: (title: String, content: String, category: String, hashtagsRaw: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember(post.id) { mutableStateOf(post.title) }
    var content by remember(post.id) { mutableStateOf(post.content) }
    var category by remember(post.id) { mutableStateOf(post.category) }
    var hashtagsRaw by remember(post.id) { mutableStateOf(post.hashtags.joinToString(" ")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                strings.postEditSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            TextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.publishFieldTitle) },
                singleLine = true,
                colors = com.example.ui.theme.innovaFloatingFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = content,
                onValueChange = { content = it },
                label = { Text(strings.publishFieldDescription) },
                minLines = 3,
                colors = com.example.ui.theme.innovaFloatingFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(strings.publishFieldCategory) },
                singleLine = true,
                colors = com.example.ui.theme.innovaFloatingFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = hashtagsRaw,
                onValueChange = { hashtagsRaw = it },
                label = { Text(strings.publishFieldHashtags) },
                singleLine = true,
                colors = com.example.ui.theme.innovaFloatingFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(strings.cancelText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { onSave(title, content, category, hashtagsRaw) },
                    enabled = title.trim().length >= 2 && content.trim().length >= 2,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.profileSave)
                }
            }
        }
    }
}

@Composable
fun DeletePostConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.postDeleteConfirmTitle, fontWeight = FontWeight.Bold) },
        text = { Text(strings.postDeleteConfirmBody) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RoseError)
            ) {
                Text(strings.postDeleteAction, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelText)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityPostCard(
    post: CommunityPost,
    currentUserId: String,
    isSaved: Boolean = false,
    onToggleSave: (() -> Unit)? = null,
    onAuthorClick: (() -> Unit)? = null,
    onHashtagClick: ((String) -> Unit)? = null,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val activeLang = LocalAppLanguage.current
    val copy = remember(activeLang) { homeCopyFor(activeLang) }
    val isDark = LocalIsDarkTheme.current
    val liked = currentUserId in post.likedByUids
    val roleText = roleLabel(ProfileType.safeValueOf(post.authorRole), strings)
    val likeScale by animateFloatAsState(
        targetValue = if (liked) 1.24f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_pop"
    )
    val dateLabel = remember(post.createdAt) {
        post.createdAt?.toDate()?.let { d ->
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(d)
        }.orEmpty()
    }
    val actionAccent = if (isDark) TurquoiseLight else DeepBluePrimary

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
        cornerRadius = InnovaRadius.xl,
        elevatedGlow = post.trendingScore >= 10,
        contentPadding = PaddingValues(InnovaSpacing.lg)
    ) {
        // Subtle Phase 3 gradient accent bar at top of project card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.32f)
                .height(3.dp)
                .clip(RoundedCornerShape(InnovaRadius.pill))
                .background(InnovaGradients.PrimaryVivid)
        )
        Spacer(modifier = Modifier.height(InnovaSpacing.md))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = if (onAuthorClick != null && post.authorId.isNotBlank()) {
                Modifier.clickable(onClick = onAuthorClick)
            } else Modifier
        ) {
            AvatarBadge(initials = post.authorName, size = 44.dp)
            Spacer(modifier = Modifier.width(InnovaSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        roleText,
                        post.authorInstitution.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_post_${post.id}")) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.postEditAction, tint = actionAccent, modifier = Modifier.size(18.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_post_${post.id}")) {
                    Icon(Icons.Filled.Delete, contentDescription = strings.postDeleteAction, tint = RoseError, modifier = Modifier.size(18.dp))
                }
            }
            if (onReport != null) {
                val localizedReportLabel = remember(activeLang) { contentReportCopyFor(activeLang).actionLabel }
                IconButton(onClick = onReport, modifier = Modifier.testTag("report_post_${post.id}")) {
                    Icon(
                        Icons.Filled.Flag,
                        contentDescription = localizedReportLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (post.category.isNotBlank()) {
            Spacer(modifier = Modifier.height(InnovaSpacing.sm))
            StatusPill(text = post.category, color = actionAccent)
        }

        Spacer(modifier = Modifier.height(InnovaSpacing.md))
        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = post.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
        )

        val context = LocalContext.current
        val allMediaUrls = remember(post.imageUrl) { parsePostImageUrls(post.imageUrl) }
        val videoUrls = remember(post.imageUrl) { HomePersonalizer.extractSafeVideoUrls(post.imageUrl) }
        val imageUrls = remember(allMediaUrls, videoUrls) { allMediaUrls.filterNot { it in videoUrls } }

        if (videoUrls.isNotEmpty()) {
            Spacer(modifier = Modifier.height(InnovaSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(InnovaSpacing.xs)) {
                videoUrls.forEach { vUrl ->
                    VideoAttachmentCard(
                        videoUrl = vUrl,
                        label = post.imageLabel.ifBlank { post.title },
                        actionLabel = copy.videoOpenLabel,
                        onOpen = { safeUrl ->
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                    )
                }
            }
        }

        if (imageUrls.isNotEmpty() && !post.imageLabel.endsWith(".pdf", ignoreCase = true)) {
            Spacer(modifier = Modifier.height(InnovaSpacing.sm))
            MultiImageGrid(
                imageUrls = imageUrls,
                contentDescriptionBase = post.imageLabel.ifBlank { post.title },
                onImageClick = { safeUrl ->
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                    } catch (_: ActivityNotFoundException) {
                    }
                }
            )
        } else if (videoUrls.isEmpty() && (post.imageLabel.isNotBlank() || post.imageUrl.isNotBlank())) {
            Spacer(modifier = Modifier.height(InnovaSpacing.sm))
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        if (RemoteUiConfig.isSafeHttpsUrl(post.imageUrl)) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(post.imageUrl)))
                            } catch (_: ActivityNotFoundException) {
                            }
                        }
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (post.imageUrl.isNotBlank()) Icons.Filled.OpenInNew else Icons.Filled.AttachFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = post.imageLabel.ifBlank { strings.openAttachmentText },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (post.hashtags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(InnovaSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                post.hashtags.forEach { tag ->
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = (if (onHashtagClick != null) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onHashtagClick(tag) }
                        } else Modifier).padding(vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleLike)
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("like_post_${post.id}")
            ) {
                Icon(
                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = strings.homeLike,
                    tint = if (liked) com.example.ui.theme.LuminousOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = likeScale
                            scaleY = likeScale
                        }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${post.likesCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (liked) FontWeight.Bold else FontWeight.Medium,
                    color = if (liked) com.example.ui.theme.LuminousOrange else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("comment_post_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = strings.homeComment,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${post.commentsCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onToggleSave != null) {
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_post_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) copy.savedAction else copy.saveAction,
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onShare)
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("share_post_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = strings.homeShare,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.homeShare,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
