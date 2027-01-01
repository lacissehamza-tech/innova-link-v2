package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AuthAccountStrings
import com.example.core.search.SearchNormalizer
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.HashUtils
import com.example.core.security.SecurityHashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.core.storage.LocalAttachmentDraft
import com.example.core.storage.MediaUploadKind
import com.example.data.local.AppPreferences
import com.example.data.local.NotificationEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.VaultReceiptEntity
import com.example.data.model.AccessLevel
import com.example.data.model.ApprovedViewer
import com.example.data.model.AttachmentType
import com.example.data.model.AudiencePolicy
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BlockedUserRecord
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.CollaborationApplicant
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.Conversation
import com.example.data.model.FollowRecord
import com.example.data.model.Institution
import com.example.data.model.InstitutionDiscussion
import com.example.data.model.MentorshipRequest
import com.example.data.model.MentorshipStatus
import com.example.data.model.PostComment
import com.example.data.model.ProfileEntry
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.VaultAuditLog
import com.example.data.model.VaultProject
import com.example.data.model.VaultVersion
import com.example.data.model.VerificationRequest
import com.example.data.remote.FirestoreErrorClassifier
import com.example.data.remote.InnovaRepository
import com.example.data.remote.LinkedAuthProviders
import com.example.data.remote.OperationType
import com.example.data.remote.RecentLoginRequiredException
import com.example.data.remote.changeUserPassword
import com.example.data.remote.getLinkedAuthProviders
import com.example.data.remote.linkEmailPasswordAccount
import com.example.data.remote.linkGoogleAccount
import com.example.data.remote.reauthenticateWithEmailPassword
import com.example.data.remote.reauthenticateWithGoogleAccount
import com.example.data.remote.unlinkAuthProvider
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

enum class UsernameCheckState {
    IDLE, CHECKING, AVAILABLE, TAKEN, INVALID
}

sealed class ProvisioningState {
    data object Loading : ProvisioningState()
    data object Ready : ProvisioningState()
    data class Error(val message: String) : ProvisioningState()
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: InnovaRepository,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val _refreshTrigger = MutableStateFlow(0)

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                val classified = FirestoreErrorClassifier.classify(rootError, OperationType.GET)
                Log.w(TAG, "Stream sync issue: category=${classified.category.code}")
                val lang = preferences.value.language
                emit(UiState.Error(classified.localizedMessage(lang)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val preferences: StateFlow<AppPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppPreferences())

    val userAccount: StateFlow<UiState<UserAccount?>> =
        _refreshTrigger.flatMapLatest {
            repository.observeUserAccount(currentUserId)
        }.toUiStateFlow()

    val publicProfiles: StateFlow<UiState<List<PublicProfile>>> =
        _refreshTrigger.flatMapLatest {
            repository.observePublicProfiles(currentUserId)
        }.toUiStateFlow()

    val vaultProjects: StateFlow<UiState<List<VaultProject>>> =
        _refreshTrigger.flatMapLatest {
            repository.observeVaultProjects(currentUserId)
        }.toUiStateFlow()

    val localReceipts: StateFlow<List<VaultReceiptEntity>> =
        repository.observeLocalVaultReceipts(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> =
        repository.observeLocalNotifications(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val pendingOutboxCount: StateFlow<Int> =
        repository.observePendingOutboxCount(currentUserId)
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val _postsLimit = MutableStateFlow(20L)
    val postsLimit: StateFlow<Long> = _postsLimit.asStateFlow()

    val posts: StateFlow<UiState<List<CommunityPost>>> =
        combine(_postsLimit, _refreshTrigger) { limit, _ -> limit }
            .flatMapLatest { limit ->
                repository.observePosts(currentUserId, limit)
            }.toUiStateFlow()

    val collaborations: StateFlow<UiState<List<CollaborationRequest>>> =
        _refreshTrigger.flatMapLatest {
            repository.observeCollaborations(currentUserId)
        }.toUiStateFlow()

    val institutions: StateFlow<UiState<List<Institution>>> =
        _refreshTrigger.flatMapLatest {
            repository.observeInstitutions(currentUserId)
        }.toUiStateFlow()

    val conversations: StateFlow<UiState<List<Conversation>>> =
        _refreshTrigger.flatMapLatest {
            repository.observeConversations(currentUserId)
        }.toUiStateFlow()

    val blockedUsers: StateFlow<List<BlockedUserRecord>> =
        repository.social.observeBlockedUsers(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val mutedUsers: StateFlow<List<BlockedUserRecord>> =
        repository.social.observeMutedUsers(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myFollowing: StateFlow<List<FollowRecord>> =
        repository.social.observeFollowing(currentUserId, currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _selectedPostId = MutableStateFlow<String?>(null)
    val selectedPostComments: StateFlow<UiState<List<PostComment>>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(postId, currentUserId)
        }.toUiStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _messagesLimit = MutableStateFlow(40L)
    val messagesLimit: StateFlow<Long> = _messagesLimit.asStateFlow()

    val selectedMessages: StateFlow<UiState<List<ChatMessage>>> =
        combine(_selectedConversationId, _messagesLimit, _refreshTrigger) { convId, limit, _ -> convId to limit }
            .flatMapLatest { (convId, limit) ->
                if (convId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeMessages(convId, currentUserId, limit)
            }.toUiStateFlow()

    val selectedCallSessions: StateFlow<UiState<List<CallSession>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeCallSessions(convId, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    private val _selectedVaultId = MutableStateFlow<String?>(null)
    val selectedVaultApprovedViewers: StateFlow<UiState<List<ApprovedViewer>>> =
        _selectedVaultId.flatMapLatest { vaultId ->
            if (vaultId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeApprovedViewers(vaultId, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    val selectedVaultVersions: StateFlow<UiState<List<VaultVersion>>> =
        _selectedVaultId.flatMapLatest { vaultId ->
            if (vaultId.isNullOrBlank()) flowOf(emptyList())
            else repository.vaultSecurity.observeVaultVersions(vaultId, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    val selectedVaultAuditLogs: StateFlow<UiState<List<VaultAuditLog>>> =
        _selectedVaultId.flatMapLatest { vaultId ->
            if (vaultId.isNullOrBlank()) flowOf(emptyList())
            else repository.vaultSecurity.observeVaultAuditLogs(vaultId, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    private val _selectedPublicProfileId = MutableStateFlow<String?>(null)
    val selectedPublicProfileId: StateFlow<String?> = _selectedPublicProfileId.asStateFlow()

    val selectedPublicProfile: StateFlow<UiState<PublicProfile?>> =
        _selectedPublicProfileId.flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(null)
            else repository.social.observePublicProfile(uid, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(null))

    val selectedProfileFollowers: StateFlow<UiState<List<FollowRecord>>> =
        _selectedPublicProfileId.flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.social.observeFollowers(uid, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    val selectedProfileFollowing: StateFlow<UiState<List<FollowRecord>>> =
        _selectedPublicProfileId.flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.social.observeFollowing(uid, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    val selectedProfilePublicVaults: StateFlow<UiState<List<VaultProject>>> =
        _selectedPublicProfileId.flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.vaultSecurity.observePublicVaultByOwner(uid, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    private val _selectedCollabIdForApplicants = MutableStateFlow<String?>(null)
    val selectedCollabApplicants: StateFlow<UiState<List<CollaborationApplicant>>> =
        _selectedCollabIdForApplicants.flatMapLatest { collabId ->
            if (collabId.isNullOrBlank()) flowOf(emptyList())
            else repository.social.observeCollabApplicants(collabId, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    private val _selectedInstitutionIdForDiscussion = MutableStateFlow<String?>(null)
    val selectedInstitutionDiscussions: StateFlow<UiState<List<InstitutionDiscussion>>> =
        _selectedInstitutionIdForDiscussion.flatMapLatest { instId ->
            if (instId.isNullOrBlank()) flowOf(emptyList())
            else repository.social.observeInstitutionDiscussions(instId, currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val selectedInstitutionMentorshipRequests: StateFlow<UiState<List<MentorshipRequest>>> =
        combine(_selectedInstitutionIdForDiscussion, institutions, _isAdmin) { instId, instState, admin ->
            Triple(instId, instState, admin)
        }.flatMapLatest { (instId, instState, admin) ->
            if (instId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                val inst = (instState as? UiState.Success)?.data?.firstOrNull { it.id == instId }
                val isOwnerOrAdmin = admin || inst?.ownerId == currentUserId
                repository.mentorship.observeMentorshipRequests(instId, currentUserId, isOwnerOrAdmin)
            }
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    val mySubscriptionRequest: StateFlow<UiState<SubscriptionRequest?>> =
        repository.observeMySubscriptionRequest(currentUserId).toUiStateFlow(initial = UiState.Success(null))

    val pendingVerifications: StateFlow<UiState<List<VerificationRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observePendingVerifications(currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    val pendingSubscriptionRequests: StateFlow<UiState<List<SubscriptionRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observePendingSubscriptionRequests(currentUserId)
        }.toUiStateFlow(initial = UiState.Success(emptyList()))

    private val _isUploadingMedia = MutableStateFlow(false)
    val isUploadingMedia: StateFlow<Boolean> = _isUploadingMedia.asStateFlow()

    private val _linkedProviders = MutableStateFlow(getLinkedAuthProviders(firebaseUser))
    val linkedProviders: StateFlow<LinkedAuthProviders> = _linkedProviders.asStateFlow()

    private val _requiresReauthPrompt = MutableStateFlow(false)
    val requiresReauthPrompt: StateFlow<Boolean> = _requiresReauthPrompt.asStateFlow()

    private val _usernameCheckState = MutableStateFlow(UsernameCheckState.IDLE)
    val usernameCheckState: StateFlow<UsernameCheckState> = _usernameCheckState.asStateFlow()

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private val _draftTitle = MutableStateFlow("")
    val draftTitle: StateFlow<String> = _draftTitle.asStateFlow()

    private val _draftDescription = MutableStateFlow("")
    val draftDescription: StateFlow<String> = _draftDescription.asStateFlow()

    private val _draftCategory = MutableStateFlow("AI & Robotics")
    val draftCategory: StateFlow<String> = _draftCategory.asStateFlow()

    private val _provisioningState = MutableStateFlow<ProvisioningState>(ProvisioningState.Loading)
    val provisioningState: StateFlow<ProvisioningState> = _provisioningState.asStateFlow()

    init {
        runInitialProvisioning()

        // Sync Cloud Firestore notifications into local Room table automatically (re-subscribes on reconnect)
        viewModelScope.launch {
            _refreshTrigger.flatMapLatest {
                repository.social.observeCloudNotifications(currentUserId)
                    .catch { emit(emptyList()) }
            }.collect { items ->
                if (items.isNotEmpty()) {
                    repository.social.syncCloudNotificationsToRoom(currentUserId, items)
                }
            }
        }

        // Keep online presence timestamp updated only when user allows showOnlineStatus
        // and sync per-account consent/security flags to local DataStore for this session.
        viewModelScope.launch {
            val acc = (userAccount.first { it is UiState.Success } as? UiState.Success)?.data
            if (acc != null && acc.userId == currentUserId) {
                preferencesManager.setAiConsentGranted(acc.privacyAiConsent)
                preferencesManager.setAnalyticsOptIn(acc.privacyAnalyticsOptIn)
                preferencesManager.setBiometricEnabled(acc.biometricLockEnabled)
                repository.social.updateOnlinePresence(currentUserId, acc.showOnlineStatus)
            } else {
                repository.social.updateOnlinePresence(currentUserId, true)
            }
        }
    }

    fun refreshAllStreams() {
        _refreshTrigger.value += 1
    }

    fun retryProvisioning() {
        refreshAllStreams()
        runInitialProvisioning()
    }

    private fun runInitialProvisioning() {
        viewModelScope.launch {
            _provisioningState.value = ProvisioningState.Loading
            try {
                val prefs = preferencesManager.preferencesFlow.first()
                val result = repository.ensureUserProvisioned(firebaseUser, prefs)
                if (result.isSuccess) {
                    preferencesManager.clearPendingRegistrationSetup()
                    _provisioningState.value = ProvisioningState.Ready
                } else {
                    val err = result.exceptionOrNull()
                    val msg = if (err != null) {
                        FirestoreErrorClassifier.classify(err, OperationType.WRITE, "users")
                            .localizedMessage(prefs.language)
                    } else {
                        "Sync deferred"
                    }
                    Log.w(TAG, "Profile provisioning deferred (continuing cached)")
                    _provisioningState.value = ProvisioningState.Error(msg)
                }
                _isAdmin.value = repository.checkIsAdmin(currentUserId, firebaseUser)
                _linkedProviders.value = getLinkedAuthProviders(firebaseUser)
                syncFcmToken()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Startup sync deferred in MainViewModel")
                val prefsLang = preferences.value.language
                val msg = FirestoreErrorClassifier.classify(t, OperationType.WRITE, "users")
                    .localizedMessage(prefsLang)
                _provisioningState.value = ProvisioningState.Error(msg)
            }
        }
    }

    fun syncFcmToken() {
        viewModelScope.launch {
            try {
                val messaging = FirebaseBootstrap.safeMessaging()
                val liveToken = if (messaging != null) {
                    withTimeoutOrNull(4000L) {
                        runCatching { messaging.token.await() }.getOrNull()
                    }
                } else null
                val cachedToken = preferencesManager.preferencesFlow.first().pendingFcmToken
                val tokenToSave = liveToken?.takeIf { it.isNotBlank() } ?: cachedToken
                if (!tokenToSave.isNullOrBlank()) {
                    val saved = repository.saveFcmToken(currentUserId, tokenToSave)
                    if (saved.isSuccess && !cachedToken.isNullOrBlank()) {
                        preferencesManager.setPendingFcmToken(null)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "FCM token registration deferred", t)
            }
        }
    }

    fun loadMorePosts() {
        _postsLimit.value = (_postsLimit.value + 20L).coerceAtMost(200L)
    }

    fun loadMoreMessages() {
        _messagesLimit.value = (_messagesLimit.value + 40L).coerceAtMost(300L)
    }

    fun selectPostForComments(postId: String?) {
        _selectedPostId.value = postId
    }

    fun selectConversation(conversationId: String?) {
        _messagesLimit.value = 40L
        _selectedConversationId.value = conversationId
    }

    fun selectVaultForReviewers(vaultId: String?) {
        _selectedVaultId.value = vaultId
    }

    fun selectPublicProfile(uid: String?) {
        _selectedPublicProfileId.value = uid
    }

    fun selectCollabForApplicants(collabId: String?) {
        _selectedCollabIdForApplicants.value = collabId
    }

    fun selectInstitutionForDiscussion(instId: String?) {
        _selectedInstitutionIdForDiscussion.value = instId
    }

    fun checkUsernameAvailability(rawHandle: String, currentSavedHandle: String) {
        val clean = SearchNormalizer.normalizeUsername(rawHandle)
        if (clean.isBlank()) {
            _usernameCheckState.value = UsernameCheckState.IDLE
            return
        }
        if (!SearchNormalizer.isValidUsername(clean)) {
            _usernameCheckState.value = UsernameCheckState.INVALID
            return
        }
        if (clean.equals(currentSavedHandle, ignoreCase = true)) {
            _usernameCheckState.value = UsernameCheckState.AVAILABLE
            return
        }
        viewModelScope.launch {
            _usernameCheckState.value = UsernameCheckState.CHECKING
            val res = repository.social.isUsernameAvailable(clean, currentUserId)
            _usernameCheckState.value = if (res.getOrDefault(false)) {
                UsernameCheckState.AVAILABLE
            } else {
                UsernameCheckState.TAKEN
            }
        }
    }

    fun applyAiDraft(title: String, description: String, category: String?) {
        if (title.isNotBlank()) _draftTitle.value = title
        if (description.isNotBlank()) _draftDescription.value = description
        if (!category.isNullOrBlank()) _draftCategory.value = category
    }

    fun updateDraftFields(title: String, description: String, category: String) {
        _draftTitle.value = title
        _draftDescription.value = description
        _draftCategory.value = category
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(language)
            repository.updateUserSettings(mapOf("preferredLanguage" to language.name))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setBiometricEnabled(enabled)
            repository.updateUserSettings(mapOf("biometricLockEnabled" to enabled))
        }
    }

    fun setAiConsent(granted: Boolean) {
        viewModelScope.launch {
            preferencesManager.setAiConsentGranted(granted)
            repository.updateUserSettings(mapOf("privacyAiConsent" to granted))
        }
    }

    fun setAnalyticsOptIn(optIn: Boolean) {
        viewModelScope.launch {
            preferencesManager.setAnalyticsOptIn(optIn)
            repository.updateUserSettings(mapOf("privacyAnalyticsOptIn" to optIn))
        }
    }

    fun setPrivacyPublicProfile(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(
                fields = mapOf("privacyPublicProfile" to enabled),
                discoverable = enabled
            )
            if (res.isFailure) _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
        }
    }

    fun setPrivacyAllowMessages(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(
                fields = mapOf("privacyAllowMessages" to enabled),
                allowMessages = enabled
            )
            if (res.isFailure) _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
        }
    }

    fun setShowEmailOnProfile(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings(mapOf("showEmailOnProfile" to enabled))
        }
    }

    fun setShowPublicVault(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings(mapOf("showPublicVault" to enabled))
            mirrorPublicProfileFlag("showPublicVault", enabled)
        }
    }

    fun setShowCareerTimeline(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings(mapOf("showCareerTimeline" to enabled))
            mirrorPublicProfileFlag("showCareerTimeline", enabled)
        }
    }

    fun setShowOnlineStatus(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings(mapOf("showOnlineStatus" to enabled))
            mirrorPublicProfileFlag("showOnlineStatus", enabled)
            repository.social.updateOnlinePresence(currentUserId, enabled)
        }
    }

    fun setWhoCanMessage(policy: AudiencePolicy) {
        viewModelScope.launch {
            repository.updateUserSettings(mapOf("whoCanMessage" to policy.name))
            mirrorPublicProfileFlag("whoCanMessage", policy.name)
        }
    }

    fun setWhoCanMention(policy: AudiencePolicy) {
        viewModelScope.launch {
            repository.updateUserSettings(mapOf("whoCanMention" to policy.name))
            mirrorPublicProfileFlag("whoCanMention", policy.name)
        }
    }

    private suspend fun mirrorPublicProfileFlag(key: String, value: Any) {
        val current = (userAccount.value as? UiState.Success)?.data ?: return
        repository.social.updateFullProfile(
            displayName = current.displayName.ifBlank { firebaseUser.displayName ?: "Innovator" },
            usernameRaw = current.username,
            profileType = ProfileType.safeValueOf(current.profileType),
            university = current.university,
            specialization = current.specialization,
            bio = current.bio,
            city = current.city,
            country = current.country,
            spokenLanguages = current.spokenLanguages,
            availabilityStatus = AvailabilityStatus.safeValueOf(current.availabilityStatus),
            skills = current.skills,
            interests = current.interests,
            experience = current.experience,
            education = current.education,
            externalLinks = current.externalLinks,
            photoUrl = current.photoUrl,
            coverUrl = current.coverUrl,
            privacyPublicProfile = current.privacyPublicProfile,
            privacyAllowMessages = current.privacyAllowMessages,
            privacyAiConsent = current.privacyAiConsent,
            privacyAnalyticsOptIn = current.privacyAnalyticsOptIn,
            biometricLockEnabled = current.biometricLockEnabled,
            showEmailOnProfile = current.showEmailOnProfile,
            showPublicVault = if (key == "showPublicVault") value as Boolean else current.showPublicVault,
            showCareerTimeline = if (key == "showCareerTimeline") value as Boolean else current.showCareerTimeline,
            showOnlineStatus = if (key == "showOnlineStatus") value as Boolean else current.showOnlineStatus,
            whoCanMessage = if (key == "whoCanMessage") AudiencePolicy.safeValueOf(value as String) else AudiencePolicy.safeValueOf(current.whoCanMessage),
            whoCanMention = if (key == "whoCanMention") AudiencePolicy.safeValueOf(value as String) else AudiencePolicy.safeValueOf(current.whoCanMention),
            preferredLanguage = AppLanguage.fromCode(current.preferredLanguage)
        )
    }

    fun seedUniversityEcosystem() {
        viewModelScope.launch {
            val name = (userAccount.value as? UiState.Success)?.data?.displayName
                ?: firebaseUser.displayName
                ?: "Innovator"
            val result = repository.seedEcosystemIfNeeded(currentUserId, name)
            _statusMessages.tryEmit(
                if (result.isSuccess) "Ecosystem loaded" else result.exceptionOrNull()?.localizedMessage ?: "Error"
            )
        }
    }

    fun createPost(
        context: Context,
        title: String,
        content: String,
        category: String,
        hashtagsRaw: String,
        attachment: LocalAttachmentDraft?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val authorName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val authorRole = user?.profileType ?: ProfileType.STUDENT.name
            val authorInst = user?.university.orEmpty()
            val tags = hashtagsRaw.split(" ", ",", "،").filter { it.isNotBlank() }

            var uploadedLabel = attachment?.displayName
            var uploadedUrl: String? = null
            if (attachment != null) {
                _isUploadingMedia.value = true
                val uploadRes = repository.uploadMediaUri(
                    context = context,
                    uri = attachment.uri,
                    storageFolder = "posts/$currentUserId",
                    preferredName = attachment.displayName,
                    kind = attachment.kind,
                    maxBytes = FirebaseStorageHelper.MAX_POST_BYTES
                )
                _isUploadingMedia.value = false
                if (uploadRes.isFailure) {
                    _statusMessages.tryEmit(uploadRes.exceptionOrNull()?.localizedMessage ?: "Media upload failed")
                    return@launch
                }
                val uploaded = uploadRes.getOrThrow()
                uploadedLabel = uploaded.fileName
                uploadedUrl = uploaded.downloadUrl
            }

            val res = repository.createPost(
                authorName = authorName,
                authorRole = authorRole,
                authorInstitution = authorInst,
                title = title,
                content = content,
                category = category,
                hashtags = tags,
                imageLabel = uploadedLabel,
                imageUrl = uploadedUrl
            )
            if (res.isSuccess) {
                _draftTitle.value = ""
                _draftDescription.value = ""
                onSuccess()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to publish")
            }
        }
    }

    fun updatePost(
        postId: String,
        title: String,
        content: String,
        category: String,
        hashtagsRaw: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val tags = hashtagsRaw.split(" ", ",", "،").filter { it.isNotBlank() }
            val res = repository.updatePost(
                postId = postId,
                title = title,
                content = content,
                category = category,
                hashtags = tags
            )
            if (res.isSuccess) onSuccess()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
        }
    }

    fun deletePost(postId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deletePost(postId)
            if (res.isSuccess) onSuccess()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
        }
    }

    fun toggleLikePost(post: CommunityPost) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val likerName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val res = repository.toggleLikePost(post, likerName)
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Like failed")
            }
        }
    }

    fun addComment(
        postId: String,
        text: String,
        postAuthorId: String = "",
        postTitle: String = "",
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val name = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val res = repository.addComment(postId, name, text, postAuthorId, postTitle)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Comment failed")
        }
    }

    fun submitVaultProject(
        context: Context,
        title: String,
        description: String,
        category: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        coInventors: List<PublicProfile> = emptyList(),
        ndaRequired: Boolean = false,
        attachments: List<LocalAttachmentDraft>,
        disclaimerAccepted: Boolean,
        onCreated: (VaultProject) -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val ownerName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"

            val limitedAttachments = attachments.take(10)
            val attachmentHashes = if (limitedAttachments.isNotEmpty()) {
                val computed = mutableListOf<String>()
                for (draft in limitedAttachments) {
                    val precomputed = draft.sha256Hex?.takeIf { SecurityHashUtils.isValidSha256Hex(it) }
                    val realHash = precomputed ?: SecurityHashUtils.sha256Uri(context, draft.uri)
                    if (realHash == null || !SecurityHashUtils.isValidSha256Hex(realHash)) {
                        _statusMessages.tryEmit("Unable to read attachment bytes for SHA-256 hashing: ${draft.displayName}")
                        return@launch
                    }
                    computed.add(realHash)
                }
                computed
            } else emptyList()

            val vaultUploadMetadata = FirebaseStorageHelper.formatVaultAccessMetadata(
                ownerUid = currentUserId,
                authorizedViewerUids = coInventors.map { it.userId },
                isPublicReadable = accessLevel == AccessLevel.PUBLIC
            )

            val uploadedNames = mutableListOf<String>()
            val uploadedUrls = mutableListOf<String>()
            if (limitedAttachments.isNotEmpty()) {
                _isUploadingMedia.value = true
                for (item in limitedAttachments) {
                    val uploadRes = repository.uploadMediaUri(
                        context = context,
                        uri = item.uri,
                        storageFolder = "vault_projects/$currentUserId",
                        preferredName = item.displayName,
                        kind = item.kind,
                        maxBytes = FirebaseStorageHelper.MAX_VAULT_BYTES,
                        customMetadata = vaultUploadMetadata
                    )
                    if (uploadRes.isFailure) {
                        _isUploadingMedia.value = false
                        _statusMessages.tryEmit(uploadRes.exceptionOrNull()?.localizedMessage ?: "Attachment upload failed")
                        return@launch
                    }
                    val ok = uploadRes.getOrThrow()
                    uploadedNames.add(ok.fileName)
                    uploadedUrls.add(ok.downloadUrl)
                }
                _isUploadingMedia.value = false
            }

            val refCode = HashUtils.generateVaultReferenceCode()
            val res = repository.createVaultProject(
                ownerName = ownerName,
                title = title,
                description = description,
                category = category,
                accessLevel = accessLevel,
                sharedInstitutions = sharedInstitutions,
                coInventorUids = coInventors.map { it.userId },
                coInventorNames = coInventors.map { it.displayName },
                ndaRequired = ndaRequired,
                attachmentNames = uploadedNames,
                attachmentUrls = uploadedUrls,
                attachmentHashes = attachmentHashes,
                referenceCodeOverride = refCode,
                disclaimerAccepted = disclaimerAccepted
            )
            res.onSuccess { created ->
                _draftTitle.value = ""
                _draftDescription.value = ""
                onCreated(created)
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Failed to register project")
            }
        }
    }

    fun createVaultVersion(
        context: Context,
        vault: VaultProject,
        newTitle: String,
        newDescription: String,
        notes: String,
        newAttachments: List<LocalAttachmentDraft>,
        onCreated: (VaultVersion) -> Unit
    ) {
        viewModelScope.launch {
            val limited = newAttachments.take(10)
            val newHashes = if (limited.isNotEmpty()) {
                val computed = mutableListOf<String>()
                for (draft in limited) {
                    val precomputed = draft.sha256Hex?.takeIf { SecurityHashUtils.isValidSha256Hex(it) }
                    val realHash = precomputed ?: SecurityHashUtils.sha256Uri(context, draft.uri)
                    if (realHash == null || !SecurityHashUtils.isValidSha256Hex(realHash)) {
                        _statusMessages.tryEmit("Unable to read attachment bytes for SHA-256 hashing: ${draft.displayName}")
                        return@launch
                    }
                    computed.add(realHash)
                }
                computed
            } else vault.attachmentHashes

            val vaultVersionMetadata = FirebaseStorageHelper.formatVaultAccessMetadata(
                ownerUid = currentUserId,
                authorizedViewerUids = vault.coInventorUids,
                isPublicReadable = vault.accessLevel == AccessLevel.PUBLIC.name
            )

            val uploadedNames = mutableListOf<String>()
            val uploadedUrls = mutableListOf<String>()
            if (limited.isNotEmpty()) {
                _isUploadingMedia.value = true
                for (item in limited) {
                    val up = repository.uploadMediaUri(
                        context = context,
                        uri = item.uri,
                        storageFolder = "vault_projects/$currentUserId",
                        preferredName = item.displayName,
                        kind = item.kind,
                        maxBytes = FirebaseStorageHelper.MAX_VAULT_BYTES,
                        customMetadata = vaultVersionMetadata
                    )
                    if (up.isFailure) {
                        _isUploadingMedia.value = false
                        _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Upload failed")
                        return@launch
                    }
                    val ok = up.getOrThrow()
                    uploadedNames.add(ok.fileName)
                    uploadedUrls.add(ok.downloadUrl)
                }
                _isUploadingMedia.value = false
            }

            val res = repository.vaultSecurity.createVaultVersion(
                vault = vault,
                newTitle = newTitle,
                newDescription = newDescription,
                notes = notes,
                attachmentNames = if (limited.isNotEmpty()) uploadedNames else vault.attachmentNames,
                attachmentUrls = if (limited.isNotEmpty()) uploadedUrls else vault.attachmentUrls,
                attachmentHashes = newHashes
            )
            res.onSuccess(onCreated)
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to save new version") }
        }
    }

    fun logVaultAudit(vaultId: String, action: String, details: String = "", ndaAccepted: Boolean = false) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val actorName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            repository.vaultSecurity.logVaultAudit(vaultId, actorName, action, details, ndaAccepted)
        }
    }

    fun verifyVaultCertificate(query: String, onResult: (VaultProject?) -> Unit) {
        viewModelScope.launch {
            val res = repository.vaultSecurity.verifyVaultCertificate(query, currentUserId)
            res.onSuccess(onResult)
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Verification error") }
        }
    }

    fun updateVaultAccess(
        projectId: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateVaultAccess(projectId, accessLevel, sharedInstitutions)
            if (res.isSuccess) onUpdated()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Access update failed")
        }
    }

    fun addApprovedViewer(
        vaultId: String,
        viewerUid: String,
        viewerName: String,
        viewerRole: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.addApprovedViewer(vaultId, viewerUid, viewerName, viewerRole)
            if (res.isSuccess) {
                logVaultAudit(vaultId, "VIEWER_ADDED", viewerName)
                onDone()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not add reviewer")
            }
        }
    }

    fun removeApprovedViewer(vaultId: String, viewerUid: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.removeApprovedViewer(vaultId, viewerUid)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not remove reviewer")
        }
    }

    fun createCollaboration(
        projectTitle: String,
        summary: String,
        rolesRaw: String,
        skillsRaw: String,
        targetAudience: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val ownerName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val ownerInst = user?.university.orEmpty()
            val roles = rolesRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            val skills = skillsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            val res = repository.createCollaboration(
                ownerName = ownerName,
                ownerInstitution = ownerInst,
                projectTitle = projectTitle,
                summary = summary,
                neededRoles = roles,
                neededSkills = skills,
                targetAudience = targetAudience
            )
            if (res.isSuccess) onSuccess()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to post collaboration")
        }
    }

    fun applyToCollaboration(collabId: String, message: String = "", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val fallbackName = firebaseUser.displayName ?: "Innovator"
            val res = repository.social.submitCollabApplicant(collabId, user, fallbackName, message)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Apply failed")
        }
    }

    fun reviewCollabApplicant(
        collabId: String,
        applicantUid: String,
        projectTitle: String,
        status: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.social.reviewCollabApplicant(collabId, applicantUid, projectTitle, status)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Review failed")
        }
    }

    fun submitMentorshipRequest(
        institution: Institution,
        projectTitle: String,
        domain: String,
        university: String,
        specialization: String,
        summary: String,
        successMessage: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val requesterName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val res = repository.mentorship.submitMentorshipRequest(
                institutionId = institution.id,
                institutionName = institution.name,
                requesterName = requesterName,
                requesterUniversity = university.ifBlank { user?.university.orEmpty() },
                requesterSpecialization = specialization.ifBlank { user?.specialization.orEmpty() },
                projectTitle = projectTitle,
                domain = domain,
                summary = summary
            )
            if (res.isSuccess) {
                _statusMessages.tryEmit(successMessage)
                onDone()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Mentorship request failed")
            }
        }
    }

    fun reviewMentorshipRequest(
        institutionId: String,
        request: MentorshipRequest,
        nextStatus: MentorshipStatus,
        reviewerNotes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.mentorship.reviewMentorshipRequest(institutionId, request, nextStatus, reviewerNotes)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Review update failed")
        }
    }

    fun cancelMentorshipRequest(
        institutionId: String,
        requestId: String,
        successMessage: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.mentorship.cancelMentorshipRequest(institutionId, requestId)
            if (res.isSuccess) {
                _statusMessages.tryEmit(successMessage)
                onDone()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Cancel failed")
            }
        }
    }

    fun postInstitutionDiscussion(institutionId: String, text: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val authorName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val authorRole = user?.profileType ?: ProfileType.STUDENT.name
            val res = repository.social.postInstitutionDiscussion(institutionId, authorName, authorRole, text)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Post failed")
        }
    }

    fun deleteInstitutionDiscussion(institutionId: String, msgId: String) {
        viewModelScope.launch {
            val res = repository.social.deleteInstitutionDiscussion(institutionId, msgId)
            if (res.isFailure) _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
        }
    }

    fun toggleFollowProfile(profile: PublicProfile) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val fallbackName = firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@") ?: "Innovator"
            val fallbackPhoto = firebaseUser.photoUrl?.toString().orEmpty()
            val res = repository.social.toggleFollowProfile(profile, user, fallbackName, fallbackPhoto)
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Follow failed")
            }
        }
    }

    fun blockUser(targetUid: String, displayName: String, photoUrl: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.social.blockUser(targetUid, displayName, photoUrl)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Block failed")
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            val res = repository.social.unblockUser(targetUid)
            if (res.isFailure) _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Unblock failed")
        }
    }

    fun muteUser(targetUid: String, displayName: String, photoUrl: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.social.muteUser(targetUid, displayName, photoUrl)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Mute failed")
        }
    }

    fun unmuteUser(targetUid: String) {
        viewModelScope.launch {
            val res = repository.social.unmuteUser(targetUid)
            if (res.isFailure) _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Unmute failed")
        }
    }

    fun toggleFollowInstitution(institution: Institution) {
        viewModelScope.launch {
            val res = repository.toggleFollowInstitution(institution)
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Follow failed")
            }
        }
    }

    fun startConversation(
        title: String,
        type: String,
        otherMemberUids: List<String>,
        otherMemberNames: List<String>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (type == "PRIVATE" && otherMemberUids.size == 1) {
                val otherUid = otherMemberUids.first()
                val existing = (conversations.value as? UiState.Success)?.data?.firstOrNull { conv ->
                    conv.type == "PRIVATE" &&
                        otherUid in conv.memberUids &&
                        currentUserId in conv.memberUids
                }
                if (existing != null) {
                    _selectedConversationId.value = existing.id
                    onCreated(existing.id)
                    return@launch
                }
            }
            val user = (userAccount.value as? UiState.Success)?.data
            val myName = user?.displayName
                ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@")
                ?: "Innovator"
            val res = repository.createConversation(
                title = title,
                type = type,
                memberUids = otherMemberUids,
                memberNames = (otherMemberNames + myName).distinct()
            )
            res.onSuccess { id ->
                _selectedConversationId.value = id
                onCreated(id)
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Chat creation failed")
            }
        }
    }

    fun sendMessage(
        context: Context,
        conversation: Conversation,
        text: String,
        attachmentType: AttachmentType = AttachmentType.TEXT,
        attachmentLabel: String? = null,
        attachmentUri: Uri? = null,
        audioFile: File? = null,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val senderName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            var resolvedLabel = attachmentLabel
            var resolvedUrl: String? = null

            val storageFolder = "chats/${conversation.id}/$currentUserId"
            val memberMetadata = FirebaseStorageHelper.formatChatMemberMetadata(conversation.memberUids)
            if (audioFile != null) {
                _isUploadingMedia.value = true
                val up = repository.uploadAudioFile(audioFile, storageFolder, memberMetadata)
                _isUploadingMedia.value = false
                if (up.isFailure) {
                    _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Audio upload failed")
                    return@launch
                }
                val ok = up.getOrThrow()
                resolvedLabel = ok.fileName
                resolvedUrl = ok.downloadUrl
            } else if (attachmentUri != null) {
                val kind = if (attachmentType == AttachmentType.IMAGE) MediaUploadKind.IMAGE else MediaUploadKind.IMAGE_OR_PDF
                _isUploadingMedia.value = true
                val up = repository.uploadMediaUri(
                    context = context,
                    uri = attachmentUri,
                    storageFolder = storageFolder,
                    preferredName = attachmentLabel ?: "attachment",
                    kind = kind,
                    maxBytes = FirebaseStorageHelper.MAX_CHAT_BYTES,
                    customMetadata = memberMetadata
                )
                _isUploadingMedia.value = false
                if (up.isFailure) {
                    _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Media upload failed")
                    return@launch
                }
                val ok = up.getOrThrow()
                resolvedLabel = ok.fileName
                resolvedUrl = ok.downloadUrl
            }

            val res = repository.sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = text,
                attachmentType = attachmentType,
                attachmentLabel = resolvedLabel,
                attachmentUrl = resolvedUrl
            )
            if (res.isSuccess) onSent()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Send failed")
        }
    }

    fun markMessageRead(conversationId: String, message: ChatMessage) {
        viewModelScope.launch { repository.markMessageRead(conversationId, message) }
    }

    fun saveFullProfile(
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
    ) {
        viewModelScope.launch {
            var finalPhotoUrl = photoUrl
            var finalCoverUrl = coverUrl

            if (pendingAvatarUri != null) {
                _isUploadingMedia.value = true
                val up = repository.uploadMediaUri(
                    context = context,
                    uri = pendingAvatarUri,
                    storageFolder = "users/$currentUserId/avatar",
                    preferredName = "avatar.jpg",
                    kind = MediaUploadKind.IMAGE,
                    maxBytes = FirebaseStorageHelper.MAX_AVATAR_BYTES
                )
                if (up.isFailure) {
                    _isUploadingMedia.value = false
                    _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Avatar upload failed")
                    return@launch
                }
                finalPhotoUrl = up.getOrThrow().downloadUrl
            }

            if (pendingCoverUri != null) {
                _isUploadingMedia.value = true
                val up = repository.uploadMediaUri(
                    context = context,
                    uri = pendingCoverUri,
                    storageFolder = "users/$currentUserId/cover",
                    preferredName = "cover.jpg",
                    kind = MediaUploadKind.IMAGE,
                    maxBytes = FirebaseStorageHelper.MAX_COVER_BYTES
                )
                _isUploadingMedia.value = false
                if (up.isFailure) {
                    _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Cover upload failed")
                    return@launch
                }
                finalCoverUrl = up.getOrThrow().downloadUrl
            } else {
                _isUploadingMedia.value = false
            }

            val skills = skillsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            val interests = interestsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            val res = repository.social.updateFullProfile(
                displayName = displayName,
                usernameRaw = username,
                profileType = profileType,
                university = university,
                specialization = specialization,
                bio = bio,
                city = city,
                country = country,
                spokenLanguages = spokenLanguages,
                availabilityStatus = availabilityStatus,
                skills = skills,
                interests = interests,
                experience = experience,
                education = education,
                externalLinks = externalLinks,
                photoUrl = finalPhotoUrl,
                coverUrl = finalCoverUrl,
                privacyPublicProfile = privacyPublicProfile,
                privacyAllowMessages = privacyAllowMessages,
                privacyAiConsent = privacyAiConsent,
                privacyAnalyticsOptIn = privacyAnalyticsOptIn,
                biometricLockEnabled = biometricLockEnabled,
                showEmailOnProfile = showEmailOnProfile,
                showPublicVault = showPublicVault,
                showCareerTimeline = showCareerTimeline,
                showOnlineStatus = showOnlineStatus,
                whoCanMessage = whoCanMessage,
                whoCanMention = whoCanMention,
                preferredLanguage = preferredLanguage
            )
            if (res.isSuccess) {
                preferencesManager.setLanguage(preferredLanguage)
                preferencesManager.setAiConsentGranted(privacyAiConsent)
                preferencesManager.setAnalyticsOptIn(privacyAnalyticsOptIn)
                preferencesManager.setBiometricEnabled(biometricLockEnabled)
                onSaved()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
            }
        }
    }

    fun submitVerification(context: Context, docLabel: String, docUri: Uri?, onDone: () -> Unit) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val displayName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val university = user?.university ?: ""
            val profileType = ProfileType.safeValueOf(user?.profileType)

            var uploadedDocUrl: String? = null
            if (docUri != null) {
                _isUploadingMedia.value = true
                val fileName = FirebaseStorageHelper.queryDisplayName(context, docUri, "verification.pdf")
                val up = repository.uploadMediaUri(
                    context = context,
                    uri = docUri,
                    storageFolder = "verifications/$currentUserId",
                    preferredName = fileName,
                    kind = MediaUploadKind.IMAGE_OR_PDF,
                    maxBytes = FirebaseStorageHelper.MAX_VERIFICATION_BYTES
                )
                _isUploadingMedia.value = false
                if (up.isFailure) {
                    _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Document upload failed")
                    return@launch
                }
                uploadedDocUrl = up.getOrThrow().downloadUrl
            }

            val res = repository.submitVerificationRequest(displayName, university, profileType, docLabel, uploadedDocUrl)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Verification failed")
        }
    }

    fun reviewVerification(request: VerificationRequest, approved: Boolean, notes: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.reviewVerificationRequest(request, approved, notes)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Review action failed")
        }
    }

    fun startCallSession(conversation: Conversation, callType: CallType, onStarted: (CallSession) -> Unit) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val initiatorName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val res = repository.startCallSession(conversation, initiatorName, callType)
            res.onSuccess(onStarted)
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Could not start call") }
        }
    }

    fun updateCallStatus(conversationId: String, callId: String, status: CallStatus) {
        viewModelScope.launch {
            val res = repository.updateCallStatus(conversationId, callId, status)
            if (res.isFailure) _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Call state sync error")
        }
    }

    fun submitSubscriptionUpgrade(
        requestedTier: SubscriptionTier,
        billingCycle: String,
        institutionName: String,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val displayName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val currentTier = SubscriptionTier.safeValueOf(user?.subscriptionTier)
            val res = repository.submitSubscriptionRequest(displayName, currentTier, requestedTier, billingCycle, institutionName, notes)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Upgrade request failed")
        }
    }

    fun reviewSubscriptionRequest(request: SubscriptionRequest, approved: Boolean, notes: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.reviewSubscriptionRequest(request, approved, notes)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Subscription review failed")
        }
    }

    fun changePassword(
        currentPassword: String?,
        newPassword: String,
        strings: AuthAccountStrings,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = changeUserPassword(firebaseUser, currentPassword, newPassword, strings)
            if (res.isSuccess) {
                _linkedProviders.value = getLinkedAuthProviders(firebaseUser)
                _statusMessages.tryEmit(successMessage)
                onSuccess()
            } else {
                val err = res.exceptionOrNull()
                if (err?.cause is FirebaseAuthRecentLoginRequiredException || err is FirebaseAuthRecentLoginRequiredException) {
                    _requiresReauthPrompt.value = true
                }
                _statusMessages.tryEmit(err?.localizedMessage ?: strings.errorRequiresRecentLogin)
            }
        }
    }

    fun linkEmailPassword(
        email: String,
        password: String,
        strings: AuthAccountStrings,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = linkEmailPasswordAccount(firebaseUser, email, password, strings)
            if (res.isSuccess) {
                _linkedProviders.value = getLinkedAuthProviders(firebaseUser)
                _statusMessages.tryEmit(successMessage)
                onSuccess()
            } else {
                val err = res.exceptionOrNull()
                if (err?.cause is FirebaseAuthRecentLoginRequiredException || err is FirebaseAuthRecentLoginRequiredException) {
                    _requiresReauthPrompt.value = true
                }
                _statusMessages.tryEmit(err?.localizedMessage ?: strings.errorInvalidCredentials)
            }
        }
    }

    fun linkGoogle(
        context: Context,
        credentialManager: CredentialManager?,
        strings: AuthAccountStrings,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = linkGoogleAccount(context, firebaseUser, credentialManager, strings)
            if (res.isSuccess) {
                _linkedProviders.value = getLinkedAuthProviders(firebaseUser)
                _statusMessages.tryEmit(successMessage)
                onSuccess()
            } else {
                val err = res.exceptionOrNull()
                if (err?.cause is FirebaseAuthRecentLoginRequiredException || err is FirebaseAuthRecentLoginRequiredException) {
                    _requiresReauthPrompt.value = true
                }
                _statusMessages.tryEmit(err?.localizedMessage ?: strings.errorCredentialAlreadyInUse)
            }
        }
    }

    fun unlinkProvider(
        providerId: String,
        strings: AuthAccountStrings,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = unlinkAuthProvider(firebaseUser, providerId, strings)
            if (res.isSuccess) {
                _linkedProviders.value = getLinkedAuthProviders(firebaseUser)
                _statusMessages.tryEmit(successMessage)
                onSuccess()
            } else {
                val err = res.exceptionOrNull()
                if (err?.cause is FirebaseAuthRecentLoginRequiredException || err is FirebaseAuthRecentLoginRequiredException) {
                    _requiresReauthPrompt.value = true
                }
                _statusMessages.tryEmit(err?.localizedMessage ?: strings.errorCannotUnlinkLastProvider)
            }
        }
    }

    fun reauthenticateWithPassword(
        password: String,
        strings: AuthAccountStrings,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = reauthenticateWithEmailPassword(firebaseUser, password, strings)
            if (res.isSuccess) {
                _requiresReauthPrompt.value = false
                _statusMessages.tryEmit(successMessage)
                onSuccess()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: strings.errorInvalidCredentials)
            }
        }
    }

    fun reauthenticateWithGoogle(
        context: Context,
        credentialManager: CredentialManager?,
        strings: AuthAccountStrings,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = reauthenticateWithGoogleAccount(context, firebaseUser, credentialManager, strings)
            if (res.isSuccess) {
                _requiresReauthPrompt.value = false
                _statusMessages.tryEmit(successMessage)
                onSuccess()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: strings.errorRequiresRecentLogin)
            }
        }
    }

    fun dismissReauthPrompt() {
        _requiresReauthPrompt.value = false
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId)
        }
    }

    fun submitContentReport(
        context: Context,
        targetType: ReportTargetType,
        targetId: String,
        targetOwnerUid: String,
        reason: ReportReason,
        details: String,
        successMessage: String,
        queuedOfflineMessage: String,
        errorMessage: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.submitContentReport(
                context = context,
                targetType = targetType,
                targetId = targetId,
                targetOwnerUid = targetOwnerUid,
                reason = reason,
                details = details
            )
            if (res.isSuccess) {
                val sentImmediately = res.getOrDefault(true)
                _statusMessages.tryEmit(if (sentImmediately) successMessage else queuedOfflineMessage)
                onDone()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: errorMessage)
            }
        }
    }

    fun deleteAccount(
        credentialManager: CredentialManager? = null,
        reauthRequiredMessage: String,
        onDeleted: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.deleteAccount(firebaseUser, credentialManager)
            if (res.isSuccess) {
                preferencesManager.clearSessionScopedPreferences()
                onDeleted()
            } else {
                val err = res.exceptionOrNull()
                val needsReauth = err is FirebaseAuthRecentLoginRequiredException ||
                    err?.cause is FirebaseAuthRecentLoginRequiredException ||
                    err is RecentLoginRequiredException
                if (needsReauth) {
                    _requiresReauthPrompt.value = true
                }
                val msg = if (needsReauth) {
                    reauthRequiredMessage
                } else {
                    err?.localizedMessage ?: reauthRequiredMessage
                }
                _statusMessages.tryEmit(msg)
            }
        }
    }
}
