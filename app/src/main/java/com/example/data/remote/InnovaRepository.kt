package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.security.FirebaseBootstrap
import com.example.core.security.HashUtils
import com.example.core.security.SecurityHashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.core.storage.MediaUploadKind
import com.example.core.storage.StorageUploadResult
import com.example.data.local.AppPreferences
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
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
import com.example.data.model.Conversation
import com.example.data.model.Institution
import com.example.data.model.InstitutionType
import com.example.data.model.PostComment
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserAccount
import com.example.data.model.VaultProject
import com.example.data.model.VerificationRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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

class InnovaRepository(
    private val db: FirebaseFirestore,
    private val vaultReceiptDao: VaultReceiptDao,
    private val notificationDao: NotificationDao,
    private val auth: FirebaseAuth? = FirebaseBootstrap.safeFirebaseAuth(),
    private val storage: FirebaseStorage? = FirebaseBootstrap.safeStorage(),
    private val functions: FirebaseFunctions? = FirebaseBootstrap.safeFunctions()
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
                snapshot.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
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

    fun observePosts(uid: String): Flow<List<CommunityPost>> {
        val path = "posts"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommunityPost::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> {
        val path = "conversations/$conversationId/messages"
        return db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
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
        maxBytes: Long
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
            maxBytes = maxBytes
        )
    }

    suspend fun uploadAudioFile(
        file: File,
        storageFolder: String
    ): Result<StorageUploadResult> {
        val activeStorage = storage
            ?: return Result.failure(IllegalStateException("Cloud storage is unavailable"))
        return FirebaseStorageHelper.uploadFile(
            storage = activeStorage,
            file = file,
            storageFolder = storageFolder,
            kind = MediaUploadKind.AUDIO,
            maxBytes = FirebaseStorageHelper.MAX_CHAT_BYTES
        )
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
                val snap = userRef.get().await()
            val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }?.take(80)
                ?: prefs.pendingDisplayName.takeIf { it.isNotBlank() }?.take(80)
                ?: firebaseUser.email?.substringBefore("@")?.take(80)
                ?: "Innovator"

            if (!snap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to (firebaseUser.email ?: ""),
                    "photoUrl" to (firebaseUser.photoUrl?.toString()?.take(500)),
                    "profileType" to prefs.pendingRole.name,
                    "university" to prefs.pendingUniversity.take(160),
                    "specialization" to prefs.pendingSpecialization.take(160),
                    "bio" to "",
                    "skills" to emptyList<String>(),
                    "interests" to emptyList<String>(),
                    "verificationStatus" to "UNVERIFIED",
                    "privacyPublicProfile" to true,
                    "privacyAllowMessages" to true,
                    "privacyAiConsent" to prefs.aiConsentGranted,
                    "privacyAnalyticsOptIn" to prefs.analyticsOptIn,
                    "biometricLockEnabled" to prefs.biometricEnabled,
                    "preferredLanguage" to prefs.language.name,
                    "subscriptionTier" to "FREE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(userPayload).await()
            }

            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val publicPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "photoUrl" to (firebaseUser.photoUrl?.toString()?.take(500)),
                    "profileType" to prefs.pendingRole.name,
                    "university" to prefs.pendingUniversity.take(160),
                    "specialization" to prefs.pendingSpecialization.take(160),
                    "bio" to "",
                    "skills" to emptyList<String>(),
                    "verified" to false,
                    "discoverable" to true,
                    "followersCount" to 0L,
                    "followerUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                publicRef.set(publicPayload).await()
            }

                seedEcosystemIfNeeded(uid, displayName)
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
                        "verified" to false,
                        "publicListing" to true,
                        "followerUids" to listOf(uid),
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
                    db.collection("institutions").document(id).set(data).await()
                }
            }

            val postRef = db.collection("posts").document("welcome_khenchela_2026")
            if (!postRef.get().await().exists()) {
                postRef.set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to currentUserName,
                        "authorRole" to ProfileType.RESEARCHER.name,
                        "authorInstitution" to "Abbas Laghrour University, Khenchela",
                        "title" to "Smart Aures Water Telemetry & Solar IoT Initiative",
                        "content" to "Launching an open university-incubator collaboration in Khenchela to monitor mountain irrigation networks using LoRaWAN sensors and edge AI.",
                        "category" to "AgriTech & IoT",
                        "hashtags" to listOf("#Khenchela", "#Algeria", "#AgriTech", "#Decision1275"),
                        "visibility" to "PUBLIC",
                        "likesCount" to 12L,
                        "likedByUids" to emptyList<String>(),
                        "commentsCount" to 0L,
                        "trendingScore" to 24L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val collabRef = db.collection("collaborations").document("collab_khenchela_ai_01")
            if (!collabRef.get().await().exists()) {
                collabRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to currentUserName,
                        "ownerInstitution" to "Abbas Laghrour University, Khenchela",
                        "projectTitle" to "Arabic & Amazigh Academic Speech Summarizer",
                        "summary" to "Looking for an NLP researcher, Android Compose developer, and incubator mentor to bring multilingual lecture transcription to Algerian campuses.",
                        "neededRoles" to listOf("Developer", "Researcher", "Mentor"),
                        "neededSkills" to listOf("Kotlin", "PyTorch", "Speech AI"),
                        "targetAudience" to "ALL",
                        "status" to CollabStatus.OPEN.name,
                        "visibility" to "PUBLIC",
                        "applicantUids" to emptyList<String>(),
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

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "photoUrl" to photoUrl.take(1000),
                    "profileType" to profileType.name,
                    "university" to university.trim().take(160),
                    "specialization" to specialization.trim().take(160),
                    "bio" to bio.trim().take(600),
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
            ).await()

            val publicRef = db.collection("public_profiles").document(uid)
            val publicExists = publicRef.get().await().exists()
            if (publicExists) {
                publicRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "photoUrl" to photoUrl.take(1000),
                        "profileType" to profileType.name,
                        "university" to university.trim().take(160),
                        "specialization" to specialization.trim().take(160),
                        "bio" to bio.trim().take(600),
                        "skills" to cleanSkills,
                        "discoverable" to privacyPublicProfile,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                publicRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "photoUrl" to photoUrl.take(1000),
                        "profileType" to profileType.name,
                        "university" to university.trim().take(160),
                        "specialization" to specialization.trim().take(160),
                        "bio" to bio.trim().take(600),
                        "skills" to cleanSkills,
                        "verified" to false,
                        "discoverable" to privacyPublicProfile,
                        "followersCount" to 0L,
                        "followerUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(fields: Map<String, Any>, discoverable: Boolean? = null): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val payload = fields.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("users").document(uid).update(payload).await()
            if (discoverable != null) {
                val publicRef = db.collection("public_profiles").document(uid)
                if (publicRef.get().await().exists()) {
                    publicRef.update(
                        mapOf(
                            "discoverable" to discoverable,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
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
        val path = "public_profiles/$targetUserId"
        return try {
            requireUserId()
            val ref = db.collection("public_profiles").document(targetUserId)
            val delta = if (currentlyFollowing && currentFollowersCount > 0L) -1L else if (!currentlyFollowing) 1L else 0L
            val arrayOp = if (currentlyFollowing) FieldValue.arrayRemove(currentUid) else FieldValue.arrayUnion(currentUid)
            ref.update(
                mapOf(
                    "followersCount" to FieldValue.increment(delta),
                    "followerUids" to arrayOp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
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
                "attachmentNames" to cleanAttachments,
                "attachmentUrls" to cleanAttachmentUrls,
                "attachmentHashes" to cleanAttachmentHashes,
                "contentHashSha256" to contentHashSha256,
                "disclaimerAccepted" to true,
                "createdAtServer" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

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
                    type = "VAULT"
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
                    attachmentNames = cleanAttachments,
                    attachmentUrls = cleanAttachmentUrls,
                    attachmentHashes = cleanAttachmentHashes,
                    contentHashSha256 = contentHashSha256,
                    sha256Digest = contentHashSha256,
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
        val path = "innovation_vault/$projectId"
        return try {
            requireUserId()
            val instIds = sharedInstitutions.map { it.id }.take(10)
            val instNames = sharedInstitutions.map { it.name }.take(10)
            db.collection("innovation_vault").document(projectId).update(
                mapOf(
                    "accessLevel" to accessLevel.name,
                    "sharedInstitutionIds" to instIds,
                    "sharedInstitutionNames" to instNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            vaultReceiptDao.updateReceiptAccess(
                id = projectId,
                accessLevel = accessLevel.name,
                sharedInstitutions = instNames.joinToString(", ")
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addApprovedViewer(
        vaultId: String,
        viewerUid: String,
        viewerName: String,
        viewerRole: String
    ): Result<Unit> {
        val ownerUid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanViewerUid = viewerUid.trim().take(128)
        if (!cleanViewerUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Reviewer UID must contain only letters, numbers, underscores, or hyphens."))
        }
        val path = "innovation_vault/$vaultId/approved_viewers/$cleanViewerUid"
        return try {
            db.collection("innovation_vault").document(vaultId)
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
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeApprovedViewer(vaultId: String, viewerUid: String): Result<Unit> {
        val cleanViewerUid = viewerUid.trim().take(128)
        val path = "innovation_vault/$vaultId/approved_viewers/$cleanViewerUid"
        return try {
            requireUserId()
            db.collection("innovation_vault").document(vaultId)
                .collection("approved_viewers").document(cleanViewerUid)
                .delete()
                .await()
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

            val cleanTags = hashtags.map {
                val t = it.trim()
                if (t.startsWith("#")) t else "#$t"
            }.filter { it.length > 1 }.take(8)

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
        requireUserId()
        val path = "posts/$postId"
        return try {
            val cleanTitle = title.trim().take(180)
            val cleanContent = content.trim().take(3000)
            val cleanCategory = category.trim().ifEmpty { "Innovation" }.take(80)
            require(cleanTitle.length >= 2 && cleanContent.length >= 2) { "Title and content required" }

            val cleanTags = hashtags.map {
                val t = it.trim()
                if (t.startsWith("#")) t else "#$t"
            }.filter { it.length > 1 }.take(8)

            db.collection("posts").document(postId).update(
                mapOf(
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "category" to cleanCategory,
                    "hashtags" to cleanTags,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        requireUserId()
        val path = "posts/$postId"
        return try {
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(post: CommunityPost): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "posts/${post.id}"
        return try {
            val alreadyLiked = uid in post.likedByUids
            val delta = if (alreadyLiked && post.likesCount > 0L) -1L else if (!alreadyLiked) 1L else 0L
            val trendingDelta = if (alreadyLiked && post.trendingScore > 0L) -1L else if (!alreadyLiked) 1L else 0L
            val arrayOp = if (alreadyLiked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.collection("posts").document(post.id).update(
                mapOf(
                    "likesCount" to FieldValue.increment(delta),
                    "likedByUids" to arrayOp,
                    "trendingScore" to FieldValue.increment(trendingDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, authorName: String, text: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val commentRef = db.collection("posts").document(postId).collection("comments").document()
        return try {
            val cleanText = text.trim().take(800)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            commentRef.set(
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifEmpty { "Innovator" }.take(80),
                    "text" to cleanText,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("posts").document(postId).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "trendingScore" to FieldValue.increment(2L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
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
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to ownerName.trim().ifEmpty { "Innovator" }.take(80),
                    "ownerInstitution" to ownerInstitution.trim().take(160),
                    "projectTitle" to cleanTitle,
                    "summary" to cleanSummary,
                    "neededRoles" to neededRoles.map { it.trim() }.filter { it.isNotEmpty() }.take(8),
                    "neededSkills" to neededSkills.map { it.trim() }.filter { it.isNotEmpty() }.take(10),
                    "targetAudience" to targetAudience,
                    "status" to CollabStatus.OPEN.name,
                    "visibility" to "PUBLIC",
                    "applicantUids" to emptyList<String>(),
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
        val path = "collaborations/$collabId"
        return try {
            db.collection("collaborations").document(collabId).update(
                mapOf(
                    "applicantUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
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
        val path = "institutions/${institution.id}"
        return try {
            val following = uid in institution.followerUids
            val arrayOp = if (following) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.collection("institutions").document(institution.id).update(
                mapOf(
                    "followerUids" to arrayOp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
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
            val msgPayload = mapOf(
                "conversationId" to conversation.id,
                "memberUids" to conversation.memberUids.take(20),
                "senderId" to uid,
                "senderName" to senderName.trim().ifEmpty { "Innovator" }.take(80),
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

            notificationDao.insert(
                NotificationEntity(
                    userId = uid,
                    title = conversation.title,
                    body = cleanText.take(100),
                    type = "MESSAGE"
                )
            )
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
        notificationDao.markAllRead(uid)
    }

    suspend fun deleteAccount(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            runCatching {
                val tokenDocs = db.collection("users").document(uid)
                    .collection("fcm_tokens").get().await()
                tokenDocs.documents.forEach { it.reference.delete().await() }
            }
            runCatching { db.collection("verification_requests").document(uid).delete().await() }
            runCatching { db.collection("subscription_requests").document(uid).delete().await() }
            runCatching { db.collection("public_profiles").document(uid).delete().await() }
            db.collection("users").document(uid).delete().await()

            vaultReceiptDao.deleteByOwner(uid)
            notificationDao.deleteByUser(uid)

            firebaseUser.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
