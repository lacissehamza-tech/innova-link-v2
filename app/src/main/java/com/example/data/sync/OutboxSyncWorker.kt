package com.example.data.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.core.security.FirebaseBootstrap
import com.example.data.local.ConflictResolutionOutcome
import com.example.data.local.ConflictResolver
import com.example.data.local.InnovaDatabase
import com.example.data.local.SyncState
import com.example.data.remote.FirestoreErrorClassifier
import com.example.data.remote.OperationType
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "OutboxSyncWorker"
private const val UNIQUE_WORK_NAME = "innova_outbox_sync"
private const val MAX_RETRY_ATTEMPTS = 5

object OutboxSyncPolicy {
    val ALLOWED_COLLECTIONS = setOf("users", "public_profiles", "posts", "content_reports")
    private val VALID_DOC_ID = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

    fun isValidTarget(collectionPath: String, documentId: String): Boolean =
        collectionPath in ALLOWED_COLLECTIONS && VALID_DOC_ID.matches(documentId)
}

class OutboxSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUid = FirebaseBootstrap.safeCurrentUser()?.uid
            ?: return Result.success()

        val db = InnovaDatabase.getInstance(applicationContext)
        val outboxDao = db.outboxDao()
        val pending = outboxDao.getPendingOperationsForOwner(ownerUid = currentUid, limit = 25)
        if (pending.isEmpty()) return Result.success()

        val databaseId = applicationContext.getString(R.string.firestore_database_id)
        val firestore = FirebaseBootstrap.safeFirestore(databaseId)
            ?: return Result.retry()

        var needsRetry = false

        for (op in pending) {
            if (op.ownerUid != currentUid || op.syncState == SyncState.CONFLICT) {
                continue
            }
            if (!OutboxSyncPolicy.isValidTarget(op.collectionPath, op.documentId)) {
                outboxDao.updateStatus(
                    id = op.id,
                    state = SyncState.FAILED,
                    retryCount = op.retryCount,
                    lastError = "INVALID_TARGET"
                )
                continue
            }
            if (op.retryCount >= MAX_RETRY_ATTEMPTS) {
                outboxDao.updateStatus(
                    id = op.id,
                    state = SyncState.FAILED,
                    retryCount = op.retryCount,
                    lastError = "MAX_RETRIES_REACHED"
                )
                continue
            }

            try {
                val docRef = firestore.collection(op.collectionPath).document(op.documentId)
                when (op.operationType.uppercase()) {
                    "DELETE" -> {
                        docRef.delete().await()
                        outboxDao.deleteById(op.id)
                    }
                    "CREATE" -> {
                        val existingSnap = runCatching { docRef.get().await() }.getOrNull()
                        if (existingSnap != null && existingSnap.exists()) {
                            // Avoid duplicate creation or clobbering an already-committed document on retry.
                            Log.i(TAG, "CREATE skipped; doc already exists in ${op.collectionPath}")
                            outboxDao.deleteById(op.id)
                            continue
                        }
                        val payloadMap = jsonToSafeMap(op.payloadJson).filterValues { it != null }.toMutableMap()
                        payloadMap["createdAt"] = FieldValue.serverTimestamp()
                        payloadMap["updatedAt"] = FieldValue.serverTimestamp()
                        docRef.set(payloadMap).await()
                        outboxDao.deleteById(op.id)
                    }
                    "SET", "UPDATE" -> {
                        val serverSnap = runCatching { docRef.get().await() }.getOrNull()
                        val serverExists = serverSnap != null && serverSnap.exists()
                        val serverUpdatedAt = serverSnap?.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                        val derivedServerVersion = if (serverExists && serverUpdatedAt > op.createdAt) {
                            op.clientVersion + 1L
                        } else {
                            op.clientVersion
                        }

                        val resolution = ConflictResolver.resolve(
                            localVersion = op.clientVersion,
                            localUpdatedAt = op.updatedAt,
                            localDirty = true,
                            serverVersion = derivedServerVersion,
                            serverUpdatedAt = serverUpdatedAt
                        )

                        when (resolution.outcome) {
                            ConflictResolutionOutcome.FLAG_CONFLICT -> {
                                outboxDao.updateStatus(
                                    id = op.id,
                                    state = SyncState.CONFLICT,
                                    retryCount = op.retryCount,
                                    lastError = "SERVER_VERSION_CONFLICT"
                                )
                                continue
                            }
                            ConflictResolutionOutcome.KEEP_SERVER -> {
                                // Never overwrite a newer server revision with a stale outbox operation.
                                Log.i(TAG, "Outbox op dropped in favor of newer server revision (${op.collectionPath})")
                                outboxDao.deleteById(op.id)
                                continue
                            }
                            ConflictResolutionOutcome.KEEP_LOCAL -> {
                                // Proceed without adding clientVersion field to keep Firestore rules hasOnly() parity.
                                val payloadMap = jsonToSafeMap(op.payloadJson).filterValues { it != null }.toMutableMap()
                                payloadMap["updatedAt"] = FieldValue.serverTimestamp()
                                docRef.set(payloadMap, SetOptions.merge()).await()
                                outboxDao.deleteById(op.id)
                            }
                        }
                    }
                    else -> {
                        outboxDao.updateStatus(
                            id = op.id,
                            state = SyncState.FAILED,
                            retryCount = op.retryCount + 1,
                            lastError = "UNSUPPORTED_OP"
                        )
                    }
                }
            } catch (t: Throwable) {
                val classified = FirestoreErrorClassifier.classify(
                    exception = t,
                    operationType = OperationType.WRITE,
                    path = op.collectionPath
                )
                val nextRetry = op.retryCount + 1
                val newState = if (classified.category.isRetryable && nextRetry < MAX_RETRY_ATTEMPTS) {
                    needsRetry = true
                    SyncState.PENDING
                } else {
                    SyncState.FAILED
                }
                outboxDao.updateStatus(
                    id = op.id,
                    state = newState,
                    retryCount = nextRetry,
                    lastError = classified.category.code
                )
                Log.w(TAG, "Outbox op deferred: category=${classified.category.code}, scope=${classified.collectionScope}")
            }
        }

        return if (needsRetry) Result.retry() else Result.success()
    }

    private fun jsonToSafeMap(raw: String): Map<String, Any?> {
        val out = mutableMapOf<String, Any?>()
        val obj = JSONObject(raw)
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)
            out[key] = when (value) {
                is JSONArray -> (0 until value.length()).map { idx -> value.opt(idx) }
                JSONObject.NULL -> null
                else -> value
            }
        }
        return out
    }
}

object OutboxSyncScheduler {
    fun enqueue(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<OutboxSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15L, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.KEEP,
                    request
                )
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule OutboxSyncWorker: ${err.javaClass.simpleName}")
        }
    }
}
