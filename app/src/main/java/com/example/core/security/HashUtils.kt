package com.example.core.security

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.example.core.i18n.AppStrings
import com.example.data.model.VaultProject
import com.google.firebase.Timestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object HashUtils {
    fun computeSha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateVaultReferenceCode(): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase(Locale.US)
        return "INN-DZ-$year-$suffix"
    }

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: Date()
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).format(date)
    }

    fun buildReceiptText(
        project: VaultProject,
        strings: AppStrings,
        ownerLabel: String = "Owner",
        attachmentsLabel: String = "Attachments"
    ): String {
        val timestampText = formatTimestamp(project.effectiveTimestamp)
        val attachments = if (project.attachmentNames.isEmpty()) "-" else project.attachmentNames.joinToString(", ")
        val sharedWith = if (project.sharedInstitutionNames.isEmpty()) "-" else project.sharedInstitutionNames.joinToString(", ")
        return buildString {
            appendLine("========================================")
            appendLine("INNOVA LINK — ${strings.vaultCertificateTitle}")
            appendLine("========================================")
            appendLine("${strings.vaultRefLabel}: ${project.referenceCode}")
            appendLine("${strings.publishFieldTitle}: ${project.title}")
            appendLine("$ownerLabel: ${project.ownerName}")
            appendLine("${strings.publishFieldCategory}: ${project.category}")
            appendLine("${strings.vaultAccessLevelLabel}: ${project.accessLevel}")
            appendLine("${strings.vaultShareWithInstitutions}: $sharedWith")
            appendLine("$attachmentsLabel: $attachments")
            appendLine("${strings.vaultTimestampLabel}: $timestampText")
            appendLine("${strings.vaultDigestLabel}: ${project.effectiveHash}")
            appendLine("----------------------------------------")
            appendLine("${strings.vaultLegalNoticeTitle}:")
            appendLine(strings.vaultLegalNoticeBody)
            appendLine("========================================")
        }
    }

    fun shareText(context: Context, title: String, text: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
