package com.example.data.remote

import com.example.core.security.FirebaseBootstrap
import com.example.core.security.SecurityHashUtils
import com.example.data.model.VaultAuditLog
import com.example.data.model.VaultProject
import com.example.data.model.VaultVersion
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

class VaultSecurityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth? = FirebaseBootstrap.safeFirebaseAuth()
) {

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

    fun observePublicVaultByOwner(ownerUid: String, currentUid: String): Flow<List<VaultProject>> {
        val path = "innovation_vault"
        return db.collection(path)
            .whereEqualTo("accessLevel", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.ownerUid == ownerUid }
                    .sortedByDescending { it.effectiveTimestamp ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    fun observeVaultVersions(vaultId: String, currentUid: String): Flow<List<VaultVersion>> {
        val path = "innovation_vault/$vaultId/versions"
        return db.collection("innovation_vault").document(vaultId)
            .collection("versions")
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.versionNumber }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    fun observeVaultAuditLogs(vaultId: String, currentUid: String): Flow<List<VaultAuditLog>> {
        val path = "innovation_vault/$vaultId/audit_logs"
        return db.collection("innovation_vault").document(vaultId)
            .collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(VaultAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAtServer ?: Timestamp(0, 0) }
            }
            .wrapFirestore(OperationType.LIST, path, currentUid)
    }

    suspend fun createVaultVersion(
        vault: VaultProject,
        newTitle: String,
        newDescription: String,
        notes: String,
        attachmentNames: List<String> = vault.attachmentNames,
        attachmentUrls: List<String> = vault.attachmentUrls,
        attachmentHashes: List<String> = vault.attachmentHashes
    ): Result<VaultVersion> {
        auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = newTitle.trim().take(160)
        val cleanDesc = newDescription.trim().take(4000)
        if (cleanTitle.length < 3 || cleanDesc.length < 10) {
            return Result.failure(IllegalArgumentException("Title and description are too short."))
        }
        val nextVersion = (vault.currentVersion.coerceAtLeast(1)) + 1
        val prevHash = vault.latestVersionHash.takeIf { SecurityHashUtils.isValidSha256Hex(it) }
            ?: vault.effectiveHash
        val newHash = SecurityHashUtils.computeChainedVersionHash(
            vaultId = vault.id,
            versionNumber = nextVersion,
            prevHashSha256 = prevHash,
            title = cleanTitle,
            description = cleanDesc,
            attachmentHashes = attachmentHashes,
            attachmentNames = attachmentNames
        )
        val versionRef = db.collection("innovation_vault").document(vault.id)
            .collection("versions").document("v$nextVersion")
        return try {
            val cleanNames = attachmentNames.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val cleanUrls = attachmentUrls.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val cleanHashes = attachmentHashes.map { it.trim() }.filter { SecurityHashUtils.isValidSha256Hex(it) }.take(10)

            versionRef.set(
                mapOf(
                    "vaultId" to vault.id,
                    "versionNumber" to nextVersion,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "notes" to notes.trim().take(600),
                    "attachmentNames" to cleanNames,
                    "attachmentUrls" to cleanUrls,
                    "attachmentHashes" to cleanHashes,
                    "prevHashSha256" to prevHash,
                    "contentHashSha256" to newHash,
                    "createdAtServer" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("innovation_vault").document(vault.id)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "attachmentNames" to cleanNames,
                        "attachmentUrls" to cleanUrls,
                        "attachmentHashes" to cleanHashes,
                        "currentVersion" to nextVersion,
                        "latestVersionHash" to newHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(
                VaultVersion(
                    id = versionRef.id,
                    vaultId = vault.id,
                    versionNumber = nextVersion,
                    title = cleanTitle,
                    description = cleanDesc,
                    notes = notes.trim(),
                    attachmentNames = cleanNames,
                    attachmentUrls = cleanUrls,
                    attachmentHashes = cleanHashes,
                    prevHashSha256 = prevHash,
                    contentHashSha256 = newHash,
                    createdAtServer = Timestamp.now()
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, versionRef.path)
            Result.failure(e)
        }
    }

    suspend fun logVaultAudit(
        vaultId: String,
        actorName: String,
        action: String,
        details: String = "",
        ndaAccepted: Boolean = false
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeAction = action.uppercase().takeIf {
            it in setOf("VIEWED", "NDA_ACCEPTED", "EXPORTED_PDF", "VERIFIED_HASH", "VIEWER_ADDED")
        } ?: "VIEWED"
        val logRef = db.collection("innovation_vault").document(vaultId)
            .collection("audit_logs").document()
        return try {
            logRef.set(
                mapOf(
                    "vaultId" to vaultId,
                    "actorUid" to uid,
                    "actorName" to actorName.trim().ifBlank { "Innovator" }.take(80),
                    "action" to safeAction,
                    "details" to details.trim().take(400),
                    "ndaAccepted" to ndaAccepted,
                    "createdAtServer" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyVaultCertificate(referenceOrHash: String, currentUid: String): Result<VaultProject?> {
        val query = referenceOrHash.trim()
        if (query.length < 6) return Result.success(null)
        return try {
            val publicSnap = db.collection("innovation_vault")
                .whereEqualTo("accessLevel", "PUBLIC")
                .get()
                .await()
            val ownSnap = db.collection("innovation_vault")
                .whereEqualTo("ownerUid", currentUid)
                .get()
                .await()
            val candidates = (
                publicSnap.toObjects(VaultProject::class.java) +
                    ownSnap.toObjects(VaultProject::class.java)
                ).distinctBy { it.id }

            val matched = candidates.firstOrNull { project ->
                project.referenceCode.equals(query, ignoreCase = true) ||
                    project.contentHashSha256.equals(query, ignoreCase = true) ||
                    project.latestVersionHash.equals(query, ignoreCase = true)
            }
            Result.success(matched)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
