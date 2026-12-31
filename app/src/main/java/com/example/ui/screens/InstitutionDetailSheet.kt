package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.Phase3Strings
import com.example.core.i18n.ProfileExtendedStrings
import com.example.core.i18n.localizedLabel
import com.example.data.model.Institution
import com.example.data.model.InstitutionDiscussion
import com.example.data.model.InstitutionType
import com.example.data.model.MentorshipRequest
import com.example.data.model.MentorshipStatus
import com.example.data.model.PartnershipStatus
import com.example.data.model.UiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.innovaFloatingFieldColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InstitutionDetailSheet(
    inst: Institution,
    currentUserId: String,
    isAdmin: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    p3: Phase3Strings,
    defaultUserUniversity: String,
    defaultUserSpecialization: String,
    discussionsState: UiState<List<InstitutionDiscussion>>,
    mentorshipRequestsState: UiState<List<MentorshipRequest>>,
    onToggleFollowInstitution: (Institution) -> Unit,
    onPostInstitutionDiscussion: (institutionId: String, text: String, onDone: () -> Unit) -> Unit,
    onDeleteInstitutionDiscussion: (institutionId: String, msgId: String) -> Unit,
    onSubmitMentorshipRequest: (Institution, String, String, String, String, String, String, () -> Unit) -> Unit,
    onReviewMentorshipRequest: (String, MentorshipRequest, MentorshipStatus, String, () -> Unit) -> Unit,
    onCancelMentorshipRequest: (String, String, String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val following = currentUserId in inst.followerUids
    val localizedName = when (language) {
        AppLanguage.AR -> inst.nameAr.ifBlank { inst.name }
        AppLanguage.FR -> inst.nameFr.ifBlank { inst.name }
        AppLanguage.EN -> inst.name
    }
    val partnership = PartnershipStatus.safeValueOf(inst.partnershipStatus)
    val instType = InstitutionType.safeValueOf(inst.type)
    val isReviewer = isAdmin || (inst.ownerId.isNotBlank() && inst.ownerId == currentUserId)

    val discussions = (discussionsState as? UiState.Success)?.data ?: emptyList()
    var discussionInput by remember(inst.id) { mutableStateOf("") }

    var showMentorshipForm by remember(inst.id) { mutableStateOf(false) }
    var mTitle by remember(inst.id) { mutableStateOf("") }
    var mDomain by remember(inst.id) { mutableStateOf("") }
    var mUniversity by remember(inst.id, defaultUserUniversity) { mutableStateOf(defaultUserUniversity) }
    var mSpecialization by remember(inst.id, defaultUserSpecialization) { mutableStateOf(defaultUserSpecialization) }
    var mSummary by remember(inst.id) { mutableStateOf("") }
    var isSubmittingMentorship by remember(inst.id) { mutableStateOf(false) }

    val partnershipColor = when (partnership) {
        PartnershipStatus.OFFICIAL_PARTNER -> EmeraldSuccess
        PartnershipStatus.IN_DISCUSSION -> AmberWarning
        PartnershipStatus.LISTED -> ElectricBlue
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = localizedName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${instType.localizedLabel(p3)} • ${inst.city}, ${inst.country}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(text = partnership.localizedLabel(p3), color = partnershipColor)
                    if (inst.mentorshipAvailable) {
                        StatusPill(text = p3.mentorshipAvailableBadge, color = EmeraldSuccess)
                    }
                }

                if (partnership == PartnershipStatus.IN_DISCUSSION || inst.id == "univ_abbas_laghrour") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberWarning.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("institution_partnership_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = p3.partnershipInDiscussion,
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = p3.partnershipNoticeInDiscussion,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = inst.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (inst.incubatorName.isNotBlank() || inst.incubatorProgram.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RocketLaunch,
                                contentDescription = p3.incubatorProgramLabel,
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = inst.incubatorName.ifBlank { p3.incubatorProgramLabel },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (inst.incubatorProgram.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = inst.incubatorProgram,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (inst.supportedDomains.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = p3.supportedDomainsLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                inst.supportedDomains.forEach { domain ->
                                    StatusPill(text = domain, color = DeepViolet)
                                }
                            }
                        }
                        if (inst.contactEmail.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = p3.contactEmailLabel,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = inst.contactEmail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (inst.announcement.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.exploreAnnouncement, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(inst.announcement, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }

                if (inst.opportunities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.exploreOpportunities, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    inst.opportunities.forEach { opp ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(opp, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onToggleFollowInstitution(inst) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("institution_follow_button")
                ) {
                    Text(
                        if (following) "${strings.exploreFollowing} (${inst.followerUids.size})"
                        else "${strings.exploreFollow} (${inst.followerUids.size})"
                    )
                }
            }

            // Mentorship Requests & Status Tracking Section
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = p3.mentorshipSectionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (inst.mentorshipAvailable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    GradientActionButton(
                        text = if (showMentorshipForm) strings.cancelText else p3.mentorshipRequestButton,
                        onClick = { showMentorshipForm = !showMentorshipForm },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mentorship_toggle_form_button")
                    )
                    AnimatedVisibility(visible = showMentorshipForm) {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = mTitle,
                                    onValueChange = { mTitle = it },
                                    label = { Text(p3.mentorshipProjectTitleLabel) },
                                    singleLine = true,
                                    colors = innovaFloatingFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mentorship_title_input")
                                )
                                TextField(
                                    value = mDomain,
                                    onValueChange = { mDomain = it },
                                    label = { Text(p3.mentorshipDomainLabel) },
                                    singleLine = true,
                                    colors = innovaFloatingFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mentorship_domain_input")
                                )
                                TextField(
                                    value = mUniversity,
                                    onValueChange = { mUniversity = it },
                                    label = { Text(p3.mentorshipUniversityLabel) },
                                    singleLine = true,
                                    colors = innovaFloatingFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mentorship_university_input")
                                )
                                TextField(
                                    value = mSpecialization,
                                    onValueChange = { mSpecialization = it },
                                    label = { Text(p3.mentorshipSpecializationLabel) },
                                    singleLine = true,
                                    colors = innovaFloatingFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mentorship_specialization_input")
                                )
                                TextField(
                                    value = mSummary,
                                    onValueChange = { mSummary = it },
                                    label = { Text(p3.mentorshipSummaryLabel) },
                                    minLines = 3,
                                    colors = innovaFloatingFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mentorship_summary_input")
                                )
                                val canSubmit = !isSubmittingMentorship &&
                                    mTitle.trim().length >= 3 &&
                                    mDomain.trim().length >= 2 &&
                                    mSummary.trim().length >= 10
                                Button(
                                    enabled = canSubmit,
                                    onClick = {
                                        isSubmittingMentorship = true
                                        onSubmitMentorshipRequest(
                                            inst,
                                            mTitle.trim(),
                                            mDomain.trim(),
                                            mUniversity.trim(),
                                            mSpecialization.trim(),
                                            mSummary.trim(),
                                            p3.mentorshipSubmittedSuccess
                                        ) {
                                            isSubmittingMentorship = false
                                            mTitle = ""
                                            mDomain = ""
                                            mSummary = ""
                                            showMentorshipForm = false
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mentorship_submit_button")
                                ) {
                                    Text(p3.mentorshipSubmitButton)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isReviewer) p3.mentorshipReviewTitle else p3.mentorshipMyRequestsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (mentorshipRequestsState) {
                is UiState.Loading -> item { LoadingStatePanel() }
                is UiState.Error -> item { ErrorStateBanner(mentorshipRequestsState.message) }
                is UiState.Success -> {
                    val requests = mentorshipRequestsState.data
                    if (requests.isEmpty()) {
                        item {
                            Text(
                                text = p3.mentorshipEmptyMyRequests,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(requests, key = { "mreq_${it.id}" }) { req ->
                            MentorshipRequestCard(
                                req = req,
                                instId = inst.id,
                                currentUserId = currentUserId,
                                isReviewer = isReviewer,
                                p3 = p3,
                                onReview = onReviewMentorshipRequest,
                                onCancel = onCancelMentorshipRequest
                            )
                        }
                    }
                }
            }

            // Community Discussion Section (Preserved)
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Text(extStrings.institutionDiscussionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            if (discussions.isEmpty()) {
                item {
                    Text(
                        text = extStrings.institutionDiscussionEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(discussions, key = { "disc_${it.id}" }) { msg ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CyanAccent)
                            if (msg.authorId == currentUserId) {
                                IconButton(onClick = { onDeleteInstitutionDiscussion(inst.id, msg.id) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = strings.postDeleteAction,
                                        tint = RoseError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Text(msg.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = discussionInput,
                        onValueChange = { discussionInput = it },
                        placeholder = { Text(extStrings.institutionDiscussionHint) },
                        singleLine = true,
                        colors = innovaFloatingFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = discussionInput.trim().isNotEmpty(),
                        onClick = {
                            onPostInstitutionDiscussion(inst.id, discussionInput) {
                                discussionInput = ""
                            }
                        }
                    ) { Text(extStrings.institutionDiscussionSend) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("institution_close_button")
                ) { Text(strings.closeText) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MentorshipRequestCard(
    req: MentorshipRequest,
    instId: String,
    currentUserId: String,
    isReviewer: Boolean,
    p3: Phase3Strings,
    onReview: (String, MentorshipRequest, MentorshipStatus, String, () -> Unit) -> Unit,
    onCancel: (String, String, String, () -> Unit) -> Unit
) {
    val status = MentorshipStatus.safeValueOf(req.status)
    val statusColor = when (status) {
        MentorshipStatus.ACCEPTED -> EmeraldSuccess
        MentorshipStatus.DECLINED -> RoseError
        MentorshipStatus.UNDER_REVIEW -> AmberWarning
        MentorshipStatus.PENDING -> ElectricBlue
    }
    var reviewNotes by remember(req.id, req.reviewerNotes) { mutableStateOf(req.reviewerNotes) }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = req.projectTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(text = status.localizedLabel(p3), color = statusColor)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = listOf(req.requesterName, req.requesterUniversity, req.requesterSpecialization)
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (req.domain.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            StatusPill(text = req.domain, color = DeepViolet)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = req.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (req.reviewerNotes.isNotBlank() && !isReviewer) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = p3.mentorshipReviewerNotesLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = req.reviewerNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (req.requesterUid == currentUserId && status == MentorshipStatus.PENDING) {
            Spacer(modifier = Modifier.height(6.dp))
            TextButton(
                onClick = { onCancel(instId, req.id, p3.mentorshipCancelledMsg) {} },
                modifier = Modifier.testTag("mentorship_cancel_${req.id}")
            ) {
                Text(p3.mentorshipCancelButton, color = RoseError)
            }
        }

        if (isReviewer) {
            Spacer(modifier = Modifier.height(8.dp))
            TextField(
                value = reviewNotes,
                onValueChange = { reviewNotes = it },
                label = { Text(p3.mentorshipReviewerNotesLabel) },
                singleLine = false,
                minLines = 2,
                colors = innovaFloatingFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (status != MentorshipStatus.UNDER_REVIEW && status != MentorshipStatus.ACCEPTED) {
                    OutlinedButton(
                        onClick = { onReview(instId, req, MentorshipStatus.UNDER_REVIEW, reviewNotes.trim()) {} }
                    ) { Text(p3.mentorshipMarkUnderReview) }
                }
                if (status != MentorshipStatus.ACCEPTED) {
                    Button(
                        onClick = { onReview(instId, req, MentorshipStatus.ACCEPTED, reviewNotes.trim()) {} },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                    ) { Text(p3.mentorshipAcceptButton, color = Color.White) }
                }
                if (status != MentorshipStatus.DECLINED) {
                    OutlinedButton(
                        onClick = { onReview(instId, req, MentorshipStatus.DECLINED, reviewNotes.trim()) {} }
                    ) { Text(p3.mentorshipDeclineButton, color = RoseError) }
                }
            }
        }
    }
}
