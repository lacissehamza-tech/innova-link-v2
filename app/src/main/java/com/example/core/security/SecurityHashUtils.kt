package com.example.core.security

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest

/**
 * Cryptographic Proof-of-Prior-Art fingerprinting utilities for INNOVA LINK's Innovation Vault.
 *
 * Computes deterministic 64-character SHA-256 digests for text payloads and attached files
 * (images, PDFs, .m4a voice notes) via ContentResolver/file streams and binds them with
 * the depositor's authenticated ownerUid into a single `contentHashSha256`.
 */
object SecurityHashUtils {

    private const val STREAM_BUFFER_BYTES = 8192

    fun sha256Text(input: String): String = sha256Bytes(input.toByteArray(Charsets.UTF_8))

    fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.toHexString()
    }

    fun sha256Stream(inputStream: InputStream): String {
        val messageDigest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var bytesRead: Int
        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
            if (bytesRead > 0) {
                messageDigest.update(buffer, 0, bytesRead)
            }
        }
        return messageDigest.digest().toHexString()
    }

    suspend fun sha256Uri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            if (uri.scheme.equals("file", ignoreCase = true)) {
                val path = uri.path ?: return@withContext null
                val file = File(path)
                if (!file.exists() || !file.isFile) return@withContext null
                FileInputStream(file).use { stream ->
                    sha256Stream(stream)
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    sha256Stream(stream)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun computeAttachmentHashesStrict(
        context: Context,
        uris: List<Uri>
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val hashes = uris.mapIndexed { index, uri ->
                sha256Uri(context, uri)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Unable to read attachment #${index + 1} bytes for SHA-256 verification.")
                    )
            }
            Result.success(hashes)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun computeAttachmentHashes(
        context: Context,
        uris: List<Uri>
    ): List<String> = computeAttachmentHashesStrict(context, uris).getOrThrow()

    /**
     * Combines ownerUid, canonical text payload (title, description, category),
     * referenceCode, and individual attachment SHA-256 hashes into a single
     * 64-character SHA-256 fingerprint (`contentHashSha256`).
     */
    fun computePriorArtContentHash(
        ownerUid: String,
        referenceCode: String,
        title: String,
        description: String,
        category: String,
        attachmentHashes: List<String> = emptyList(),
        attachmentNames: List<String> = emptyList()
    ): String {
        val normalizedOwner = ownerUid.trim()
        val normalizedRef = referenceCode.trim()
        val textPayloadHash = sha256Text(
            listOf(
                title.trim(),
                description.trim(),
                category.trim()
            ).joinToString(separator = "\n::SECTION::\n")
        )
        val combinedAttachmentsHash = sha256Text(
            attachmentHashes.mapIndexed { index, fileHash ->
                val fileName = attachmentNames.getOrNull(index)?.trim().orEmpty()
                "$fileName=$fileHash"
            }.joinToString(separator = "|")
        )
        val compositeInput = listOf(
            "v1",
            normalizedOwner,
            normalizedRef,
            textPayloadHash,
            combinedAttachmentsHash
        ).joinToString(separator = "|")
        return sha256Text(compositeInput)
    }

    fun computeChainedVersionHash(
        vaultId: String,
        versionNumber: Int,
        prevHashSha256: String,
        title: String,
        description: String,
        attachmentHashes: List<String> = emptyList(),
        attachmentNames: List<String> = emptyList()
    ): String {
        val textDigest = sha256Text(
            listOf(title.trim(), description.trim()).joinToString("\n::VERSION::\n")
        )
        val attachDigest = sha256Text(
            attachmentHashes.mapIndexed { index, h ->
                val name = attachmentNames.getOrNull(index)?.trim().orEmpty()
                "$name=$h"
            }.joinToString("|")
        )
        val chainPayload = listOf(
            "v2-chain",
            vaultId.trim(),
            versionNumber.toString(),
            prevHashSha256.trim(),
            textDigest,
            attachDigest
        ).joinToString("|")
        return sha256Text(chainPayload)
    }

    fun isValidSha256Hex(hash: String): Boolean =
        hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }
}
