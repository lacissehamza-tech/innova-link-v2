package com.example.core.security

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.core.i18n.AppStrings
import com.example.core.i18n.ProfileExtendedStrings
import com.example.data.model.VaultProject
import java.io.File
import java.io.FileOutputStream

object VaultCertificatePdfGenerator {

    fun generatePdf(
        context: Context,
        project: VaultProject,
        strings: AppStrings,
        extStrings: ProfileExtendedStrings
    ): Result<Uri> {
        return try {
            val certsDir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val safeRef = project.referenceCode.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "certificate" }
            val outFile = File(certsDir, "INNOVA_LINK_$safeRef.pdf")

            val pageWidth = 595 // A4 points (72 dpi)
            val pageHeight = 842
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val headerBgPaint = Paint().apply { color = Color.rgb(12, 34, 68) }
            val borderPaint = Paint().apply {
                color = Color.rgb(29, 98, 216)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val accentPaint = Paint().apply { color = Color.rgb(0, 168, 150) }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(190, 220, 255)
                textSize = 11f
            }
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(75, 85, 99)
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(17, 24, 39)
                textSize = 11.5f
            }
            val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 9.5f
                typeface = Typeface.MONOSPACE
            }

            // Outer frame
            canvas.drawRect(24f, 24f, pageWidth - 24f, pageHeight - 24f, borderPaint)

            // Header band
            canvas.drawRect(24f, 24f, pageWidth - 24f, 114f, headerBgPaint)
            canvas.drawRect(24f, 114f, pageWidth - 24f, 120f, accentPaint)
            canvas.drawText("INNOVA LINK", 44f, 62f, titlePaint)
            canvas.drawText(strings.vaultCertificateTitle, 44f, 88f, subHeaderPaint)

            var y = 148f
            val contentWidth = pageWidth - 88

            fun drawField(label: String, value: String, useMono: Boolean = false) {
                canvas.drawText(label, 44f, y, labelPaint)
                y += 14f
                val paint = if (useMono) monoPaint else valuePaint
                val layout = StaticLayout.Builder
                    .obtain(value.ifBlank { "-" }, 0, value.ifBlank { "-" }.length, paint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.0f)
                    .build()
                canvas.save()
                canvas.translate(44f, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 12f
            }

            drawField(strings.vaultRefLabel, project.referenceCode, useMono = true)
            drawField(strings.publishFieldTitle, project.title)
            drawField(extStrings.certificateOwnerLabel, project.ownerName)
            if (project.coInventorNames.isNotEmpty()) {
                drawField(extStrings.vaultCoInventorsLabel, project.coInventorNames.joinToString(", "))
            }
            drawField(strings.publishFieldCategory, project.category)
            drawField(strings.vaultTimestampLabel, HashUtils.formatTimestamp(project.effectiveTimestamp))
            drawField(
                "${extStrings.vaultVersionLabel} ${project.currentVersion}",
                project.latestVersionHash.ifBlank { project.effectiveHash },
                useMono = true
            )
            drawField(strings.vaultDigestLabel, project.effectiveHash, useMono = true)

            val attachmentsText = if (project.attachmentNames.isEmpty()) "-" else project.attachmentNames.joinToString(", ")
            drawField(extStrings.certificateAttachmentsLabel, attachmentsText)

            // QR Code block on bottom-right
            val qrPayload = "INNOVA|${project.referenceCode}|${project.effectiveHash}"
            val qrMatrix = QrCodeGenerator.encode(qrPayload)
            val qrPixelSize = 118f
            val qrTop = pageHeight - 235f
            val qrLeft = pageWidth - 44f - qrPixelSize
            val moduleSize = qrPixelSize / qrMatrix.size.toFloat()
            val darkPaint = Paint().apply { color = Color.BLACK }
            val whiteBgPaint = Paint().apply { color = Color.WHITE }
            canvas.drawRect(qrLeft - 6f, qrTop - 6f, qrLeft + qrPixelSize + 6f, qrTop + qrPixelSize + 6f, whiteBgPaint)
            for (r in 0 until qrMatrix.size) {
                for (c in 0 until qrMatrix.size) {
                    if (qrMatrix.get(r, c)) {
                        canvas.drawRect(
                            qrLeft + c * moduleSize,
                            qrTop + r * moduleSize,
                            qrLeft + (c + 1) * moduleSize,
                            qrTop + (r + 1) * moduleSize,
                            darkPaint
                        )
                    }
                }
            }

            // Legal disclaimer on bottom-left next to QR
            val noticeWidth = (qrLeft - 62f).toInt().coerceAtLeast(180)
            canvas.drawText(strings.vaultLegalNoticeTitle, 44f, qrTop + 8f, labelPaint)
            val noticeText = strings.vaultLegalNoticeBody
            val noticeLayout = StaticLayout.Builder
                .obtain(noticeText, 0, noticeText.length, labelPaint.apply { typeface = Typeface.DEFAULT }, noticeWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.0f)
                .build()
            canvas.save()
            canvas.translate(44f, qrTop + 18f)
            noticeLayout.draw(canvas)
            canvas.restore()

            document.finishPage(page)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, outFile)
            Result.success(uri)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun sharePdf(context: Context, pdfUri: Uri, title: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
