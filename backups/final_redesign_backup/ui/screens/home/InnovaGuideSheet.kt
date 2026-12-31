package com.example.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.core.i18n.LocalAppLanguage
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.GlassCard
import com.example.ui.theme.InnovaRadius
import com.example.ui.theme.InnovaSpacing
import com.example.ui.theme.NeonIconContainer
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TurquoiseAccent
import com.example.ui.theme.VioletAccent

private data class GuideStepItem(
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
    val action: () -> Unit,
    val tag: String
)

/**
 * Interactive INNOVA GUIDE bottom sheet.
 * Every step links straight to a real, implemented screen or workflow (zero mock actions).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InnovaGuideSheet(
    onDismiss: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenInstitutions: () -> Unit,
    onOpenComposer: () -> Unit
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { homeCopyFor(language) }

    val steps = listOf(
        GuideStepItem(
            title = copy.guideStep1Title,
            body = copy.guideStep1Body,
            icon = Icons.Filled.VerifiedUser,
            accent = DeepBluePrimary,
            action = { onDismiss(); onOpenVault() },
            tag = "guide_step_vault"
        ),
        GuideStepItem(
            title = copy.guideStep2Title,
            body = copy.guideStep2Body,
            icon = Icons.Filled.AutoAwesome,
            accent = VioletAccent,
            action = { onDismiss(); onOpenAiAssistant() },
            tag = "guide_step_ai"
        ),
        GuideStepItem(
            title = copy.guideStep3Title,
            body = copy.guideStep3Body,
            icon = Icons.Filled.Groups,
            accent = SkyCyan,
            action = { onDismiss(); onOpenOpportunities() },
            tag = "guide_step_opportunities"
        ),
        GuideStepItem(
            title = copy.guideStep4Title,
            body = copy.guideStep4Body,
            icon = Icons.Filled.AccountBalance,
            accent = TurquoiseAccent,
            action = { onDismiss(); onOpenInstitutions() },
            tag = "guide_step_institutions"
        ),
        GuideStepItem(
            title = copy.guideStep5Title,
            body = copy.guideStep5Body,
            icon = Icons.Filled.RocketLaunch,
            accent = DeepBluePrimary,
            action = { onDismiss(); onOpenComposer() },
            tag = "guide_step_publish"
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = InnovaSpacing.xl)
                .padding(bottom = InnovaSpacing.xxl)
                .testTag("innova_guide_sheet"),
            verticalArrangement = Arrangement.spacedBy(InnovaSpacing.sm)
        ) {
            Text(
                text = copy.guideSheetTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = copy.guideSheetSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(InnovaSpacing.xs))
            steps.forEach { step ->
                GlassCard(
                    onClick = step.action,
                    cornerRadius = InnovaRadius.lg,
                    contentPadding = PaddingValues(InnovaSpacing.md),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(step.tag)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeonIconContainer(
                            icon = step.icon,
                            accent = step.accent,
                            contentDescription = step.title
                        )
                        Spacer(modifier = Modifier.width(InnovaSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = step.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = step.action) {
                            Text(
                                text = copy.guideStartNow,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
