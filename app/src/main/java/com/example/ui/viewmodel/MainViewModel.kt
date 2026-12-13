package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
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
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.Conversation
import com.example.data.model.Institution
import com.example.data.model.PostComment
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.VaultProject
import com.example.data.model.VerificationRequest
import com.example.data.remote.InnovaRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: InnovaRepository,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing Firestore stream", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val preferences: StateFlow<AppPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppPreferences())

    val userAccount: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toUiStateFlow()

    val publicProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles(currentUserId).toUiStateFlow()

    val vaultProjects: StateFlow<UiState<List<VaultProject>>> =
        repository.observeVaultProjects(currentUserId).toUiStateFlow()

    val localReceipts: StateFlow<List<VaultReceiptEntity>> =
        repository.observeLocalVaultReceipts(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> =
        repository.observeLocalNotifications(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val posts: StateFlow<UiState<List<CommunityPost>>> =
        repository.observePosts(currentUserId).toUiStateFlow()

    val collaborations: StateFlow<UiState<List<CollaborationRequest>>> =
        repository.observeCollaborations(currentUserId).toUiStateFlow()

    val institutions: StateFlow<UiState<List<Institution>>> =
        repository.observeInstitutions(currentUserId).toUiStateFlow()

    val conversations: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toUiStateFlow()

    private val _selectedPostId = MutableStateFlow<String?>(null)
    val selectedPostComments: StateFlow<UiState<List<PostComment>>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(postId, currentUserId)
        }.toUiStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    val selectedMessages: StateFlow<UiState<List<ChatMessage>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId, currentUserId)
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

    val mySubscriptionRequest: StateFlow<UiState<SubscriptionRequest?>> =
        repository.observeMySubscriptionRequest(currentUserId).toUiStateFlow(initial = UiState.Success(null))

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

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

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private val _draftTitle = MutableStateFlow("")
    val draftTitle: StateFlow<String> = _draftTitle.asStateFlow()

    private val _draftDescription = MutableStateFlow("")
    val draftDescription: StateFlow<String> = _draftDescription.asStateFlow()

    private val _draftCategory = MutableStateFlow("AI & Robotics")
    val draftCategory: StateFlow<String> = _draftCategory.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val prefs = preferencesManager.preferencesFlow.first()
                val result = repository.ensureUserProvisioned(firebaseUser, prefs)
                if (result.isSuccess) {
                    preferencesManager.clearPendingRegistrationSetup()
                } else {
                    val msg = result.exceptionOrNull()?.localizedMessage ?: "Profile sync deferred"
                    Log.w(TAG, "Profile provisioning warning (continuing offline/cached): $msg")
                    _statusMessages.tryEmit(msg)
                }
                _isAdmin.value = repository.checkIsAdmin(currentUserId, firebaseUser)
                syncFcmToken()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e(TAG, "Unexpected startup sync error in MainViewModel", t)
                _statusMessages.tryEmit(t.localizedMessage ?: "Cloud sync unavailable")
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

    fun selectPostForComments(postId: String?) {
        _selectedPostId.value = postId
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    fun selectVaultForReviewers(vaultId: String?) {
        _selectedVaultId.value = vaultId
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
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
            }
        }
    }

    fun setPrivacyAllowMessages(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(
                fields = mapOf("privacyAllowMessages" to enabled)
            )
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update failed")
            }
        }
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
            val authorInst = user?.university ?: "Abbas Laghrour University, Khenchela"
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

    fun deletePost(
        postId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.deletePost(postId)
            if (res.isSuccess) onSuccess()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
        }
    }

    fun toggleLikePost(post: CommunityPost) {
        viewModelScope.launch {
            val res = repository.toggleLikePost(post)
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Like failed")
            }
        }
    }

    fun addComment(postId: String, text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val name = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val res = repository.addComment(postId, name, text)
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
        attachments: List<LocalAttachmentDraft>,
        disclaimerAccepted: Boolean,
        onCreated: (VaultProject) -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val ownerName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"

            val limitedAttachments = attachments.take(10)
            val attachmentHashes = if (limitedAttachments.isNotEmpty()) {
                limitedAttachments.map { draft ->
                    val precomputed = draft.sha256Hex?.takeIf { SecurityHashUtils.isValidSha256Hex(it) }
                    precomputed ?: SecurityHashUtils.sha256Uri(context, draft.uri)
                        ?: SecurityHashUtils.sha256Text(draft.uri.toString())
                }
            } else emptyList()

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
                        maxBytes = FirebaseStorageHelper.MAX_VAULT_BYTES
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

    fun updateVaultAccess(
        projectId: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateVaultAccess(projectId, accessLevel, sharedInstitutions)
            if (res.isSuccess) {
                onUpdated()
            } else {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Access update failed")
            }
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
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not add reviewer")
        }
    }

    fun removeApprovedViewer(
        vaultId: String,
        viewerUid: String,
        onDone: () -> Unit = {}
    ) {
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
            val ownerInst = user?.university ?: "Abbas Laghrour University, Khenchela"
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

    fun applyToCollaboration(collabId: String) {
        viewModelScope.launch {
            val res = repository.applyToCollaboration(collabId)
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Apply failed")
            }
        }
    }

    fun toggleFollowProfile(profile: PublicProfile) {
        viewModelScope.launch {
            val following = currentUserId in profile.followerUids
            val res = repository.toggleFollowProfile(
                targetUserId = profile.userId,
                currentUid = currentUserId,
                currentlyFollowing = following,
                currentFollowersCount = profile.followersCount
            )
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Follow failed")
            }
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
            if (audioFile != null) {
                _isUploadingMedia.value = true
                val up = repository.uploadAudioFile(audioFile, storageFolder)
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
                    maxBytes = FirebaseStorageHelper.MAX_CHAT_BYTES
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
        viewModelScope.launch {
            repository.markMessageRead(conversationId, message)
        }
    }

    fun saveProfile(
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
    ) {
        viewModelScope.launch {
            var finalPhotoUrl = photoUrl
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
                _isUploadingMedia.value = false
                if (up.isFailure) {
                    _statusMessages.tryEmit(up.exceptionOrNull()?.localizedMessage ?: "Avatar upload failed")
                    return@launch
                }
                finalPhotoUrl = up.getOrThrow().downloadUrl
            }

            val skills = skillsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            val interests = interestsRaw.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            val res = repository.updateProfile(
                displayName = displayName,
                profileType = profileType,
                university = university,
                specialization = specialization,
                bio = bio,
                skills = skills,
                interests = interests,
                photoUrl = finalPhotoUrl,
                privacyPublicProfile = privacyPublicProfile,
                privacyAllowMessages = privacyAllowMessages,
                privacyAiConsent = privacyAiConsent,
                privacyAnalyticsOptIn = privacyAnalyticsOptIn,
                biometricLockEnabled = biometricLockEnabled,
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

    fun submitVerification(
        context: Context,
        docLabel: String,
        docUri: Uri?,
        onDone: () -> Unit
    ) {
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

            val res = repository.submitVerificationRequest(
                displayName = displayName,
                university = university,
                profileType = profileType,
                documentLabel = docLabel,
                docUrl = uploadedDocUrl
            )
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Verification failed")
        }
    }

    fun reviewVerification(
        request: VerificationRequest,
        approved: Boolean,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.reviewVerificationRequest(request, approved, notes)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Review action failed")
        }
    }

    fun startCallSession(
        conversation: Conversation,
        callType: CallType,
        onStarted: (CallSession) -> Unit
    ) {
        viewModelScope.launch {
            val user = (userAccount.value as? UiState.Success)?.data
            val initiatorName = user?.displayName ?: firebaseUser.displayName ?: "Innovator"
            val res = repository.startCallSession(conversation, initiatorName, callType)
            res.onSuccess { session ->
                onStarted(session)
            }.onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Could not start call")
            }
        }
    }

    fun updateCallStatus(conversationId: String, callId: String, status: CallStatus) {
        viewModelScope.launch {
            val res = repository.updateCallStatus(conversationId, callId, status)
            if (res.isFailure) {
                _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Call state sync error")
            }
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
            val res = repository.submitSubscriptionRequest(
                displayName = displayName,
                currentTier = currentTier,
                requestedTier = requestedTier,
                billingCycle = billingCycle,
                institutionName = institutionName,
                notes = notes
            )
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Upgrade request failed")
        }
    }

    fun reviewSubscriptionRequest(
        request: SubscriptionRequest,
        approved: Boolean,
        notes: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.reviewSubscriptionRequest(request, approved, notes)
            if (res.isSuccess) onDone()
            else _statusMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Subscription review failed")
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId)
        }
    }

    fun deleteAccount(
        reauthRequiredMessage: String,
        onDeleted: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.deleteAccount(firebaseUser)
            if (res.isSuccess) {
                preferencesManager.setPendingFcmToken(null)
                onDeleted()
            } else {
                val err = res.exceptionOrNull()
                val msg = if (err is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                    reauthRequiredMessage
                } else {
                    err?.localizedMessage ?: reauthRequiredMessage
                }
                _statusMessages.tryEmit(msg)
            }
        }
    }
}
