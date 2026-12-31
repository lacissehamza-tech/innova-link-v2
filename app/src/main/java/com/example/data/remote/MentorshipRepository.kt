package com.example.data.remote

import com.example.data.model.MentorshipRequest
import com.example.data.model.MentorshipStatus
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MentorshipRepository(
    private val db: FirebaseFirestore,
    private val social: ProfileSocialRepository,
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) {
    private fun requireUid(): String =
        auth?.currentUser?.uid ?: throw IllegalStateException("Not signed in")

    fun observeMentorshipRequests(
        institutionId: String,
        currentUid: String,
        isOwnerOrAdmin: Boolean
    ): Flow<List<MentorshipRequest>> {
        val baseRef = db.collection("institutions")
            .document(institutionId)
            .collection("mentorship_requests")
        val query = if (isOwnerOrAdmin) {
            baseRef
        } else {
            baseRef.whereEqualTo("requesterUid", currentUid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(MentorshipRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                if (auth?.currentUser?.uid == currentUid) {
                    handleFirestoreError(error as? Exception ?: Exception(error), OperationType.LIST, baseRef.path)
                }
                throw error
            }
    }

    suspend fun submitMentorshipRequest(
        institutionId: String,
        institutionName: String,
        requesterName: String,
        requesterUniversity: String,
        requesterSpecialization: String,
        projectTitle: String,
        domain: String,
        summary: String
    ): Result<MentorshipRequest> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanInstId = institutionId.trim()
        val cleanTitle = projectTitle.trim().take(160)
        val cleanDomain = domain.trim().take(80)
        val cleanSummary = summary.trim().take(1200)

        if (cleanInstId.isEmpty()) return Result.failure(IllegalArgumentException("Institution ID is required."))
        if (cleanTitle.length < 3) return Result.failure(IllegalArgumentException("Project title must be at least 3 characters."))
        if (cleanDomain.length < 2) return Result.failure(IllegalArgumentException("Project field/domain is required."))
        if (cleanSummary.length < 10) return Result.failure(IllegalArgumentException("Summary must be at least 10 characters."))

        val docRef = db.collection("institutions")
            .document(cleanInstId)
            .collection("mentorship_requests")
            .document()

        return try {
            val payload = mapOf(
                "institutionId" to cleanInstId,
                "institutionName" to institutionName.trim().take(160),
                "requesterUid" to uid,
                "requesterName" to requesterName.trim().ifBlank { "Innovator" }.take(80),
                "requesterUniversity" to requesterUniversity.trim().take(120),
                "requesterSpecialization" to requesterSpecialization.trim().take(120),
                "projectTitle" to cleanTitle,
                "domain" to cleanDomain,
                "summary" to cleanSummary,
                "status" to MentorshipStatus.PENDING.name,
                "reviewerNotes" to "",
                "reviewedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                MentorshipRequest(
                    id = docRef.id,
                    institutionId = cleanInstId,
                    institutionName = institutionName.trim().take(160),
                    requesterUid = uid,
                    requesterName = requesterName.trim().ifBlank { "Innovator" }.take(80),
                    requesterUniversity = requesterUniversity.trim().take(120),
                    requesterSpecialization = requesterSpecialization.trim().take(120),
                    projectTitle = cleanTitle,
                    domain = cleanDomain,
                    summary = cleanSummary,
                    status = MentorshipStatus.PENDING.name
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewMentorshipRequest(
        institutionId: String,
        request: MentorshipRequest,
        nextStatus: MentorshipStatus,
        reviewerNotes: String = ""
    ): Result<Unit> {
        val reviewerUid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanInstId = institutionId.trim()
        val cleanReqId = request.id.trim()
        if (cleanInstId.isEmpty() || cleanReqId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Request ID is required."))
        }
        val docRef = db.collection("institutions")
            .document(cleanInstId)
            .collection("mentorship_requests")
            .document(cleanReqId)
        return try {
            docRef.update(
                mapOf(
                    "status" to nextStatus.name,
                    "reviewerNotes" to reviewerNotes.trim().take(500),
                    "reviewedBy" to reviewerUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (request.requesterUid.isNotBlank() && request.requesterUid != reviewerUid) {
                runCatching {
                    social.createCloudNotification(
                        targetUid = request.requesterUid,
                        title = request.institutionName.ifBlank { "INNOVA LINK" }.take(140),
                        body = "${request.projectTitle.take(60)} — ${nextStatus.name}".take(500),
                        type = "COLLABORATION",
                        targetRoute = "explore",
                        targetId = cleanInstId
                    )
                }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelMentorshipRequest(institutionId: String, requestId: String): Result<Unit> {
        requireUid()
        val docRef = db.collection("institutions")
            .document(institutionId.trim())
            .collection("mentorship_requests")
            .document(requestId.trim())
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
