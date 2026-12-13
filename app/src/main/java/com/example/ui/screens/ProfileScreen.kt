package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.core.content.ContextCompat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.core.security.BiometricHelper
import com.example.core.storage.FirebaseStorageHelper
import com.example.data.local.AppPreferences
import com.example.data.local.VaultReceiptEntity
import com.example.data.model.AccessLevel
import com.example.data.model.Institution
import com.example.data.model.ProfileType
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.VaultProject
import com.example.data.model.VerificationRequest
import com.example.data.remote.signOutUser
import com.google.firebase.Timestamp
import java.util.Date
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.material3.ModalBottomSheetProperties
import com.example.core.security.ConfidentialScreenEffect
import com.example.data.model.ApprovedViewer
import com.example.data.model.PublicProfile
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.VerifiedBadge

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentUserId: String = "",
    isGuestMode: Boolean = false,
    userEmail: String = "",
    isEmailVerified: Boolean = true,
    isEmailPasswordAccount: Boolean = false,
    preferences: AppPreferences,
    isUploadingMedia: Boolean = false,
    isAdmin: Boolean = false,
    userAccountState: UiState<UserAccount?>,
    vaultProjectsState: UiState<List<VaultProject>>,
    institutionsState: UiState<List<Institution>>,
    publicProfilesState: UiState<List<PublicProfile>> = UiState.Success(emptyList()),
    approvedViewersState: UiState<List<ApprovedViewer>> = UiState.Success(emptyList()),
    pendingVerificationsState: UiState<List<VerificationRequest>> = UiState.Success(emptyList()),
    mySubscriptionRequestState: UiState<SubscriptionRequest?> = UiState.Success(null),
    pendingSubscriptionRequestsState: UiState<List<SubscriptionRequest>> = UiState.Success(emptyList()),
    localReceipts: List<VaultReceiptEntity>,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onAiConsentChanged: (Boolean) -> Unit,
    onAnalyticsOptInChanged: (Boolean) -> Unit,
    onPrivacyPublicChanged: (Boolean) -> Unit,
    onPrivacyMessagesChanged: (Boolean) -> Unit,
    onSaveProfile: (
        context: Context,
        displayName: String,
        profileType: ProfileType,
        university: String,
        specialization: String,
        bio: String,
        skillsRaw: String,
        interestsRaw: String,
        photoUrl: String,
        pendingAvatarUri: Uri?,
        privacyPublicProfile: Boolean,
        privacyAllowMessages: Boolean,
        privacyAiConsent: Boolean,
        privacyAnalyticsOptIn: Boolean,
        biometricLockEnabled: Boolean,
        preferredLanguage: AppLanguage,
        onSaved: () -> Unit
    ) -> Unit,
    onUpdateVaultAccess: (
        projectId: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        onUpdated: () -> Unit
    ) -> Unit,
    onSelectVaultForReviewers: (String?) -> Unit = {},
    onAddApprovedViewer: (vaultId: String, viewerUid: String, viewerName: String, viewerRole: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onRemoveApprovedViewer: (vaultId: String, viewerUid: String, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onSubmitVerification: (context: Context, docLabel: String, docUri: Uri?, onDone: () -> Unit) -> Unit,
    onReviewVerification: (request: VerificationRequest, approved: Boolean, notes: String, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onSubmitSubscriptionUpgrade: (requestedTier: SubscriptionTier, billingCycle: String, institutionName: String, notes: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onReviewSubscriptionRequest: (request: SubscriptionRequest, approved: Boolean, notes: String, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteAccount: (reauthRequiredMessage: String, onDeleted: () -> Unit) -> Unit = { _, _ -> },
    onResendEmailVerification: (onResult: (Boolean, String?) -> Unit) -> Unit = { _ -> },
    onRefreshEmailVerification: (onResult: (Boolean, String?) -> Unit) -> Unit = { _ -> },
    onSignedOut: () -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val authStrings = remember(currentLanguage) { authAccountStringsFor(currentLanguage) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val account = (userAccountState as? UiState.Success)?.data
    val vaultProjects = (vaultProjectsState as? UiState.Success)?.data ?: emptyList()
    val institutions = (institutionsState as? UiState.Success)?.data ?: emptyList()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data ?: emptyList()
    val mySubRequest = (mySubscriptionRequestState as? UiState.Success)?.data
    val pendingSubscriptions = (pendingSubscriptionRequestsState as? UiState.Success)?.data ?: emptyList()

    var editing by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var profileType by remember { mutableStateOf(ProfileType.STUDENT) }
    var university by remember { mutableStateOf("Abbas Laghrour University, Khenchela") }
    var specialization by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var skillsRaw by remember { mutableStateOf("") }
    var interestsRaw by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var publicProfile by remember { mutableStateOf(true) }
    var allowMessages by remember { mutableStateOf(true) }
    var verificationDocLabel by remember { mutableStateOf("") }
    var verificationDocUri by remember { mutableStateOf<Uri?>(null) }
    var verificationDocName by remember { mutableStateOf("") }
    var adminReviewNotes by remember { mutableStateOf("") }
    var selectedCertificate by remember { mutableStateOf<VaultProject?>(null) }
    var showSubscriptionSheet by remember { mutableStateOf(false) }
    var showPoliciesSheet by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var permissionsVersion by remember { mutableStateOf(0) }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionsVersion += 1
        if (granted) {
            onNotifySnackbar(strings.successSaved)
        }
    }

    // Mirror FLAG_SECURE whenever inspecting confidential Vault certificate from ProfileScreen
    ConfidentialScreenEffect(enabled = selectedCertificate != null)

    LaunchedEffect(account) {
        if (!editing && account != null) {
            displayName = account.displayName
            profileType = ProfileType.safeValueOf(account.profileType)
            university = account.university.ifBlank { "Abbas Laghrour University, Khenchela" }
            specialization = account.specialization
            bio = account.bio
            skillsRaw = account.skills.joinToString(", ")
            interestsRaw = account.interests.joinToString(", ")
            photoUrl = account.photoUrl
            pendingAvatarUri = null
            publicProfile = account.privacyPublicProfile
            allowMessages = account.privacyAllowMessages
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAvatarUri = uri
            photoUrl = uri.toString()
            editing = true
        }
    }

    val verificationDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            verificationDocUri = uri
            verificationDocName = FirebaseStorageHelper.queryDisplayName(context, uri, "document.pdf")
            if (verificationDocLabel.isBlank()) {
                verificationDocLabel = verificationDocName
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.profileTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    com.example.ui.theme.InnovaLogoMark(
                        size = 36.dp,
                        animatePulse = false,
                        showWordmark = false
                    )
                }
            }

            when (userAccountState) {
                is UiState.Loading -> item { LoadingStatePanel() }
                is UiState.Error -> item { ErrorStateBanner(userAccountState.message) }
                is UiState.Success -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), elevatedGlow = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, CyanAccent.copy(alpha = 0.7f), CircleShape)
                                    )
                                } else {
                                    AvatarBadge(initials = displayName.ifBlank { "IN" }, size = 68.dp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = displayName.ifBlank { "Innovator" },
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (account?.verificationStatus == "VERIFIED") {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            VerifiedBadge()
                                        }
                                    }
                                    Text(
                                        text = "${roleLabel(profileType, strings)} • $university",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (specialization.isNotBlank()) {
                                        Text(
                                            text = specialization,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyanAccent
                                        )
                                    }
                                    val resolvedEmail = userEmail.ifBlank { account?.email.orEmpty() }
                                    if (!isGuestMode && resolvedEmail.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = resolvedEmail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        StatusPill(
                                            text = if (isEmailVerified || !isEmailPasswordAccount) authStrings.emailVerifiedBadge else authStrings.emailUnverifiedBadge,
                                            color = if (isEmailVerified || !isEmailPasswordAccount) EmeraldSuccess else AmberWarning
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { editing = !editing },
                                    modifier = Modifier.testTag("profile_edit_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.profileEdit)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Text(strings.publishAttachImage)
                            }

                            if (editing) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    label = { Text(strings.publishFieldTitle) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(strings.authAccountTypeLabel, style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        ProfileType.STUDENT,
                                        ProfileType.RESEARCHER,
                                        ProfileType.DEVELOPER,
                                        ProfileType.ENTREPRENEUR,
                                        ProfileType.INVESTOR
                                    ).forEach { role ->
                                        FilterChip(
                                            selected = profileType == role,
                                            onClick = { profileType = role },
                                            label = { Text(roleLabel(role, strings)) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = university,
                                    onValueChange = { university = it },
                                    label = { Text(strings.authUniversityLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = specialization,
                                    onValueChange = { specialization = it },
                                    label = { Text(strings.authSpecializationLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = bio,
                                    onValueChange = { bio = it },
                                    label = { Text(strings.profileBioLabel) },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = skillsRaw,
                                    onValueChange = { skillsRaw = it },
                                    label = { Text(strings.profileSkillsLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = interestsRaw,
                                    onValueChange = { interestsRaw = it },
                                    label = { Text(strings.profileInterestsLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (isUploadingMedia) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                GradientActionButton(
                                    text = strings.profileSave,
                                    enabled = !isUploadingMedia,
                                    onClick = {
                                        onSaveProfile(
                                            context,
                                            displayName,
                                            profileType,
                                            university,
                                            specialization,
                                            bio,
                                            skillsRaw,
                                            interestsRaw,
                                            photoUrl,
                                            pendingAvatarUri,
                                            publicProfile,
                                            allowMessages,
                                            preferences.aiConsentGranted,
                                            preferences.analyticsOptIn,
                                            preferences.biometricEnabled,
                                            currentLanguage
                                        ) {
                                            pendingAvatarUri = null
                                            editing = false
                                            onNotifySnackbar(strings.successSaved)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_save_button")
                                )
                            } else if (bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(bio, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!isGuestMode && isEmailPasswordAccount && !isEmailVerified) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onResendEmailVerification { ok, err ->
                                                onNotifySnackbar(if (ok) authStrings.verificationLinkResent else (err ?: authStrings.errorNetworkUnavailable))
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("profile_resend_email_verify_button")
                                    ) {
                                        Text(authStrings.resendVerificationButton, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onRefreshEmailVerification { verified, err ->
                                                onNotifySnackbar(
                                                    when {
                                                        verified -> authStrings.verificationConfirmedMsg
                                                        err != null -> err
                                                        else -> authStrings.verificationStillPendingMsg
                                                    }
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("profile_refresh_email_verify_button")
                                    ) {
                                        Text(authStrings.refreshVerificationButton, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    // Verification Card
                    item {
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
                                    onValueChange = { verificationDocLabel = it },
                                    label = { Text(strings.profileVerificationDocHint) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { verificationDocPicker.launch(arrayOf("application/pdf", "image/*")) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (verificationDocName.isNotBlank()) verificationDocName
                                        else strings.attachVerificationDocButton
                                    )
                                }
                                if (isUploadingMedia) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onSubmitVerification(context, verificationDocLabel, verificationDocUri) {
                                            verificationDocLabel = ""
                                            verificationDocUri = null
                                            verificationDocName = ""
                                            onNotifySnackbar(strings.successSaved)
                                        }
                                    },
                                    enabled = !isUploadingMedia && verificationDocLabel.trim().length >= 3,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.profileVerificationSubmit)
                                }
                            }
                        }
                    }

                    // Authorized Admin Verification Review Queue (strictly visible to verified admins)
                    if (isAdmin) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth(), elevatedGlow = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NeonIconContainer(
                                        icon = Icons.Filled.AdminPanelSettings,
                                        accent = DeepViolet,
                                        contentDescription = strings.adminVerificationTitle
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = strings.adminVerificationTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                when (pendingVerificationsState) {
                                    is UiState.Loading -> LoadingStatePanel()
                                    is UiState.Error -> ErrorStateBanner(pendingVerificationsState.message)
                                    is UiState.Success -> {
                                        val pendingList = pendingVerificationsState.data
                                        if (pendingList.isEmpty()) {
                                            Text(
                                                text = strings.adminVerificationEmpty,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            OutlinedTextField(
                                                value = adminReviewNotes,
                                                onValueChange = { adminReviewNotes = it },
                                                label = { Text(strings.adminReviewNotesHint) },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            pendingList.forEach { req ->
                                                GlassCard(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    contentPadding = PaddingValues(12.dp)
                                                ) {
                                                    Text(
                                                        text = req.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${req.profileType} • ${req.university}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = req.docLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = CyanAccent
                                                    )
                                                    if (req.docUrl.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        OutlinedButton(
                                                            onClick = {
                                                                try {
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(req.docUrl)))
                                                                } catch (_: ActivityNotFoundException) {
                                                                    onNotifySnackbar(strings.noBrowserError)
                                                                }
                                                            }
                                                        ) {
                                                            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(strings.openAttachmentText)
                                                        }
                                                    }
                                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Button(
                                                            onClick = {
                                                                onReviewVerification(req, true, adminReviewNotes) {
                                                                    adminReviewNotes = ""
                                                                    onNotifySnackbar(strings.successSaved)
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("admin_approve_${req.userId}")
                                                        ) {
                                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(strings.adminApproveButton, color = Color.White)
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                onReviewVerification(req, false, adminReviewNotes) {
                                                                    adminReviewNotes = ""
                                                                    onNotifySnackbar(strings.successSaved)
                                                                }
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("admin_reject_${req.userId}")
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
                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                                Text(
                                    text = strings.adminSubscriptionQueueTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                if (pendingSubscriptions.isEmpty()) {
                                    Text(
                                        text = strings.adminSubscriptionEmpty,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    pendingSubscriptions.forEach { subReq ->
                                        GlassCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(subReq.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                StatusPill(text = "${subReq.requestedTier} • ${subReq.billingCycle}", color = DeepViolet)
                                            }
                                            if (subReq.institutionName.isNotBlank()) {
                                                Text(subReq.institutionName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        onReviewSubscriptionRequest(subReq, true, adminReviewNotes) {
                                                            onNotifySnackbar(strings.successSaved)
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.adminApproveButton, color = Color.White)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        onReviewSubscriptionRequest(subReq, false, adminReviewNotes) {
                                                            onNotifySnackbar(strings.successSaved)
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.adminRejectButton, color = RoseError)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Vault Certificates & Local Room Receipts
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = CyanAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${strings.vaultMySubmissions} (${maxOf(vaultProjects.size, localReceipts.size)})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (vaultProjects.isEmpty() && localReceipts.isEmpty()) {
                                Text(
                                    text = strings.vaultEmptyBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (vaultProjects.isNotEmpty()) {
                                vaultProjects.take(4).forEach { proj ->
                                    OutlinedButton(
                                        onClick = {
                                            if (preferences.biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                                                BiometricHelper.authenticate(
                                                    context = context,
                                                    title = strings.biometricPromptTitle,
                                                    subtitle = strings.biometricPromptSubtitle,
                                                    negativeButtonText = strings.cancelText,
                                                    onSuccess = { selectedCertificate = proj },
                                                    onError = { err -> onNotifySnackbar(err) }
                                                )
                                            } else {
                                                selectedCertificate = proj
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text("${proj.referenceCode} • ${proj.title}", fontFamily = JetBrainsMonoFontFamily, maxLines = 1)
                                    }
                                }
                            } else {
                                Text(
                                    text = strings.offlineReceiptsHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                localReceipts.take(4).forEach { receipt ->
                                    val offlineProj = VaultProject(
                                        id = receipt.id,
                                        ownerUid = receipt.ownerId,
                                        ownerId = receipt.ownerId,
                                        ownerName = displayName.ifBlank { "Innovator" },
                                        referenceCode = receipt.referenceCode,
                                        title = receipt.title,
                                        category = receipt.category,
                                        accessLevel = receipt.accessLevel,
                                        sharedInstitutionNames = receipt.sharedInstitutions
                                            .split(",")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() },
                                        contentHashSha256 = receipt.sha256Digest,
                                        sha256Digest = receipt.sha256Digest,
                                        disclaimerAccepted = true,
                                        createdAtServer = Timestamp(Date(receipt.timestampMillis)),
                                        createdAt = Timestamp(Date(receipt.timestampMillis))
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (preferences.biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                                                BiometricHelper.authenticate(
                                                    context = context,
                                                    title = strings.biometricPromptTitle,
                                                    subtitle = strings.biometricPromptSubtitle,
                                                    negativeButtonText = strings.cancelText,
                                                    onSuccess = { selectedCertificate = offlineProj },
                                                    onError = { err -> onNotifySnackbar(err) }
                                                )
                                            } else {
                                                selectedCertificate = offlineProj
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text("${receipt.referenceCode} • ${receipt.title}", fontFamily = JetBrainsMonoFontFamily, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Settings, Multilingual, Theme, Privacy & Security
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.profileSettingsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Language selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.profileLanguageLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = currentLanguage == lang,
                                onClick = { onLanguageSelected(lang) },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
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

                    Spacer(modifier = Modifier.height(12.dp))
                    SettingSwitchRow(
                        label = strings.profilePrivacyPublic,
                        checked = publicProfile,
                        onCheckedChange = {
                            publicProfile = it
                            onPrivacyPublicChanged(it)
                        }
                    )
                    SettingSwitchRow(
                        label = strings.profilePrivacyMessages,
                        checked = allowMessages,
                        onCheckedChange = {
                            allowMessages = it
                            onPrivacyMessagesChanged(it)
                        }
                    )
                    SettingSwitchRow(
                        label = strings.profilePrivacyAiConsent,
                        checked = preferences.aiConsentGranted,
                        onCheckedChange = onAiConsentChanged
                    )
                    SettingSwitchRow(
                        label = strings.profilePrivacyAnalytics,
                        checked = preferences.analyticsOptIn,
                        onCheckedChange = onAnalyticsOptInChanged
                    )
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
                }
            }

            // Backup & Account Subscription Tiers (FREE / PRO / INSTITUTIONAL)
            item {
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

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            NeonIconContainer(icon = Icons.Filled.WorkspacePremium, accent = tierColor, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(strings.profileSubscriptionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${strings.subscriptionCurrentBadge}: ${activeTier.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tierColor
                                )
                            }
                        }
                        StatusPill(text = activeTier.name, color = tierColor)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (activeTier) {
                            SubscriptionTier.FREE -> strings.subscriptionFreeDesc
                            SubscriptionTier.PRO -> strings.subscriptionProDesc
                            SubscriptionTier.INSTITUTIONAL -> strings.subscriptionInstDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (mySubRequest != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val reqColor = when (mySubRequest.status) {
                            "APPROVED" -> EmeraldSuccess
                            "REJECTED" -> RoseError
                            else -> AmberWarning
                        }
                        val reqLabel = when (mySubRequest.status) {
                            "APPROVED" -> strings.subscriptionApprovedBadge
                            "REJECTED" -> strings.subscriptionRejectedBadge
                            else -> strings.subscriptionPendingBadge
                        }
                        StatusPill(text = "$reqLabel (${mySubRequest.requestedTier})", color = reqColor)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GradientActionButton(
                        text = strings.subscriptionViewPlansButton,
                        onClick = { showSubscriptionSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_subscription_plans_button")
                    )
                }
            }

            // Device Permissions Manager
            item {
                val cameraGranted = remember(permissionsVersion) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                }
                val micGranted = remember(permissionsVersion) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                }
                val notifGranted = remember(permissionsVersion) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    } else {
                        true
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NeonIconContainer(icon = Icons.Filled.Settings, accent = CyanAccent, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.settingsPermissionsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    PermissionStatusRow(
                        label = strings.permissionCameraLabel,
                        granted = cameraGranted,
                        grantedText = strings.permissionGrantedStatus,
                        needsActionText = strings.permissionNeedsActionStatus,
                        onRequest = { runtimePermissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                    PermissionStatusRow(
                        label = strings.permissionMicLabel,
                        granted = micGranted,
                        grantedText = strings.permissionGrantedStatus,
                        needsActionText = strings.permissionNeedsActionStatus,
                        onRequest = { runtimePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                    )
                    PermissionStatusRow(
                        label = strings.permissionNotifLabel,
                        granted = notifGranted,
                        grantedText = strings.permissionGrantedStatus,
                        needsActionText = strings.permissionNeedsActionStatus,
                        onRequest = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                runtimePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                onNotifySnackbar(strings.noBrowserError)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_app_settings_button")
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.permissionOpenAppSettings)
                    }
                }
            }

            // Policies, Terms & Legal Notice
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_policies_card"),
                    onClick = { showPoliciesSheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            com.example.ui.theme.InnovaLogoMark(
                                size = 40.dp,
                                animatePulse = false,
                                showWordmark = false
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${strings.brandName} • ${strings.settingsPoliciesTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.settingsPoliciesSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.Filled.OpenInNew, contentDescription = strings.settingsPoliciesTitle, tint = CyanAccent)
                    }
                }
            }

            // Sign Out / Exit Guest Preview & Delete Account
            item {
                OutlinedButton(
                    onClick = {
                        if (isGuestMode) {
                            onSignedOut()
                        } else {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGuestMode) strings.guestExitPreviewButton else strings.profileSignOut,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!isGuestMode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showDeleteAccountDialog = true },
                        border = BorderStroke(1.dp, RoseError.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_delete_account_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RoseError)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.profileDeleteAccount, color = RoseError, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPoliciesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPoliciesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    com.example.ui.theme.InnovaLogoMark(
                        size = 132.dp,
                        animatePulse = false,
                        showWordmark = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.brandTagline,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (com.example.ui.theme.LocalIsDarkTheme.current) {
                            com.example.ui.theme.EmeraldBrandLight
                        } else {
                            com.example.ui.theme.EmeraldBrand
                        },
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = ElectricBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.settingsPoliciesTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Text(strings.profileSettingsTitle, style = MaterialTheme.typography.labelLarge, color = CyanAccent, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(strings.settingsPoliciesPrivacyBody, style = MaterialTheme.typography.bodyMedium)
                }
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Text(strings.vaultLegalNoticeTitle, style = MaterialTheme.typography.labelLarge, color = ElectricBlue, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(strings.settingsPoliciesTermsBody, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = { showPoliciesSheet = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.closeText)
                }
            }
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text(strings.profileDeleteConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.profileDeleteConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount(strings.profileReauthRequired) {
                            onSignedOut()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(strings.profileDeleteConfirmAction, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text(strings.cancelText)
                }
            }
        )
    }

    if (showSubscriptionSheet) {
        SubscriptionPlansSheet(
            currentTier = SubscriptionTier.safeValueOf(account?.subscriptionTier),
            defaultInstitution = university,
            existingRequest = mySubRequest,
            onRequestUpgrade = { requestedTier, cycle, inst, notes, onDone ->
                onSubmitSubscriptionUpgrade(requestedTier, cycle, inst, notes) {
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onDismiss = { showSubscriptionSheet = false }
        )
    }

    if (selectedCertificate != null) {
        val currentCert = vaultProjects.firstOrNull { it.id == selectedCertificate!!.id } ?: selectedCertificate!!
        VaultCertificateSheet(
            project = currentCert,
            currentUserId = currentUserId,
            institutions = institutions,
            publicProfiles = publicProfiles,
            approvedViewersState = approvedViewersState,
            onLoadApprovedViewers = onSelectVaultForReviewers,
            onAddApprovedViewer = { viewerUid, viewerName, viewerRole, onDone ->
                onAddApprovedViewer(currentCert.id, viewerUid, viewerName, viewerRole) {
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onRemoveApprovedViewer = { viewerUid ->
                onRemoveApprovedViewer(currentCert.id, viewerUid) {
                    onNotifySnackbar(strings.successSaved)
                }
            },
            onUpdateAccess = { newAccess, chosenInsts, onDone ->
                onUpdateVaultAccess(currentCert.id, newAccess, chosenInsts) {
                    selectedCertificate = currentCert.copy(
                        accessLevel = newAccess.name,
                        sharedInstitutionIds = chosenInsts.map { it.id },
                        sharedInstitutionNames = chosenInsts.map { it.name }
                    )
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onDismiss = {
                onSelectVaultForReviewers(null)
                selectedCertificate = null
            }
        )
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    grantedText: String,
    needsActionText: String,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            StatusPill(text = grantedText, color = EmeraldSuccess)
        } else {
            OutlinedButton(onClick = onRequest) {
                Text(needsActionText, color = AmberWarning, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionPlansSheet(
    currentTier: SubscriptionTier,
    defaultInstitution: String,
    existingRequest: SubscriptionRequest?,
    onRequestUpgrade: (SubscriptionTier, String, String, String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTier by remember {
        mutableStateOf(
            if (currentTier == SubscriptionTier.FREE) SubscriptionTier.PRO else SubscriptionTier.INSTITUTIONAL
        )
    }
    var billingCycle by remember { mutableStateOf(existingRequest?.billingCycle ?: "MONTHLY") }
    var institutionInput by remember { mutableStateOf(existingRequest?.institutionName?.ifBlank { defaultInstitution } ?: defaultInstitution) }
    var notesInput by remember { mutableStateOf(existingRequest?.notes ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(strings.subscriptionSheetTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${strings.subscriptionCurrentBadge}: ${currentTier.name}",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanAccent
                )
            }

            item {
                listOf(
                    Triple(SubscriptionTier.FREE, strings.subscriptionFreeTitle, strings.subscriptionFreeDesc),
                    Triple(SubscriptionTier.PRO, strings.subscriptionProTitle, strings.subscriptionProDesc),
                    Triple(SubscriptionTier.INSTITUTIONAL, strings.subscriptionInstTitle, strings.subscriptionInstDesc)
                ).forEach { (tier, title, desc) ->
                    val isCurrent = tier == currentTier
                    val isSelected = tier == selectedTier
                    val accent = when (tier) {
                        SubscriptionTier.FREE -> ElectricBlue
                        SubscriptionTier.PRO -> CyanAccent
                        SubscriptionTier.INSTITUTIONAL -> DeepViolet
                    }
                    Surface(
                        onClick = { if (tier != SubscriptionTier.FREE) selectedTier = tier },
                        shape = RoundedCornerShape(18.dp),
                        color = accent.copy(alpha = if (isSelected || isCurrent) 0.14f else 0.06f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = accent.copy(alpha = if (isSelected) 0.8f else 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("subscription_tier_${tier.name}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (isCurrent) {
                                    StatusPill(text = strings.subscriptionCurrentBadge, color = EmeraldSuccess)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (selectedTier != currentTier && selectedTier != SubscriptionTier.FREE) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = billingCycle == "MONTHLY",
                            onClick = { billingCycle = "MONTHLY" },
                            label = { Text(strings.subscriptionBillingMonthly) }
                        )
                        FilterChip(
                            selected = billingCycle == "ANNUAL",
                            onClick = { billingCycle = "ANNUAL" },
                            label = { Text(strings.subscriptionBillingAnnual) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = institutionInput,
                        onValueChange = { institutionInput = it },
                        label = { Text(strings.subscriptionInstNameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text(strings.subscriptionNotesHint) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GradientActionButton(
                        text = "${strings.subscriptionRequestUpgradeButton} (${selectedTier.name})",
                        onClick = {
                            onRequestUpgrade(selectedTier, billingCycle, institutionInput, notesInput) {
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_subscription_upgrade_button")
                    )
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
