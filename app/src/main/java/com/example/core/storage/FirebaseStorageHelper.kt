package com.example.core.storage

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

enum class MediaUploadKind {
    IMAGE,
    PDF,
    AUDIO,
    IMAGE_OR_PDF,
    VAULT_MEDIA
}

data class LocalAttachmentDraft(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val kind: MediaUploadKind,
    val sha256Hex: String? = null
)

data class StorageUploadResult(
    val downloadUrl: String,
    val fileName: String,
    val storagePath: String
)

object FirebaseStorageHelper {

    const val MAX_AVATAR_BYTES = 5L * 1024L * 1024L
    const val MAX_VERIFICATION_BYTES = 10L * 1024L * 1024L
    const val MAX_POST_BYTES = 15L * 1024L * 1024L
    const val MAX_VAULT_BYTES = 20L * 1024L * 1024L
    const val MAX_CHAT_BYTES = 20L * 1024L * 1024L

    fun sanitizeFileName(rawName: String?, fallback: String): String {
        val base = rawName?.trim().orEmpty().ifBlank { fallback }
        val cleaned = base.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return cleaned.take(80).ifBlank { fallback }
    }

    fun inferVaultUploadKind(context: Context, uri: Uri, fileName: String): MediaUploadKind {
        val rawMime = if (uri.scheme == "content") context.contentResolver.getType(uri)?.lowercase(Locale.US) else null
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            rawMime?.startsWith("audio/") == true || ext in listOf("m4a", "mp4", "aac") -> MediaUploadKind.AUDIO
            rawMime == "application/pdf" || ext == "pdf" -> MediaUploadKind.PDF
            rawMime?.startsWith("image/") == true || ext in listOf("jpg", "jpeg", "png", "webp", "gif") -> MediaUploadKind.IMAGE
            else -> MediaUploadKind.VAULT_MEDIA
        }
    }

    fun resolveSafeMimeType(
        contentType: String?,
        fileName: String,
        kind: MediaUploadKind
    ): String? {
        val normalizedMime = contentType?.lowercase(Locale.US)?.trim()
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)

        val inferred = when {
            normalizedMime != null && normalizedMime.startsWith("image/") -> normalizedMime
            normalizedMime == "application/pdf" -> "application/pdf"
            normalizedMime != null && normalizedMime.startsWith("audio/") -> normalizedMime
            ext in listOf("jpg", "jpeg") -> "image/jpeg"
            ext == "png" -> "image/png"
            ext == "webp" -> "image/webp"
            ext == "gif" -> "image/gif"
            ext == "pdf" -> "application/pdf"
            ext in listOf("m4a", "mp4", "aac") -> "audio/mp4"
            else -> null
        } ?: return null

        val allowed = when (kind) {
            MediaUploadKind.IMAGE -> inferred in setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif")
            MediaUploadKind.PDF -> inferred == "application/pdf"
            MediaUploadKind.AUDIO -> inferred.startsWith("audio/")
            MediaUploadKind.IMAGE_OR_PDF ->
                inferred in setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "application/pdf")
            MediaUploadKind.VAULT_MEDIA ->
                inferred in setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "application/pdf") ||
                    inferred.startsWith("audio/")
        }
        return if (allowed) inferred else null
    }

    fun saveBitmapToTempUri(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val outFile = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            }
            Uri.fromFile(outFile)
        } catch (_: Exception) {
            null
        }
    }

    fun queryDisplayName(context: Context, uri: Uri, fallback: String): String {
        if (uri.scheme == "file") {
            return sanitizeFileName(uri.lastPathSegment, fallback)
        }
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) sanitizeFileName(cursor.getString(idx), fallback) else fallback
                    } else fallback
                } ?: sanitizeFileName(uri.lastPathSegment, fallback)
        } catch (_: Exception) {
            sanitizeFileName(uri.lastPathSegment, fallback)
        }
    }

    suspend fun uploadUri(
        context: Context,
        storage: FirebaseStorage,
        uri: Uri,
        storageFolder: String,
        preferredName: String,
        kind: MediaUploadKind,
        maxBytes: Long
    ): Result<StorageUploadResult> {
        return try {
            val cleanName = sanitizeFileName(preferredName, "file")
            val rawMime = if (uri.scheme == "content") context.contentResolver.getType(uri) else null
            val safeMime = resolveSafeMimeType(rawMime, cleanName, kind)
                ?: return Result.failure(IllegalArgumentException("Unsupported file type for upload: $cleanName"))

            val fileSize = queryFileSize(context, uri)
            if (fileSize > maxBytes) {
                val maxMb = maxBytes / (1024L * 1024L)
                return Result.failure(IllegalArgumentException("File exceeds ${maxMb}MB upload limit."))
            }

            val uniqueName = "${System.currentTimeMillis()}_$cleanName"
            val storagePath = "$storageFolder/$uniqueName"
            val ref = storage.reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(safeMime)
                .build()

            ref.putFile(uri, metadata).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            Result.success(StorageUploadResult(downloadUrl = downloadUrl, fileName = cleanName, storagePath = storagePath))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadFile(
        storage: FirebaseStorage,
        file: File,
        storageFolder: String,
        kind: MediaUploadKind,
        maxBytes: Long
    ): Result<StorageUploadResult> {
        return try {
            if (!file.exists() || file.length() <= 0L) {
                return Result.failure(IllegalStateException("Recorded file not found."))
            }
            if (file.length() > maxBytes) {
                val maxMb = maxBytes / (1024L * 1024L)
                return Result.failure(IllegalArgumentException("File exceeds ${maxMb}MB upload limit."))
            }
            val cleanName = sanitizeFileName(file.name, "voice.m4a")
            val safeMime = resolveSafeMimeType(null, cleanName, kind)
                ?: return Result.failure(IllegalArgumentException("Unsupported file format: $cleanName"))

            val uniqueName = "${System.currentTimeMillis()}_$cleanName"
            val storagePath = "$storageFolder/$uniqueName"
            val ref = storage.reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(safeMime)
                .build()

            ref.putFile(Uri.fromFile(file), metadata).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            Result.success(StorageUploadResult(downloadUrl = downloadUrl, fileName = cleanName, storagePath = storagePath))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).length() } ?: 0L
        }
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0) cursor.getLong(idx) else 0L
                    } else 0L
                } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
