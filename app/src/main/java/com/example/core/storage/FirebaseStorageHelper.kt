package com.example.core.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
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

data class StorageFolderCleanupResult(
    val folderPath: String,
    val deletedCount: Int = 0,
    val failedItems: List<String> = emptyList(),
    val listError: String? = null
) {
    val isComplete: Boolean get() = listError == null && failedItems.isEmpty()
}

object FirebaseStorageHelper {

    const val MAX_AVATAR_BYTES = 5L * 1024L * 1024L
    const val MAX_COVER_BYTES = 8L * 1024L * 1024L
    const val MAX_VERIFICATION_BYTES = 10L * 1024L * 1024L
    const val MAX_POST_BYTES = 15L * 1024L * 1024L
    const val MAX_VAULT_BYTES = 20L * 1024L * 1024L
    const val MAX_CHAT_BYTES = 20L * 1024L * 1024L
    private const val MAX_IMAGE_DIMENSION_PX = 1600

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

    fun formatChatMemberMetadata(memberUids: List<String>): Map<String, String> {
        val packed = memberUids
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .joinToString(separator = "|", prefix = "|", postfix = "|")
        return if (packed == "||") emptyMap() else mapOf("memberUids" to packed)
    }

    fun formatVaultAccessMetadata(
        ownerUid: String,
        authorizedViewerUids: List<String>,
        isPublicReadable: Boolean
    ): Map<String, String> {
        val packed = (listOf(ownerUid) + authorizedViewerUids)
            .asSequence()
            .map { it.trim() }
            .filter { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
            .distinct()
            .sorted()
            .take(50)
            .joinToString(separator = "|", prefix = "|", postfix = "|")
        val meta = mutableMapOf(
            "publicReadable" to if (isPublicReadable) "true" else "false"
        )
        if (packed != "||") {
            meta["viewerUids"] = packed
        }
        return meta
    }

    suspend fun updateVaultAttachmentsMetadata(
        storage: FirebaseStorage,
        ownerUid: String,
        attachmentUrls: List<String>,
        authorizedViewerUids: List<String>,
        isPublicReadable: Boolean
    ) {
        if (ownerUid.isBlank() || attachmentUrls.isEmpty()) return
        val metadataMap = formatVaultAccessMetadata(
            ownerUid = ownerUid,
            authorizedViewerUids = authorizedViewerUids,
            isPublicReadable = isPublicReadable
        )
        val expectedPrefix = "vault_projects/$ownerUid/"
        val metaBuilder = StorageMetadata.Builder()
        metadataMap.forEach { (k, v) -> metaBuilder.setCustomMetadata(k, v) }
        val meta = metaBuilder.build()

        attachmentUrls.forEach { url ->
            if (!url.startsWith("https://")) return@forEach
            try {
                val ref = storage.getReferenceFromUrl(url)
                if (ref.path.trimStart('/').startsWith(expectedPrefix)) {
                    ref.updateMetadata(meta).await()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Non-fatal: remote object may already be removed or inaccessible offline.
            }
        }
    }

    suspend fun deleteStorageFolderWithReport(
        storage: FirebaseStorage,
        folderPath: String
    ): StorageFolderCleanupResult {
        val cleanPath = folderPath.trim().trim('/')
        if (cleanPath.isBlank() || cleanPath.contains("..")) {
            return StorageFolderCleanupResult(folderPath = cleanPath, listError = "INVALID_PATH")
        }
        var deletedCount = 0
        val failedItems = mutableListOf<String>()
        var listError: String? = null

        suspend fun deleteRecursive(path: String) {
            try {
                val result = storage.reference.child(path).listAll().await()
                result.items.forEach { item ->
                    try {
                        item.delete().await()
                        deletedCount += 1
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: StorageException) {
                        if (e.errorCode != StorageException.ERROR_OBJECT_NOT_FOUND) {
                            failedItems.add(item.path)
                        }
                    } catch (_: Exception) {
                        failedItems.add(item.path)
                    }
                }
                result.prefixes.forEach { subPrefix ->
                    deleteRecursive(subPrefix.path.trimStart('/'))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: StorageException) {
                if (e.errorCode != StorageException.ERROR_OBJECT_NOT_FOUND) {
                    listError = e.localizedMessage ?: "STORAGE_ERROR_${e.errorCode}"
                }
            } catch (e: Exception) {
                listError = e.localizedMessage ?: e.javaClass.simpleName
            }
        }

        deleteRecursive(cleanPath)
        return StorageFolderCleanupResult(
            folderPath = cleanPath,
            deletedCount = deletedCount,
            failedItems = failedItems,
            listError = listError
        )
    }

    suspend fun deleteStorageFolderSafely(
        storage: FirebaseStorage,
        folderPath: String
    ) {
        deleteStorageFolderWithReport(storage, folderPath)
    }

    private fun compressImageBytesIfNeeded(
        context: Context,
        uri: Uri,
        mimeType: String,
        maxBytes: Long
    ): ByteArray? {
        if (!mimeType.startsWith("image/") || mimeType == "image/gif") return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) return null

            var inSample = 1
            while ((origW / inSample) > MAX_IMAGE_DIMENSION_PX || (origH / inSample) > MAX_IMAGE_DIMENSION_PX) {
                inSample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            val decodedRaw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val decoded = applyExifOrientation(context, uri, decodedRaw)

            val maxDim = maxOf(decoded.width, decoded.height)
            val scaled = if (maxDim > MAX_IMAGE_DIMENSION_PX) {
                val ratio = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var quality = 86
            var resultBytes: ByteArray
            do {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                resultBytes = baos.toByteArray()
                quality -= 10
            } while (resultBytes.size.toLong() > maxBytes && quality >= 40)

            if (scaled !== decoded) scaled.recycle()
            if (decoded !== decodedRaw) decodedRaw.recycle()
            decoded.recycle()
            resultBytes
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                androidx.exifinterface.media.ExifInterface(stream)
                    .getAttributeInt(
                        androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                        androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL
                    )
            } ?: return bitmap

            val matrix = android.graphics.Matrix()
            when (orientation) {
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                androidx.exifinterface.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                androidx.exifinterface.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                else -> return bitmap
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    suspend fun uploadUri(
        context: Context,
        storage: FirebaseStorage,
        uri: Uri,
        storageFolder: String,
        preferredName: String,
        kind: MediaUploadKind,
        maxBytes: Long,
        customMetadata: Map<String, String> = emptyMap(),
        compressImages: Boolean = true
    ): Result<StorageUploadResult> {
        return try {
            val cleanName = sanitizeFileName(preferredName, "file")
            val rawMime = if (uri.scheme == "content") context.contentResolver.getType(uri) else null
            val safeMime = resolveSafeMimeType(rawMime, cleanName, kind)
                ?: return Result.failure(IllegalArgumentException("Unsupported file type for upload: $cleanName"))

            val compressedBytes = if (compressImages && safeMime.startsWith("image/") && safeMime != "image/gif") {
                compressImageBytesIfNeeded(context, uri, safeMime, maxBytes)
            } else {
                null
            }

            val effectiveMime = if (compressedBytes != null) "image/jpeg" else safeMime
            val effectiveName = if (compressedBytes != null && !cleanName.endsWith(".jpg", true) && !cleanName.endsWith(".jpeg", true)) {
                "${cleanName.substringBeforeLast('.')}.jpg"
            } else {
                cleanName
            }

            val effectiveSize = compressedBytes?.size?.toLong() ?: queryFileSize(context, uri)
            if (effectiveSize > maxBytes) {
                val maxMb = maxBytes / (1024L * 1024L)
                return Result.failure(IllegalArgumentException("File exceeds ${maxMb}MB upload limit."))
            }

            val uniqueName = "${System.currentTimeMillis()}_$effectiveName"
            val storagePath = "$storageFolder/$uniqueName"
            val ref = storage.reference.child(storagePath)
            val metaBuilder = StorageMetadata.Builder()
                .setContentType(effectiveMime)
            customMetadata.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) metaBuilder.setCustomMetadata(k, v)
            }
            val metadata = metaBuilder.build()

            if (compressedBytes != null) {
                ref.putBytes(compressedBytes, metadata).await()
            } else {
                ref.putFile(uri, metadata).await()
            }
            val downloadUrl = ref.downloadUrl.await().toString()
            Result.success(StorageUploadResult(downloadUrl = downloadUrl, fileName = effectiveName, storagePath = storagePath))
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
        maxBytes: Long,
        customMetadata: Map<String, String> = emptyMap()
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
            val metaBuilder = StorageMetadata.Builder()
                .setContentType(safeMime)
            customMetadata.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) metaBuilder.setCustomMetadata(k, v)
            }
            val metadata = metaBuilder.build()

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
