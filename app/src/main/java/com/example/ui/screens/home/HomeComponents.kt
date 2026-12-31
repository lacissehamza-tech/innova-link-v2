package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.model.AvailabilityStatus
import com.example.data.model.ProfileType
import com.example.data.model.UserAccount
import com.example.ui.screens.roleLabel
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.ElectricBluePrimary
import com.example.ui.theme.GlassWhite
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.InnovaSpacing
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LuminousOrange
import com.example.ui.theme.LuminousOrangeSoft
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.SpaceBlack
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SyncChipStatus
import com.example.ui.theme.SyncStatusChip
import com.example.ui.theme.VerifiedBadge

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
                Spacer(modifier = Modifier.width(6.dp))
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                val primaryColor = MaterialTheme.colorScheme.primary
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = onSurfaceColor, fontWeight = FontWeight.ExtraBold)) {
                            append("INNOVA ")
                        }
                        withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.ExtraBold)) {
                            append("LINK")
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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

                // Borderless floating AI shortcut link
                if (showAiShortcut) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenAiAssistant)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("home_ai_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = strings.aiTitle,
                            tint = SubtleViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "AI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(
                                    containerColor = LuminousOrange,
                                    contentColor = if (LocalIsDarkTheme.current) SpaceBlack else Color.White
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
    val role = ProfileType.safeValueOf(user?.profileType)
    val roleText = roleLabel(role, strings)
    val availStatus = AvailabilityStatus.safeValueOf(user?.availabilityStatus)
    val availText = remember(availStatus, language) {
        HomePersonalizer.availabilityLabel(availStatus, language)
    }

    // Pure floating typographic hero — ZERO card, ZERO box, ZERO border, ZERO shadow!
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("home_welcome_hero"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val isDark = LocalIsDarkTheme.current
        val heroTextPrimary = if (isDark) GlassWhite else MaterialTheme.colorScheme.onSurface
        val heroTextMuted = if (isDark) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant
        val heroAccent = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary
        val heroWarmAccent = if (isDark) LuminousOrangeSoft else LuminousOrange

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.homeGreetingPrefix,
                    style = MaterialTheme.typography.labelLarge,
                    color = heroAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = user?.displayName?.ifBlank { displayFallbackName } ?: displayFallbackName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = heroTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        roleText,
                        user?.university?.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = heroTextMuted,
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
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(text = availText, color = heroAccent)
                user?.specialization?.takeIf { it.isNotBlank() }?.let { spec ->
                    StatusPill(text = spec, color = heroWarmAccent)
                }
            }
        }

        // Borderless Inline Floating Telemetry Numbers (zero stat boxes!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HeroStatItem(
                value = postsCount.toString(),
                label = strings.homeStatPosts,
                accent = heroTextPrimary,
                onClick = null,
                modifier = Modifier.weight(1f)
            )
            HeroStatItem(
                value = vaultCount.toString(),
                label = strings.homeStatVault,
                accent = heroAccent,
                onClick = onOpenVault,
                modifier = Modifier.weight(1f)
            )
            HeroStatItem(
                value = openOpportunitiesCount.toString(),
                label = copy.statOpportunities,
                accent = LuminousOrange,
                onClick = onOpenOpportunities,
                modifier = Modifier.weight(1f)
            )
            HeroStatItem(
                value = institutionsCount.toString(),
                label = strings.homeStatInstitutions,
                accent = heroTextPrimary,
                onClick = onOpenInstitutions,
                modifier = Modifier.weight(1f)
            )
        }

        // Clean Borderless Dual Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isDark) Brush.horizontalGradient(listOf(ElectricBluePrimary, NeonCyan))
                        else Brush.horizontalGradient(listOf(Color(0xFF1E6FD9), Color(0xFF4295F5)))
                    )
                    .clickable(onClick = onOpenComposer)
                    .padding(horizontal = 16.dp)
                    .testTag("home_hero_publish_cta"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = null,
                    tint = if (isDark) SpaceBlack else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = copy.startPostCta,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDark) SpaceBlack else Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenVault)
                    .padding(horizontal = 12.dp)
                    .testTag("protect_innovation_cta"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = LuminousOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = copy.protectIdeaCta,
                    style = MaterialTheme.typography.labelLarge,
                    color = LuminousOrange,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HeroStatItem(
    value: String,
    label: String,
    accent: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onClick)
                } else Modifier
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (LocalIsDarkTheme.current) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    val roleLabelText = roleLabel(userRole, strings)
    val orderedIds = remember(userRole) { HomePersonalizer.orderedServicesFor(userRole) }

    val specsById = mapOf(
        HomeServiceId.GUIDE to SmartServiceSpec(
            id = HomeServiceId.GUIDE,
            title = copy.serviceGuideTitle,
            subtitle = copy.serviceGuideSub,
            icon = Icons.Filled.MenuBook,
            accent = NeonCyan,
            tag = "service_card_guide",
            onClick = onOpenGuide
        ),
        HomeServiceId.VAULT to SmartServiceSpec(
            id = HomeServiceId.VAULT,
            title = copy.serviceVaultTitle,
            subtitle = copy.serviceVaultSub,
            icon = Icons.Filled.Shield,
            accent = ElectricBluePrimary,
            badgeCount = vaultCount.takeIf { it > 0 },
            tag = "quick_vault_tile",
            onClick = onOpenVault
        ),
        HomeServiceId.OPPORTUNITIES to SmartServiceSpec(
            id = HomeServiceId.OPPORTUNITIES,
            title = copy.serviceOpportunitiesTitle,
            subtitle = copy.serviceOpportunitiesSub,
            icon = Icons.Filled.Groups,
            accent = LuminousOrange,
            badgeCount = openOpportunitiesCount.takeIf { it > 0 },
            tag = "service_card_opportunities",
            onClick = onOpenOpportunities
        ),
        HomeServiceId.INSTITUTIONS to SmartServiceSpec(
            id = HomeServiceId.INSTITUTIONS,
            title = copy.serviceInstitutionsTitle,
            subtitle = copy.serviceInstitutionsSub,
            icon = Icons.Filled.AccountBalance,
            accent = NeonCyan,
            badgeCount = institutionsCount.takeIf { it > 0 },
            tag = "quick_campus_tile",
            onClick = onOpenInstitutions
        ),
        HomeServiceId.AI to SmartServiceSpec(
            id = HomeServiceId.AI,
            title = copy.serviceAiTitle,
            subtitle = copy.serviceAiSub,
            icon = Icons.Filled.AutoAwesome,
            accent = SubtleViolet,
            tag = "quick_ai_tile",
            onClick = onOpenAiAssistant
        ),
        HomeServiceId.PROJECTS to SmartServiceSpec(
            id = HomeServiceId.PROJECTS,
            title = copy.serviceProjectsTitle,
            subtitle = copy.serviceProjectsSub,
            icon = Icons.Filled.Explore,
            accent = ElectricBluePrimary,
            tag = "service_card_projects",
            onClick = onOpenProjects
        )
    )

    val orderedSpecs = orderedIds.mapNotNull { specsById[it] }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = copy.hubTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (LocalIsDarkTheme.current) GlassWhite else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = copy.hubSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (LocalIsDarkTheme.current) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = "${copy.personalizedForRolePrefix} $roleLabelText",
                color = if (LocalIsDarkTheme.current) NeonCyan else MaterialTheme.colorScheme.primary
            )
        }

        // Pure floating horizontal orbital constellation strip (ZERO grid, ZERO boxes, ZERO borders!)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(orderedSpecs, key = { it.id.name }) { spec ->
                OrbitalServiceNode(spec = spec)
            }
        }
    }
}

@Composable
private fun OrbitalServiceNode(spec: SmartServiceSpec) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .minimumInteractiveComponentSize()
            .clickable(onClick = spec.onClick)
            .testTag(spec.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            NeonIconContainer(
                icon = spec.icon,
                accent = spec.accent,
                contentDescription = spec.title,
                size = 54.dp,
                iconSize = 26.dp
            )
            if (spec.badgeCount != null) {
                Text(
                    text = spec.badgeCount.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LuminousOrange
                )
            }
        }
        Text(
            text = spec.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (LocalIsDarkTheme.current) GlassWhite else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = spec.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (LocalIsDarkTheme.current) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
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

    // Borderless floating typographic tab links with Neon Cyan active underline
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        items(items, key = { it.first.name }) { (filter, label, icon) ->
            val selected = selectedFilter == filter
            val isDark = LocalIsDarkTheme.current
            val accentColor = when {
                !selected -> if (isDark) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant
                filter == HomeFeedFilter.TRENDING -> LuminousOrange
                else -> if (isDark) NeonCyan else MaterialTheme.colorScheme.primary
            }
            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectFilter(filter) }
                    .padding(vertical = 8.dp)
                    .testTag("home_filter_${filter.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 24.dp else 0.dp)
                        .height(2.dp)
                        .background(accentColor, RoundedCornerShape(50))
                )
            }
        }
    }
}

/**
 * Borderless floating video attachment row for safe-HTTPS video links in community posts.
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(ElectricBluePrimary.copy(alpha = 0.08f))
            .clickable { onOpen(videoUrl) }
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("video_attachment_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(InnovaGradients.Primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = actionLabel,
                tint = if (LocalIsDarkTheme.current) SpaceBlack else Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        val isDark = LocalIsDarkTheme.current
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.ifBlank { actionLabel },
                style = MaterialTheme.typography.titleSmall,
                color = if (isDark) GlassWhite else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$actionLabel • $host",
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Filled.OpenInNew,
            contentDescription = actionLabel,
            tint = if (isDark) GlassWhiteMuted else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
