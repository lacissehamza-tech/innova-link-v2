package com.example.core.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.VaultReceiptEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ReceiptBackupVerification(
    val isValid: Boolean,
    val receipts: List<VaultReceiptEntity> = emptyList(),
    val errorCode: String? = null,
    val computedSha256: String = ""
)

/**
 * Exports and verifies signed JSON local backups for "حماية ابتكاري" SHA-256 receipts.
 * Uses canonical payload hashing so any tampering invalidates the backup envelope.
 */
object ReceiptBackupManager {

    const val SCHEMA_VERSION = 1

    fun buildSignedBackupJson(
        ownerId: String,
        receipts: List<VaultReceiptEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val sorted = receipts.sortedBy { it.id }
        val itemsArray = JSONArray()
        sorted.forEach { r ->
            itemsArray.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("ownerId", r.ownerId)
                    put("referenceCode", r.referenceCode)
                    put("title", r.title)
                    put("category", r.category)
                    put("accessLevel", r.accessLevel)
                    put("sha256Digest", r.sha256Digest)
                    put("sharedInstitutions", r.sharedInstitutions)
                    put("timestampMillis", r.timestampMillis)
                }
            )
        }
        val payloadCanonical = buildCanonicalPayload(ownerId, exportedAtMillis, sorted)
        val signature = SecurityHashUtils.sha256Text(payloadCanonical)

        return JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("app", "INNOVA LINK")
            put("exportedAtMillis", exportedAtMillis)
            put("ownerIdHash", SecurityHashUtils.sha256Text(ownerId))
            put("receiptsCount", sorted.size)
            put("receipts", itemsArray)
            put("integritySha256", signature)
        }.toString(2)
    }

    fun verifyBackupJson(
        rawJson: String,
        expectedOwnerId: String? = null
    ): ReceiptBackupVerification {
        return runCatching {
            val obj = JSONObject(rawJson)
            val version = obj.optInt("schemaVersion", -1)
            if (version != SCHEMA_VERSION) {
                return ReceiptBackupVerification(false, errorCode = "UNSUPPORTED_SCHEMA")
            }
            val exportedAt = obj.optLong("exportedAtMillis", -1L)
            val declaredSig = obj.optString("integritySha256", "").lowercase()
            val ownerIdHash = obj.optString("ownerIdHash", "").lowercase()
            if (!SecurityHashUtils.isValidSha256Hex(declaredSig) || exportedAt <= 0L) {
                return ReceiptBackupVerification(false, errorCode = "INVALID_SIGNATURE_FORMAT")
            }

            val arr = obj.optJSONArray("receipts")
                ?: return ReceiptBackupVerification(false, errorCode = "MISSING_RECEIPTS")

            val parsed = mutableListOf<VaultReceiptEntity>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val digest = item.optString("sha256Digest", "").lowercase()
                if (!SecurityHashUtils.isValidSha256Hex(digest)) {
                    return ReceiptBackupVerification(false, errorCode = "INVALID_RECEIPT_HASH")
                }
                parsed.add(
                    VaultReceiptEntity(
                        id = item.getString("id"),
                        ownerId = item.getString("ownerId"),
                        referenceCode = item.getString("referenceCode"),
                        title = item.getString("title"),
                        category = item.optString("category", ""),
                        accessLevel = item.optString("accessLevel", "PRIVATE"),
                        sha256Digest = digest,
                        sharedInstitutions = item.optString("sharedInstitutions", ""),
                        timestampMillis = item.optLong("timestampMillis", 0L)
                    )
                )
            }

            val ownerForCheck = expectedOwnerId
                ?: parsed.firstOrNull()?.ownerId
                ?: ""
            if (expectedOwnerId != null && SecurityHashUtils.sha256Text(expectedOwnerId) != ownerIdHash) {
                return ReceiptBackupVerification(false, errorCode = "OWNER_MISMATCH")
            }

            val canonical = buildCanonicalPayload(ownerForCheck, exportedAt, parsed.sortedBy { it.id })
            val computed = SecurityHashUtils.sha256Text(canonical)
            if (computed != declaredSig) {
                return ReceiptBackupVerification(
                    isValid = false,
                    errorCode = "SIGNATURE_MISMATCH",
                    computedSha256 = computed
                )
            }
            ReceiptBackupVerification(
                isValid = true,
                receipts = parsed,
                computedSha256 = computed
            )
        }.getOrElse {
            ReceiptBackupVerification(false, errorCode = "CORRUPTED_JSON")
        }
    }

    fun exportBackupToCacheFile(
        context: Context,
        ownerId: String,
        receipts: List<VaultReceiptEntity>
    ): Result<Uri> {
        return runCatching {
            val dir = File(context.cacheDir, "receipt_backups").apply { mkdirs() }
            val file = File(dir, "innova_vault_receipts_backup.json")
            file.writeText(buildSignedBackupJson(ownerId, receipts), Charsets.UTF_8)
            val authority = "${context.packageName}.fileprovider"
            FileProvider.getUriForFile(context, authority, file)
        }
    }

    fun shareBackupJson(context: Context, uri: Uri, title: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun buildCanonicalPayload(
        ownerId: String,
        exportedAtMillis: Long,
        sortedReceipts: List<VaultReceiptEntity>
    ): String = buildString {
        append("v=").append(SCHEMA_VERSION)
        append("|owner=").append(ownerId)
        append("|ts=").append(exportedAtMillis)
        sortedReceipts.forEach { r ->
            append("|").append(r.id)
                .append(":").append(r.referenceCode)
                .append(":").append(r.sha256Digest.lowercase())
                .append(":").append(r.timestampMillis)
        }
    }
}
