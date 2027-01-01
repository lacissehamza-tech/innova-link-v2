package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.search.SearchNormalizer
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.HashUtils
import com.example.core.security.SecurityHashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.core.storage.MediaUploadKind
import com.example.core.storage.StorageUploadResult
import com.example.data.local.AppPreferences
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.local.OutboxDao
import com.example.data.local.OutboxEntity
import com.example.data.local.PostDao
import com.example.data.local.PostEntity
import com.example.data.local.SyncState
import com.example.data.local.UserProfileDao
import com.example.data.local.UserProfileEntity
import com.example.data.local.VaultReceiptDao
import com.example.data.local.VaultReceiptEntity
import com.example.data.model.AccessLevel
import com.example.data.model.ApprovedViewer
import com.example.data.model.AttachmentType
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.CollabStatus
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.ContentReport
import com.example.data.model.Conversation
import com.example.data.model.Institution
import com.example.data.model.InstitutionType
import com.example.data.model.PartnershipStatus
import com.example.data.model.PostComment
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserAccount
import com.example.data.model.VaultProject
import com.example.data.model.VerificationRequest
import com.example.data.sync.OutboxSyncScheduler
import org.json.JSONObject
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private const val TAG = "InnovaRepo"
private const val STARTUP_SYNC_TIMEOUT_MS = 6000L
private const val PENDING_REGISTRATION_TTL_MS = 15L * 60L * 1000L
private const val RECENT_LOGIN_MAX_AGE_SECONDS = 240L
const val GOOGLE_PENDING_REGISTRATION_MARKER = "__google__"

class RecentLoginRequiredException(message: String) : Exception(message)

class InnovaRepository(
    private val db: FirebaseFirestore,
    private val vaultReceiptDao: VaultReceiptDao,
    private val notificationDao: NotificationDao,
    private val auth: FirebaseAuth? = FirebaseBootstrap.safeFirebaseAuth(),
    private val storage: FirebaseStorage? = FirebaseBootstrap.safeStorage(),
    private val functions: FirebaseFunctions? = FirebaseBootstrap.safeFunctions(),
    private val userProfileDao: UserProfileDao? = null,
    private val postDao: PostDao? = null,
    private val outboxDao: OutboxDao? = null
) {
    constructor(
        context: Context,
        vaultReceiptDao: VaultReceiptDao,
        notificationDao: NotificationDao
    ) : this(
        db = FirebaseBootstrap.safeFirestore(
            context.applicationContext.getString(R.string.firestore_database_id)
        ) ?: throw IllegalStateException("Firestore unavailable"),
        vaultReceiptDao = vaultReceiptDao,
        notificationDao = notificationDao
    )

    val social: ProfileSocialRepository by lazy {
        ProfileSocialRepository(db = db, notificationDao = notificationDao, auth = auth)
    }

    val vaultSecurity: VaultSecurityRepository by lazy {
        VaultSecurityRepository(db = db, auth = auth)
    }

    val mentorship: MentorshipRepository by lazy {
        MentorshipRepository(db = db, social = social, auth = auth)
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun <T> Flow<T>.logAndRethrowFirestoreError(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth?.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> {
        val path = "users/$uid"
        return db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                val account = snapshot.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (account != null && account.userId == uid && userProfileDao != null) {
                    try {
                        userProfileDao.upsert(
                            UserProfileEntity(
                                uid = uid,
                                displayName = account.displayName,
                                username = account.username,
                                email = account.email,
                                photoUrl = account.photoUrl,
                                coverUrl = account.coverUrl,
                                profileType = account.profileType,
                                university = account.university,
                                specialization = account.specialization,
                                bio = account.bio,
                                verificationStatus = account.verificationStatus,
                                syncState = SyncState.SYNCED,
                                updatedAt = account.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        // Local cache write failure must not break live Firestore stream.
                    }
                }
                account
            }
            .logAndRethrowFirestoreError(OperationType.GET, path, uid)
    }

    fun observePublicProfiles(uid: String): Flow<List<PublicProfile>> {
        val path = "public_profiles"
        return db.collection(path)
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PublicProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.followersCount }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeVaultProjects(uid: String): Flow<List<VaultProject>> {
        val path = "innovation_vault"
        return db.collection(path)
            .whereEqualTo("ownerUid", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VaultProject::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.effectiveTimestamp ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeLocalVaultReceipts(uid: String): Flow<List<VaultReceiptEntity>> =
        vaultReceiptDao.observeReceipts(uid)

    fun observeLocalNotifications(uid: String): Flow<List<NotificationEntity>> =
        notificationDao.observeNotifications(uid)

    fun observeLocalUserProfile(uid: String): Flow<UserProfileEntity?>? =
        userProfileDao?.observeProfile(uid)

    fun observeLocalPosts(limit: Int = 20): Flow<List<PostEntity>>? =
        postDao?.observePosts(limit)

    fun observePendingOutboxCount(uid: String): Flow<Int> =
        outboxDao?.observePendingCount(uid) ?: kotlinx.coroutines.flow.flowOf(0)

    fun observePosts(uid: String, limit: Long = 20L): Flow<List<CommunityPost>> {
        val path = "posts"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .limit(limit.coerceIn(10L, 200L))
            .snapshots()
            .map { snapshot ->
                val posts = snapshot.toObjects(
                    CommunityPost::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                if (postDao != null && posts.isNotEmpty()) {
                    try {
                        postDao.upsertAll(
                            posts.filter { it.id.isNotBlank() }.map { p ->
                                PostEntity(
                                    id = p.id,
                                    authorId = p.authorId,
                                    authorName = p.authorName,
                                    authorRole = p.authorRole,
                                    authorInstitution = p.authorInstitution,
                                    title = p.title,
                                    content = p.content,
                                    category = p.category,
                                    hashtagsJoined = p.hashtags.joinToString(" "),
                                    imageUrl = p.imageUrl,
                                    imageLabel = p.imageLabel,
                                    likesCount = p.likesCount,
                                    commentsCount = p.commentsCount,
                                    trendingScore = p.trendingScore,
                                    syncState = SyncState.SYNCED,
                                    updatedAt = p.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        // Local cache write failure must not break live Firestore stream.
                    }
                }
                posts
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeComments(postId: String, uid: String): Flow<List<PostComment>> {
        val path = "posts/$postId/comments"
        return db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PostComment::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeCollaborations(uid: String): Flow<List<CollaborationRequest>> {
        val path = "collaborations"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CollaborationRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeInstitutions(uid: String): Flow<List<Institution>> {
        val path = "institutions"
        return db.collection(path)
            .whereEqualTo("publicListing", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Institution::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.name }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeConversations(uid: String): Flow<List<Conversation>> {
        val path = "conversations"
        return db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Conversation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeMessages(conversationId: String, uid: String, limit: Long = 40L): Flow<List<ChatMessage>> {
        val path = "conversations/$conversationId/messages"
        return db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .limit(limit.coerceIn(15L, 300L))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChatMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observePendingVerifications(uid: String): Flow<List<VerificationRequest>> {
        val path = "verification_requests"
        return db.collection(path)
            .whereEqualTo("status", "PENDING")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VerificationRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeMySubscriptionRequest(uid: String): Flow<SubscriptionRequest?> {
        val path = "subscription_requests/$uid"
        return db.collection("subscription_requests").document(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    SubscriptionRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .logAndRethrowFirestoreError(OperationType.GET, path, uid)
    }

    fun observePendingSubscriptionRequests(uid: String): Flow<List<SubscriptionRequest>> {
        val path = "subscription_requests"
        return db.collection(path)
            .whereEqualTo("status", "PENDING")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SubscriptionRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeApprovedViewers(vaultId: String, uid: String): Flow<List<ApprovedViewer>> {
        val path = "innovation_vault/$vaultId/approved_viewers"
        return db.collection("innovation_vault").document(vaultId)
            .collection("approved_viewers")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ApprovedViewer::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.viewerName.ifBlank { it.viewerUid } }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    fun observeCallSessions(conversationId: String, uid: String): Flow<List<CallSession>> {
        val path = "conversations/$conversationId/calls"
        return db.collection("conversations").document(conversationId)
            .collection("calls")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CallSession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrowFirestoreError(OperationType.LIST, path, uid)
    }

    suspend fun checkIsAdmin(uid: String, firebaseUser: FirebaseUser): Boolean {
        return try {
            withTimeoutOrNull(STARTUP_SYNC_TIMEOUT_MS) {
                val tokenResult = firebaseUser.getIdToken(false).await()
                val hasAdminClaim = tokenResult.claims["admin"] == true
                if (hasAdminClaim) return@withTimeoutOrNull true
                db.collection("admins").document(uid).get().await().exists()
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun saveFcmToken(uid: String, token: String): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.length < 10) return Result.failure(IllegalArgumentException("Invalid FCM token"))
        val tokenId = HashUtils.computeSha256(cleanToken).take(32)
        val path = "users/$uid/fcm_tokens/$tokenId"
        return try {
            val saved = withTimeoutOrNull(STARTUP_SYNC_TIMEOUT_MS) {
                db.collection("users").document(uid)
                    .collection("fcm_tokens").document(tokenId)
                    .set(
                        mapOf(
                            "token" to cleanToken.take(512),
                            "userId" to uid,
                            "platform" to "ANDROID",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                true
            }
            if (saved == true) Result.success(Unit)
            else Result.failure(IllegalStateException("FCM token save timed out"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadMediaUri(
        context: Context,
        uri: Uri,
        storageFolder: String,
        preferredName: String,
        kind: MediaUploadKind,
        maxBytes: Long,
        customMetadata: Map<String, String> = emptyMap()
    ): Result<StorageUploadResult> {
        val activeStorage = storage
            ?: return Result.failure(IllegalStateException("Cloud storage is unavailable"))
        return FirebaseStorageHelper.uploadUri(
            context = context,
            storage = activeStorage,
            uri = uri,
            storageFolder = storageFolder,
            preferredName = preferredName,
            kind = kind,
            maxBytes = maxBytes,
            customMetadata = customMetadata
        )
    }

    suspend fun uploadAudioFile(
        file: File,
        storageFolder: String,
        customMetadata: Map<String, String> = emptyMap()
    ): Result<StorageUploadResult> {
        val activeStorage = storage
            ?: return Result.failure(IllegalStateException("Cloud storage is unavailable"))
        return FirebaseStorageHelper.uploadFile(
            storage = activeStorage,
            file = file,
            storageFolder = storageFolder,
            kind = MediaUploadKind.AUDIO,
            maxBytes = FirebaseStorageHelper.MAX_CHAT_BYTES,
            customMetadata = customMetadata
        )
    }

    private suspend fun getDocumentOnlineFirst(
        ref: DocumentReference,
        path: String
    ): DocumentSnapshot {
        return try {
            ref.get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = FirestoreErrorClassifier.classify(e, OperationType.GET, path)
            if (classified.shouldFallbackToCache) {
                Log.w(TAG, "Online-First GET fell back to Source.CACHE (${classified.category.code}) for ${classified.collectionScope}")
                ref.get(Source.CACHE).await()
            } else {
                throw e
            }
        }
    }

    suspend fun ensureUserProvisioned(
        firebaseUser: FirebaseUser,
        prefs: AppPreferences
    ): Result<Unit> {
        val uid = firebaseUser.uid
        val userPath = "users/$uid"
        return try {
            val completed = withTimeoutOrNull(STARTUP_SYNC_TIMEOUT_MS) {
                val userRef = db.collection("users").document(uid)
                val publicRef = db.collection("public_profiles").document(uid)
                val snap = getDocumentOnlineFirst(userRef, userPath)
                val publicSnap = getDocumentOnlineFirst(publicRef, "public_profiles/$uid")

                if (snap.exists() && publicSnap.exists()) {
                    return@withTimeoutOrNull true
                }

                // Only apply pending registration metadata if it belongs to this exact auth flow and is fresh.
                val nowMs = System.currentTimeMillis()
                val authEmail = firebaseUser.email?.trim()?.lowercase().orEmpty()
                val pendingEmail = prefs.pendingEmail.trim().lowercase()
                val isFresh = prefs.pendingTimestampMs > 0L && (nowMs - prefs.pendingTimestampMs) in 0L..PENDING_REGISTRATION_TTL_MS
                val matchesEmail = pendingEmail.isNotEmpty() && authEmail.isNotEmpty() && pendingEmail == authEmail
                val matchesGoogleFlow = pendingEmail == GOOGLE_PENDING_REGISTRATION_MARKER &&
                    firebaseUser.providerData.any { it.providerId == "google.com" }
                val applyPending = isFresh && (matchesEmail || matchesGoogleFlow)

                val safeRole = if (applyPending) prefs.pendingRole else ProfileType.STUDENT
                val safeUniversity = if (applyPending) prefs.pendingUniversity.trim().take(160) else ""
                val safeSpecialization = if (applyPending) prefs.pendingSpecialization.trim().take(160) else ""
                val safePendingName = if (applyPending) prefs.pendingDisplayName.trim().take(80) else ""

                val displayName = firebaseUser.displayName?.trim()?.takeIf { it.isNotBlank() }?.take(80)
                    ?: safePendingName.takeIf { it.isNotBlank() }
                    ?: authEmail.substringBefore("@").takeIf { it.isNotBlank() }?.take(80)
                    ?: "Innovator"

                val existingDisplayName = snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: displayName
                val existingUsername = snap.getString("username").orEmpty()
                val existingPhoto = snap.getString("photoUrl")
                    ?: firebaseUser.photoUrl?.toString()?.take(500)
                val existingCover = snap.getString("coverUrl").orEmpty()
                val existingRole = snap.getString("profileType")?.takeIf { it.isNotBlank() } ?: safeRole.name
                val existingUniversity = snap.getString("university") ?: safeUniversity
                val existingSpec = snap.getString("specialization") ?: safeSpecialization
                val existingBio = snap.getString("bio").orEmpty()
                val existingAvailability = snap.getString("availabilityStatus")?.takeIf { it.isNotBlank() } ?: "OPEN_TO_COLLAB"
                val existingSkills = (snap.get("skills") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val existingInterests = (snap.get("interests") as? List<*>)?.filterIsInstance<String>() ?: emptyList()

                val initialTokens = SearchNormalizer.buildSearchTokens(
                    existingDisplayName,
                    existingUsername,
                    existingUniversity,
                    existingSpec,
                    existingSkills.joinToString(" "),
                    existingInterests.joinToString(" ")
                )

                val batch = db.batch()
                if (!snap.exists()) {
                    val userPayload = mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "username" to "",
                        "email" to (firebaseUser.email ?: ""),
                        "photoUrl" to (firebaseUser.photoUrl?.toString()?.take(500)),
                        "coverUrl" to "",
                        "profileType" to safeRole.name,
                        "university" to safeUniversity,
                        "specialization" to safeSpecialization,
                        "bio" to "",
                        "availabilityStatus" to "OPEN_TO_COLLAB",
                        "skills" to emptyList<String>(),
                        "interests" to emptyList<String>(),
                        "verificationStatus" to "UNVERIFIED",
                        "privacyPublicProfile" to true,
                        "privacyAllowMessages" to true,
                        "privacyAiConsent" to false,
                        "privacyAnalyticsOptIn" to false,
                        "showEmailOnProfile" to false,
                        "showPublicVault" to true,
                        "showCareerTimeline" to true,
                        "showOnlineStatus" to true,
                        "whoCanMessage" to "EVERYONE",
                        "whoCanMention" to "EVERYONE",
                        "biometricLockEnabled" to false,
                        "preferredLanguage" to prefs.language.name,
                        "subscriptionTier" to "FREE",
                        "followingCount" to 0L,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(userRef, userPayload)
                }

                if (!publicSnap.exists()) {
                    val publicPayload = mapOf(
                        "userId" to uid,
                        "displayName" to existingDisplayName,
                        "username" to existingUsername,
                        "photoUrl" to existingPhoto,
                        "coverUrl" to existingCover,
                        "profileType" to existingRole,
                        "university" to existingUniversity,
                        "specialization" to existingSpec,
                        "bio" to existingBio,
                        "availabilityStatus" to existingAvailability,
                        "skills" to existingSkills,
                        "interests" to existingInterests,
                        "verified" to false,
                        "discoverable" to (snap.getBoolean("privacyPublicProfile") ?: true),
                        "allowMessages" to (snap.getBoolean("privacyAllowMessages") ?: true),
                        "showPublicVault" to (snap.getBoolean("showPublicVault") ?: true),
                        "showCareerTimeline" to (snap.getBoolean("showCareerTimeline") ?: true),
                        "showOnlineStatus" to (snap.getBoolean("showOnlineStatus") ?: true),
                        "whoCanMessage" to (snap.getString("whoCanMessage") ?: "EVERYONE"),
                        "whoCanMention" to (snap.getString("whoCanMention") ?: "EVERYONE"),
                        "followersCount" to 0L,
                        "followingCount" to (snap.getLong("followingCount") ?: 0L),
                        "followerUids" to emptyList<String>(),
                        "searchTokens" to initialTokens,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(publicRef, publicPayload)
                }

                batch.commit().await()
                true
            }
            if (completed == true) Result.success(Unit)
            else {
                Log.w(TAG, "ensureUserProvisioned timed out; continuing with cached/offline streams")
                Result.failure(IllegalStateException("Network sync timed out"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun seedEcosystemIfNeeded(uid: String, currentUserName: String): Result<Unit> {
        return try {
            val currentUser = auth?.currentUser
                ?: return Result.failure(IllegalStateException("Not signed in"))
            if (currentUser.uid != uid) {
                return Result.failure(SecurityException("Authenticated user mismatch."))
            }
            if (!checkIsAdmin(uid, currentUser)) {
                return Result.failure(SecurityException("Only authorized administrators can seed platform institutions."))
            }

            val instRef = db.collection("institutions").document("univ_abbas_laghrour")
            val instSnap = instRef.get().await()
            if (!instSnap.exists()) {
                val institutions = listOf(
                    "univ_abbas_laghrour" to mapOf(
                        "ownerId" to uid,
                        "name" to "Abbas Laghrour University, Khenchela",
                        "nameAr" to "جامعة عباس لغرور - خنشلة",
                        "nameFr" to "Université Abbes Laghrour, Khenchela",
                        "type" to InstitutionType.UNIVERSITY.name,
                        "city" to "Khenchela",
                        "country" to "Algeria",
                        "description" to "Leading Algerian university driving AI, agri-tech, renewable energy, and student patent incubation in the Aures region.",
                        "announcement" to "2026 University Business Incubator & Decision 1275 Startup-Patent Cohort Now Open.",
                        "opportunities" to listOf(
                            "University Business Incubator (Decision 1275)",
                            "AI & Embedded Systems Research Lab",
                            "Aures Smart Agriculture Challenge"
                        ),
                        "partnershipStatus" to PartnershipStatus.IN_DISCUSSION.name,
                        "incubatorName" to "Abbas Laghrour University Business Incubator (Khenchela)",
                        "incubatorProgram" to "Decision 1275 — Startup Label, Pre-Incubation & Patent Readiness",
                        "supportedDomains" to listOf("AgriTech", "AI & Robotics", "Renewable Energy", "Biotech", "IoT"),
                        "mentorshipAvailable" to true,
                        "verified" to false,
                        "publicListing" to true,
                        "followerUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    "inc_khenchela_tech" to mapOf(
                        "ownerId" to uid,
                        "name" to "Aures Digital Innovation Incubator",
                        "nameAr" to "حاضنة الأوراس للابتكار الرقمي",
                        "nameFr" to "Incubateur Numérique des Aurès",
                        "type" to InstitutionType.INCUBATOR.name,
                        "city" to "Khenchela",
                        "country" to "Algeria",
                        "description" to "Supporting deep-tech university spin-offs with seed mentorship, prototyping labs, and investor readiness.",
                        "announcement" to "Seed Pitch Day for Khenchela & Eastern Algeria student startups.",
                        "opportunities" to listOf("Pre-Seed Bootcamps", "Legal & IP Workshops", "Prototype Grants"),
                        "verified" to false,
                        "publicListing" to true,
                        "followerUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    "lab_cdta_algiers" to mapOf(
                        "ownerId" to uid,
                        "name" to "Centre de Développement des Technologies Avancées",
                        "nameAr" to "مركز تنمية التكنولوجيات المتطورة",
                        "nameFr" to "Centre de Développement des Technologies Avancées",
                        "type" to InstitutionType.LAB.name,
                        "city" to "Algiers",
                        "country" to "Algeria",
                        "description" to "National research laboratory specializing in robotics, microelectronics, industrial laser systems, and AI.",
                        "announcement" to "Call for joint Master & PhD research fellowships across Algerian universities.",
                        "opportunities" to listOf("Robotics Lab Access", "Joint Patent Co-Development"),
                        "verified" to false,
                        "publicListing" to true,
                        "followerUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    "gov_anvredet" to mapOf(
                        "ownerId" to uid,
                        "name" to "ANVREDET National Valorization Agency",
                        "nameAr" to "الوكالة الوطنية لتثمين نتائج البحث والتنمية التكنولوجية",
                        "nameFr" to "ANVREDET - Valorisation de la Recherche",
                        "type" to InstitutionType.GOVERNMENT.name,
                        "city" to "Algiers",
                        "country" to "Algeria",
                        "description" to "Connecting academic research outputs with Algerian and international industrial partners.",
                        "announcement" to "National Innovation Valorization Grants 2026 applications open.",
                        "opportunities" to listOf("Research Commercialization", "National Startup Label Support"),
                        "verified" to false,
                        "publicListing" to true,
                        "followerUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                institutions.forEach { (id, data) ->
                    val ref = db.collection("institutions").document(id)
                    if (!ref.get().await().exists()) {
                        ref.set(data).await()
                    }
                }
            }

            val postRef = db.collection("posts").document("welcome_khenchela_2026")
            if (!postRef.get().await().exists()) {
                val postTitle = "Smart Aures Water Telemetry & Solar IoT Initiative"
                val postContent = "Launching an open university-incubator collaboration in Khenchela to monitor mountain irrigation networks using LoRaWAN sensors and edge AI."
                val postCategory = "AgriTech & IoT"
                val postTags = listOf("#Khenchela", "#Algeria", "#AgriTech", "#Decision1275")
                val postInst = "Abbas Laghrour University, Khenchela"
                val postTokens = SearchNormalizer.buildSearchTokens(
                    postTitle,
                    postContent,
                    postCategory,
                    currentUserName,
                    postInst,
                    postTags.joinToString(" ")
                )
                postRef.set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to currentUserName.trim().ifEmpty { "Innovator" }.take(80),
                        "authorRole" to ProfileType.RESEARCHER.name,
                        "authorInstitution" to postInst,
                        "title" to postTitle,
                        "content" to postContent,
                        "category" to postCategory,
                        "hashtags" to postTags,
                        "visibility" to "PUBLIC",
                        "likesCount" to 0L,
                        "likedByUids" to emptyList<String>(),
                        "commentsCount" to 0L,
                        "trendingScore" to 0L,
                        "searchTokens" to postTokens,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val collabRef = db.collection("collaborations").document("collab_khenchela_ai_01")
            if (!collabRef.get().await().exists()) {
                val collabTitle = "Arabic & Amazigh Academic Speech Summarizer"
                val collabSummary = "Looking for an NLP researcher, Android Compose developer, and incubator mentor to bring multilingual lecture transcription to Algerian campuses."
                val collabRoles = listOf("Developer", "Researcher", "Mentor")
                val collabSkills = listOf("Kotlin", "PyTorch", "Speech AI")
                val collabInst = "Abbas Laghrour University, Khenchela"
                val collabTokens = SearchNormalizer.buildSearchTokens(
                    collabTitle,
                    collabSummary,
                    currentUserName,
                    collabInst,
                    collabRoles.joinToString(" "),
                    collabSkills.joinToString(" ")
                )
                collabRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to currentUserName.trim().ifEmpty { "Innovator" }.take(80),
                        "ownerInstitution" to collabInst,
                        "projectTitle" to collabTitle,
                        "summary" to collabSummary,
                        "neededRoles" to collabRoles,
                        "neededSkills" to collabSkills,
                        "targetAudience" to "ALL",
                        "status" to CollabStatus.OPEN.name,
                        "visibility" to "PUBLIC",
                        "applicantUids" to emptyList<String>(),
                        "searchTokens" to collabTokens,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Non-fatal ecosystem seed issue", e)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        profileType: ProfileType,
        university: String,
        specialization: String,
        bio: String,
        skills: List<String>,
        interests: List<String>,
        photoUrl: String,
        privacyPublicProfile: Boolean,
        privacyAllowMessages: Boolean,
        privacyAiConsent: Boolean,
        privacyAnalyticsOptIn: Boolean,
        biometricLockEnabled: Boolean,
        preferredLanguage: AppLanguage
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            require(displayName.trim().isNotEmpty()) { "Display name required" }
            val cleanName = displayName.trim().take(80)
            val cleanSkills = skills.map { it.trim() }.filter { it.isNotEmpty() }.take(15)
            val cleanInterests = interests.map { it.trim() }.filter { it.isNotEmpty() }.take(15)

            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val cleanUniv = university.trim().take(160)
            val cleanSpec = specialization.trim().take(160)
            val cleanBio = bio.trim().take(600)
            val cleanPhoto = photoUrl.take(1000)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val publicSnap = tx.get(publicRef)
                val existingUsername = userSnap.getString("username").orEmpty()
                val existingCity = userSnap.getString("city").orEmpty()
                val existingCountry = userSnap.getString("country").orEmpty()
                val tokens = SearchNormalizer.buildSearchTokens(
                    cleanName,
                    existingUsername,
                    cleanUniv,
                    cleanSpec,
                    existingCity,
                    existingCountry,
                    cleanSkills.joinToString(" "),
                    cleanInterests.joinToString(" ")
                )

                val userUpdates = mapOf(
                    "displayName" to cleanName,
                    "photoUrl" to cleanPhoto,
                    "profileType" to profileType.name,
                    "university" to cleanUniv,
                    "specialization" to cleanSpec,
                    "bio" to cleanBio,
                    "skills" to cleanSkills,
                    "interests" to cleanInterests,
                    "privacyPublicProfile" to privacyPublicProfile,
                    "privacyAllowMessages" to privacyAllowMessages,
                    "privacyAiConsent" to privacyAiConsent,
                    "privacyAnalyticsOptIn" to privacyAnalyticsOptIn,
                    "biometricLockEnabled" to biometricLockEnabled,
                    "preferredLanguage" to preferredLanguage.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(userRef, userUpdates)

                if (publicSnap.exists()) {
                    tx.update(
                        publicRef,
                        mapOf(
                            "displayName" to cleanName,
                            "photoUrl" to cleanPhoto,
                            "profileType" to profileType.name,
                            "university" to cleanUniv,
                            "specialization" to cleanSpec,
                            "bio" to cleanBio,
                            "skills" to cleanSkills,
                            "interests" to cleanInterests,
                            "discoverable" to privacyPublicProfile,
                            "allowMessages" to privacyAllowMessages,
                            "searchTokens" to tokens,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        publicRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "username" to existingUsername,
                            "photoUrl" to cleanPhoto,
                            "coverUrl" to userSnap.getString("coverUrl").orEmpty(),
                            "profileType" to profileType.name,
                            "university" to cleanUniv,
                            "specialization" to cleanSpec,
                            "bio" to cleanBio,
                            "skills" to cleanSkills,
                            "interests" to cleanInterests,
                            "verified" to false,
                            "discoverable" to privacyPublicProfile,
                            "allowMessages" to privacyAllowMessages,
                            "followersCount" to 0L,
                            "followingCount" to (userSnap.getLong("followingCount") ?: 0L),
                            "followerUids" to emptyList<String>(),
                            "searchTokens" to tokens,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        fields: Map<String, Any>,
        discoverable: Boolean? = null,
        allowMessages: Boolean? = null
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val payload = fields.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("users").document(uid).update(payload).await()
            if (discoverable != null || allowMessages != null) {
                val publicRef = db.collection("public_profiles").document(uid)
                if (publicRef.get().await().exists()) {
                    val publicUpdate = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (discoverable != null) publicUpdate["discoverable"] = discoverable
                    if (allowMessages != null) publicUpdate["allowMessages"] = allowMessages
                    publicRef.update(publicUpdate).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun submitVerificationRequest(
        displayName: String,
        university: String,
        profileType: ProfileType,
        documentLabel: String,
        docUrl: String? = null
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val cleanDoc = documentLabel.trim().take(160)
            require(cleanDoc.length >= 3) { "Document label required" }
            val cleanUrl = docUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)

            val userUpdates = mutableMapOf<String, Any>(
                "verificationStatus" to "PENDING",
                "verificationDocLabel" to cleanDoc,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUrl != null) {
                userUpdates["verificationDocUrl"] = cleanUrl
            }
            db.collection("users").document(uid).update(userUpdates).await()

            val reqRef = db.collection("verification_requests").document(uid)
            val existingReq = reqRef.get().await().exists()
            if (existingReq) {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to displayName.trim().ifEmpty { "Innovator" }.take(80),
                    "university" to university.trim().take(160),
                    "profileType" to profileType.name,
                    "docLabel" to cleanDoc,
                    "status" to "PENDING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUrl != null) {
                    updatePayload["docUrl"] = cleanUrl
                }
                reqRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifEmpty { "Innovator" }.take(80),
                    "university" to university.trim().take(160),
                    "profileType" to profileType.name,
                    "docLabel" to cleanDoc,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUrl != null) {
                    createPayload["docUrl"] = cleanUrl
                }
                reqRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun reviewVerificationRequest(
        request: VerificationRequest,
        approved: Boolean,
        reviewNotes: String
    ): Result<Unit> {
        val adminUid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetStatus = if (approved) "VERIFIED" else "REJECTED"
        val cleanNotes = reviewNotes.trim().take(400)
        return try {
            val payload = hashMapOf(
                "targetUserId" to request.userId,
                "approved" to approved,
                "reviewNotes" to cleanNotes
            )
            try {
                functions?.getHttpsCallable("reviewVerificationRequest")?.call(payload)?.await()
                    ?.let { return Result.success(Unit) }
            } catch (fnEx: Exception) {
                if (fnEx is CancellationException) throw fnEx
                val code = (fnEx as? FirebaseFunctionsException)?.code
                if (code == FirebaseFunctionsException.Code.PERMISSION_DENIED ||
                    code == FirebaseFunctionsException.Code.UNAUTHENTICATED
                ) {
                    throw fnEx
                }
                Log.w(TAG, "Cloud Function unavailable; falling back to authorized admin Firestore batch.", fnEx)
            }

            val batch = db.batch()
            val reqRef = db.collection("verification_requests").document(request.userId)
            val reqUpdate = mutableMapOf<String, Any>(
                "status" to targetStatus,
                "reviewedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNotes.isNotEmpty()) {
                reqUpdate["reviewNotes"] = cleanNotes
            }
            batch.update(reqRef, reqUpdate)
            batch.update(
                db.collection("users").document(request.userId),
                mapOf(
                    "verificationStatus" to targetStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(request.userId),
                mapOf(
                    "verified" to approved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "verification_requests/${request.userId}")
            Result.failure(e)
        }
    }

    suspend fun toggleFollowProfile(
        targetUserId: String,
        currentUid: String,
        currentlyFollowing: Boolean,
        currentFollowersCount: Long
    ): Result<Unit> {
        val cleanTarget = targetUserId.trim()
        val path = "public_profiles/$cleanTarget"
        return try {
            val uid = requireUserId()
            require(cleanTarget.isNotEmpty()) { "Target user ID required" }
            if (cleanTarget == uid) {
                return Result.failure(IllegalArgumentException("Cannot follow your own profile."))
            }
            val ref = db.collection("public_profiles").document(cleanTarget)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    throw IllegalStateException("Profile not found.")
                }
                val liveFollowers = (snap.get("followerUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val liveCount = snap.getLong("followersCount") ?: 0L
                val isFollowing = uid in liveFollowers
                val nextFollowers: List<String>
                val nextCount: Long
                if (isFollowing) {
                    nextFollowers = liveFollowers.filterNot { it == uid }
                    nextCount = (liveCount - 1L).coerceAtLeast(0L)
                } else {
                    if (liveFollowers.size >= 200) {
                        throw IllegalStateException("Follower limit reached for this profile.")
                    }
                    nextFollowers = liveFollowers + uid
                    nextCount = liveCount + 1L
                }
                tx.update(
                    ref,
                    mapOf(
                        "followersCount" to nextCount,
                        "followerUids" to nextFollowers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createVaultProject(
        ownerName: String,
        title: String,
        description: String,
        category: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        coInventorUids: List<String> = emptyList(),
        coInventorNames: List<String> = emptyList(),
        ndaRequired: Boolean = false,
        attachmentNames: List<String>,
        attachmentUrls: List<String> = emptyList(),
        attachmentHashes: List<String> = emptyList(),
        referenceCodeOverride: String? = null,
        disclaimerAccepted: Boolean
    ): Result<VaultProject> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("innovation_vault").document()
        return try {
            require(disclaimerAccepted) { "Disclaimer acceptance required" }
            val cleanTitle = title.trim().take(160)
            val cleanDesc = description.trim().take(4000)
            val cleanCat = category.trim().ifEmpty { "Technology" }.take(80)
            require(cleanTitle.length >= 3) { "Title must be at least 3 characters" }
            require(cleanDesc.length >= 10) { "Description must be at least 10 characters" }

            val refCode = referenceCodeOverride?.takeIf { it.isNotBlank() }
                ?: HashUtils.generateVaultReferenceCode()
            val cleanAttachments = attachmentNames.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val cleanAttachmentUrls = attachmentUrls.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val cleanAttachmentHashes = attachmentHashes.map { it.trim() }.filter { SecurityHashUtils.isValidSha256Hex(it) }.take(10)
            if (cleanAttachmentUrls.isNotEmpty() && cleanAttachmentHashes.size != cleanAttachmentUrls.size) {
                return Result.failure(IllegalStateException("Each uploaded attachment must have a valid SHA-256 content hash."))
            }
            val contentHashSha256 = SecurityHashUtils.computePriorArtContentHash(
                ownerUid = uid,
                referenceCode = refCode,
                title = cleanTitle,
                description = cleanDesc,
                category = cleanCat,
                attachmentHashes = cleanAttachmentHashes,
                attachmentNames = cleanAttachments
            )
            val instIds = sharedInstitutions.map { it.id }.take(10)
            val instNames = sharedInstitutions.map { it.name }.take(10)
            val cleanCoUids = coInventorUids.map { it.trim() }.filter { it.isNotEmpty() && it != uid }.distinct().take(10)
            val cleanCoNames = coInventorNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)

            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to ownerName.trim().ifEmpty { "Innovator" }.take(80),
                "referenceCode" to refCode,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to cleanCat,
                "accessLevel" to accessLevel.name,
                "sharedInstitutionIds" to instIds,
                "sharedInstitutionNames" to instNames,
                "coInventorUids" to cleanCoUids,
                "coInventorNames" to cleanCoNames,
                "attachmentNames" to cleanAttachments,
                "attachmentUrls" to cleanAttachmentUrls,
                "attachmentHashes" to cleanAttachmentHashes,
                "contentHashSha256" to contentHashSha256,
                "currentVersion" to 1,
                "latestVersionHash" to contentHashSha256,
                "ndaRequired" to ndaRequired,
                "disclaimerAccepted" to true,
                "createdAtServer" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val versionPayload = mapOf(
                "vaultId" to docRef.id,
                "versionNumber" to 1,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "notes" to "Initial Prior-Art Registration",
                "attachmentNames" to cleanAttachments,
                "attachmentUrls" to cleanAttachmentUrls,
                "attachmentHashes" to cleanAttachmentHashes,
                "prevHashSha256" to contentHashSha256,
                "contentHashSha256" to contentHashSha256,
                "createdAtServer" to FieldValue.serverTimestamp()
            )
            // Commit parent vault record and immutable v1 snapshot atomically (firestore.rules checks existsAfter/getAfter).
            val batch = db.batch()
            batch.set(docRef, payload)
            batch.set(docRef.collection("versions").document("v1"), versionPayload)
            batch.commit().await()

            vaultReceiptDao.upsert(
                VaultReceiptEntity(
                    id = docRef.id,
                    ownerId = uid,
                    referenceCode = refCode,
                    title = cleanTitle,
                    category = cleanCat,
                    accessLevel = accessLevel.name,
                    sha256Digest = contentHashSha256,
                    sharedInstitutions = instNames.joinToString(", "),
                    timestampMillis = System.currentTimeMillis()
                )
            )
            notificationDao.insert(
                NotificationEntity(
                    userId = uid,
                    title = refCode,
                    body = cleanTitle,
                    type = "VAULT",
                    targetRoute = "publish",
                    targetId = docRef.id
                )
            )

            Result.success(
                VaultProject(
                    id = docRef.id,
                    ownerUid = uid,
                    ownerId = uid,
                    ownerName = ownerName,
                    referenceCode = refCode,
                    title = cleanTitle,
                    description = cleanDesc,
                    category = cleanCat,
                    accessLevel = accessLevel.name,
                    sharedInstitutionIds = instIds,
                    sharedInstitutionNames = instNames,
                    coInventorUids = cleanCoUids,
                    coInventorNames = cleanCoNames,
                    attachmentNames = cleanAttachments,
                    attachmentUrls = cleanAttachmentUrls,
                    attachmentHashes = cleanAttachmentHashes,
                    contentHashSha256 = contentHashSha256,
                    sha256Digest = contentHashSha256,
                    currentVersion = 1,
                    latestVersionHash = contentHashSha256,
                    ndaRequired = ndaRequired,
                    disclaimerAccepted = true,
                    createdAtServer = Timestamp.now(),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateVaultAccess(
        projectId: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>
    ): Result<Unit> {
        val cleanProjectId = projectId.trim()
        val path = "innovation_vault/$cleanProjectId"
        return try {
            val uid = requireUserId()
            require(cleanProjectId.isNotEmpty()) { "Vault project ID required" }
            val instIds = sharedInstitutions.map { it.id }.take(10)
            val instNames = sharedInstitutions.map { it.name }.take(10)
            val ref = db.collection("innovation_vault").document(cleanProjectId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    throw IllegalStateException("Vault project not found.")
                }
                val ownerUid = snap.getString("ownerUid") ?: snap.getString("ownerId").orEmpty()
                if (ownerUid != uid) {
                    throw SecurityException("Only the vault owner can modify access permissions.")
                }
                tx.update(
                    ref,
                    mapOf(
                        "accessLevel" to accessLevel.name,
                        "sharedInstitutionIds" to instIds,
                        "sharedInstitutionNames" to instNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            vaultReceiptDao.updateReceiptAccess(
                id = cleanProjectId,
                accessLevel = accessLevel.name,
                sharedInstitutions = instNames.joinToString(", ")
            )
            syncVaultStorageMetadata(cleanProjectId, uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncVaultStorageMetadata(vaultId: String, ownerUid: String) {
        val activeStorage = storage ?: return
        runCatching {
            val vaultSnap = db.collection("innovation_vault").document(vaultId).get().await()
            if (!vaultSnap.exists()) return
            val urls = (vaultSnap.get("attachmentUrls") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (urls.isEmpty()) return
            val coInventors = (vaultSnap.get("coInventorUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val accessLevel = vaultSnap.getString("accessLevel").orEmpty()
            val viewersSnap = db.collection("innovation_vault").document(vaultId)
                .collection("approved_viewers").get().await()
            val approvedUids = viewersSnap.documents.map { it.id }
            FirebaseStorageHelper.updateVaultAttachmentsMetadata(
                storage = activeStorage,
                ownerUid = ownerUid,
                attachmentUrls = urls,
                authorizedViewerUids = (coInventors + approvedUids).distinct(),
                isPublicReadable = accessLevel == AccessLevel.PUBLIC.name
            )
        }
    }

    suspend fun addApprovedViewer(
        vaultId: String,
        viewerUid: String,
        viewerName: String,
        viewerRole: String
    ): Result<Unit> {
        val ownerUid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanVaultId = vaultId.trim()
        val cleanViewerUid = viewerUid.trim().take(128)
        if (cleanVaultId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Vault project ID required."))
        }
        if (!cleanViewerUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Reviewer UID must contain only letters, numbers, underscores, or hyphens."))
        }
        if (cleanViewerUid == ownerUid) {
            return Result.failure(IllegalArgumentException("Owner already has full access and cannot be added as a reviewer."))
        }
        val path = "innovation_vault/$cleanVaultId/approved_viewers/$cleanViewerUid"
        return try {
            val vaultSnap = db.collection("innovation_vault").document(cleanVaultId).get().await()
            if (!vaultSnap.exists()) {
                return Result.failure(IllegalStateException("Vault project not found."))
            }
            val actualOwnerUid = vaultSnap.getString("ownerUid") ?: vaultSnap.getString("ownerId").orEmpty()
            if (actualOwnerUid != ownerUid) {
                return Result.failure(SecurityException("Only the vault owner can grant reviewer access."))
            }
            db.collection("innovation_vault").document(cleanVaultId)
                .collection("approved_viewers").document(cleanViewerUid)
                .set(
                    mapOf(
                        "viewerUid" to cleanViewerUid,
                        "viewerName" to viewerName.trim().ifBlank { cleanViewerUid }.take(80),
                        "viewerRole" to viewerRole.trim().ifBlank { "REVIEWER" }.take(40),
                        "grantedBy" to ownerUid,
                        "grantedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            syncVaultStorageMetadata(cleanVaultId, ownerUid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeApprovedViewer(vaultId: String, viewerUid: String): Result<Unit> {
        val cleanVaultId = vaultId.trim()
        val cleanViewerUid = viewerUid.trim().take(128)
        val path = "innovation_vault/$cleanVaultId/approved_viewers/$cleanViewerUid"
        return try {
            val ownerUid = requireUserId()
            require(cleanVaultId.isNotEmpty() && cleanViewerUid.isNotEmpty()) { "Vault ID and reviewer UID required" }
            val vaultSnap = db.collection("innovation_vault").document(cleanVaultId).get().await()
            if (!vaultSnap.exists()) {
                return Result.failure(IllegalStateException("Vault project not found."))
            }
            val actualOwnerUid = vaultSnap.getString("ownerUid") ?: vaultSnap.getString("ownerId").orEmpty()
            if (actualOwnerUid != ownerUid) {
                return Result.failure(SecurityException("Only the vault owner can revoke reviewer access."))
            }
            db.collection("innovation_vault").document(cleanVaultId)
                .collection("approved_viewers").document(cleanViewerUid)
                .delete()
                .await()
            syncVaultStorageMetadata(cleanVaultId, ownerUid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        authorName: String,
        authorRole: String,
        authorInstitution: String,
        title: String,
        content: String,
        category: String,
        hashtags: List<String>,
        imageLabel: String?,
        imageUrl: String? = null
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("posts").document()
        return try {
            val cleanTitle = title.trim().take(180)
            val cleanContent = content.trim().take(3000)
            val cleanCategory = category.trim().ifEmpty { "Innovation" }.take(80)
            require(cleanTitle.length >= 2 && cleanContent.length >= 2) { "Title and content required" }

            val cleanTags = (
                hashtags.map {
                    val t = it.trim()
                    if (t.startsWith("#")) t else "#$t"
                } + SearchNormalizer.extractHashtags(cleanContent)
            ).filter { it.length > 1 }.distinct().take(12)

            val tokens = SearchNormalizer.buildSearchTokens(
                cleanTitle,
                cleanContent,
                cleanCategory,
                authorName,
                authorInstitution,
                cleanTags.joinToString(" ")
            )

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifEmpty { "Innovator" }.take(80),
                "authorRole" to authorRole.take(40),
                "authorInstitution" to authorInstitution.trim().take(160),
                "title" to cleanTitle,
                "content" to cleanContent,
                "category" to cleanCategory,
                "hashtags" to cleanTags,
                "imageLabel" to imageLabel?.takeIf { it.isNotBlank() }?.take(200),
                "imageUrl" to imageUrl?.takeIf { it.isNotBlank() }?.take(1000),
                "visibility" to "PUBLIC",
                "likesCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "commentsCount" to 0L,
                "trendingScore" to 1L,
                "searchTokens" to tokens,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        postId: String,
        title: String,
        content: String,
        category: String,
        hashtags: List<String>
    ): Result<Unit> {
        val cleanPostId = postId.trim()
        val path = "posts/$cleanPostId"
        return try {
            val uid = requireUserId()
            require(cleanPostId.isNotEmpty()) { "Post ID required" }
            val cleanTitle = title.trim().take(180)
            val cleanContent = content.trim().take(3000)
            val cleanCategory = category.trim().ifEmpty { "Innovation" }.take(80)
            require(cleanTitle.length >= 2 && cleanContent.length >= 2) { "Title and content required" }

            val cleanTags = (
                hashtags.map {
                    val t = it.trim()
                    if (t.startsWith("#")) t else "#$t"
                } + SearchNormalizer.extractHashtags(cleanContent)
            ).filter { it.length > 1 }.distinct().take(12)

            val tokens = SearchNormalizer.buildSearchTokens(
                cleanTitle,
                cleanContent,
                cleanCategory,
                cleanTags.joinToString(" ")
            )

            val postRef = db.collection("posts").document(cleanPostId)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Post not found.")
                }
                if (snap.getString("authorId") != uid) {
                    throw SecurityException("Only the post author can edit this post.")
                }
                tx.update(
                    postRef,
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "category" to cleanCategory,
                        "hashtags" to cleanTags,
                        "searchTokens" to tokens,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val cleanPostId = postId.trim()
        val path = "posts/$cleanPostId"
        return try {
            val uid = requireUserId()
            require(cleanPostId.isNotEmpty()) { "Post ID required" }
            val postRef = db.collection("posts").document(cleanPostId)
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) {
                    return@runTransaction
                }
                if (snap.getString("authorId") != uid) {
                    throw SecurityException("Only the post author can delete this post.")
                }
                tx.delete(postRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(post: CommunityPost, likerName: String = ""): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanPostId = post.id.trim()
        if (cleanPostId.isEmpty()) return Result.failure(IllegalArgumentException("Post ID required"))
        val path = "posts/$cleanPostId"
        return try {
            val postRef = db.collection("posts").document(cleanPostId)
            var didLikeNow = false
            var liveAuthorId = ""
            var liveTitle = ""
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Post not found.")
                }
                val liveLikedBy = (snap.get("likedByUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val liveLikesCount = snap.getLong("likesCount") ?: 0L
                val liveTrending = snap.getLong("trendingScore") ?: 0L
                liveAuthorId = snap.getString("authorId").orEmpty()
                liveTitle = snap.getString("title").orEmpty()

                val alreadyLiked = uid in liveLikedBy
                val nextLikedBy: List<String>
                val nextLikesCount: Long
                val nextTrending: Long
                if (alreadyLiked) {
                    nextLikedBy = liveLikedBy.filterNot { it == uid }
                    nextLikesCount = (liveLikesCount - 1L).coerceAtLeast(0L)
                    nextTrending = (liveTrending - 1L).coerceAtLeast(0L)
                    didLikeNow = false
                } else {
                    if (liveLikedBy.size >= 200) {
                        throw IllegalStateException("Like limit reached for this post.")
                    }
                    nextLikedBy = liveLikedBy + uid
                    nextLikesCount = liveLikesCount + 1L
                    nextTrending = liveTrending + 1L
                    didLikeNow = true
                }
                tx.update(
                    postRef,
                    mapOf(
                        "likesCount" to nextLikesCount,
                        "likedByUids" to nextLikedBy,
                        "trendingScore" to nextTrending,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            if (didLikeNow && liveAuthorId.isNotBlank() && liveAuthorId != uid) {
                runCatching {
                    social.createCloudNotification(
                        targetUid = liveAuthorId,
                        title = likerName.ifBlank { "INNOVA LINK" },
                        body = liveTitle.ifBlank { post.title }.take(120),
                        type = "LIKE",
                        targetRoute = "home",
                        targetId = cleanPostId
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        postId: String,
        authorName: String,
        text: String,
        postAuthorId: String = "",
        postTitle: String = ""
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanPostId = postId.trim()
        if (cleanPostId.isEmpty()) return Result.failure(IllegalArgumentException("Post ID required"))
        val postRef = db.collection("posts").document(cleanPostId)
        val commentRef = postRef.collection("comments").document()
        return try {
            val cleanText = text.trim().take(800)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            val cleanAuthor = authorName.trim().ifEmpty { "Innovator" }.take(80)

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to cleanPostId,
                    "authorId" to uid,
                    "authorName" to cleanAuthor,
                    "text" to cleanText,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "trendingScore" to FieldValue.increment(2L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            if (postAuthorId.isNotBlank() && postAuthorId != uid) {
                runCatching {
                    social.createCloudNotification(
                        targetUid = postAuthorId,
                        title = cleanAuthor,
                        body = "${postTitle.take(40)}: ${cleanText.take(100)}",
                        type = "COMMENT",
                        targetRoute = "home",
                        targetId = cleanPostId
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun createCollaboration(
        ownerName: String,
        ownerInstitution: String,
        projectTitle: String,
        summary: String,
        neededRoles: List<String>,
        neededSkills: List<String>,
        targetAudience: String
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("collaborations").document()
        return try {
            val cleanTitle = projectTitle.trim().take(160)
            val cleanSummary = summary.trim().take(2000)
            require(cleanTitle.length >= 3 && cleanSummary.length >= 10) { "Project title & summary too short" }
            val cleanRoles = neededRoles.map { it.trim() }.filter { it.isNotEmpty() }.take(8)
            val cleanSkills = neededSkills.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val tokens = SearchNormalizer.buildSearchTokens(
                cleanTitle,
                cleanSummary,
                ownerName,
                ownerInstitution,
                cleanRoles.joinToString(" "),
                cleanSkills.joinToString(" ")
            )
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to ownerName.trim().ifEmpty { "Innovator" }.take(80),
                    "ownerInstitution" to ownerInstitution.trim().take(160),
                    "projectTitle" to cleanTitle,
                    "summary" to cleanSummary,
                    "neededRoles" to cleanRoles,
                    "neededSkills" to cleanSkills,
                    "targetAudience" to targetAudience,
                    "status" to CollabStatus.OPEN.name,
                    "visibility" to "PUBLIC",
                    "applicantUids" to emptyList<String>(),
                    "searchTokens" to tokens,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun applyToCollaboration(collabId: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanCollabId = collabId.trim()
        if (cleanCollabId.isEmpty()) return Result.failure(IllegalArgumentException("Collaboration ID required"))
        val path = "collaborations/$cleanCollabId"
        return try {
            val ref = db.collection("collaborations").document(cleanCollabId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    throw IllegalStateException("Collaboration not found.")
                }
                if (snap.getString("ownerId") == uid) {
                    throw IllegalArgumentException("You cannot apply to your own collaboration.")
                }
                if (snap.getString("status") == CollabStatus.CLOSED.name) {
                    throw IllegalStateException("This collaboration is closed.")
                }
                val liveApplicants = (snap.get("applicantUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                if (uid in liveApplicants) {
                    return@runTransaction
                }
                if (liveApplicants.size >= 100) {
                    throw IllegalStateException("Applicant limit reached for this collaboration.")
                }
                tx.update(
                    ref,
                    mapOf(
                        "applicantUids" to (liveApplicants + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowInstitution(institution: Institution): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanInstId = institution.id.trim()
        if (cleanInstId.isEmpty()) return Result.failure(IllegalArgumentException("Institution ID required"))
        val path = "institutions/$cleanInstId"
        return try {
            val ref = db.collection("institutions").document(cleanInstId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    throw IllegalStateException("Institution not found.")
                }
                if (snap.getBoolean("publicListing") != true) {
                    throw SecurityException("This institution is not publicly followable.")
                }
                val liveFollowers = (snap.get("followerUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val nextFollowers = if (uid in liveFollowers) {
                    liveFollowers.filterNot { it == uid }
                } else {
                    if (liveFollowers.size >= 100) {
                        throw IllegalStateException("Follower limit reached for this institution.")
                    }
                    liveFollowers + uid
                }
                tx.update(
                    ref,
                    mapOf(
                        "followerUids" to nextFollowers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createConversation(
        title: String,
        type: String,
        memberUids: List<String>,
        memberNames: List<String>
    ): Result<String> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("conversations").document()
        return try {
            val allMembers = (memberUids + uid).distinct().take(20)
            if (type == "PRIVATE" && allMembers.size == 2) {
                val otherUid = allMembers.firstOrNull { it != uid }
                if (!otherUid.isNullOrBlank()) {
                    val existingId = withTimeoutOrNull(STARTUP_SYNC_TIMEOUT_MS) {
                        runCatching {
                            val existingSnap = db.collection("conversations")
                                .whereArrayContains("memberUids", uid)
                                .get()
                                .await()
                            existingSnap.toObjects(Conversation::class.java)
                                .firstOrNull { conv ->
                                    conv.type == "PRIVATE" &&
                                        conv.memberUids.size == 2 &&
                                        otherUid in conv.memberUids
                                }?.id
                        }.getOrNull()
                    }
                    if (!existingId.isNullOrBlank()) {
                        return Result.success(existingId)
                    }
                    val blockedDoc = runCatching {
                        db.collection("users").document(uid)
                            .collection("blocked_users").document(otherUid)
                            .get().await().exists()
                    }.getOrDefault(false)
                    if (blockedDoc) {
                        return Result.failure(IllegalStateException("Unable to message a blocked user."))
                    }
                    val targetProfile = runCatching {
                        db.collection("public_profiles").document(otherUid).get().await()
                            .toObject(PublicProfile::class.java)
                    }.getOrNull()
                    if (targetProfile != null) {
                        val disallows = !targetProfile.allowMessages ||
                            targetProfile.whoCanMessage == "NOBODY" ||
                            (targetProfile.whoCanMessage == "FOLLOWERS" && uid !in targetProfile.followerUids)
                        if (disallows) {
                            return Result.failure(IllegalStateException("This user restricts who can message them."))
                        }
                    }
                }
            }
            docRef.set(
                mapOf(
                    "title" to title.trim().ifEmpty { "Innovation Chat" }.take(120),
                    "type" to type,
                    "memberUids" to allMembers,
                    "memberNames" to memberNames.take(20),
                    "lastMessage" to "",
                    "lastSenderId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        attachmentType: AttachmentType = AttachmentType.TEXT,
        attachmentLabel: String? = null,
        attachmentUrl: String? = null
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val msgRef = db.collection("conversations").document(conversation.id).collection("messages").document()
        return try {
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotEmpty()) { "Message text required" }
            val cleanSender = senderName.trim().ifEmpty { "Innovator" }.take(80)
            val msgPayload = mapOf(
                "conversationId" to conversation.id,
                "memberUids" to conversation.memberUids.take(20),
                "senderId" to uid,
                "senderName" to cleanSender,
                "text" to cleanText,
                "attachmentType" to attachmentType.name,
                "attachmentLabel" to attachmentLabel?.takeIf { it.isNotBlank() }?.take(200),
                "attachmentUrl" to attachmentUrl?.takeIf { it.isNotBlank() }?.take(1000),
                "readByUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(msgPayload).await()

            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessage" to cleanText.take(500),
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            conversation.memberUids.filter { it != uid }.forEach { recipientUid ->
                runCatching {
                    social.createCloudNotification(
                        targetUid = recipientUid,
                        title = cleanSender,
                        body = cleanText.take(120),
                        type = "MESSAGE",
                        targetRoute = "messages",
                        targetId = conversation.id
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun markMessageRead(conversationId: String, message: ChatMessage): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid in message.readByUids) return Result.success(Unit)
        val path = "conversations/$conversationId/messages/${message.id}"
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update("readByUids", FieldValue.arrayUnion(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startCallSession(
        conversation: Conversation,
        initiatorName: String,
        callType: CallType
    ): Result<CallSession> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val callRef = db.collection("conversations").document(conversation.id)
            .collection("calls").document()
        return try {
            val cleanConvSlug = conversation.id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(18).ifBlank { "room" }
            val uniqueSuffix = System.currentTimeMillis().toString(36)
            val roomSlug = "InnovaLink-$cleanConvSlug-$uniqueSuffix"
            val roomUrl = if (callType == CallType.AUDIO) {
                "https://meet.jit.si/$roomSlug#config.startWithVideoMuted=true"
            } else {
                "https://meet.jit.si/$roomSlug"
            }
            val members = (conversation.memberUids + uid).distinct().take(20)
            val cleanInitiator = initiatorName.trim().ifEmpty { "Innovator" }.take(80)
            val payload = mapOf(
                "conversationId" to conversation.id,
                "memberUids" to members,
                "initiatorId" to uid,
                "initiatorName" to cleanInitiator,
                "callType" to callType.name,
                "status" to CallStatus.RINGING.name,
                "provider" to "JITSI_MEET",
                "roomSlug" to roomSlug,
                "roomUrl" to roomUrl,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            callRef.set(payload).await()

            notificationDao.insert(
                NotificationEntity(
                    userId = uid,
                    title = conversation.title,
                    body = "${callType.name} Call • $roomSlug",
                    type = "CALL"
                )
            )
            Result.success(
                CallSession(
                    id = callRef.id,
                    conversationId = conversation.id,
                    memberUids = members,
                    initiatorId = uid,
                    initiatorName = cleanInitiator,
                    callType = callType.name,
                    status = CallStatus.RINGING.name,
                    provider = "JITSI_MEET",
                    roomSlug = roomSlug,
                    roomUrl = roomUrl,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, callRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(
        conversationId: String,
        callId: String,
        status: CallStatus
    ): Result<Unit> {
        val path = "conversations/$conversationId/calls/$callId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("calls").document(callId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSubscriptionRequest(
        displayName: String,
        currentTier: SubscriptionTier,
        requestedTier: SubscriptionTier,
        billingCycle: String,
        institutionName: String,
        notes: String
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (requestedTier == SubscriptionTier.FREE) {
            return Result.failure(IllegalArgumentException("Select PRO or INSTITUTIONAL to request an upgrade."))
        }
        val reqRef = db.collection("subscription_requests").document(uid)
        return try {
            val cleanCycle = if (billingCycle.equals("ANNUAL", ignoreCase = true)) "ANNUAL" else "MONTHLY"
            val cleanInst = institutionName.trim().take(160)
            val cleanNotes = notes.trim().take(400)
            val existing = reqRef.get().await().exists()
            if (existing) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to displayName.trim().ifEmpty { "Innovator" }.take(80),
                    "currentTier" to currentTier.name,
                    "requestedTier" to requestedTier.name,
                    "billingCycle" to cleanCycle,
                    "status" to "PENDING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanInst.isNotEmpty()) updates["institutionName"] = cleanInst
                if (cleanNotes.isNotEmpty()) updates["notes"] = cleanNotes
                reqRef.update(updates).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifEmpty { "Innovator" }.take(80),
                    "currentTier" to currentTier.name,
                    "requestedTier" to requestedTier.name,
                    "billingCycle" to cleanCycle,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanInst.isNotEmpty()) createPayload["institutionName"] = cleanInst
                if (cleanNotes.isNotEmpty()) createPayload["notes"] = cleanNotes
                reqRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubscriptionRequest(
        request: SubscriptionRequest,
        approved: Boolean,
        notes: String
    ): Result<Unit> {
        val adminUid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val nextStatus = if (approved) "APPROVED" else "REJECTED"
        val cleanNotes = notes.trim().take(400)
        return try {
            val payload = hashMapOf(
                "targetUserId" to request.userId,
                "approved" to approved,
                "requestedTier" to request.requestedTier,
                "notes" to cleanNotes
            )
            try {
                functions?.getHttpsCallable("reviewSubscriptionRequest")?.call(payload)?.await()
                    ?.let { return Result.success(Unit) }
            } catch (fnEx: Exception) {
                if (fnEx is CancellationException) throw fnEx
                val code = (fnEx as? FirebaseFunctionsException)?.code
                if (code == FirebaseFunctionsException.Code.PERMISSION_DENIED ||
                    code == FirebaseFunctionsException.Code.UNAUTHENTICATED
                ) {
                    throw fnEx
                }
                Log.w(TAG, "Cloud Function unavailable; falling back to authorized admin Firestore batch.", fnEx)
            }

            val batch = db.batch()
            val reqUpdate = mutableMapOf<String, Any>(
                "status" to nextStatus,
                "reviewedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNotes.isNotEmpty()) reqUpdate["notes"] = cleanNotes
            batch.update(db.collection("subscription_requests").document(request.userId), reqUpdate)
            if (approved) {
                batch.update(
                    db.collection("users").document(request.userId),
                    mapOf(
                        "subscriptionTier" to SubscriptionTier.safeValueOf(request.requestedTier).name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "subscription_requests/${request.userId}")
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(uid: String) {
        social.markAllCloudNotificationsRead(uid)
    }

    suspend fun submitContentReport(
        context: Context? = null,
        targetType: ReportTargetType,
        targetId: String,
        targetOwnerUid: String,
        reason: ReportReason,
        details: String
    ): Result<Boolean> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTargetId = targetId.trim().take(128)
        val cleanTargetOwner = targetOwnerUid.trim().take(128)
        val cleanDetails = details.trim().take(500)
        if (cleanTargetId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Report target ID is required."))
        }
        if (cleanTargetOwner.isNotEmpty() && cleanTargetOwner == uid) {
            return Result.failure(IllegalArgumentException("You cannot report your own content."))
        }
        val reportRef = db.collection("content_reports").document()
        val rawPayload = buildMap<String, Any> {
            put("reporterUid", uid)
            put("targetType", targetType.name)
            put("targetId", cleanTargetId)
            if (cleanTargetOwner.isNotEmpty()) put("targetOwnerUid", cleanTargetOwner)
            put("reason", reason.name)
            if (cleanDetails.isNotEmpty()) put("details", cleanDetails)
            put("status", "PENDING")
        }
        return try {
            val writePayload = rawPayload.toMutableMap().apply {
                this["createdAt"] = FieldValue.serverTimestamp()
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            reportRef.set(writePayload).await()
            Result.success(true) // true = sent online immediately
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = FirestoreErrorClassifier.classify(e, OperationType.CREATE, reportRef.path)
            if (classified.category.isRetryable && outboxDao != null) {
                return try {
                    val json = JSONObject().apply {
                        rawPayload.forEach { (k, v) -> put(k, v) }
                    }.toString()
                    val existingPending = outboxDao.findPendingByTarget(
                        ownerUid = uid,
                        collectionPath = "content_reports",
                        documentId = reportRef.id
                    )
                    if (existingPending == null) {
                        outboxDao.enqueue(
                            OutboxEntity(
                                ownerUid = uid,
                                operationType = "CREATE",
                                collectionPath = "content_reports",
                                documentId = reportRef.id,
                                payloadJson = json,
                                syncState = SyncState.PENDING
                            )
                        )
                    }
                    if (context != null) OutboxSyncScheduler.enqueue(context)
                    Result.success(false) // false = queued offline for reliable sync
                } catch (queueErr: Exception) {
                    if (queueErr is CancellationException) throw queueErr
                    Result.failure(e)
                }
            }
            handleFirestoreError(e, OperationType.CREATE, reportRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(
        firebaseUser: FirebaseUser,
        credentialManager: CredentialManager? = null
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (firebaseUser.uid != uid) {
            return Result.failure(SecurityException("Authenticated user mismatch."))
        }
        return try {
            // Step 1: Pre-flight recent-login check BEFORE deleting any Firestore or Room data.
            val tokenResult = firebaseUser.getIdToken(true).await()
            val nowSeconds = System.currentTimeMillis() / 1000L
            val authAgeSeconds = nowSeconds - tokenResult.authTimestamp
            if (tokenResult.authTimestamp <= 0L || authAgeSeconds > RECENT_LOGIN_MAX_AGE_SECONDS) {
                return Result.failure(
                    RecentLoginRequiredException("Recent authentication is required before deleting your account.")
                )
            }

            // Step 2: Snapshot primary records so they can be restored if Auth deletion fails.
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val verifyRef = db.collection("verification_requests").document(uid)
            val subRef = db.collection("subscription_requests").document(uid)

            val userSnap = userRef.get().await()
            val publicSnap = publicRef.get().await()
            val verifySnap = verifyRef.get().await()
            val subSnap = subRef.get().await()

            val handle = userSnap.getString("username").orEmpty().trim()
            val handleRef = if (handle.isNotEmpty()) db.collection("usernames").document(handle) else null
            val handleSnap = handleRef?.get()?.await()
            val ownsHandle = handleSnap != null && handleSnap.exists() && handleSnap.getString("userId") == uid

            val subcollectionBackups = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            val subcollections = listOf("fcm_tokens", "following", "blocked_users", "muted_users", "notifications")
            val docsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()

            for (sub in subcollections) {
                val subDocs = userRef.collection(sub).get().await()
                subDocs.documents.forEach { doc ->
                    doc.data?.let { subcollectionBackups.add(doc.reference to it) }
                    docsToDelete.add(doc.reference)
                }
            }

            // Collect user-authored public content so no dangling personal records remain.
            // Note: innovation_vault records are intentionally preserved (immutable prior-art policy in firestore.rules).
            val ownedQueries = listOf(
                db.collection("posts").whereEqualTo("authorId", uid),
                db.collection("collaborations").whereEqualTo("ownerId", uid),
                db.collection("institutions").whereEqualTo("ownerId", uid)
            )
            ownedQueries.forEach { query ->
                val snap = query.get().await()
                snap.documents.forEach { doc ->
                    doc.data?.let { subcollectionBackups.add(doc.reference to it) }
                    docsToDelete.add(doc.reference)
                }
            }

            if (ownsHandle && handleRef != null) docsToDelete.add(handleRef)
            if (verifySnap.exists()) docsToDelete.add(verifyRef)
            if (subSnap.exists()) docsToDelete.add(subRef)
            if (publicSnap.exists()) docsToDelete.add(publicRef)
            if (userSnap.exists()) docsToDelete.add(userRef)

            // Step 3: Delete non-vault Cloud Storage files WHILE Auth token is still valid!
            // Abort BEFORE deleting Firestore/Auth if any file cleanup fails so we never report false success.
            // (vault_projects/$uid stays intact per immutable prior-art policy.)
            storage?.let { activeStorage ->
                val failedPaths = mutableListOf<String>()
                val listErrors = mutableListOf<String>()
                listOf(
                    "users/$uid/avatar",
                    "users/$uid/cover",
                    "verifications/$uid",
                    "posts/$uid"
                ).forEach { folder ->
                    val report = FirebaseStorageHelper.deleteStorageFolderWithReport(activeStorage, folder)
                    if (!report.isComplete) {
                        failedPaths.addAll(report.failedItems)
                        report.listError?.let { listErrors.add("$folder: $it") }
                    }
                }
                if (failedPaths.isNotEmpty() || listErrors.isNotEmpty()) {
                    Log.e(
                        TAG,
                        "Account deletion aborted before DB/Auth removal: storage cleanup incomplete " +
                            "(failedItems=${failedPaths.size}, listErrors=${listErrors.size})"
                    )
                    return Result.failure(
                        IllegalStateException("Could not delete all cloud files associated with this account. Please retry while online.")
                    )
                }
            }

            // Step 4: Commit Firestore cleanup in safe batches (max 450 ops per batch).
            docsToDelete.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }

            // Step 5: Delete Firebase Auth account. Roll back Firestore snapshot if this fails!
            try {
                firebaseUser.delete().await()
            } catch (authErr: Exception) {
                if (authErr is CancellationException) throw authErr
                Log.e(TAG, "firebaseUser.delete() failed; rolling back Firestore records", authErr)
                restoreDeletedAccountSnapshot(
                    userRef = userRef,
                    userData = userSnap.data,
                    publicRef = publicRef,
                    publicData = publicSnap.data,
                    handleRef = if (ownsHandle) handleRef else null,
                    handleData = if (ownsHandle) handleSnap?.data else null,
                    verifyRef = verifyRef,
                    verifyData = verifySnap.data,
                    subRef = subRef,
                    subData = subSnap.data,
                    subcollectionBackups = subcollectionBackups
                )
                throw authErr
            }

            // Step 6: Clear local Room tables & CredentialManager state ONLY after Auth & Cloud cleanup succeeded.
            vaultReceiptDao.deleteByOwner(uid)
            notificationDao.deleteByUser(uid)
            userProfileDao?.deleteByUid(uid)
            outboxDao?.deleteByOwner(uid)
            postDao?.clearAll()
            clearCredentialStateSafely(credentialManager)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun restoreDeletedAccountSnapshot(
        userRef: com.google.firebase.firestore.DocumentReference,
        userData: Map<String, Any>?,
        publicRef: com.google.firebase.firestore.DocumentReference,
        publicData: Map<String, Any>?,
        handleRef: com.google.firebase.firestore.DocumentReference?,
        handleData: Map<String, Any>?,
        verifyRef: com.google.firebase.firestore.DocumentReference,
        verifyData: Map<String, Any>?,
        subRef: com.google.firebase.firestore.DocumentReference,
        subData: Map<String, Any>?,
        subcollectionBackups: List<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>
    ) {
        val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
        if (userData != null) {
            val safeUser = userData.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            writes.add(userRef to safeUser)
        }
        if (publicData != null) {
            val safePublic = publicData.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            writes.add(publicRef to safePublic)
        }
        if (handleRef != null && handleData != null) {
            writes.add(handleRef to handleData)
        }
        if (verifyData != null) {
            writes.add(verifyRef to verifyData)
        }
        if (subData != null) {
            writes.add(subRef to subData)
        }
        writes.addAll(subcollectionBackups)

        writes.chunked(400).forEach { chunk ->
            try {
                val batch = db.batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit().await()
            } catch (rollbackErr: Exception) {
                Log.e(TAG, "Account rollback batch failed for ${chunk.size} docs", rollbackErr)
                // Retry non-elevated user/public profile documents individually if rules reject elevated fields.
                chunk.forEach { (ref, data) ->
                    try {
                        ref.set(data).await()
                    } catch (docErr: Exception) {
                        Log.w(TAG, "Individual rollback failed for ${ref.path}", docErr)
                        if (ref == userRef) {
                            val clamped = data.toMutableMap().apply {
                                this["subscriptionTier"] = SubscriptionTier.FREE.name
                                if (this["verificationStatus"] == "VERIFIED" || this["verificationStatus"] == "REJECTED") {
                                    this["verificationStatus"] = "UNVERIFIED"
                                }
                                this["updatedAt"] = FieldValue.serverTimestamp()
                            }
                            try { ref.set(clamped).await() } catch (e2: Exception) {
                                Log.e(TAG, "Clamped user rollback failed", e2)
                            }
                        } else if (ref == publicRef) {
                            val clamped = data.toMutableMap().apply {
                                this["verified"] = false
                                this["followersCount"] = 0L
                                this["followerUids"] = emptyList<String>()
                                this["updatedAt"] = FieldValue.serverTimestamp()
                            }
                            try { ref.set(clamped).await() } catch (e2: Exception) {
                                Log.e(TAG, "Clamped public_profile rollback failed", e2)
                            }
                        }
                    }
                }
            }
        }
    }
}
