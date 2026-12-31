package com.example.ui.screens.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.localizedLabel
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.security.HashUtils
import com.example.data.model.AudiencePolicy
import com.example.data.model.AvailabilityStatus
import com.example.data.model.CommunityPost
import com.example.data.model.FollowRecord
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.UiState
import com.example.data.model.VaultProject
import com.example.ui.components.ContentReportDialog
import com.example.ui.components.contentReportCopyFor
import com.example.ui.screens.roleLabel
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.StatusPill
import com.example.ui.theme.VerifiedBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicProfileScreen(
    currentUserId: String,
    profileState: UiState<PublicProfile?>,
    postsState: UiState<List<CommunityPost>>,
    followersState: UiState<List<FollowRecord>>,
    followingState: UiState<List<FollowRecord>>,
    publicVaultsState: UiState<List<VaultProject>>,
    isBlocked: Boolean,
    isMuted: Boolean,
    onBack: () -> Unit,
    onToggleFollow: (PublicProfile) -> Unit,
    onStartChat: (PublicProfile) -> Unit,
    onToggleBlock: (PublicProfile, Boolean) -> Unit,
    onToggleMute: (PublicProfile, Boolean) -> Unit,
    onReportProfile: (PublicProfile, ReportReason, String) -> Unit = { _, _, _ -> },
    onOpenOtherProfile: (String) -> Unit,
    onOpenVaultWithNda: (VaultProject, Boolean) -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val extStrings = remember(currentLanguage) { profileExtendedStringsFor(currentLanguage) }
    val reportCopy = remember(currentLanguage) { contentReportCopyFor(currentLanguage) }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=About,1=Activity,2=Followers,3=Following,4=Vault
    var menuExpanded by remember { mutableStateOf(false) }
    var pendingNdaProject by remember { mutableStateOf<VaultProject?>(null) }
    var profileToReport by remember { mutableStateOf<PublicProfile?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelText)
                        }
                        Text(extStrings.publicProfileTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    val loaded = (profileState as? UiState.Success)?.data
                    if (loaded != null && loaded.userId != currentUserId) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = null)
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (isBlocked) extStrings.unblockUserAction else extStrings.blockUserAction) },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleBlock(loaded, isBlocked)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isMuted) extStrings.unmuteUserAction else extStrings.muteUserAction) },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleMute(loaded, isMuted)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(reportCopy.actionLabel) },
                                    onClick = {
                                        menuExpanded = false
                                        profileToReport = loaded
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (profileToReport != null) {
                item {
                    val target = profileToReport!!
                    ContentReportDialog(
                        targetType = ReportTargetType.PROFILE,
                        onDismiss = { profileToReport = null },
                        onSubmit = { reason, details ->
                            onReportProfile(target, reason, details)
                            profileToReport = null
                        }
                    )
                }
            }

            when (profileState) {
                is UiState.Loading -> item { LoadingStatePanel() }
                is UiState.Error -> item { ErrorStateBanner(profileState.message) }
                is UiState.Success -> {
                    val profile = profileState.data
                    if (profile == null) {
                        item { ErrorStateBanner(strings.exploreEmptyTitle) }
                    } else {
                        val isFollowing = currentUserId in profile.followerUids
                        val isOnlineNow = profile.showOnlineStatus && profile.lastActiveAt != null &&
                            (System.currentTimeMillis() - profile.lastActiveAt.toDate().time) < 5 * 60 * 1000L
                        val msgPolicy = AudiencePolicy.safeValueOf(profile.whoCanMessage)
                        val canMessage = !isBlocked && profile.allowMessages && when (msgPolicy) {
                            AudiencePolicy.EVERYONE -> true
                            AudiencePolicy.FOLLOWERS -> isFollowing
                            AudiencePolicy.NOBODY -> false
                        }
                        val authorPosts = ((postsState as? UiState.Success)?.data ?: emptyList()).filter { it.authorId == profile.userId }
                        val followers = (followersState as? UiState.Success)?.data ?: emptyList()
                        val following = (followingState as? UiState.Success)?.data ?: emptyList()
                        val vaults = (publicVaultsState as? UiState.Success)?.data ?: emptyList()

                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth(), elevatedGlow = true, contentPadding = PaddingValues(0.dp)) {
                                Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                                    if (profile.coverUrl.isNotBlank()) {
                                        AsyncImage(model = profile.coverUrl, contentDescription = profile.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(
                                                Brush.linearGradient(listOf(ElectricBlue.copy(0.85f), CyanAccent.copy(0.7f), EmeraldBrand.copy(0.85f)))
                                            )
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (profile.photoUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = profile.photoUrl,
                                                contentDescription = profile.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(68.dp).clip(CircleShape).border(2.dp, CyanAccent, CircleShape)
                                            )
                                        } else {
                                            AvatarBadge(initials = profile.displayName.ifBlank { "IN" }, size = 68.dp)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(profile.displayName.ifBlank { extStrings.defaultInnovatorName }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                                if (profile.verified) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    VerifiedBadge()
                                                }
                                            }
                                            if (profile.username.isNotBlank()) {
                                                Text("@${profile.username}", style = MaterialTheme.typography.labelMedium, color = CyanAccent, fontFamily = JetBrainsMonoFontFamily)
                                            }
                                            Text(
                                                listOfNotNull(roleLabel(ProfileType.safeValueOf(profile.profileType), strings), profile.university.takeIf { it.isNotBlank() }).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (profile.specialization.isNotBlank()) {
                                                Text(profile.specialization, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (isOnlineNow) StatusPill(text = extStrings.onlineNowBadge, color = EmeraldSuccess)
                                        val availability = AvailabilityStatus.safeValueOf(profile.availabilityStatus)
                                        if (availability != AvailabilityStatus.NONE) {
                                            StatusPill(text = availability.localizedLabel(extStrings), color = CyanAccent)
                                        }
                                        val loc = listOfNotNull(profile.city.takeIf { it.isNotBlank() }, profile.country.takeIf { it.isNotBlank() }).joinToString(", ")
                                        if (loc.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(loc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${profile.followersCount}", fontWeight = FontWeight.Bold)
                                            Text(extStrings.followersLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${profile.followingCount}", fontWeight = FontWeight.Bold)
                                            Text(extStrings.followingLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${authorPosts.size}", fontWeight = FontWeight.Bold)
                                            Text(extStrings.postsStatLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onToggleFollow(profile) }, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isFollowing) strings.exploreFollowing else strings.exploreFollow)
                                        }
                                        OutlinedButton(
                                            enabled = canMessage,
                                            onClick = {
                                                if (canMessage) onStartChat(profile)
                                                else onNotifySnackbar(extStrings.blockedConversationNotice)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(extStrings.messageAction)
                                        }
                                        IconButton(onClick = {
                                            val shareBody = buildString {
                                                appendLine(profile.displayName)
                                                if (profile.username.isNotBlank()) appendLine("@${profile.username}")
                                                if (profile.university.isNotBlank()) appendLine(profile.university)
                                                if (profile.bio.isNotBlank()) appendLine(profile.bio)
                                            }
                                            HashUtils.shareText(context, extStrings.shareProfileAction, shareBody)
                                        }) {
                                            Icon(Icons.Filled.Share, contentDescription = extStrings.shareProfileAction)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOfNotNull(
                                    0 to extStrings.tabAbout,
                                    1 to extStrings.tabActivity,
                                    2 to extStrings.followersLabel,
                                    3 to extStrings.followingLabel,
                                    if (profile.showPublicVault) 4 to extStrings.tabVault else null
                                ).forEach { (idx, label) ->
                                    FilterChip(selected = selectedTab == idx, onClick = { selectedTab = idx }, label = { Text(label) })
                                }
                            }
                        }

                        when (selectedTab) {
                            0 -> item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        if (profile.bio.isNotBlank()) {
                                            Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                        if (profile.spokenLanguages.isNotEmpty()) {
                                            Text(extStrings.spokenLanguagesLabel, style = MaterialTheme.typography.labelLarge)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                profile.spokenLanguages.forEach { StatusPill(text = it, color = ElectricBlue) }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                        if (profile.skills.isNotEmpty()) {
                                            Text(strings.profileSkillsLabel, style = MaterialTheme.typography.labelLarge)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                profile.skills.forEach { StatusPill(text = it, color = CyanAccent) }
                                            }
                                        }
                                    }
                                    val links = profile.externalLinks.filterValues { it.isNotBlank() }
                                    if (links.isNotEmpty()) {
                                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                                            Text(extStrings.externalLinksTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            links.forEach { (k, v) ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().clickable {
                                                        val url = if (v.startsWith("http")) v else "https://$v"
                                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                                            .onFailure { onNotifySnackbar(strings.noBrowserError) }
                                                    }.padding(vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(k.replaceFirstChar { it.uppercase() }, color = CyanAccent)
                                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    if (profile.showCareerTimeline) {
                                        TimelineCard(extStrings.experienceTitle, Icons.Filled.WorkOutline, profile.experience, extStrings.emptyTimelineHint)
                                        TimelineCard(extStrings.educationTitle, Icons.Filled.School, profile.education, extStrings.emptyTimelineHint)
                                    }
                                }
                            }
                            1 -> item { ProfileActivityCards(myPosts = authorPosts, myCollabs = emptyList(), strings = strings) }
                            2 -> item { FollowRecordsList(followers, extStrings.followersLabel, strings.exploreEmptyTitle, onOpenOtherProfile) }
                            3 -> item { FollowRecordsList(following, extStrings.followingLabel, strings.exploreEmptyTitle, onOpenOtherProfile) }
                            4 -> item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Shield, contentDescription = null, tint = CyanAccent)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(extStrings.tabVault, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (vaults.isEmpty()) {
                                        Text(strings.vaultEmptyBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        vaults.forEach { proj ->
                                            OutlinedButton(
                                                onClick = {
                                                    if (proj.ndaRequired) pendingNdaProject = proj
                                                    else onOpenVaultWithNda(proj, false)
                                                },
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            ) {
                                                Text("${proj.referenceCode} • ${proj.title}", fontFamily = JetBrainsMonoFontFamily)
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
    }

    if (pendingNdaProject != null) {
        val proj = pendingNdaProject!!
        AlertDialog(
            onDismissRequest = { pendingNdaProject = null },
            title = { Text(extStrings.vaultNdaGateTitle, fontWeight = FontWeight.Bold) },
            text = { Text(extStrings.vaultNdaGateBody) },
            confirmButton = {
                Button(onClick = {
                    pendingNdaProject = null
                    onOpenVaultWithNda(proj, true)
                }) { Text(extStrings.vaultNdaAcceptButton) }
            },
            dismissButton = { TextButton(onClick = { pendingNdaProject = null }) { Text(strings.cancelText) } }
        )
    }
}

@Composable
private fun FollowRecordsList(
    records: List<FollowRecord>,
    title: String,
    emptyText: String,
    onOpenProfile: (String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        if (records.isEmpty()) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            records.forEach { rec ->
                Surface(
                    onClick = { onOpenProfile(rec.uid) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(initials = rec.displayName.ifBlank { "IN" }, size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(rec.displayName, fontWeight = FontWeight.SemiBold)
                                if (rec.verified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    VerifiedBadge()
                                }
                            }
                            if (rec.username.isNotBlank()) {
                                Text("@${rec.username}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}
