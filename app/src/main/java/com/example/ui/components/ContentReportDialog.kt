package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType

data class ContentReportCopy(
    val dialogTitle: String,
    val dialogSubtitle: String,
    val reasonLabel: String,
    val detailsHint: String,
    val submitLabel: String,
    val cancelLabel: String,
    val submittedMessage: String,
    val queuedOfflineMessage: String,
    val errorMessage: String,
    val actionLabel: String
)

fun contentReportCopyFor(lang: AppLanguage): ContentReportCopy = when (lang) {
    AppLanguage.AR -> ContentReportCopy(
        dialogTitle = "الإبلاغ عن محتوى أو حساب",
        dialogSubtitle = "اختر سبب الإبلاغ. ستتم مراجعة البلاغ بسرية لحماية المجتمع.",
        reasonLabel = "السبب",
        detailsHint = "تفاصيل إضافية (اختياري، حتى 500 حرف)",
        submitLabel = "إرسال البلاغ",
        cancelLabel = "إلغاء",
        submittedMessage = "تم استلام بلاغك وسيتولى الفريق مراجعته.",
        queuedOfflineMessage = "تم حفظ البلاغ محلياً وسيتم إرساله تلقائياً عند توفر الاتصال.",
        errorMessage = "تعذّر إرسال البلاغ. يرجى المحاولة لاحقاً.",
        actionLabel = "إبلاغ"
    )
    AppLanguage.FR -> ContentReportCopy(
        dialogTitle = "Signaler un contenu ou un compte",
        dialogSubtitle = "Sélectionnez le motif. Votre signalement reste confidentiel.",
        reasonLabel = "Motif",
        detailsHint = "Détails supplémentaires (facultatif, max 500 caractères)",
        submitLabel = "Envoyer le signalement",
        cancelLabel = "Annuler",
        submittedMessage = "Votre signalement a été enregistré pour examen.",
        queuedOfflineMessage = "Signalement enregistré hors ligne. Il sera envoyé dès le retour de la connexion.",
        errorMessage = "Impossible d'envoyer le signalement. Réessayez plus tard.",
        actionLabel = "Signaler"
    )
    AppLanguage.EN -> ContentReportCopy(
        dialogTitle = "Report content or account",
        dialogSubtitle = "Choose a reason. Reports are reviewed confidentially to keep the community safe.",
        reasonLabel = "Reason",
        detailsHint = "Additional details (optional, max 500 chars)",
        submitLabel = "Submit report",
        cancelLabel = "Cancel",
        submittedMessage = "Your report was submitted for review.",
        queuedOfflineMessage = "Report saved offline and will sync automatically when you reconnect.",
        errorMessage = "Could not submit report. Please try again later.",
        actionLabel = "Report"
    )
}

fun ReportReason.localizedLabel(lang: AppLanguage): String = when (this) {
    ReportReason.SPAM -> when (lang) {
        AppLanguage.AR -> "محتوى مزعج"
        AppLanguage.FR -> "Spam"
        AppLanguage.EN -> "Spam"
    }
    ReportReason.HARASSMENT -> when (lang) {
        AppLanguage.AR -> "مضايقة أو إساءة"
        AppLanguage.FR -> "Harcèlement"
        AppLanguage.EN -> "Harassment"
    }
    ReportReason.INAPPROPRIATE -> when (lang) {
        AppLanguage.AR -> "محتوى غير لائق"
        AppLanguage.FR -> "Inapproprié"
        AppLanguage.EN -> "Inappropriate"
    }
    ReportReason.MISINFORMATION -> when (lang) {
        AppLanguage.AR -> "معلومات مضللة"
        AppLanguage.FR -> "Désinformation"
        AppLanguage.EN -> "Misinformation"
    }
    ReportReason.IP_INFRINGEMENT -> when (lang) {
        AppLanguage.AR -> "انتهاك ملكية فكرية"
        AppLanguage.FR -> "Atteinte à la PI"
        AppLanguage.EN -> "IP infringement"
    }
    ReportReason.OTHER -> when (lang) {
        AppLanguage.AR -> "سبب آخر"
        AppLanguage.FR -> "Autre"
        AppLanguage.EN -> "Other"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentReportDialog(
    targetType: ReportTargetType,
    onDismiss: () -> Unit,
    onSubmit: (reason: ReportReason, details: String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val copy = remember(lang) { contentReportCopyFor(lang) }
    var selectedReason by remember { mutableStateOf(ReportReason.SPAM) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = copy.dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = copy.dialogSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = copy.reasonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportReason.entries.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason.localizedLabel(lang)) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("report_reason_${reason.name.lowercase()}")
                        )
                    }
                }
                TextField(
                    value = details,
                    onValueChange = { if (it.length <= 500) details = it },
                    placeholder = { Text(copy.detailsHint) },
                    minLines = 2,
                    maxLines = 4,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_details_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details.trim()) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("report_submit_${targetType.name.lowercase()}")
            ) {
                Text(copy.submitLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("report_cancel_button")
            ) {
                Text(copy.cancelLabel)
            }
        }
    )
}
