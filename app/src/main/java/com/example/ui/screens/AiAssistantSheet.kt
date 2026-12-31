package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.model.VaultProject
import com.example.data.remote.AiAssistantTask
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.StatusPill
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.AiUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantSheet(
    aiConsentGranted: Boolean,
    vaultProjects: List<VaultProject>,
    initialDraft: String,
    onConsentChange: (Boolean) -> Unit,
    onApplyToDraft: (title: String, description: String, category: String?) -> Unit,
    onDismiss: () -> Unit,
    aiViewModel: AiAssistantViewModel = viewModel()
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var promptText by remember { mutableStateOf(initialDraft) }
    var selectedVaultId by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = DeepViolet,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.aiTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.aiSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = strings.closeText)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Explicit Consent Gate — never send private project data without user consent
            if (!aiConsentGranted) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = CyanAccent
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.aiConsentTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.aiConsentBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GradientActionButton(
                        text = strings.aiConsentAccept,
                        onClick = { onConsentChange(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_consent_accept_button")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.aiConsentDecline)
                    }
                }
            } else {
                if (vaultProjects.isNotEmpty()) {
                    Text(
                        text = strings.aiSelectVaultOptional,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        vaultProjects.take(4).forEach { project ->
                            FilterChip(
                                selected = selectedVaultId == project.id,
                                onClick = {
                                    if (selectedVaultId == project.id) {
                                        selectedVaultId = null
                                    } else {
                                        selectedVaultId = project.id
                                        promptText = "${project.title}\n\n${project.description}"
                                    }
                                },
                                label = { Text(project.title.take(24)) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                TextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text(strings.aiPromptHint) },
                    minLines = 3,
                    maxLines = 6,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Modular AI Action Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { aiViewModel.runStructuredOrganizer(promptText, language) },
                        label = { Text(strings.aiActionOrganize) },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("ai_organize_chip")
                    )
                    AssistChip(
                        onClick = { aiViewModel.runStreamingTask(AiAssistantTask.IMPROVE_DESCRIPTION, promptText, language) },
                        label = { Text(strings.aiActionImprove) }
                    )
                    AssistChip(
                        onClick = { aiViewModel.runStreamingTask(AiAssistantTask.MISSING_SECTIONS, promptText, language) },
                        label = { Text(strings.aiActionMissing) }
                    )
                    AssistChip(
                        onClick = { aiViewModel.runStreamingTask(AiAssistantTask.SUGGEST_COLLABORATORS, promptText, language) },
                        label = { Text(strings.aiActionCollaborators) }
                    )
                    AssistChip(
                        onClick = { aiViewModel.runStreamingTask(AiAssistantTask.FIND_CATEGORIES, promptText, language) },
                        label = { Text(strings.aiActionCategories) }
                    )
                    AssistChip(
                        onClick = { aiViewModel.runStreamingTask(AiAssistantTask.PREPARE_PRESENTATION, promptText, language) },
                        label = { Text(strings.aiActionPresentation) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (val state = uiState) {
                    is AiUiState.Idle -> Unit
                    is AiUiState.Loading -> LoadingStatePanel(strings.loadingText)
                    is AiUiState.Error -> ErrorStateBanner(
                        message = state.message,
                        onRetry = { aiViewModel.resetState() }
                    )
                    is AiUiState.Streaming -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            StatusPill(text = strings.aiStreamingLabel, color = CyanAccent)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = state.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AiUiState.TextSuccess -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(text = state.text, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onApplyToDraft("", state.text, null)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.aiApplyToDraft)
                            }
                        }
                    }
                    is AiUiState.StructuredSuccess -> {
                        val analysis = state.analysis
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = analysis.polishedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = analysis.improvedDescription,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (analysis.recommendedCategories.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    analysis.recommendedCategories.forEach { cat ->
                                        StatusPill(text = cat, color = CyanAccent)
                                    }
                                }
                            }
                            if (analysis.missingSections.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.aiActionMissing,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                analysis.missingSections.forEach { item ->
                                    Text("• $item", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (analysis.suggestedCollaborators.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.aiActionCollaborators,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                analysis.suggestedCollaborators.forEach { collab ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = CyanAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(collab, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            GradientActionButton(
                                text = strings.aiApplyToDraft,
                                onClick = {
                                    onApplyToDraft(
                                        analysis.polishedTitle,
                                        analysis.improvedDescription,
                                        analysis.recommendedCategories.firstOrNull()
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
