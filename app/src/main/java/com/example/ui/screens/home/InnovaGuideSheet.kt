package com.example.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppLanguage
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InnovaMotion
import com.example.ui.theme.InnovaRadius
import com.example.ui.theme.InnovaSpacing
import com.example.ui.theme.StatusPill

/**
 * Interactive theme-adaptive INNOVA GUIDE pathway:
 * 1) Short discovery questions (stage, interest domain, academic track)
 * 2) Tailored innovation area & solvable problem suggestions
 * 3) Practical project dossier checklist with direct workflow shortcuts
 * 4) Official Algeria startup / innovative project label guide + direct incubator link
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InnovaGuideSheet(
    onDismiss: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenOpportunities: () -> Unit,
    onOpenInstitutions: () -> Unit,
    onOpenComposer: () -> Unit,
    onOpenInstitutionsWithQuery: (String) -> Unit = { onOpenInstitutions() }
) {
    val language = LocalAppLanguage.current
    val copy = remember(language) { innovaGuideCopyFor(language) }
    val officialSteps = remember(language) { algeriaOfficialStartupSteps(language) }

    var activeStep by remember { mutableIntStateOf(0) }
    var stage by remember { mutableStateOf(GuideReadinessStage.NO_IDEA) }
    var selectedDomain by remember { mutableStateOf(GuideInterestDomain.AGRITECH) }
    var selectedTrack by remember { mutableStateOf(GuideAcademicTrack.CS_ENG) }
    var chosenIdeaId by remember { mutableStateOf<String?>(null) }
    var checkedIndices by remember { mutableStateOf(setOf<Int>()) }

    val suggestions = remember(selectedDomain, selectedTrack, language) {
        guideRecommendationsFor(selectedDomain, selectedTrack, language)
    }

    val tabs = listOf(copy.tabDiscover, copy.tabIdeas, copy.tabRoadmap, copy.tabAlgeriaPath)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = InnovaSpacing.xl)
                .padding(bottom = InnovaSpacing.xxl)
                .testTag("innova_guide_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = copy.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = copy.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = activeStep == index,
                        onClick = { activeStep = index },
                        shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                        modifier = Modifier.testTag("guide_tab_$index")
                    ) {
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            AnimatedContent(
                targetState = activeStep,
                transitionSpec = {
                    fadeIn(tween(InnovaMotion.FAST_MS)) togetherWith fadeOut(tween(InnovaMotion.FAST_MS))
                },
                label = "guide_step_transition"
            ) { step ->
                when (step) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = copy.stageQuestion,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    GuideReadinessStage.NO_IDEA to copy.stageNoIdea,
                                    GuideReadinessStage.EARLY_IDEA to copy.stageEarlyIdea,
                                    GuideReadinessStage.PROTOTYPE to copy.stagePrototype
                                ).forEach { (option, label) ->
                                    FilterChip(
                                        selected = stage == option,
                                        onClick = { stage = option },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text(
                                text = copy.interestQuestion,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GuideInterestDomain.entries.forEach { domain ->
                                    FilterChip(
                                        selected = selectedDomain == domain,
                                        onClick = {
                                            selectedDomain = domain
                                            chosenIdeaId = null
                                        },
                                        label = { Text(domain.label(language)) }
                                    )
                                }
                            }

                            Text(
                                text = copy.trackQuestion,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GuideAcademicTrack.entries.forEach { track ->
                                    FilterChip(
                                        selected = selectedTrack == track,
                                        onClick = { selectedTrack = track },
                                        label = { Text(track.label(language)) }
                                    )
                                }
                            }

                            Button(
                                onClick = { activeStep = 1 },
                                shape = RoundedCornerShape(InnovaRadius.pill),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guide_see_suggestions_button")
                            ) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(copy.seeSuggestionsCta)
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(InnovaRadius.md),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = copy.ideasNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            suggestions.forEach { idea ->
                                val isChosen = chosenIdeaId == idea.id
                                Surface(
                                    shape = RoundedCornerShape(InnovaRadius.lg),
                                    color = if (isChosen) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                                    },
                                    border = BorderStroke(
                                        width = if (isChosen) 1.5.dp else 0.75.dp,
                                        color = if (isChosen) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { chosenIdeaId = idea.id }
                                        .testTag("guide_idea_${idea.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = idea.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isChosen) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                StatusPill(text = copy.selectedIdeaLabel, color = EmeraldSuccess)
                                            }
                                        }
                                        Text(
                                            text = "${copy.problemLabel}: ${idea.problem}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${copy.solutionLabel}: ${idea.solution}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${copy.usersLabel}: ${idea.targetUsers}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (!isChosen) {
                                            TextButton(
                                                onClick = { chosenIdeaId = idea.id },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(copy.selectIdeaLabel)
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenAiAssistant()
                                },
                                shape = RoundedCornerShape(InnovaRadius.pill),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guide_step_ai")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(copy.refineWithAiCta)
                            }
                        }
                    }

                    2 -> {
                        val progress = checkedIndices.size.toFloat() / copy.roadmapItems.size.coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = copy.roadmapTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${copy.roadmapProgressPrefix} ${checkedIndices.size}/${copy.roadmapItems.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            copy.roadmapItems.forEachIndexed { idx, itemText ->
                                val done = idx in checkedIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(InnovaRadius.sm))
                                        .clickable {
                                            checkedIndices = if (done) checkedIndices - idx else checkedIndices + idx
                                        }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = itemText,
                                        tint = if (done) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = itemText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onDismiss(); onOpenOpportunities() },
                                    shape = RoundedCornerShape(InnovaRadius.pill),
                                    modifier = Modifier.testTag("guide_step_opportunities")
                                ) {
                                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(copy.openOpportunitiesCta)
                                }
                                OutlinedButton(
                                    onClick = { onDismiss(); onOpenVault() },
                                    shape = RoundedCornerShape(InnovaRadius.pill),
                                    modifier = Modifier.testTag("guide_step_vault")
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(copy.openVaultCta)
                                }
                                OutlinedButton(
                                    onClick = { onDismiss(); onOpenComposer() },
                                    shape = RoundedCornerShape(InnovaRadius.pill),
                                    modifier = Modifier.testTag("guide_step_publish")
                                ) {
                                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(copy.openComposerCta)
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = copy.officialTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            officialSteps.forEach { official ->
                                Surface(
                                    shape = RoundedCornerShape(InnovaRadius.lg),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatusPill(text = official.number, color = MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = official.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Text(
                                            text = official.authority,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = official.details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(InnovaRadius.md),
                                color = AmberWarning.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Gavel,
                                        contentDescription = copy.officialDisclaimer,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = copy.officialDisclaimer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenInstitutionsWithQuery("Khenchela")
                                },
                                shape = RoundedCornerShape(InnovaRadius.pill),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guide_open_khenchela_incubator")
                            ) {
                                Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(copy.openIncubatorCta)
                            }

                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenInstitutions()
                                },
                                shape = RoundedCornerShape(InnovaRadius.pill),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guide_step_institutions")
                            ) {
                                Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(copy.openAllInstitutionsCta)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = activeStep > 0,
                    onClick = { if (activeStep > 0) activeStep -= 1 }
                ) {
                    Text(copy.prevStepCta)
                }
                if (activeStep < 3) {
                    Button(
                        onClick = { activeStep += 1 },
                        shape = RoundedCornerShape(InnovaRadius.pill)
                    ) {
                        Text(copy.nextStepCta)
                    }
                }
            }
        }
    }
}
