package com.example.ui.screens.vault

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.ProfileExtendedStrings
import com.example.core.i18n.phase3StringsFor
import com.example.core.security.HashUtils
import com.example.core.security.QrCodeGenerator
import com.example.core.security.VaultCertificatePdfGenerator
import com.example.data.model.UiState
import com.example.data.model.VaultAuditLog
import com.example.data.model.VaultProject
import com.example.data.model.VaultVersion
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QrMatrixCanvas
import com.example.ui.theme.StatusPill

@Composable
fun VaultLegalDisclaimerBanner(
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val p3 = remember(language) { phase3StringsFor(language) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AmberWarning.copy(alpha = 0.14f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Gavel,
                contentDescription = p3.vaultLegalWarningTitle,
                tint = AmberWarning,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = p3.vaultLegalWarningTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AmberWarning
                )
                Text(
                    text = p3.vaultLegalWarningBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun VaultQrAndPdfCard(
    context: Context,
    project: VaultProject,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    onNotify: (String) -> Unit
) {
    val qrPayload = remember(project.id, project.referenceCode, project.effectiveHash) {
        "INNOVA|${project.referenceCode}|${project.effectiveHash}"
    }
    val qrMatrix = remember(qrPayload) {
        QrCodeGenerator.encode(qrPayload)
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            QrMatrixCanvas(
                matrix = qrMatrix,
                modifier = Modifier.size(104.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${extStrings.vaultVersionLabel} v${project.currentVersion}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (project.coInventorNames.isNotEmpty()) {
                    Text(
                        text = "${extStrings.vaultCoInventorsLabel}: ${project.coInventorNames.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        val res = VaultCertificatePdfGenerator.generatePdf(context, project, strings, extStrings)
                        res.onSuccess { uri ->
                            val shared = VaultCertificatePdfGenerator.sharePdf(context, uri, "${project.referenceCode}.pdf")
                            if (!shared) onNotify(strings.noBrowserError)
                        }.onFailure { err ->
                            onNotify(err.localizedMessage ?: strings.noBrowserError)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(extStrings.vaultExportPdfButton, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        VaultLegalDisclaimerBanner()
    }
}

@Composable
fun VaultVersionChainCard(
    project: VaultProject,
    currentUserId: String,
    versionsState: UiState<List<VaultVersion>>,
    onCreateVersion: ((newTitle: String, newDescription: String, notes: String, onDone: () -> Unit) -> Unit)?,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings
) {
    val versions = (versionsState as? UiState.Success)?.data ?: emptyList()
    var showNewVersionDialog by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, contentDescription = null, tint = ElectricBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text(extStrings.vaultVersionHistoryTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            StatusPill(text = "v${project.currentVersion}", color = CyanAccent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (versions.isEmpty()) {
            Text(
                text = "v1 • ${project.effectiveHash.take(24)}...",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            versions.forEach { ver ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = com.example.ui.theme.DeepNavyMid.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${extStrings.vaultVersionLabel} v${ver.versionNumber}", fontWeight = FontWeight.Bold, color = CyanAccent)
                            Text(HashUtils.formatTimestamp(ver.createdAtServer), style = MaterialTheme.typography.labelSmall)
                        }
                        if (ver.notes.isNotBlank()) {
                            Text(ver.notes, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "SHA-256: ${ver.contentHashSha256.take(28)}...",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (onCreateVersion != null && project.effectiveOwnerId == currentUserId && project.id.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = { showNewVersionDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(extStrings.vaultAddVersionButton)
            }
        }
    }

    if (showNewVersionDialog && onCreateVersion != null) {
        var newTitle by remember(project.id) { mutableStateOf(project.title) }
        var newDesc by remember(project.id) { mutableStateOf(project.description) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewVersionDialog = false },
            title = { Text(extStrings.vaultAddVersionButton, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text(strings.publishFieldTitle) }, singleLine = true, colors = com.example.ui.theme.innovaFloatingFieldColors())
                    TextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text(strings.publishFieldDescription) }, minLines = 2, colors = com.example.ui.theme.innovaFloatingFieldColors())
                    TextField(value = notes, onValueChange = { notes = it }, label = { Text(extStrings.vaultVersionNotesHint) }, minLines = 2, colors = com.example.ui.theme.innovaFloatingFieldColors())
                    VaultLegalDisclaimerBanner()
                }
            },
            confirmButton = {
                Button(
                    enabled = newTitle.trim().length >= 3 && newDesc.trim().length >= 10,
                    onClick = {
                        onCreateVersion(newTitle, newDesc, notes) {
                            showNewVersionDialog = false
                        }
                    }
                ) { Text(strings.profileSave) }
            },
            dismissButton = { TextButton(onClick = { showNewVersionDialog = false }) { Text(strings.cancelText) } }
        )
    }
}

@Composable
fun VaultAuditTrailCard(
    auditLogsState: UiState<List<VaultAuditLog>>,
    extStrings: ProfileExtendedStrings
) {
    val logs = (auditLogsState as? UiState.Success)?.data ?: emptyList()
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Visibility, contentDescription = null, tint = DeepViolet)
            Spacer(modifier = Modifier.width(8.dp))
            Text(extStrings.vaultAuditLogTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (logs.isEmpty()) {
            Text(extStrings.vaultAuditLogEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            logs.take(10).forEach { log ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${log.actorName.ifBlank { log.actorUid }} • ${log.action}${if (log.ndaAccepted) " (NDA)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = HashUtils.formatTimestamp(log.createdAtServer).substringBefore(" UTC"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
