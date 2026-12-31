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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.ui.components.ContentReportDialog
import com.example.ui.components.contentReportCopyFor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.FeedPostSkeleton
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MultiImageGrid
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SyncChipStatus
import com.example.ui.theme.SyncStatusChip
import com.example.ui.theme.VerifiedBadge
import com.example.ui.theme.parsePostImageUrls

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
    blockedUids: Set<String> = emptySet(),
    mutedUids: Set<String> = emptySet(),
    postsLimit: Long = 20L,
    onLoadMorePosts: () -> Unit = {},
    onOpenVault: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenCampus: () -> Unit,
    onOpenComposer: () -> Unit = onOpenVault,
    onOpenProfile: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = {},
    onNotificationClick: (NotificationEntity) -> Unit = {},
    onToggleLike: (CommunityPost) -> Unit,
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
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    var trendingOnly by remember { mutableStateOf(false) }
    var activePostForComments by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToEdit by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToDelete by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToReport by remember { mutableStateOf<CommunityPost?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onNotifySnackbar(strings.permissionNotificationsGranted)
    }

    val user = (userAccountState as? UiState.Success)?.data
    val unreadCount = notifications.count { !it.readFlag }
    val postsCount = (postsState as? UiState.Success)?.data?.size ?: 0

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand & Telemetry Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        InnovaLogoMark(
                            size = 40.dp,
                            animatePulse = false,
                            showWordmark = false
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = androidx.compose.ui.text.buildAnnotatedString {
                                        append("INNOVA ")
                                        pushStyle(
                                            androidx.compose.ui.text.SpanStyle(
                                                color = if (isDark) {
                                                    com.example.ui.theme.EmeraldBrandLight
                                                } else {
                                                    com.example.ui.theme.EmeraldBrand
                                                }
                                            )
                                        )
                                        append("LINK")
                                        pop()
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (user?.verificationStatus == "VERIFIED") {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    VerifiedBadge()
                                }
                            }
                            Text(
                                text = "${strings.homeGreetingPrefix} ${user?.displayName ?: extStrings.defaultInnovatorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (syncChipStatus != SyncChipStatus.SYNCED) {
                            SyncStatusChip(
                                status = syncChipStatus,
                                onRetry = onRetryFeed
                            )
                        }
                        if (remoteConfig.showAiShortcut) {
                            Surface(
                                onClick = onOpenAiAssistant,
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.testTag("home_ai_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = strings.aiTitle,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "AI",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            IconButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    showNotificationsSheet = true
                                    onMarkNotificationsRead()
                                },
                                modifier = Modifier.testTag("home_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(containerColor = CyanAccent, contentColor = Color(0xFF002429)) {
                                                Text(unreadCount.toString(), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = strings.notificationsTitle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Facebook-style Quick Composer Card
            item(key = "quick_composer") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quick_composer"),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(12.dp)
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
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            AvatarBadge(
                                initials = user?.displayName?.ifBlank { "IN" } ?: "IN",
                                size = 40.dp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            onClick = onOpenComposer,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = remoteConfig.composerHintFor(currentLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = onOpenComposer) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.AR -> "منشور"
                                    AppLanguage.FR -> "Publier"
                                    AppLanguage.EN -> "Post"
                                }
                            )
                        }
                        TextButton(onClick = onOpenVault) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.AR -> "حماية"
                                    AppLanguage.FR -> "Protéger"
                                    AppLanguage.EN -> "Protect"
                                }
                            )
                        }
                        TextButton(onClick = onOpenCampus) {
                            Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when (currentLanguage) {
                                    AppLanguage.AR -> "الجامعات"
                                    AppLanguage.FR -> "Campus"
                                    AppLanguage.EN -> "Campus"
                                }
                            )
                        }
                    }
                }
            }

            // Horizontal Innovation Stories Rail
            if (remoteConfig.showStoriesRail) {
                item(key = "stories_rail") {
                    val storyItems = listOf(
                        Triple(
                            when (currentLanguage) {
                                AppLanguage.AR -> "ابتكاري"
                                AppLanguage.FR -> "Protéger"
                                AppLanguage.EN -> "My Vault"
                            },
                            Icons.Filled.Shield,
                            onOpenVault
                        ),
                        Triple(
                            when (currentLanguage) {
                                AppLanguage.AR -> "الجامعات"
                                AppLanguage.FR -> "Universités"
                                AppLanguage.EN -> "Campus"
                            },
                            Icons.Filled.AccountBalance,
                            onOpenCampus
                        ),
                        Triple(
                            when (currentLanguage) {
                                AppLanguage.AR -> "الذكاء"
                                AppLanguage.FR -> "IA Lab"
                                AppLanguage.EN -> "AI Lab"
                            },
                            Icons.Filled.AutoAwesome,
                            onOpenAiAssistant
                        ),
                        Triple(
                            when (currentLanguage) {
                                AppLanguage.AR -> "مشاريع"
                                AppLanguage.FR -> "Projets"
                                AppLanguage.EN -> "Projects"
                            },
                            Icons.Filled.RocketLaunch,
                            onOpenComposer
                        )
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(storyItems) { (title, icon, action) ->
                            GlassCard(
                                onClick = action,
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier.width(104.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Hero Innovation Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = ElectricBlue.copy(alpha = 0.32f),
                            spotColor = CyanAccent.copy(alpha = 0.28f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = 1.dp,
                            brush = if (isDark) InnovaGradients.GlassBorderDark else InnovaGradients.GlassBorderLight,
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable(onClick = onOpenVault)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_innovation),
                        contentDescription = strings.homeHeroTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF050814).copy(alpha = 0.92f),
                                        Color(0xFF0C1838).copy(alpha = 0.78f),
                                        Color(0xFF14113A).copy(alpha = 0.56f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopStart),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (remoteConfig.showVaultBadge) {
                                StatusPill(
                                    text = remoteConfig.heroBadgeFor(currentLanguage),
                                    color = Color.White
                                )
                            }
                        }

                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            Text(
                                text = strings.homeHeroTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.homeHeroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Prominent "Protect My Innovation" Quick CTA Banner
            item {
                Surface(
                    onClick = onOpenVault,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, CyanAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = ElectricBlue.copy(alpha = 0.35f),
                            spotColor = CyanAccent.copy(alpha = 0.35f)
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .background(InnovaGradients.PrimaryVivid)
                        .testTag("protect_innovation_cta")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = strings.protectInnovationButton,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.protectInnovationButton,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.protectInnovationSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            }

            // Live Ecosystem Dashboard Telemetry Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatTile(
                        value = postsCount.toString(),
                        label = strings.homeStatPosts,
                        icon = Icons.Filled.RocketLaunch,
                        accent = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatTile(
                        value = vaultCount.toString(),
                        label = strings.homeStatVault,
                        icon = Icons.Filled.Shield,
                        accent = DeepViolet,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatTile(
                        value = institutionsCount.toString(),
                        label = strings.homeStatInstitutions,
                        icon = Icons.Filled.AccountBalance,
                        accent = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3 Quick Ecosystem Shortcuts (3D Glass Tiles)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = strings.homeQuickVault,
                        subtitle = strings.homeQuickVaultSub,
                        icon = Icons.Filled.Security,
                        accent = ElectricBlue,
                        onClick = onOpenVault,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_vault_tile")
                    )
                    QuickActionTile(
                        title = strings.homeQuickAi,
                        subtitle = strings.homeQuickAiSub,
                        icon = Icons.Filled.AutoAwesome,
                        accent = DeepViolet,
                        onClick = onOpenAiAssistant,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_ai_tile")
                    )
                    QuickActionTile(
                        title = strings.homeQuickCampus,
                        subtitle = strings.homeQuickCampusSub,
                        icon = Icons.Filled.School,
                        accent = CyanAccent,
                        onClick = onOpenCampus,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_campus_tile")
                    )
                }
            }

            // Feed Title & Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.homeFeedTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !trendingOnly,
                            onClick = { trendingOnly = false },
                            label = { Text(strings.homeFilterAll) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.20f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        FilterChip(
                            selected = trendingOnly,
                            onClick = { trendingOnly = true },
                            label = { Text(strings.homeFilterTrending) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Whatshot,
                                    contentDescription = null,
                                    tint = if (trendingOnly) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepViolet.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    items(3) {
                        FeedPostSkeleton()
                    }
                }
                is UiState.Error -> {
                    item {
                        SyncStatusChip(
                            status = SyncChipStatus.OFFLINE_CACHE,
                            customLabel = postsState.message,
                            onRetry = onRetryFeed,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is UiState.Success -> {
                    val visiblePosts = postsState.data.filter {
                        it.authorId !in blockedUids && it.authorId !in mutedUids
                    }
                    val list = if (trendingOnly) {
                        visiblePosts.sortedByDescending { it.trendingScore }
                    } else {
                        visiblePosts
                    }
                    if (list.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = strings.homeEmptyFeedTitle,
                                body = strings.homeEmptyFeedBody,
                                actionText = strings.seedDemoEcosystem,
                                onAction = onSeedEcosystem
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { post ->
                            CommunityPostCard(
                                post = post,
                                currentUserId = currentUserId,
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
                        if (postsState.data.size >= postsLimit) {
                            item {
                                OutlinedButton(
                                    onClick = onLoadMorePosts,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(extStrings.loadMoreButton)
                                }
                            }
                        }
                    }
                }
            }
        }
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

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentInput,
                    onValueChange = { commentInput = it },
                    placeholder = { Text(strings.homeAddCommentHint) },
                    shape = RoundedCornerShape(16.dp),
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(strings.postEditSheetTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.publishFieldTitle) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text(strings.publishFieldDescription) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(strings.publishFieldCategory) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = hashtagsRaw,
                onValueChange = { hashtagsRaw = it },
                label = { Text(strings.publishFieldHashtags) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(strings.cancelText)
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
    val liked = currentUserId in post.likedByUids
    val roleText = roleLabel(ProfileType.safeValueOf(post.authorRole), strings)
    val likeScale by animateFloatAsState(
        targetValue = if (liked) 1.24f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_pop"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        elevatedGlow = post.trendingScore >= 10,
        contentPadding = PaddingValues(18.dp)
    ) {
        // Subtle gradient accent line at top of project card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.32f)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(InnovaGradients.PrimaryVivid)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = if (onAuthorClick != null && post.authorId.isNotBlank()) Modifier.clickable(onClick = onAuthorClick) else Modifier
        ) {
            AvatarBadge(initials = post.authorName, size = 46.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.authorName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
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
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_post_${post.id}")) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.postEditAction, tint = CyanAccent, modifier = Modifier.size(18.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_post_${post.id}")) {
                    Icon(Icons.Filled.Delete, contentDescription = strings.postDeleteAction, tint = RoseError, modifier = Modifier.size(18.dp))
                }
            }
            if (onReport != null) {
                val activeLang = LocalAppLanguage.current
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
            StatusPill(text = post.category, color = ElectricBlue)
        }

        Spacer(modifier = Modifier.height(14.dp))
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
        val mediaUrls = remember(post.imageUrl) { parsePostImageUrls(post.imageUrl) }
        if (mediaUrls.isNotEmpty() && !post.imageLabel.endsWith(".pdf", ignoreCase = true)) {
            Spacer(modifier = Modifier.height(10.dp))
            MultiImageGrid(
                imageUrls = mediaUrls,
                contentDescriptionBase = post.imageLabel.ifBlank { post.title },
                onImageClick = { safeUrl ->
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                    } catch (_: ActivityNotFoundException) {
                    }
                }
            )
        } else if (post.imageLabel.isNotBlank() || post.imageUrl.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = {
                    if (post.imageUrl.isNotBlank()) {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(post.imageUrl)))
                        } catch (_: ActivityNotFoundException) {
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = ElectricBlue.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (post.imageUrl.isNotBlank()) Icons.Filled.OpenInNew else Icons.Filled.AttachFile,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = post.imageLabel.ifBlank { strings.openAttachmentText },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (post.hashtags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                post.hashtags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CyanAccent.copy(alpha = 0.10f),
                        modifier = if (onHashtagClick != null) Modifier.clickable { onHashtagClick(tag) } else Modifier
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onToggleLike,
                shape = RoundedCornerShape(12.dp),
                color = if (liked) RoseError.copy(alpha = 0.14f) else Color.Transparent
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = strings.homeLike,
                        tint = if (liked) RoseError else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = if (liked) RoseError else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = onOpenComments,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
            }

            Surface(
                onClick = onShare,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = strings.homeShare,
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.homeShare,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
