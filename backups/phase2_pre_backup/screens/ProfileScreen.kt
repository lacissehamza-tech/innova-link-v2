package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AuthAccountStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.authAccountStringsFor
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.security.ConfidentialScreenEffect
import com.example.core.security.HashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.core.storage.LocalAttachmentDraft
import com.example.data.local.AppPreferences
import com.example.data.local.VaultReceiptEntity
import com.example.data.model.AccessLevel
import com.example.data.model.ApprovedViewer
import com.example.data.model.AudiencePolicy
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BlockedUserRecord
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.Institution
import com.example.data.model.ProfileEntry
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.VaultAuditLog
import com.example.data.model.VaultProject
import com.example.data.model.VaultVersion
import com.example.data.model.VerificationRequest
import com.example.data.remote.LinkedAuthProviders
import com.example.data.remote.signOutUser
import com.example.ui.screens.profile.AccountSecuritySheet
import com.example.ui.screens.profile.BlockedMutedUsersSheet
import com.example.ui.screens.profile.ProfileAboutCards
import com.example.ui.screens.profile.ProfileActivityCards
import com.example.ui.screens.profile.ProfileEditBottomSheet
import com.example.ui.screens.profile.ProfileHeroHeaderCard
import com.example.ui.screens.profile.ProfileSettingsCards
import com.example.ui.screens.profile.ProfileVaultCards
import com.example.ui.screens.profile.ReauthRequiredDialog
import com.example.ui.screens.profile.VaultVerifyDialog
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.EmeraldBrandLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaLogoMark
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ProfileSkeleton
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SyncChipStatus
import com.example.ui.theme.SyncStatusChip
import com.example.ui.viewmodel.UsernameCheckState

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
    postsState: UiState<List<CommunityPost>> = UiState.Success(emptyList()),
    collaborationsState: UiState<List<CollaborationRequest>> = UiState.Success(emptyList()),
    vaultProjectsState: UiState<List<VaultProject>>,
    institutionsState: UiState<List<Institution>>,
    publicProfilesState: UiState<List<PublicProfile>> = UiState.Success(emptyList()),
    approvedViewersState: UiState<List<ApprovedViewer>> = UiState.Success(emptyList()),
    vaultVersionsState: UiState<List<VaultVersion>> = UiState.Success(emptyList()),
    vaultAuditLogsState: UiState<List<VaultAuditLog>> = UiState.Success(emptyList()),
    pendingVerificationsState: UiState<List<VerificationRequest>> = UiState.Success(emptyList()),
    mySubscriptionRequestState: UiState<SubscriptionRequest?> = UiState.Success(null),
    pendingSubscriptionRequestsState: UiState<List<SubscriptionRequest>> = UiState.Success(emptyList()),
    localReceipts: List<VaultReceiptEntity>,
    blockedUsers: List<BlockedUserRecord> = emptyList(),
    mutedUsers: List<BlockedUserRecord> = emptyList(),
    followingCount: Long = 0L,
    linkedProviders: LinkedAuthProviders = LinkedAuthProviders(),
    requiresReauthPrompt: Boolean = false,
    usernameCheckState: UsernameCheckState = UsernameCheckState.IDLE,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onAiConsentChanged: (Boolean) -> Unit,
    onAnalyticsOptInChanged: (Boolean) -> Unit,
    onPrivacyPublicChanged: (Boolean) -> Unit,
    onPrivacyMessagesChanged: (Boolean) -> Unit,
    onShowEmailChanged: (Boolean) -> Unit = {},
    onShowPublicVaultChanged: (Boolean) -> Unit = {},
    onShowCareerTimelineChanged: (Boolean) -> Unit = {},
    onShowOnlineStatusChanged: (Boolean) -> Unit = {},
    onWhoCanMessageChanged: (AudiencePolicy) -> Unit = {},
    onWhoCanMentionChanged: (AudiencePolicy) -> Unit = {},
    onCheckUsername: (rawHandle: String, currentSavedHandle: String) -> Unit = { _, _ -> },
    onSaveFullProfile: (
        context: Context,
        displayName: String,
        username: String,
        profileType: ProfileType,
        university: String,
        specialization: String,
        bio: String,
        city: String,
        country: String,
        spokenLanguages: List<String>,
        availabilityStatus: AvailabilityStatus,
        skillsRaw: String,
        interestsRaw: String,
        experience: List<ProfileEntry>,
        education: List<ProfileEntry>,
        externalLinks: Map<String, String>,
        photoUrl: String,
        coverUrl: String,
        pendingAvatarUri: Uri?,
        pendingCoverUri: Uri?,
        privacyPublicProfile: Boolean,
        privacyAllowMessages: Boolean,
        privacyAiConsent: Boolean,
        privacyAnalyticsOptIn: Boolean,
        biometricLockEnabled: Boolean,
        showEmailOnProfile: Boolean,
        showPublicVault: Boolean,
        showCareerTimeline: Boolean,
        showOnlineStatus: Boolean,
        whoCanMessage: AudiencePolicy,
        whoCanMention: AudiencePolicy,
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
    onCreateVaultVersion: (context: Context, vault: VaultProject, newTitle: String, newDescription: String, notes: String, attachments: List<LocalAttachmentDraft>, onCreated: (VaultVersion) -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onVerifyVault: (String, (VaultProject?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onSubmitVerification: (context: Context, docLabel: String, docUri: Uri?, onDone: () -> Unit) -> Unit,
    onReviewVerification: (request: VerificationRequest, approved: Boolean, notes: String, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onSubmitSubscriptionUpgrade: (requestedTier: SubscriptionTier, billingCycle: String, institutionName: String, notes: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onReviewSubscriptionRequest: (request: SubscriptionRequest, approved: Boolean, notes: String, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onLinkGoogle: (context: Context, credentialManager: CredentialManager?, strings: AuthAccountStrings, successMessage: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onLinkEmailPassword: (email: String, password: String, strings: AuthAccountStrings, successMessage: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onUnlinkProvider: (providerId: String, strings: AuthAccountStrings, successMessage: String) -> Unit = { _, _, _ -> },
    onChangePassword: (currentPassword: String?, newPassword: String, strings: AuthAccountStrings, successMessage: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onReauthPassword: (password: String, strings: AuthAccountStrings, successMessage: String) -> Unit = { _, _, _ -> },
    onReauthGoogle: (context: Context, credentialManager: CredentialManager?, strings: AuthAccountStrings, successMessage: String) -> Unit = { _, _, _, _ -> },
    onDismissReauthPrompt: () -> Unit = {},
    onUnblockUser: (String) -> Unit = {},
    onUnmuteUser: (String) -> Unit = {},
    onDeleteAccount: (credentialManager: CredentialManager?, reauthRequiredMessage: String, onDeleted: () -> Unit) -> Unit = { _, _, _ -> },
    onResendEmailVerification: (onResult: (Boolean, String?) -> Unit) -> Unit = { _ -> },
    onRefreshEmailVerification: (onResult: (Boolean, String?) -> Unit) -> Unit = { _ -> },
    onRetrySync: () -> Unit = {},
    onSignedOut: () -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val authStrings = remember(currentLanguage) { authAccountStringsFor(currentLanguage) }
    val extStrings = remember(currentLanguage) { profileExtendedStringsFor(currentLanguage) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }

    val account = (userAccountState as? UiState.Success)?.data
    val vaultProjects = (vaultProjectsState as? UiState.Success)?.data ?: emptyList()
    val institutions = (institutionsState as? UiState.Success)?.data ?: emptyList()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data ?: emptyList()
    val myPublicProfile = publicProfiles.firstOrNull { it.userId == currentUserId }
    val myPosts = ((postsState as? UiState.Success)?.data ?: emptyList()).filter { it.authorId == currentUserId }
    val myCollabs = ((collaborationsState as? UiState.Success)?.data ?: emptyList()).filter { it.ownerId == currentUserId }
    val mySubRequest = (mySubscriptionRequestState as? UiState.Success)?.data
    val pendingSubscriptions = (pendingSubscriptionRequestsState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=About,1=Activity,2=Vault,3=Settings
    var showEditSheet by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var profileType by remember { mutableStateOf(ProfileType.STUDENT) }
    var university by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var availabilityStatus by remember { mutableStateOf(AvailabilityStatus.OPEN_TO_COLLAB) }
    var spokenLanguages by remember { mutableStateOf<List<String>>(emptyList()) }
    var bio by remember { mutableStateOf("") }
    var skillsRaw by remember { mutableStateOf("") }
    var interestsRaw by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf<List<ProfileEntry>>(emptyList()) }
    var education by remember { mutableStateOf<List<ProfileEntry>>(emptyList()) }
    var externalLinks by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var photoUrl by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCoverUri by remember { mutableStateOf<Uri?>(null) }
    var publicProfile by remember { mutableStateOf(true) }
    var allowMessages by remember { mutableStateOf(true) }

    var verificationDocLabel by remember { mutableStateOf("") }
    var verificationDocUri by remember { mutableStateOf<Uri?>(null) }
    var verificationDocName by remember { mutableStateOf("") }
    var adminReviewNotes by remember { mutableStateOf("") }
    var selectedCertificate by remember { mutableStateOf<VaultProject?>(null) }
    var showSubscriptionSheet by remember { mutableStateOf(false) }
    var showPoliciesSheet by remember { mutableStateOf(false) }
    var showAccountSecuritySheet by remember { mutableStateOf(false) }
    var showBlockedMutedSheet by remember { mutableStateOf(false) }
    var showVaultVerifyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var permissionsVersion by remember { mutableIntStateOf(0) }
    var showAllVaultSubmissions by remember { mutableStateOf(false) }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionsVersion += 1
        if (granted) onNotifySnackbar(strings.successSaved)
    }

    ConfidentialScreenEffect(enabled = selectedCertificate != null)

    LaunchedEffect(account) {
        if (!showEditSheet && account != null) {
            displayName = account.displayName
            username = account.username
            profileType = ProfileType.safeValueOf(account.profileType)
            university = account.university
            specialization = account.specialization
            city = account.city
            country = account.country
            availabilityStatus = AvailabilityStatus.safeValueOf(account.availabilityStatus)
            spokenLanguages = account.spokenLanguages
            bio = account.bio
            skillsRaw = account.skills.joinToString(", ")
            interestsRaw = account.interests.joinToString(", ")
            experience = account.experience
            education = account.education
            externalLinks = account.externalLinks
            photoUrl = account.photoUrl
            coverUrl = account.coverUrl
            pendingAvatarUri = null
            pendingCoverUri = null
            publicProfile = account.privacyPublicProfile
            allowMessages = account.privacyAllowMessages
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pendingAvatarUri = uri
            photoUrl = uri.toString()
            showEditSheet = true
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pendingCoverUri = uri
            coverUrl = uri.toString()
            showEditSheet = true
        }
    }
    val verificationDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            verificationDocUri = uri
            verificationDocName = FirebaseStorageHelper.queryDisplayName(context, uri, "document.pdf")
            if (verificationDocLabel.isBlank()) verificationDocLabel = verificationDocName
        }
    }

    fun triggerSaveProfile(onDone: () -> Unit = {}) {
        onSaveFullProfile(
            context, displayName, username, profileType, university, specialization, bio,
            city, country, spokenLanguages, availabilityStatus, skillsRaw, interestsRaw,
            experience, education, externalLinks, photoUrl, coverUrl,
            pendingAvatarUri, pendingCoverUri,
            publicProfile, allowMessages, preferences.aiConsentGranted, preferences.analyticsOptIn, preferences.biometricEnabled,
            account?.showEmailOnProfile ?: false,
            account?.showPublicVault ?: true,
            account?.showCareerTimeline ?: true,
            account?.showOnlineStatus ?: true,
            AudiencePolicy.safeValueOf(account?.whoCanMessage),
            AudiencePolicy.safeValueOf(account?.whoCanMention),
            currentLanguage
        ) {
            pendingAvatarUri = null
            pendingCoverUri = null
            showEditSheet = false
            onNotifySnackbar(strings.successSaved)
            onDone()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.profileTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    InnovaLogoMark(size = 36.dp, animatePulse = false, showWordmark = false)
                }
            }

            when (userAccountState) {
                is UiState.Loading -> item { ProfileSkeleton() }
                is UiState.Error -> item {
                    SyncStatusChip(
                        status = SyncChipStatus.OFFLINE_CACHE,
                        customLabel = userAccountState.message,
                        onRetry = onRetrySync,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is UiState.Success -> {
                    item {
                        ProfileHeroHeaderCard(
                            account = account,
                            displayName = displayName,
                            profileType = profileType,
                            university = university,
                            specialization = specialization,
                            photoUrl = photoUrl,
                            coverUrl = coverUrl,
                            resolvedEmail = userEmail.ifBlank { account?.email.orEmpty() },
                            isGuestMode = isGuestMode,
                            isEmailVerified = isEmailVerified,
                            isEmailPasswordAccount = isEmailPasswordAccount,
                            followersCount = myPublicProfile?.followersCount ?: 0L,
                            followingCount = followingCount.coerceAtLeast(account?.followingCount ?: 0L),
                            postsCount = myPosts.size,
                            strings = strings,
                            extStrings = extStrings,
                            authStrings = authStrings,
                            onEditClick = { showEditSheet = true },
                            onChangeCoverClick = {
                                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onShareProfileClick = {
                                val text = buildString {
                                    appendLine(displayName.ifBlank { extStrings.defaultInnovatorName })
                                    if (!account?.username.isNullOrBlank()) appendLine("@${account?.username}")
                                    if (university.isNotBlank()) appendLine(university)
                                    if (bio.isNotBlank()) appendLine(bio)
                                }
                                HashUtils.shareText(context, extStrings.shareProfileAction, text)
                            },
                            onResendVerify = {
                                onResendEmailVerification { ok, err ->
                                    onNotifySnackbar(if (ok) authStrings.verificationLinkResent else (err ?: authStrings.errorNetworkUnavailable))
                                }
                            },
                            onRefreshVerify = {
                                onRefreshEmailVerification { verified, err ->
                                    onNotifySnackbar(
                                        when {
                                            verified -> authStrings.verificationConfirmedMsg
                                            err != null -> err
                                            else -> authStrings.verificationStillPendingMsg
                                        }
                                    )
                                }
                            }
                        )
                    }

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple(0, extStrings.tabAbout, "profile_tab_about"),
                                Triple(1, extStrings.tabActivity, "profile_tab_activity"),
                                Triple(2, extStrings.tabVault, "profile_tab_vault"),
                                Triple(3, extStrings.tabSettings, "profile_tab_settings")
                            ).forEach { (idx, label, tag) ->
                                FilterChip(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> item {
                            ProfileAboutCards(
                                account = account,
                                bio = bio,
                                isAdmin = isAdmin,
                                isUploadingMedia = isUploadingMedia,
                                verificationDocLabel = verificationDocLabel,
                                onVerificationDocLabelChange = { verificationDocLabel = it },
                                verificationDocName = verificationDocName,
                                onPickVerificationDoc = { verificationDocPicker.launch(arrayOf("application/pdf", "image/*")) },
                                onSubmitVerification = {
                                    onSubmitVerification(context, verificationDocLabel, verificationDocUri) {
                                        verificationDocLabel = ""
                                        verificationDocUri = null
                                        verificationDocName = ""
                                        onNotifySnackbar(strings.successSaved)
                                    }
                                },
                                pendingVerificationsState = pendingVerificationsState,
                                pendingSubscriptions = pendingSubscriptions,
                                adminReviewNotes = adminReviewNotes,
                                onAdminReviewNotesChange = { adminReviewNotes = it },
                                onReviewVerification = { req, approved ->
                                    onReviewVerification(req, approved, adminReviewNotes) {
                                        adminReviewNotes = ""
                                        onNotifySnackbar(strings.successSaved)
                                    }
                                },
                                onReviewSubscription = { subReq, approved ->
                                    onReviewSubscriptionRequest(subReq, approved, adminReviewNotes) {
                                        onNotifySnackbar(strings.successSaved)
                                    }
                                },
                                context = context,
                                strings = strings,
                                extStrings = extStrings,
                                onNotifySnackbar = onNotifySnackbar
                            )
                        }
                        1 -> item { ProfileActivityCards(myPosts = myPosts, myCollabs = myCollabs, strings = strings) }
                        2 -> item {
                            ProfileVaultCards(
                                vaultProjects = vaultProjects,
                                localReceipts = localReceipts,
                                displayName = displayName,
                                showAllVaultSubmissions = showAllVaultSubmissions,
                                onToggleShowAll = { showAllVaultSubmissions = !showAllVaultSubmissions },
                                biometricEnabled = preferences.biometricEnabled,
                                context = context,
                                strings = strings,
                                extStrings = extStrings,
                                onOpenCertificate = { selectedCertificate = it },
                                onOpenVerifyDialog = { showVaultVerifyDialog = true },
                                onNotifySnackbar = onNotifySnackbar
                            )
                        }
                        else -> item {
                            ProfileSettingsCards(
                                account = account,
                                isGuestMode = isGuestMode,
                                currentLanguage = currentLanguage,
                                preferences = preferences,
                                publicProfile = publicProfile,
                                allowMessages = allowMessages,
                                mySubRequest = mySubRequest,
                                permissionsVersion = permissionsVersion,
                                onLanguageSelected = onLanguageSelected,
                                onThemeSelected = onThemeSelected,
                                onPrivacyPublicChanged = {
                                    publicProfile = it
                                    onPrivacyPublicChanged(it)
                                },
                                onPrivacyMessagesChanged = {
                                    allowMessages = it
                                    onPrivacyMessagesChanged(it)
                                },
                                onShowEmailChanged = onShowEmailChanged,
                                onShowPublicVaultChanged = onShowPublicVaultChanged,
                                onShowCareerTimelineChanged = onShowCareerTimelineChanged,
                                onShowOnlineStatusChanged = onShowOnlineStatusChanged,
                                onWhoCanMessageChanged = onWhoCanMessageChanged,
                                onWhoCanMentionChanged = onWhoCanMentionChanged,
                                onAiConsentChanged = onAiConsentChanged,
                                onAnalyticsOptInChanged = onAnalyticsOptInChanged,
                                onBiometricChanged = onBiometricChanged,
                                onOpenAccountSecurity = { showAccountSecuritySheet = true },
                                onOpenBlockedMuted = { showBlockedMutedSheet = true },
                                onOpenSubscriptions = { showSubscriptionSheet = true },
                                onOpenPolicies = { showPoliciesSheet = true },
                                onRequestPermission = { runtimePermissionLauncher.launch(it) },
                                onSignOut = {
                                    if (isGuestMode) onSignedOut()
                                    else signOutUser(credentialManager = credentialManager, scope = scope, onSignOutComplete = onSignedOut)
                                },
                                onOpenDeleteDialog = { showDeleteAccountDialog = true },
                                context = context,
                                strings = strings,
                                extStrings = extStrings,
                                onNotifySnackbar = onNotifySnackbar
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        ProfileEditBottomSheet(
            displayName = displayName, onDisplayNameChange = { displayName = it },
            username = username,
            onUsernameChange = {
                username = it
                onCheckUsername(it, account?.username.orEmpty())
            },
            usernameCheckState = usernameCheckState,
            profileType = profileType, onProfileTypeChange = { profileType = it },
            university = university, onUniversityChange = { university = it },
            specialization = specialization, onSpecializationChange = { specialization = it },
            city = city, onCityChange = { city = it },
            country = country, onCountryChange = { country = it },
            availabilityStatus = availabilityStatus, onAvailabilityChange = { availabilityStatus = it },
            spokenLanguages = spokenLanguages, onSpokenLanguagesChange = { spokenLanguages = it },
            bio = bio, onBioChange = { bio = it },
            skillsRaw = skillsRaw, onSkillsRawChange = { skillsRaw = it },
            interestsRaw = interestsRaw, onInterestsRawChange = { interestsRaw = it },
            experience = experience, onExperienceChange = { experience = it },
            education = education, onEducationChange = { education = it },
            externalLinks = externalLinks, onExternalLinksChange = { externalLinks = it },
            isUploadingMedia = isUploadingMedia,
            onPickAvatar = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onPickCover = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onSave = { triggerSaveProfile() },
            onDismiss = { showEditSheet = false },
            strings = strings,
            extStrings = extStrings
        )
    }

    if (showAccountSecuritySheet) {
        AccountSecuritySheet(
            linkedProviders = linkedProviders,
            onLinkGoogle = { onSuccess -> onLinkGoogle(context, credentialManager, authStrings, extStrings.providerLinkedMsg, onSuccess) },
            onLinkEmailPassword = { em, pw, onSuccess -> onLinkEmailPassword(em, pw, authStrings, extStrings.providerLinkedMsg, onSuccess) },
            onUnlinkProvider = { pid -> onUnlinkProvider(pid, authStrings, extStrings.providerUnlinkedMsg) },
            onChangePassword = { cur, nw, onSuccess -> onChangePassword(cur, nw, authStrings, extStrings.passwordUpdatedMsg, onSuccess) },
            onDismiss = { showAccountSecuritySheet = false },
            strings = strings,
            extStrings = extStrings,
            authStrings = authStrings
        )
    }

    if (requiresReauthPrompt) {
        ReauthRequiredDialog(
            hasPasswordProvider = linkedProviders.hasPassword,
            hasGoogleProvider = linkedProviders.hasGoogle,
            onReauthPassword = { pw -> onReauthPassword(pw, authStrings, extStrings.reauthSuccessMsg) },
            onReauthGoogle = { onReauthGoogle(context, credentialManager, authStrings, extStrings.reauthSuccessMsg) },
            onDismiss = onDismissReauthPrompt,
            strings = strings,
            extStrings = extStrings
        )
    }

    if (showBlockedMutedSheet) {
        BlockedMutedUsersSheet(
            blockedUsers = blockedUsers,
            mutedUsers = mutedUsers,
            onUnblock = onUnblockUser,
            onUnmute = onUnmuteUser,
            onDismiss = { showBlockedMutedSheet = false },
            strings = strings,
            extStrings = extStrings
        )
    }

    if (showVaultVerifyDialog) {
        VaultVerifyDialog(
            onVerify = onVerifyVault,
            onOpenCertificate = { proj ->
                showVaultVerifyDialog = false
                selectedCertificate = proj
            },
            onDismiss = { showVaultVerifyDialog = false },
            strings = strings,
            extStrings = extStrings
        )
    }

    if (showPoliciesSheet) {
        PoliciesModalSheet(onDismiss = { showPoliciesSheet = false })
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
                        onDeleteAccount(credentialManager, strings.profileReauthRequired) { onSignedOut() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) { Text(strings.profileDeleteConfirmAction, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text(strings.cancelText) } }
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
            vaultVersionsState = vaultVersionsState,
            vaultAuditLogsState = vaultAuditLogsState,
            onLoadApprovedViewers = onSelectVaultForReviewers,
            onAddApprovedViewer = { viewerUid, viewerName, viewerRole, onDone ->
                onAddApprovedViewer(currentCert.id, viewerUid, viewerName, viewerRole) {
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onRemoveApprovedViewer = { viewerUid ->
                onRemoveApprovedViewer(currentCert.id, viewerUid) { onNotifySnackbar(strings.successSaved) }
            },
            onCreateVersion = { newTitle, newDesc, notes, onDone ->
                onCreateVaultVersion(context, currentCert, newTitle, newDesc, notes, emptyList()) {
                    onNotifySnackbar(strings.successSaved)
                    onDone()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PoliciesModalSheet(onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                InnovaLogoMark(size = 120.dp, animatePulse = false, showWordmark = true)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.brandTagline,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (LocalIsDarkTheme.current) EmeraldBrandLight else EmeraldBrand,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = ElectricBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.settingsPoliciesTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                Text(strings.profileSettingsTitle, style = MaterialTheme.typography.labelLarge, color = CyanAccent, fontWeight = FontWeight.Bold)
                Text(strings.settingsPoliciesPrivacyBody, style = MaterialTheme.typography.bodyMedium)
            }
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                Text(strings.vaultLegalNoticeTitle, style = MaterialTheme.typography.labelLarge, color = ElectricBlue, fontWeight = FontWeight.Bold)
                Text(strings.settingsPoliciesTermsBody, style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(strings.closeText) }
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
    var selectedTier by remember { mutableStateOf(if (currentTier == SubscriptionTier.FREE) SubscriptionTier.PRO else SubscriptionTier.INSTITUTIONAL) }
    var billingCycle by remember { mutableStateOf(existingRequest?.billingCycle ?: "MONTHLY") }
    var institutionInput by remember { mutableStateOf(existingRequest?.institutionName?.ifBlank { defaultInstitution } ?: defaultInstitution) }
    var notesInput by remember { mutableStateOf(existingRequest?.notes ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(strings.subscriptionSheetTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${strings.subscriptionCurrentBadge}: ${currentTier.name}", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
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
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, accent.copy(alpha = if (isSelected) 0.8f else 0.25f)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("subscription_tier_${tier.name}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (isCurrent) StatusPill(text = strings.subscriptionCurrentBadge, color = EmeraldSuccess)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (selectedTier != currentTier && selectedTier != SubscriptionTier.FREE) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = billingCycle == "MONTHLY", onClick = { billingCycle = "MONTHLY" }, label = { Text(strings.subscriptionBillingMonthly) })
                        FilterChip(selected = billingCycle == "ANNUAL", onClick = { billingCycle = "ANNUAL" }, label = { Text(strings.subscriptionBillingAnnual) })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = institutionInput, onValueChange = { institutionInput = it }, label = { Text(strings.subscriptionInstNameHint) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = notesInput, onValueChange = { notesInput = it }, label = { Text(strings.subscriptionNotesHint) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))
                    GradientActionButton(
                        text = "${strings.subscriptionRequestUpgradeButton} (${selectedTier.name})",
                        onClick = { onRequestUpgrade(selectedTier, billingCycle, institutionInput, notesInput) { onDismiss() } },
                        modifier = Modifier.fillMaxWidth().testTag("submit_subscription_upgrade_button")
                    )
                }
            }
        }
    }
}
