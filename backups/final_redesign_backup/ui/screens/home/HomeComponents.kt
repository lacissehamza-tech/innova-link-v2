package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.model.AvailabilityStatus
import com.example.data.model.ProfileType
import com.example.data.model.UserAccount
import com.example.ui.screens.roleLabel
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.InnovaRadius
import com.example.ui.theme.InnovaSpacing
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanLight
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SyncChipStatus
import com.example.ui.theme.SyncStatusChip
import com.example.ui.theme.TurquoiseAccent
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.VerifiedBadge
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletLight

@Composable
fun HomeSmartTopBar(
    user: UserAccount?,
    unreadCount: Int,
    showAiShortcut: Boolean,
    syncChipStatus: SyncChipStatus,
    strings: AppStrings,
    copy: HomeCopy,
    onOpenSearch: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onRetryFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(InnovaSpacing.xs)
    ) {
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
                    size = 38.dp,
                    animatePulse = false,
                    showWordmark = false
                )
                Spacer(modifier = Modifier.width(InnovaSpacing.sm))
                Text(
                    text = buildAnnotatedString {
                        append("INNOVA ")
                        pushStyle(
                            SpanStyle(
                                color = if (isDark) TurquoiseLight else TurquoiseAccent
                            )
                        )
                        append("LINK")
                        pop()
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Unified Search shortcut (48.dp touch target)
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = copy.searchContentDesc,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // INNOVA AI quick pill (>= 48.dp interactive target)
                if (showAiShortcut) {
                    Surface(
                        onClick = onOpenAiAssistant,
                        shape = RoundedCornerShape(InnovaRadius.pill),
                        color = if (isDark) VioletAccent.copy(alpha = 0.24f) else VioletAccent.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            (if (isDark) VioletLight else VioletAccent).copy(alpha = 0.42f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_ai_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = strings.aiTitle,
                                tint = if (isDark) VioletLight else VioletAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "AI",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDark) Color(0xFFEEF5FF) else VioletAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Notifications with live badge
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(
                                    containerColor = TurquoiseAccent,
                                    contentColor = Color(0xFF032320)
                                ) {
                                    Text(
                                        text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = strings.notificationsTitle,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Profile avatar button (48.dp touch target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfileTab)
                        .testTag("home_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (!user?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = user?.photoUrl,
                            contentDescription = copy.profileContentDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(
                                    1.5.dp,
                                    if (isDark) SkyCyanLight else DeepBluePrimary,
                                    CircleShape
                                )
                        )
                    } else {
                        AvatarBadge(
                            initials = user?.displayName?.ifBlank { "IN" } ?: "IN",
                            size = 34.dp
                        )
                    }
                }
            }
        }

        if (syncChipStatus != SyncChipStatus.SYNCED) {
            SyncStatusChip(
                status = syncChipStatus,
                onRetry = onRetryFeed
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeWelcomeHero(
    user: UserAccount?,
    displayFallbackName: String,
    language: AppLanguage,
    strings: AppStrings,
    copy: HomeCopy,
    postsCount: Int,
    vaultCount: Int,
    openOpportunitiesCount: Int,
    institutionsCount: Int,
    onOpenComposer: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenInstitutions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val role = ProfileType.safeValueOf(user?.profileType)
    val roleText = roleLabel(role, strings)
    val availStatus = AvailabilityStatus.safeValueOf(user?.availabilityStatus)
    val availText = remember(availStatus, language) {
        HomePersonalizer.availabilityLabel(availStatus, language)
    }

    val heroShape = RoundedCornerShape(InnovaRadius.xl)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 14.dp else 10.dp,
                shape = heroShape,
                ambientColor = DeepBluePrimary.copy(alpha = 0.28f),
                spotColor = TurquoiseAccent.copy(alpha = 0.22f)
            )
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF071E46),
                        DeepBluePrimary,
                        Color(0xFF0B6FA4),
                        Color(0xFF0D8E84)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.26f),
                        TurquoiseLight.copy(alpha = 0.34f),
                        VioletLight.copy(alpha = 0.26f)
                    )
                ),
                shape = heroShape
            )
            .padding(InnovaSpacing.lg)
            .testTag("home_welcome_hero")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(InnovaSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.homeGreetingPrefix} ${user?.displayName?.ifBlank { displayFallbackName } ?: displayFallbackName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(
                            roleText,
                            user?.university?.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (user?.verificationStatus == "VERIFIED") {
                    VerifiedBadge()
                }
            }

            if (availText.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(InnovaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(InnovaSpacing.xs)
                ) {
                    StatusPill(text = availText, color = Color.White)
                    user?.specialization?.takeIf { it.isNotBlank() }?.let { spec ->
                        StatusPill(text = spec, color = TurquoiseLight)
                    }
                }
            }

            // Live Ecosystem Telemetry Strip (real counts only)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InnovaSpacing.xs)
            ) {
                HeroStatChip(
                    value = postsCount.toString(),
                    label = strings.homeStatPosts,
                    onClick = null,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    value = vaultCount.toString(),
                    label = strings.homeStatVault,
                    onClick = onOpenVault,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    value = openOpportunitiesCount.toString(),
                    label = copy.statOpportunities,
                    onClick = onOpenOpportunities,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    value = institutionsCount.toString(),
                    label = strings.homeStatInstitutions,
                    onClick = onOpenInstitutions,
                    modifier = Modifier.weight(1f)
                )
            }

            // Dual Action CTA Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
            ) {
                Surface(
                    onClick = onOpenComposer,
                    shape = RoundedCornerShape(InnovaRadius.md),
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_hero_publish_cta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = InnovaSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            tint = DeepBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.startPostCta,
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepBluePrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onOpenVault,
                    shape = RoundedCornerShape(InnovaRadius.md),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("protect_innovation_cta")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = InnovaSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = copy.protectIdeaCta,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    value: String,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(InnovaRadius.sm),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class SmartServiceSpec(
    val id: HomeServiceId,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val badgeCount: Int? = null,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun SmartServiceHubGrid(
    userRole: ProfileType,
    strings: AppStrings,
    copy: HomeCopy,
    vaultCount: Int,
    openOpportunitiesCount: Int,
    institutionsCount: Int,
    onOpenGuide: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenInstitutions: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val roleLabelText = roleLabel(userRole, strings)
    val orderedIds = remember(userRole) { HomePersonalizer.orderedServicesFor(userRole) }

    val specsById = mapOf(
        HomeServiceId.GUIDE to SmartServiceSpec(
            id = HomeServiceId.GUIDE,
            title = copy.serviceGuideTitle,
            subtitle = copy.serviceGuideSub,
            icon = Icons.Filled.MenuBook,
            accent = if (isDark) SkyCyanLight else SkyCyan,
            tag = "service_card_guide",
            onClick = onOpenGuide
        ),
        HomeServiceId.VAULT to SmartServiceSpec(
            id = HomeServiceId.VAULT,
            title = copy.serviceVaultTitle,
            subtitle = copy.serviceVaultSub,
            icon = Icons.Filled.Shield,
            accent = if (isDark) Color(0xFF4DA3FF) else DeepBluePrimary,
            badgeCount = vaultCount.takeIf { it > 0 },
            tag = "quick_vault_tile",
            onClick = onOpenVault
        ),
        HomeServiceId.OPPORTUNITIES to SmartServiceSpec(
            id = HomeServiceId.OPPORTUNITIES,
            title = copy.serviceOpportunitiesTitle,
            subtitle = copy.serviceOpportunitiesSub,
            icon = Icons.Filled.Groups,
            accent = if (isDark) TurquoiseLight else TurquoiseAccent,
            badgeCount = openOpportunitiesCount.takeIf { it > 0 },
            tag = "service_card_opportunities",
            onClick = onOpenOpportunities
        ),
        HomeServiceId.INSTITUTIONS to SmartServiceSpec(
            id = HomeServiceId.INSTITUTIONS,
            title = copy.serviceInstitutionsTitle,
            subtitle = copy.serviceInstitutionsSub,
            icon = Icons.Filled.AccountBalance,
            accent = if (isDark) TurquoiseLight else Color(0xFF0D9488),
            badgeCount = institutionsCount.takeIf { it > 0 },
            tag = "quick_campus_tile",
            onClick = onOpenInstitutions
        ),
        HomeServiceId.AI to SmartServiceSpec(
            id = HomeServiceId.AI,
            title = copy.serviceAiTitle,
            subtitle = copy.serviceAiSub,
            icon = Icons.Filled.AutoAwesome,
            accent = if (isDark) VioletLight else VioletAccent,
            tag = "quick_ai_tile",
            onClick = onOpenAiAssistant
        ),
        HomeServiceId.PROJECTS to SmartServiceSpec(
            id = HomeServiceId.PROJECTS,
            title = copy.serviceProjectsTitle,
            subtitle = copy.serviceProjectsSub,
            icon = Icons.Filled.Explore,
            accent = if (isDark) SkyCyanLight else DeepBluePrimary,
            tag = "service_card_projects",
            onClick = onOpenProjects
        )
    )

    val orderedSpecs = orderedIds.mapNotNull { specsById[it] }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = copy.hubTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = copy.hubSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = "${copy.personalizedForRolePrefix} $roleLabelText",
                color = if (isDark) TurquoiseLight else DeepBluePrimary
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 600.dp) 3 else 2
            Column(verticalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)) {
                orderedSpecs.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
                    ) {
                        rowItems.forEach { spec ->
                            SmartServiceTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartServiceTile(
    spec: SmartServiceSpec,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(spec.tag),
        onClick = spec.onClick,
        cornerRadius = InnovaRadius.lg,
        contentPadding = PaddingValues(InnovaSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            NeonIconContainer(
                icon = spec.icon,
                accent = spec.accent,
                contentDescription = spec.title,
                size = 38.dp,
                iconSize = 20.dp
            )
            if (spec.badgeCount != null) {
                Surface(
                    shape = RoundedCornerShape(InnovaRadius.pill),
                    color = spec.accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = spec.badgeCount.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = spec.accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = spec.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = spec.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HomeFeedFilterBar(
    selectedFilter: HomeFeedFilter,
    savedCount: Int,
    strings: AppStrings,
    copy: HomeCopy,
    onSelectFilter: (HomeFeedFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val items = listOf(
        Triple(HomeFeedFilter.ALL, strings.homeFilterAll, null),
        Triple(HomeFeedFilter.FOR_YOU, copy.filterForYou, Icons.Filled.AutoAwesome),
        Triple(HomeFeedFilter.TRENDING, strings.homeFilterTrending, Icons.Filled.Whatshot),
        Triple(HomeFeedFilter.MEDIA, copy.filterMedia, Icons.Filled.PlayArrow),
        Triple(
            HomeFeedFilter.SAVED,
            if (savedCount > 0) "${copy.filterSaved} ($savedCount)" else copy.filterSaved,
            Icons.Filled.Bookmark
        )
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
    ) {
        items(items, key = { it.first.name }) { (filter, label, icon) ->
            val selected = selectedFilter == filter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = { Text(label, maxLines = 1) },
                leadingIcon = if (icon != null) {
                    {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) {
                                if (isDark) TurquoiseLight else DeepBluePrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = if (isDark) {
                        SkyCyanLight.copy(alpha = 0.20f)
                    } else {
                        DeepBluePrimary.copy(alpha = 0.12f)
                    },
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("home_filter_${filter.name.lowercase()}")
            )
        }
    }
}

/**
 * Clean safe-HTTPS video card for video links in community posts.
 * Opens the verified external URL safely via ACTION_VIEW (embedded Media3/ExoPlayer arrives in Phase 6).
 */
@Composable
fun VideoAttachmentCard(
    videoUrl: String,
    label: String,
    actionLabel: String,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val host = remember(videoUrl) { HomePersonalizer.hostLabelOf(videoUrl) }
    val shape = RoundedCornerShape(InnovaRadius.md)
    Surface(
        onClick = { onOpen(videoUrl) },
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(InnovaGradients.CertificateDark)
            .testTag("video_attachment_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(InnovaSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(InnovaSpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(InnovaGradients.Primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = actionLabel,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.ifBlank { actionLabel },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$actionLabel • $host",
                    style = MaterialTheme.typography.labelSmall,
                    color = TurquoiseLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = actionLabel,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
