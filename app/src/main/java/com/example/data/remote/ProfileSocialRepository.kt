package com.example.data.remote

import com.example.core.i18n.AppLanguage
import com.example.core.search.SearchNormalizer
import com.example.core.security.FirebaseBootstrap
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.model.AudiencePolicy
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BlockedUserRecord
import com.example.data.model.CloudNotification
import com.example.data.model.CollaborationApplicant
import com.example.data.model.FollowRecord
import com.example.data.model.InstitutionDiscussion
import com.example.data.model.ProfileEntry
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.UserAccount
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProfileSocialRepository(
    private val db: FirebaseFirestore,
    private val notificationDao: NotificationDao,
    private val auth: FirebaseAuth? = FirebaseBootstrap.safeFirebaseAuth()
) {

    private fun requireUid(): String =
        auth?.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    private fun <T> Flow<T>.wrapFirestore(operationType: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            val ex = fs ?: (error as? Exception)
            if (ex != null && auth?.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, operationType, path)
            }
            throw error
        }

    suspend fun isUsernameAvailable(rawHandle: String, currentUid: String): Result<Boolean> {
        val clean = SearchNormalizer.normalizeUsername(rawHandle)
        if (!SearchNormalizer.isValidUsername(clean)) return Result.success(false)
        return try {
            val snap = db.collection("usernames").document(clean).get().await()
            val available = !snap.exists() || snap.getString("userId") == currentUid
            Result.success(available)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateFullProfile(
        displayName: String,
        usernameRaw: String,
        profileType: ProfileType,
        university: String,
        specialization: String,
        bio: String,
        city: String,
        country: String,
        spokenLanguages: List<String>,
        availabilityStatus: AvailabilityStatus,
        skills: List<String>,
        interests: List<String>,
        experience: List<ProfileEntry>,
        education: List<ProfileEntry>,
        externalLinks: Map<String, String>,
        photoUrl: String,
        coverUrl: String,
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
        preferredLanguage: AppLanguage
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name required" }

            val cleanUsername = if (usernameRaw.isBlank()) "" else SearchNormalizer.normalizeUsername(usernameRaw)
            if (cleanUsername.isNotEmpty()) {
                require(SearchNormalizer.isValidUsername(cleanUsername)) {
                    "Username must be 3-24 lowercase letters, numbers, or underscores."
                }
            }

            val cleanUniv = university.trim().take(160)
            val cleanSpec = specialization.trim().take(160)
            val cleanBio = bio.trim().take(600)
            val cleanCity = city.trim().take(80)
            val cleanCountry = country.trim().take(80)
            val cleanLanguages = spokenLanguages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
            val cleanSkills = skills.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(20)
            val cleanInterests = interests.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(20)
            val cleanExp = experience.take(15).map { entryToMap(it) }
            val cleanEdu = education.take(15).map { entryToMap(it) }
            val cleanLinks = externalLinks.entries
                .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                .take(8)
                .associate { it.key.trim().take(32) to it.value.trim().take(300) }
            val tokens = SearchNormalizer.buildSearchTokens(
                cleanName,
                cleanUsername,
                cleanUniv,
                cleanSpec,
                cleanCity,
                cleanCountry,
                cleanSkills.joinToString(" "),
                cleanInterests.joinToString(" ")
            )

            val lastActiveValue: Any? = if (showOnlineStatus) FieldValue.serverTimestamp() else null
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)

            // Execute read -> validate -> reserve new @username -> update profiles -> release old @username atomically.
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("User profile document does not exist yet.")
                }
                val publicSnap = tx.get(publicRef)
                val previousUsername = userSnap.getString("username").orEmpty().trim()

                val isClaimingNew = cleanUsername.isNotEmpty() && cleanUsername != previousUsername
                val isReleasingOld = previousUsername.isNotEmpty() && previousUsername != cleanUsername

                val newHandleRef = if (isClaimingNew) db.collection("usernames").document(cleanUsername) else null
                val newHandleSnap = if (newHandleRef != null) tx.get(newHandleRef) else null

                val prevHandleRef = if (isReleasingOld) db.collection("usernames").document(previousUsername) else null
                val prevHandleSnap = if (prevHandleRef != null) tx.get(prevHandleRef) else null

                if (newHandleRef != null && newHandleSnap != null) {
                    if (newHandleSnap.exists() && newHandleSnap.getString("userId") != uid) {
                        throw IllegalStateException("This username is already taken.")
                    }
                    if (!newHandleSnap.exists()) {
                        tx.set(
                            newHandleRef,
                            mapOf(
                                "userId" to uid,
                                "username" to cleanUsername,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val userUpdates = hashMapOf<String, Any?>(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "photoUrl" to photoUrl.take(1000),
                    "coverUrl" to coverUrl.take(1000),
                    "profileType" to profileType.name,
                    "university" to cleanUniv,
                    "specialization" to cleanSpec,
                    "bio" to cleanBio,
                    "city" to cleanCity,
                    "country" to cleanCountry,
                    "spokenLanguages" to cleanLanguages,
                    "availabilityStatus" to availabilityStatus.name,
                    "skills" to cleanSkills,
                    "interests" to cleanInterests,
                    "experience" to cleanExp,
                    "education" to cleanEdu,
                    "externalLinks" to cleanLinks,
                    "privacyPublicProfile" to privacyPublicProfile,
                    "privacyAllowMessages" to privacyAllowMessages,
                    "privacyAiConsent" to privacyAiConsent,
                    "privacyAnalyticsOptIn" to privacyAnalyticsOptIn,
                    "showEmailOnProfile" to showEmailOnProfile,
                    "showPublicVault" to showPublicVault,
                    "showCareerTimeline" to showCareerTimeline,
                    "showOnlineStatus" to showOnlineStatus,
                    "whoCanMessage" to whoCanMessage.name,
                    "whoCanMention" to whoCanMention.name,
                    "biometricLockEnabled" to biometricLockEnabled,
                    "preferredLanguage" to preferredLanguage.name,
                    "lastActiveAt" to lastActiveValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(userRef, userUpdates)

                if (publicSnap.exists()) {
                    val publicUpdates = hashMapOf<String, Any?>(
                        "displayName" to cleanName,
                        "username" to cleanUsername,
                        "photoUrl" to photoUrl.take(1000),
                        "coverUrl" to coverUrl.take(1000),
                        "profileType" to profileType.name,
                        "university" to cleanUniv,
                        "specialization" to cleanSpec,
                        "bio" to cleanBio,
                        "city" to cleanCity,
                        "country" to cleanCountry,
                        "spokenLanguages" to cleanLanguages,
                        "availabilityStatus" to availabilityStatus.name,
                        "skills" to cleanSkills,
                        "interests" to cleanInterests,
                        "experience" to cleanExp,
                        "education" to cleanEdu,
                        "externalLinks" to cleanLinks,
                        "discoverable" to privacyPublicProfile,
                        "allowMessages" to privacyAllowMessages,
                        "showPublicVault" to showPublicVault,
                        "showCareerTimeline" to showCareerTimeline,
                        "showOnlineStatus" to showOnlineStatus,
                        "whoCanMessage" to whoCanMessage.name,
                        "whoCanMention" to whoCanMention.name,
                        "searchTokens" to tokens,
                        "lastActiveAt" to lastActiveValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.update(publicRef, publicUpdates)
                } else {
                    tx.set(
                        publicRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "username" to cleanUsername,
                            "photoUrl" to photoUrl.take(1000),
                            "coverUrl" to coverUrl.take(1000),
                            "profileType" to profileType.name,
                            "university" to cleanUniv,
                            "specialization" to cleanSpec,
                            "bio" to cleanBio,
                            "city" to cleanCity,
                            "country" to cleanCountry,
                            "spokenLanguages" to cleanLanguages,
                            "availabilityStatus" to availabilityStatus.name,
                            "skills" to cleanSkills,
                            "interests" to cleanInterests,
                            "experience" to cleanExp,
                            "education" to cleanEdu,
                            "externalLinks" to cleanLinks,
                            "verified" to false,
                            "discoverable" to privacyPublicProfile,
                            "allowMessages" to privacyAllowMessages,
                            "showPublicVault" to showPublicVault,
                            "showCareerTimeline" to showCareerTimeline,
                            "showOnlineStatus" to showOnlineStatus,
                            "whoCanMessage" to whoCanMessage.name,
                            "whoCanMention" to whoCanMention.name,
                            "followersCount" to 0L,
                            "followingCount" to 0L,
                            "followerUids" to emptyList<String>(),
                            "searchTokens" to tokens,
                            "lastActiveAt" to lastActiveValue,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Release old @username ONLY as part of the same committed transaction.
                if (prevHandleRef != null && prevHandleSnap != null && prevHandleSnap.exists() && prevHandleSnap.getString("userId") == uid) {
                    tx.delete(prevHandleRef)
                }
            }.await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateOnlinePresence(uid: String, showOnlineStatus: Boolean) {
        val value: Any? = if (showOnlineStatus) FieldValue.serverTimestamp() else null
        runCatching {
            db.collection("users").document(uid)
                .update(mapOf("lastActiveAt" to value, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
        runCatching {
            db.collection("public_profiles").document(uid)
                .update(mapOf("lastActiveAt" to value, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
    }

    fun observePublicProfile(targetUid: String, currentUid: String): Flow<PublicProfile?> {
        val path = "public_profiles/$targetUid"
        return db.collection("public_profiles").document(targetUid)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .wrapFirestore(OperationType.GET, path, currentUid)
    }

    fun observeFollowers(targetUid: String, currentUid: String): Flow<List<FollowRecord>> {
        val path = "public_profiles/$targetUid/followers"
        return db.collection("public_profiles").document(targetUid)
            .collection("followers")
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    fun observeFollowing(targetUid: String, currentUid: String): Flow<List<FollowRecord>> {
        val path = "users/$targetUid/following"
        return db.collection("users").document(targetUid)
            .collection("following")
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    suspend fun toggleFollowProfile(
        target: PublicProfile,
        currentUser: UserAccount?,
        fallbackName: String,
        fallbackPhoto: String,
        followNotificationBody: String = "Started following your profile"
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == target.userId) return Result.failure(IllegalArgumentException("Cannot follow self"))
        val path = "public_profiles/${target.userId}"
        return try {
            val currentlyFollowing = uid in target.followerUids
            val delta = if (currentlyFollowing && target.followersCount > 0L) -1L else if (!currentlyFollowing) 1L else 0L
            val arrayOp = if (currentlyFollowing) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            val myDisplayName = currentUser?.displayName?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Innovator" }

            val targetPublicRef = db.collection("public_profiles").document(target.userId)
            val targetFollowerRef = targetPublicRef.collection("followers").document(uid)
            val myFollowingRef = db.collection("users").document(uid).collection("following").document(target.userId)
            val myUserRef = db.collection("users").document(uid)
            val myPublicRef = db.collection("public_profiles").document(uid)
            val myPublicExists = runCatching { myPublicRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            batch.update(
                targetPublicRef,
                mapOf(
                    "followersCount" to FieldValue.increment(delta),
                    "followerUids" to arrayOp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!currentlyFollowing) {
                batch.set(
                    targetFollowerRef,
                    mapOf(
                        "uid" to uid,
                        "displayName" to myDisplayName.take(80),
                        "username" to (currentUser?.username ?: ""),
                        "photoUrl" to (currentUser?.photoUrl ?: fallbackPhoto).take(1000),
                        "profileType" to (currentUser?.profileType ?: ProfileType.STUDENT.name),
                        "verified" to (currentUser?.verificationStatus == "VERIFIED"),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    myFollowingRef,
                    mapOf(
                        "uid" to target.userId,
                        "displayName" to target.displayName.ifBlank { "Innovator" }.take(80),
                        "username" to target.username,
                        "photoUrl" to target.photoUrl.take(1000),
                        "profileType" to target.profileType,
                        "verified" to target.verified,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                val nextFollowingCount = ((currentUser?.followingCount ?: 0L) + 1L).coerceAtMost(1000000L)
                batch.update(myUserRef, mapOf("followingCount" to nextFollowingCount, "updatedAt" to FieldValue.serverTimestamp()))
                if (myPublicExists) {
                    batch.update(myPublicRef, mapOf("followingCount" to nextFollowingCount, "updatedAt" to FieldValue.serverTimestamp()))
                }
            } else {
                batch.delete(targetFollowerRef)
                batch.delete(myFollowingRef)
                val nextFollowingCount = ((currentUser?.followingCount ?: 0L) - 1L).coerceAtLeast(0L)
                batch.update(myUserRef, mapOf("followingCount" to nextFollowingCount, "updatedAt" to FieldValue.serverTimestamp()))
                if (myPublicExists) {
                    batch.update(myPublicRef, mapOf("followingCount" to nextFollowingCount, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
            batch.commit().await()

            if (!currentlyFollowing) {
                runCatching {
                    createCloudNotification(
                        targetUid = target.userId,
                        title = myDisplayName,
                        body = followNotificationBody,
                        type = "FOLLOW",
                        targetRoute = "profile",
                        targetId = uid
                    )
                }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUserRecord>> {
        val path = "users/$uid/blocked_users"
        return db.collection("users").document(uid).collection("blocked_users")
            .snapshots()
            .map { snap ->
                snap.toObjects(BlockedUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, uid)
    }

    fun observeMutedUsers(uid: String): Flow<List<BlockedUserRecord>> {
        val path = "users/$uid/muted_users"
        return db.collection("users").document(uid).collection("muted_users")
            .snapshots()
            .map { snap ->
                snap.toObjects(BlockedUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, uid)
    }

    suspend fun blockUser(targetUid: String, displayName: String, photoUrl: String): Result<Unit> {
        val uid = requireUid()
        if (uid == targetUid) return Result.failure(IllegalArgumentException("Cannot block self"))
        val path = "users/$uid/blocked_users/$targetUid"
        return try {
            db.collection("users").document(uid).collection("blocked_users").document(targetUid)
                .set(
                    mapOf(
                        "blockedUid" to targetUid,
                        "displayName" to displayName.take(80),
                        "photoUrl" to photoUrl.take(1000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        val uid = requireUid()
        val path = "users/$uid/blocked_users/$targetUid"
        return try {
            db.collection("users").document(uid).collection("blocked_users").document(targetUid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun muteUser(targetUid: String, displayName: String, photoUrl: String): Result<Unit> {
        val uid = requireUid()
        if (uid == targetUid) return Result.failure(IllegalArgumentException("Cannot mute self"))
        val path = "users/$uid/muted_users/$targetUid"
        return try {
            db.collection("users").document(uid).collection("muted_users").document(targetUid)
                .set(
                    mapOf(
                        "blockedUid" to targetUid,
                        "displayName" to displayName.take(80),
                        "photoUrl" to photoUrl.take(1000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unmuteUser(targetUid: String): Result<Unit> {
        val uid = requireUid()
        val path = "users/$uid/muted_users/$targetUid"
        return try {
            db.collection("users").document(uid).collection("muted_users").document(targetUid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCloudNotifications(uid: String): Flow<List<CloudNotification>> {
        val path = "users/$uid/notifications"
        return db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(CloudNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(50)
            }
            .wrapFirestore(OperationType.LIST, path, uid)
    }

    suspend fun syncCloudNotificationsToRoom(uid: String, items: List<CloudNotification>) {
        items.forEach { item ->
            if (item.id.isBlank()) return@forEach
            val exists = notificationDao.existsByRemoteId(uid, item.id)
            if (!exists) {
                notificationDao.insert(
                    NotificationEntity(
                        userId = uid,
                        title = item.title,
                        body = item.body,
                        type = item.type,
                        timestampMillis = item.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        readFlag = item.read,
                        remoteId = item.id,
                        targetRoute = item.targetRoute.ifBlank { "home" },
                        targetId = item.targetId
                    )
                )
            } else if (item.read) {
                notificationDao.markReadByRemoteId(uid, item.id)
            }
        }
    }

    suspend fun markAllCloudNotificationsRead(uid: String) {
        notificationDao.markAllRead(uid)
        runCatching {
            val unread = db.collection("users").document(uid).collection("notifications")
                .whereEqualTo("read", false)
                .get()
                .await()
            if (!unread.isEmpty) {
                val batch = db.batch()
                unread.documents.forEach { doc -> batch.update(doc.reference, "read", true) }
                batch.commit().await()
            }
        }
    }

    suspend fun createCloudNotification(
        targetUid: String,
        title: String,
        body: String,
        type: String,
        targetRoute: String = "home",
        targetId: String = ""
    ) {
        if (targetUid.isBlank()) return
        val docRef = db.collection("users").document(targetUid).collection("notifications").document()
        docRef.set(
            mapOf(
                "userId" to targetUid,
                "title" to title.trim().ifBlank { "INNOVA LINK" }.take(140),
                "body" to body.trim().ifBlank { "Update" }.take(500),
                "type" to type.trim().ifBlank { "INFO" }.take(40),
                "targetRoute" to targetRoute.trim().ifBlank { "home" }.take(40),
                "targetId" to targetId.trim().take(128),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeCollabApplicants(collabId: String, currentUid: String): Flow<List<CollaborationApplicant>> {
        val path = "collaborations/$collabId/applicants"
        return db.collection("collaborations").document(collabId).collection("applicants")
            .snapshots()
            .map { snap ->
                snap.toObjects(CollaborationApplicant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    suspend fun submitCollabApplicant(
        collabId: String,
        user: UserAccount?,
        fallbackName: String,
        message: String
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "collaborations/$collabId/applicants/$uid"
        return try {
            val applicantRef = db.collection("collaborations").document(collabId)
                .collection("applicants").document(uid)
            val displayName = user?.displayName?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Innovator" }
            applicantRef.set(
                mapOf(
                    "collabId" to collabId,
                    "applicantUid" to uid,
                    "applicantName" to displayName.take(80),
                    "applicantPhotoUrl" to (user?.photoUrl ?: "").take(1000),
                    "applicantRole" to (user?.profileType ?: ProfileType.STUDENT.name),
                    "applicantUniversity" to (user?.university ?: "").take(160),
                    "message" to message.trim().take(600),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("collaborations").document(collabId).update(
                    mapOf(
                        "applicantUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewCollabApplicant(
        collabId: String,
        applicantUid: String,
        projectTitle: String,
        status: String,
        notificationBody: String? = null
    ): Result<Unit> {
        requireUid()
        val normalized = if (status == "ACCEPTED") "ACCEPTED" else "REJECTED"
        val path = "collaborations/$collabId/applicants/$applicantUid"
        return try {
            db.collection("collaborations").document(collabId)
                .collection("applicants").document(applicantUid)
                .update(
                    mapOf(
                        "status" to normalized,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            runCatching {
                createCloudNotification(
                    targetUid = applicantUid,
                    title = projectTitle.ifBlank { "Collaboration" },
                    body = notificationBody?.takeIf { it.isNotBlank() } ?: "Application status: $normalized",
                    type = "COLLABORATION",
                    targetRoute = "explore",
                    targetId = collabId
                )
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeInstitutionDiscussions(institutionId: String, currentUid: String): Flow<List<InstitutionDiscussion>> {
        val path = "institutions/$institutionId/discussions"
        return db.collection("institutions").document(institutionId).collection("discussions")
            .snapshots()
            .map { snap ->
                snap.toObjects(InstitutionDiscussion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    suspend fun postInstitutionDiscussion(
        institutionId: String,
        authorName: String,
        authorRole: String,
        text: String
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(800)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Discussion text required"))
        val docRef = db.collection("institutions").document(institutionId).collection("discussions").document()
        return try {
            docRef.set(
                mapOf(
                    "institutionId" to institutionId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Innovator" }.take(80),
                    "authorRole" to authorRole.ifBlank { ProfileType.STUDENT.name },
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteInstitutionDiscussion(institutionId: String, msgId: String): Result<Unit> {
        requireUid()
        val path = "institutions/$institutionId/discussions/$msgId"
        return try {
            db.collection("institutions").document(institutionId)
                .collection("discussions").document(msgId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun entryToMap(entry: ProfileEntry): Map<String, Any> = mapOf(
        "id" to entry.id.ifBlank { java.util.UUID.randomUUID().toString().take(8) },
        "title" to entry.title.trim().take(120),
        "organization" to entry.organization.trim().take(120),
        "startYear" to entry.startYear.trim().take(10),
        "endYear" to entry.endYear.trim().take(10),
        "isCurrent" to entry.isCurrent,
        "description" to entry.description.trim().take(400)
    )
}
