package com.example.ui.screens.profile

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.AuthAccountStrings
import com.example.core.i18n.ProfileExtendedStrings
import com.example.core.i18n.localizedLabel
import com.example.core.security.BiometricHelper
import com.example.core.security.HashUtils
import com.example.data.local.AppPreferences
import com.example.data.local.VaultReceiptEntity
import com.example.data.model.AudiencePolicy
import com.example.data.model.AvailabilityStatus
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.ProfileEntry
import com.example.data.model.ProfileType
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.VaultProject
import com.example.data.model.VerificationRequest
import com.example.ui.screens.roleLabel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.ProfileCompletenessBar
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.VerifiedBadge
import com.google.firebase.Timestamp
import java.util.Date

fun computeProfileStrength(account: UserAccount?): Float {
    if (account == null) return 0f
    var score = 0
    if (account.displayName.isNotBlank()) score++
    if (account.username.isNotBlank()) score++
    if (account.photoUrl.isNotBlank()) score++
    if (account.coverUrl.isNotBlank()) score++
    if (account.university.isNotBlank()) score++
    if (account.specialization.isNotBlank()) score++
    if (account.bio.isNotBlank()) score++
    if (account.skills.isNotEmpty()) score++
    if (account.experience.isNotEmpty() || account.education.isNotEmpty()) score++
    if (account.externalLinks.values.any { it.isNotBlank() }) score++
    return score / 10f
}

@Composable
fun ProfileHeroHeaderCard(
    account: UserAccount?,
    displayName: String,
    profileType: ProfileType,
    university: String,
    specialization: String,
    photoUrl: String,
    coverUrl: String,
    resolvedEmail: String,
    isGuestMode: Boolean,
    isEmailVerified: Boolean,
    isEmailPasswordAccount: Boolean,
    followersCount: Long,
    followingCount: Long,
    postsCount: Int,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    authStrings: AuthAccountStrings,
    onEditClick: () -> Unit,
    onChangeCoverClick: () -> Unit,
    onShareProfileClick: () -> Unit,
    onResendVerify: () -> Unit,
    onRefreshVerify: () -> Unit
) {
    val availability = AvailabilityStatus.safeValueOf(account?.availabilityStatus)
    val locationLine = listOfNotNull(
        account?.city?.takeIf { it.isNotBlank() },
        account?.country?.takeIf { it.isNotBlank() }
    ).joinToString(", ")

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevatedGlow = true,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
        ) {
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = extStrings.changeCoverLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ElectricBlue.copy(alpha = 0.85f),
                                    CyanAccent.copy(alpha = 0.72f),
                                    EmeraldBrand.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
            }
            if (!isGuestMode) {
                Surface(
                    onClick = onChangeCoverClick,
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.PhotoCamera,
                            contentDescription = extStrings.changeCoverLabel,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = extStrings.changeCoverLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, CyanAccent.copy(alpha = 0.8f), CircleShape)
                    )
                } else {
                    AvatarBadge(initials = displayName.ifBlank { "IN" }, size = 72.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName.ifBlank { extStrings.defaultInnovatorName },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (account?.verificationStatus == "VERIFIED") {
                            Spacer(modifier = Modifier.width(6.dp))
                            VerifiedBadge()
                        }
                    }
                    if (!account?.username.isNullOrBlank()) {
                        Text(
                            text = "@${account?.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    val subtitle = listOfNotNull(
                        roleLabel(profileType, strings),
                        university.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (specialization.isNotBlank()) {
                        Text(
                            text = specialization,
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricBlue
                        )
                    }
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("profile_edit_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.profileEdit)
                }
                IconButton(onClick = onShareProfileClick) {
                    Icon(Icons.Filled.Share, contentDescription = extStrings.shareProfileAction)
                }
            }

            if (locationLine.isNotBlank() || availability != AvailabilityStatus.NONE) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (locationLine.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = locationLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (availability != AvailabilityStatus.NONE) {
                        StatusPill(text = availability.localizedLabel(extStrings), color = EmeraldSuccess)
                    }
                }
            }

            if (!isGuestMode && resolvedEmail.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = resolvedEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        text = if (isEmailVerified || !isEmailPasswordAccount) authStrings.emailVerifiedBadge else authStrings.emailUnverifiedBadge,
                        color = if (isEmailVerified || !isEmailPasswordAccount) EmeraldSuccess else AmberWarning
                    )
                }
            }

            if (!isGuestMode && isEmailPasswordAccount && !isEmailVerified) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onResendVerify,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_resend_email_verify_button")
                    ) {
                        Text(authStrings.resendVerificationButton, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onRefreshVerify,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_refresh_email_verify_button")
                    ) {
                        Text(authStrings.refreshVerificationButton, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatCounterColumn(followersCount.toString(), extStrings.followersLabel)
                StatCounterColumn(followingCount.toString(), extStrings.followingLabel)
                StatCounterColumn(postsCount.toString(), extStrings.postsStatLabel)
            }

            Spacer(modifier = Modifier.height(12.dp))
            ProfileCompletenessBar(
                progress = computeProfileStrength(account),
                title = extStrings.profileCompletenessTitle,
                completeLabel = extStrings.profileCompletenessComplete
            )
        }
    }
}

@Composable
private fun StatCounterColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAboutCards(
    account: UserAccount?,
    bio: String,
    isAdmin: Boolean,
    isUploadingMedia: Boolean,
    verificationDocLabel: String,
    onVerificationDocLabelChange: (String) -> Unit,
    verificationDocName: String,
    onPickVerificationDoc: () -> Unit,
    onSubmitVerification: () -> Unit,
    pendingVerificationsState: UiState<List<VerificationRequest>>,
    pendingSubscriptions: List<SubscriptionRequest>,
    adminReviewNotes: String,
    onAdminReviewNotesChange: (String) -> Unit,
    onReviewVerification: (VerificationRequest, Boolean) -> Unit,
    onReviewSubscription: (SubscriptionRequest, Boolean) -> Unit,
    context: Context,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    onNotifySnackbar: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (bio.isNotBlank() || account?.skills?.isNotEmpty() == true || account?.spokenLanguages?.isNotEmpty() == true) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                if (bio.isNotBlank()) {
                    Text(strings.profileBioLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(bio, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (account?.spokenLanguages?.isNotEmpty() == true) {
                    Text(extStrings.spokenLanguagesLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        account.spokenLanguages.forEach { StatusPill(text = it, color = ElectricBlue) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (account?.skills?.isNotEmpty() == true) {
                    Text(strings.profileSkillsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        account.skills.forEach { StatusPill(text = it, color = CyanAccent) }
                    }
                }
                if (account?.interests?.isNotEmpty() == true) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.profileInterestsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        account.interests.forEach { StatusPill(text = it, color = DeepViolet) }
                    }
                }
            }
        }

        val validLinks = account?.externalLinks?.filterValues { it.isNotBlank() }.orEmpty()
        if (validLinks.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(extStrings.externalLinksTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                validLinks.forEach { (platform, url) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val target = if (url.startsWith("http")) url else "https://$url"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
                                    .onFailure { onNotifySnackbar(strings.noBrowserError) }
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(platform.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                        Icon(Icons.Filled.OpenInNew, contentDescription = extStrings.openLinkAction, modifier = Modifier.size(16.dp), tint = ElectricBlue)
                    }
                }
            }
        }

        TimelineCard(
            title = extStrings.experienceTitle,
            icon = Icons.Filled.WorkOutline,
            entries = account?.experience.orEmpty(),
            emptyHint = extStrings.emptyTimelineHint
        )

        TimelineCard(
            title = extStrings.educationTitle,
            icon = Icons.Filled.School,
            entries = account?.education.orEmpty(),
            emptyHint = extStrings.emptyTimelineHint
        )

        val verStatus = account?.verificationStatus ?: "UNVERIFIED"
        val verColor = when (verStatus) {
            "VERIFIED" -> EmeraldSuccess
            "PENDING" -> AmberWarning
            "REJECTED" -> RoseError
            else -> ElectricBlue
        }
        val verLabel = when (verStatus) {
            "VERIFIED" -> strings.exploreVerified
            "PENDING" -> strings.explorePending
            "REJECTED" -> strings.verificationRejectedLabel
            else -> strings.exploreUnverified
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = verColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.profileVerificationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                StatusPill(text = verLabel, color = verColor)
            }
            if (verStatus == "UNVERIFIED" || verStatus == "REJECTED") {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = verificationDocLabel,
                    onValueChange = onVerificationDocLabelChange,
                    label = { Text(strings.profileVerificationDocHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onPickVerificationDoc, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(verificationDocName.ifBlank { strings.attachVerificationDocButton })
                }
                if (isUploadingMedia) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onSubmitVerification,
                    enabled = !isUploadingMedia && verificationDocLabel.trim().length >= 3,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.profileVerificationSubmit)
                }
            }
        }

        if (isAdmin) {
            AdminReviewQueueCard(
                pendingVerificationsState = pendingVerificationsState,
                pendingSubscriptions = pendingSubscriptions,
                adminReviewNotes = adminReviewNotes,
                onAdminReviewNotesChange = onAdminReviewNotesChange,
                onReviewVerification = onReviewVerification,
                onReviewSubscription = onReviewSubscription,
                context = context,
                strings = strings,
                onNotifySnackbar = onNotifySnackbar
            )
        }
    }
}

@Composable
fun TimelineCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    entries: List<ProfileEntry>,
    emptyHint: String
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeonIconContainer(icon = icon, accent = CyanAccent, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (entries.isEmpty()) {
            Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            entries.forEachIndexed { idx, entry ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = listOfNotNull(
                            entry.organization.takeIf { it.isNotBlank() },
                            listOfNotNull(
                                entry.startYear.takeIf { it.isNotBlank() },
                                if (entry.isCurrent) "Present" else entry.endYear.takeIf { it.isNotBlank() }
                            ).joinToString(" – ").takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                    if (entry.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (idx < entries.lastIndex) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
fun ProfileActivityCards(
    myPosts: List<CommunityPost>,
    myCollabs: List<CollaborationRequest>,
    strings: AppStrings
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (myPosts.isEmpty() && myCollabs.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(strings.homeEmptyFeedBody, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        myPosts.forEach { post ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(post.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(post.content, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = post.category, color = ElectricBlue)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = RoseError, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${post.likesCount}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        myCollabs.forEach { collab ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(collab.projectTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(collab.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(text = collab.status, color = EmeraldSuccess)
            }
        }
    }
}

@Composable
fun ProfileVaultCards(
    vaultProjects: List<VaultProject>,
    localReceipts: List<VaultReceiptEntity>,
    displayName: String,
    showAllVaultSubmissions: Boolean,
    onToggleShowAll: () -> Unit,
    biometricEnabled: Boolean,
    context: Context,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    onOpenCertificate: (VaultProject) -> Unit,
    onOpenVerifyDialog: () -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeonIconContainer(icon = Icons.Filled.Shield, accent = CyanAccent, contentDescription = strings.vaultMySubmissions)
            Spacer(modifier = Modifier.width(10.dp))
            Text(strings.vaultMySubmissions, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenVerifyDialog, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(extStrings.vaultVerifyButton)
        }
        Spacer(modifier = Modifier.height(8.dp))

        val itemsToDisplay: List<VaultProject> = if (vaultProjects.isNotEmpty()) {
            vaultProjects
        } else {
            localReceipts.map { receipt ->
                VaultProject(
                    id = receipt.id,
                    ownerUid = receipt.ownerId,
                    ownerId = receipt.ownerId,
                    ownerName = displayName.ifBlank { extStrings.defaultInnovatorName },
                    referenceCode = receipt.referenceCode,
                    title = receipt.title,
                    category = receipt.category,
                    accessLevel = receipt.accessLevel,
                    sharedInstitutionNames = receipt.sharedInstitutions.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                    contentHashSha256 = receipt.sha256Digest,
                    sha256Digest = receipt.sha256Digest,
                    disclaimerAccepted = true,
                    createdAtServer = Timestamp(Date(receipt.timestampMillis)),
                    createdAt = Timestamp(Date(receipt.timestampMillis))
                )
            }
        }

        if (itemsToDisplay.isEmpty()) {
            Text(strings.vaultEmptyBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            if (vaultProjects.isEmpty()) {
                Text(strings.offlineReceiptsHint, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                Spacer(modifier = Modifier.height(4.dp))
            }
            val visible = if (showAllVaultSubmissions) itemsToDisplay else itemsToDisplay.take(4)
            visible.forEach { proj ->
                OutlinedButton(
                    onClick = {
                        if (biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                            BiometricHelper.authenticate(
                                context = context,
                                title = strings.biometricPromptTitle,
                                subtitle = strings.biometricPromptSubtitle,
                                negativeButtonText = strings.cancelText,
                                onSuccess = { onOpenCertificate(proj) },
                                onError = { onNotifySnackbar(it) }
                            )
                        } else {
                            onOpenCertificate(proj)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text("${proj.referenceCode} • ${proj.title}", fontFamily = JetBrainsMonoFontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (itemsToDisplay.size > 4) {
                TextButton(
                    onClick = onToggleShowAll,
                    modifier = Modifier.testTag("profile_vault_toggle_all")
                ) {
                    Text(if (showAllVaultSubmissions) strings.vaultShowLessButton else "${strings.vaultShowAllButton} (${itemsToDisplay.size})")
                }
            }
            if (localReceipts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val ownerId = localReceipts.first().ownerId
                            val result = com.example.core.security.ReceiptBackupManager.exportBackupToCacheFile(
                                context = context,
                                ownerId = ownerId,
                                receipts = localReceipts
                            )
                            result.onSuccess { uri ->
                                com.example.core.security.ReceiptBackupManager.shareBackupJson(
                                    context = context,
                                    uri = uri,
                                    title = "INNOVA LINK Vault Backup (SHA-256)"
                                )
                            }.onFailure { err ->
                                onNotifySnackbar(err.localizedMessage ?: strings.noBrowserError)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_receipts_json_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("JSON Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            val ownerId = localReceipts.first().ownerId
                            val signed = com.example.core.security.ReceiptBackupManager.buildSignedBackupJson(
                                ownerId = ownerId,
                                receipts = localReceipts
                            )
                            val check = com.example.core.security.ReceiptBackupManager.verifyBackupJson(signed, ownerId)
                            val msg = if (check.isValid) {
                                "SHA-256 OK (${check.receipts.size})"
                            } else {
                                "Verify error: ${check.errorCode ?: "INVALID"}"
                            }
                            onNotifySnackbar(msg)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verify_receipts_sha256_button")
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SHA-256", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsCards(
    account: UserAccount?,
    isGuestMode: Boolean,
    currentLanguage: AppLanguage,
    preferences: AppPreferences,
    publicProfile: Boolean,
    allowMessages: Boolean,
    mySubRequest: SubscriptionRequest?,
    permissionsVersion: Int,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onPrivacyPublicChanged: (Boolean) -> Unit,
    onPrivacyMessagesChanged: (Boolean) -> Unit,
    onShowEmailChanged: (Boolean) -> Unit,
    onShowPublicVaultChanged: (Boolean) -> Unit,
    onShowCareerTimelineChanged: (Boolean) -> Unit,
    onShowOnlineStatusChanged: (Boolean) -> Unit,
    onWhoCanMessageChanged: (AudiencePolicy) -> Unit,
    onWhoCanMentionChanged: (AudiencePolicy) -> Unit,
    onAiConsentChanged: (Boolean) -> Unit,
    onAnalyticsOptInChanged: (Boolean) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onOpenAccountSecurity: () -> Unit,
    onOpenBlockedMuted: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenPolicies: () -> Unit,
    onRequestPermission: (String) -> Unit,
    onSignOut: () -> Unit,
    onOpenDeleteDialog: () -> Unit,
    context: Context,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    onNotifySnackbar: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(strings.profileSettingsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = ElectricBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.profileLanguageLabel, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = currentLanguage == lang,
                        onClick = { onLanguageSelected(lang) },
                        label = { Text(lang.nativeLabel) },
                        modifier = Modifier.testTag("lang_chip_${lang.code}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(strings.profileThemeLabel, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.SYSTEM to strings.profileThemeSystem,
                    ThemeMode.LIGHT to strings.profileThemeLight,
                    ThemeMode.DARK to strings.profileThemeDark
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { onThemeSelected(mode) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(extStrings.privacyGranularTitle, style = MaterialTheme.typography.labelLarge, color = CyanAccent, fontWeight = FontWeight.Bold)
            SettingSwitchRow(strings.profilePrivacyPublic, publicProfile, onCheckedChange = onPrivacyPublicChanged)
            SettingSwitchRow(strings.profilePrivacyMessages, allowMessages, onCheckedChange = onPrivacyMessagesChanged)
            SettingSwitchRow(extStrings.showEmailOnProfileLabel, account?.showEmailOnProfile ?: false, onCheckedChange = onShowEmailChanged)
            SettingSwitchRow(extStrings.showPublicVaultLabel, account?.showPublicVault ?: true, onCheckedChange = onShowPublicVaultChanged)
            SettingSwitchRow(extStrings.showCareerTimelineLabel, account?.showCareerTimeline ?: true, onCheckedChange = onShowCareerTimelineChanged)
            SettingSwitchRow(extStrings.showOnlineStatusLabel, account?.showOnlineStatus ?: true, onCheckedChange = onShowOnlineStatusChanged)
            SettingSwitchRow(strings.profilePrivacyAiConsent, preferences.aiConsentGranted, onCheckedChange = onAiConsentChanged)
            SettingSwitchRow(strings.profilePrivacyAnalytics, preferences.analyticsOptIn, onCheckedChange = onAnalyticsOptInChanged)
            SettingSwitchRow(
                label = strings.profileBiometricLock,
                checked = preferences.biometricEnabled,
                icon = Icons.Filled.Fingerprint,
                onCheckedChange = { enabled ->
                    if (enabled && !BiometricHelper.isBiometricAvailable(context)) {
                        onNotifySnackbar(strings.biometricUnavailable)
                    } else {
                        onBiometricChanged(enabled)
                    }
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(extStrings.whoCanMessageLabel, style = MaterialTheme.typography.labelMedium)
            val currentMsgPolicy = AudiencePolicy.safeValueOf(account?.whoCanMessage)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AudiencePolicy.entries.forEach { policy ->
                    FilterChip(
                        selected = currentMsgPolicy == policy,
                        onClick = { onWhoCanMessageChanged(policy) },
                        label = { Text(policy.localizedLabel(extStrings)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(extStrings.whoCanMentionLabel, style = MaterialTheme.typography.labelMedium)
            val currentMentionPolicy = AudiencePolicy.safeValueOf(account?.whoCanMention)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AudiencePolicy.entries.forEach { policy ->
                    FilterChip(
                        selected = currentMentionPolicy == policy,
                        onClick = { onWhoCanMentionChanged(policy) },
                        label = { Text(policy.localizedLabel(extStrings)) }
                    )
                }
            }
        }

        if (!isGuestMode) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                GradientActionButton(
                    text = extStrings.accountSecurityTitle,
                    onClick = onOpenAccountSecurity,
                    leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenBlockedMuted, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(extStrings.blockedMutedManagerTitle)
                }
            }
        }

        val activeTier = SubscriptionTier.safeValueOf(account?.subscriptionTier)
        val tierColor = when (activeTier) {
            SubscriptionTier.FREE -> ElectricBlue
            SubscriptionTier.PRO -> CyanAccent
            SubscriptionTier.INSTITUTIONAL -> DeepViolet
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeonIconContainer(icon = Icons.Filled.CloudDone, accent = EmeraldSuccess, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text(strings.profileBackupSyncTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(strings.profileBackupSyncBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    NeonIconContainer(icon = Icons.Filled.WorkspacePremium, accent = tierColor, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(strings.profileSubscriptionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${strings.subscriptionCurrentBadge}: ${activeTier.name}", style = MaterialTheme.typography.labelSmall, color = tierColor)
                    }
                }
                StatusPill(text = activeTier.name, color = tierColor)
            }
            if (mySubRequest != null) {
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(text = "${mySubRequest.status} (${mySubRequest.requestedTier})", color = AmberWarning)
            }
            Spacer(modifier = Modifier.height(10.dp))
            GradientActionButton(
                text = strings.subscriptionViewPlansButton,
                onClick = onOpenSubscriptions,
                modifier = Modifier.fillMaxWidth().testTag("open_subscription_plans_button")
            )
        }

        PermissionsManagerCard(
            context = context,
            permissionsVersion = permissionsVersion,
            strings = strings,
            onRequestPermission = onRequestPermission,
            onNotifySnackbar = onNotifySnackbar
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth().testTag("open_policies_card"),
            onClick = onOpenPolicies
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    InnovaLogoMark(size = 40.dp, animatePulse = false, showWordmark = false)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("${strings.brandName} • ${strings.settingsPoliciesTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(strings.settingsPoliciesSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(Icons.Filled.OpenInNew, contentDescription = strings.settingsPoliciesTitle, tint = CyanAccent)
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isGuestMode) strings.guestExitPreviewButton else strings.profileSignOut, fontWeight = FontWeight.Bold)
        }

        if (!isGuestMode) {
            OutlinedButton(
                onClick = onOpenDeleteDialog,
                border = BorderStroke(1.dp, RoseError.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_delete_account_button")
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RoseError)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.profileDeleteAccount, color = RoseError, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PermissionsManagerCard(
    context: Context,
    permissionsVersion: Int,
    strings: AppStrings,
    onRequestPermission: (String) -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeonIconContainer(icon = Icons.Filled.Settings, accent = CyanAccent, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text("${strings.settingsPermissionsTitle} ($permissionsVersion)".substringBefore(" ("), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        listOf(
            Triple(strings.permissionCameraLabel, cameraGranted, Manifest.permission.CAMERA),
            Triple(strings.permissionMicLabel, micGranted, Manifest.permission.RECORD_AUDIO)
        ).forEach { (label, granted, perm) ->
            PermissionRow(label, granted, strings.permissionGrantedStatus, strings.permissionNeedsActionStatus) { onRequestPermission(perm) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionRow(strings.permissionNotifLabel, notifGranted, strings.permissionGrantedStatus, strings.permissionNeedsActionStatus) {
                onRequestPermission(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            PermissionRow(strings.permissionNotifLabel, true, strings.permissionGrantedStatus, strings.permissionNeedsActionStatus) {}
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { onNotifySnackbar(strings.noBrowserError) }
            },
            modifier = Modifier.fillMaxWidth().testTag("open_app_settings_button")
        ) {
            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.permissionOpenAppSettings)
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, grantedText: String, needsText: String, onRequest: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        if (granted) StatusPill(text = grantedText, color = EmeraldSuccess)
        else OutlinedButton(onClick = onRequest) { Text(needsText, color = AmberWarning, style = MaterialTheme.typography.labelSmall) }
    }
}

@Composable
private fun AdminReviewQueueCard(
    pendingVerificationsState: UiState<List<VerificationRequest>>,
    pendingSubscriptions: List<SubscriptionRequest>,
    adminReviewNotes: String,
    onAdminReviewNotesChange: (String) -> Unit,
    onReviewVerification: (VerificationRequest, Boolean) -> Unit,
    onReviewSubscription: (SubscriptionRequest, Boolean) -> Unit,
    context: Context,
    strings: AppStrings,
    onNotifySnackbar: (String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), elevatedGlow = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NeonIconContainer(icon = Icons.Filled.AdminPanelSettings, accent = DeepViolet, contentDescription = strings.adminVerificationTitle)
            Spacer(modifier = Modifier.width(10.dp))
            Text(strings.adminVerificationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        when (pendingVerificationsState) {
            is UiState.Loading -> LoadingStatePanel()
            is UiState.Error -> ErrorStateBanner(pendingVerificationsState.message)
            is UiState.Success -> {
                val pendingList = pendingVerificationsState.data
                if (pendingList.isEmpty()) {
                    Text(strings.adminVerificationEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    OutlinedTextField(
                        value = adminReviewNotes,
                        onValueChange = onAdminReviewNotesChange,
                        label = { Text(strings.adminReviewNotesHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    pendingList.forEach { req ->
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentPadding = PaddingValues(12.dp)) {
                            Text(req.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${req.profileType} • ${req.university}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(req.docLabel, style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                            if (req.docUrl.isNotBlank()) {
                                OutlinedButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(req.docUrl))) }
                                        .onFailure { onNotifySnackbar(strings.noBrowserError) }
                                }) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.openAttachmentText)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewVerification(req, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    modifier = Modifier.weight(1f).testTag("admin_approve_${req.userId}")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.adminApproveButton, color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = { onReviewVerification(req, false) },
                                    modifier = Modifier.weight(1f).testTag("admin_reject_${req.userId}")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = RoseError, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.adminRejectButton, color = RoseError)
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(strings.adminSubscriptionQueueTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        if (pendingSubscriptions.isEmpty()) {
            Text(strings.adminSubscriptionEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            pendingSubscriptions.forEach { subReq ->
                GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentPadding = PaddingValues(12.dp)) {
                    Text(subReq.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StatusPill(text = "${subReq.requestedTier} • ${subReq.billingCycle}", color = DeepViolet)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onReviewSubscription(subReq, true) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess), modifier = Modifier.weight(1f)) {
                            Text(strings.adminApproveButton, color = Color.White)
                        }
                        OutlinedButton(onClick = { onReviewSubscription(subReq, false) }, modifier = Modifier.weight(1f)) {
                            Text(strings.adminRejectButton, color = RoseError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
