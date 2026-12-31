package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.localizedLabel
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.search.SearchNormalizer
import com.example.core.security.HashUtils
import com.example.data.model.AvailabilityStatus
import com.example.data.model.CollaborationApplicant
import com.example.data.model.CollaborationRequest
import com.example.data.model.CommunityPost
import com.example.data.model.Institution
import com.example.data.model.InstitutionDiscussion
import com.example.data.model.InstitutionType
import com.example.data.model.PostComment
import com.example.data.model.ProfileType
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import coil.compose.AsyncImage
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.NeonIconContainer
import androidx.compose.foundation.clickable
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.theme.VerifiedBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    currentUserId: String,
    initialTab: Int = 0,
    tabTrigger: Int = 0,
    initialSearchQuery: String = "",
    searchTrigger: Int = 0,
    blockedUids: Set<String> = emptySet(),
    postsState: UiState<List<CommunityPost>>,
    commentsState: UiState<List<PostComment>>,
    profilesState: UiState<List<PublicProfile>>,
    collaborationsState: UiState<List<CollaborationRequest>>,
    institutionsState: UiState<List<Institution>>,
    selectedCollabApplicants: UiState<List<CollaborationApplicant>> = UiState.Success(emptyList()),
    selectedInstitutionDiscussions: UiState<List<InstitutionDiscussion>> = UiState.Success(emptyList()),
    onOpenProfile: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = {},
    onToggleFollowProfile: (PublicProfile) -> Unit,
    onApplyCollaboration: (collabId: String, message: String, onDone: () -> Unit) -> Unit,
    onSelectCollabForApplicants: (String?) -> Unit = {},
    onReviewCollabApplicant: (collabId: String, applicantUid: String, projectTitle: String, status: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onSelectInstitutionForDiscussion: (String?) -> Unit = {},
    onPostInstitutionDiscussion: (institutionId: String, text: String, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onDeleteInstitutionDiscussion: (institutionId: String, msgId: String) -> Unit = { _, _ -> },
    onToggleFollowInstitution: (Institution) -> Unit,
    onStartChatWithProfile: (PublicProfile) -> Unit,
    onToggleLikePost: (CommunityPost) -> Unit,
    onSelectPostForComments: (String?) -> Unit,
    onAddComment: (postId: String, text: String, postAuthorId: String, postTitle: String, onDone: () -> Unit) -> Unit,
    onUpdatePost: (postId: String, title: String, content: String, category: String, hashtagsRaw: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onDeletePost: (postId: String, onDone: () -> Unit) -> Unit = { _, _ -> },
    onSeedEcosystem: () -> Unit,
    onRetrySync: () -> Unit = onSeedEcosystem,
    onNotifySnackbar: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val extStrings = remember(language) { profileExtendedStringsFor(language) }
    val context = LocalContext.current

    var selectedTab by remember(initialTab, tabTrigger) { mutableIntStateOf(initialTab) }
    var searchQuery by remember(initialSearchQuery, searchTrigger) { mutableStateOf(initialSearchQuery) }
    var roleFilter by remember { mutableStateOf<ProfileType?>(null) }
    var verifiedOnly by remember { mutableStateOf(false) }
    var availabilityFilter by remember { mutableStateOf<AvailabilityStatus?>(null) }
    var selectedInstitutionId by remember { mutableStateOf<String?>(null) }
    var activePostForComments by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToEdit by remember { mutableStateOf<CommunityPost?>(null) }
    var activePostToDelete by remember { mutableStateOf<CommunityPost?>(null) }
    var applyingCollab by remember { mutableStateOf<CollaborationRequest?>(null) }
    var reviewingCollab by remember { mutableStateOf<CollaborationRequest?>(null) }

    val tabs = listOf(
        strings.exploreTabProjects,
        strings.exploreTabInnovators,
        strings.exploreTabCollaborations,
        strings.exploreTabInstitutions
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = strings.exploreTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.exploreSearchHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = com.example.ui.theme.NeonCyan) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, tabs.size)
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            val q = searchQuery.trim().lowercase()

            when (selectedTab) {
                0 -> {
                    // Trending Projects
                    when (postsState) {
                        is UiState.Loading -> item { LoadingStatePanel() }
                        is UiState.Error -> item { ErrorStateBanner(postsState.message, onRetry = onRetrySync) }
                        is UiState.Success -> {
                            val filtered = postsState.data.filter { post ->
                                post.authorId !in blockedUids &&
                                    SearchNormalizer.matchesQuery(
                                        q,
                                        *(listOf(post.title, post.content, post.category, post.authorInstitution, post.authorName) + post.hashtags + post.searchTokens).toTypedArray()
                                    )
                            }.sortedByDescending { it.trendingScore }

                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStatePanel(
                                        title = strings.exploreEmptyTitle,
                                        body = strings.exploreEmptyBody
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { post ->
                                    CommunityPostCard(
                                        post = post,
                                        currentUserId = currentUserId,
                                        onAuthorClick = { onOpenProfile(post.authorId) },
                                        onHashtagClick = { tag ->
                                            searchQuery = tag
                                            onOpenHashtag(tag)
                                        },
                                        onToggleLike = { onToggleLikePost(post) },
                                        onOpenComments = {
                                            activePostForComments = post
                                            onSelectPostForComments(post.id)
                                        },
                                        onShare = {
                                            HashUtils.shareText(
                                                context,
                                                post.title,
                                                "${post.title}\n\n${post.content}\n\n— ${post.authorName} (${post.authorInstitution}) via INNOVA LINK"
                                            )
                                        },
                                        onEdit = if (post.authorId == currentUserId) {
                                            { activePostToEdit = post }
                                        } else null,
                                        onDelete = if (post.authorId == currentUserId) {
                                            { activePostToDelete = post }
                                        } else null
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Innovators Network
                    when (profilesState) {
                        is UiState.Loading -> item { LoadingStatePanel() }
                        is UiState.Error -> item { ErrorStateBanner(profilesState.message) }
                        is UiState.Success -> {
                            item {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = verifiedOnly,
                                        onClick = { verifiedOnly = !verifiedOnly },
                                        label = { Text(extStrings.filterVerifiedOnly) }
                                    )
                                    FilterChip(
                                        selected = roleFilter == null,
                                        onClick = { roleFilter = null },
                                        label = { Text(extStrings.filterAllRoles) }
                                    )
                                    ProfileType.entries.forEach { role ->
                                        FilterChip(
                                            selected = roleFilter == role,
                                            onClick = { roleFilter = if (roleFilter == role) null else role },
                                            label = { Text(roleLabel(role, strings)) }
                                        )
                                    }
                                    FilterChip(
                                        selected = availabilityFilter == AvailabilityStatus.OPEN_TO_COLLAB,
                                        onClick = {
                                            availabilityFilter = if (availabilityFilter == AvailabilityStatus.OPEN_TO_COLLAB) null else AvailabilityStatus.OPEN_TO_COLLAB
                                        },
                                        label = { Text(AvailabilityStatus.OPEN_TO_COLLAB.localizedLabel(extStrings)) }
                                    )
                                }
                            }
                            val filtered = profilesState.data.filter { profile ->
                                profile.userId !in blockedUids &&
                                    (!verifiedOnly || profile.verified) &&
                                    (roleFilter == null || profile.profileType == roleFilter?.name) &&
                                    (availabilityFilter == null || profile.availabilityStatus == availabilityFilter?.name) &&
                                    SearchNormalizer.matchesQuery(
                                        q,
                                        *(listOf(profile.displayName, profile.username, "@${profile.username}", profile.university, profile.specialization, profile.city, profile.country) + profile.skills + profile.searchTokens).toTypedArray()
                                    )
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStatePanel(title = strings.exploreEmptyTitle, body = strings.exploreEmptyBody)
                                }
                            } else {
                                items(filtered, key = { it.userId }) { profile ->
                                    val isFollowing = currentUserId in profile.followerUids
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onOpenProfile(profile.userId) }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (profile.photoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = profile.photoUrl,
                                                    contentDescription = profile.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .border(1.5.dp, CyanAccent.copy(alpha = 0.65f), CircleShape)
                                                )
                                            } else {
                                                AvatarBadge(initials = profile.displayName)
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = profile.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (profile.verified) {
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        VerifiedBadge()
                                                    }
                                                }
                                                Text(
                                                    text = "${roleLabel(ProfileType.safeValueOf(profile.profileType), strings)} • ${profile.university}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (profile.specialization.isNotBlank()) {
                                                    Text(
                                                        text = profile.specialization,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CyanAccent
                                                    )
                                                }
                                            }
                                            if (profile.userId != currentUserId) {
                                                IconButton(
                                                    onClick = {
                                                        if (profile.allowMessages) {
                                                            onStartChatWithProfile(profile)
                                                        } else {
                                                            onNotifySnackbar(strings.exploreMessagesDisabled)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .alpha(if (profile.allowMessages) 1f else 0.42f)
                                                        .testTag("explore_chat_${profile.userId}")
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Forum,
                                                        contentDescription = if (profile.allowMessages) strings.navMessages else strings.exploreMessagesDisabled
                                                    )
                                                }
                                            }
                                        }
                                        if (profile.skills.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                profile.skills.take(5).forEach { skill ->
                                                    StatusPill(text = skill, color = DeepViolet)
                                                }
                                            }
                                        }
                                        if (profile.userId != currentUserId) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            OutlinedButton(
                                                onClick = { onToggleFollowProfile(profile) },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    if (isFollowing) "${strings.exploreFollowing} (${profile.followersCount})"
                                                    else "${strings.exploreFollow} (${profile.followersCount})"
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Collaboration Network
                    when (collaborationsState) {
                        is UiState.Loading -> item { LoadingStatePanel() }
                        is UiState.Error -> item { ErrorStateBanner(collaborationsState.message, onRetry = onRetrySync) }
                        is UiState.Success -> {
                            val filtered = collaborationsState.data.filter { collab ->
                                collab.ownerId !in blockedUids &&
                                    SearchNormalizer.matchesQuery(
                                        q,
                                        *(listOf(collab.projectTitle, collab.summary, collab.ownerName, collab.ownerInstitution) + collab.neededSkills + collab.neededRoles + collab.searchTokens).toTypedArray()
                                    )
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStatePanel(
                                        title = strings.exploreEmptyTitle,
                                        body = strings.exploreEmptyBody,
                                        actionText = strings.seedDemoEcosystem,
                                        onAction = onSeedEcosystem
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { collab ->
                                    val applied = currentUserId in collab.applicantUids
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Filled.Groups, contentDescription = null, tint = DeepViolet)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = collab.projectTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            StatusPill(text = collab.status, color = EmeraldSuccess)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${collab.ownerName} • ${collab.ownerInstitution}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(collab.summary, style = MaterialTheme.typography.bodyMedium)

                                        if (collab.neededRoles.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = strings.exploreNeededRoles,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                collab.neededRoles.forEach { StatusPill(text = it, color = ElectricBlue) }
                                            }
                                        }
                                        if (collab.neededSkills.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = strings.exploreNeededSkills,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                collab.neededSkills.forEach { StatusPill(text = it, color = CyanAccent) }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        GradientActionButton(
                                            text = if (applied) strings.exploreAppliedCollab else strings.exploreApplyCollab,
                                            enabled = !applied && collab.status != "CLOSED" && collab.ownerId != currentUserId,
                                            onClick = { applyingCollab = collab },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (collab.ownerId == currentUserId) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    onSelectCollabForApplicants(collab.id)
                                                    reviewingCollab = collab
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("${extStrings.collabReviewApplicantsButton} (${collab.applicantUids.size})")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Institutions & University Space (Abbas Laghrour University Khenchela featured)
                    when (institutionsState) {
                        is UiState.Loading -> item { LoadingStatePanel() }
                        is UiState.Error -> item { ErrorStateBanner(institutionsState.message, onRetry = onRetrySync) }
                        is UiState.Success -> {
                            val filtered = institutionsState.data.filter { inst ->
                                SearchNormalizer.matchesQuery(
                                    q,
                                    inst.name, inst.nameAr, inst.nameFr, inst.city, inst.country, inst.description
                                )
                            }.sortedByDescending { it.id == "univ_abbas_laghrour" }

                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStatePanel(
                                        title = strings.exploreEmptyTitle,
                                        body = strings.exploreEmptyBody,
                                        actionText = strings.seedDemoEcosystem,
                                        onAction = onSeedEcosystem
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { inst ->
                                    val localizedName = when (language) {
                                        AppLanguage.AR -> inst.nameAr.ifBlank { inst.name }
                                        AppLanguage.FR -> inst.nameFr.ifBlank { inst.name }
                                        AppLanguage.EN -> inst.name
                                    }
                                    val following = currentUserId in inst.followerUids
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            onSelectInstitutionForDiscussion(inst.id)
                                            selectedInstitutionId = inst.id
                                        }
                                    ) {
                                        if (inst.id == "univ_abbas_laghrour") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(148.dp)
                                                    .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = ElectricBlue.copy(alpha = 0.3f))
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .border(1.dp, InnovaGradients.GlassBorderDark, RoundedCornerShape(18.dp))
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.img_university_khenchela),
                                                    contentDescription = localizedName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                listOf(Color.Transparent, Color(0xFF050814).copy(alpha = 0.82f))
                                                            )
                                                        )
                                                        .padding(14.dp),
                                                    contentAlignment = Alignment.BottomStart
                                                ) {
                                                    StatusPill(text = "${inst.city}, ${inst.country}", color = CyanAccent)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                NeonIconContainer(
                                                    icon = if (inst.type == InstitutionType.UNIVERSITY.name) Icons.Filled.School else Icons.Filled.Apartment,
                                                    accent = ElectricBlue,
                                                    contentDescription = null
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = localizedName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${inst.type} • ${inst.city}, ${inst.country}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(inst.description, style = MaterialTheme.typography.bodyMedium)
                                        if (inst.announcement.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = inst.announcement,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = { onToggleFollowInstitution(inst) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                if (following) "${strings.exploreFollowing} (${inst.followerUids.size})"
                                                else "${strings.exploreFollow} (${inst.followerUids.size})"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Comments Bottom Sheet for Explore Projects
    if (activePostForComments != null) {
        PostCommentsBottomSheet(
            post = activePostForComments!!,
            commentsState = commentsState,
            onDismiss = {
                activePostForComments = null
                onSelectPostForComments(null)
            },
            onAddComment = onAddComment
        )
    }

    if (activePostToEdit != null) {
        EditPostBottomSheet(
            post = activePostToEdit!!,
            onSave = { title, content, category, hashtagsRaw ->
                onUpdatePost(activePostToEdit!!.id, title, content, category, hashtagsRaw) {
                    activePostToEdit = null
                    onNotifySnackbar(strings.successSaved)
                }
            },
            onDismiss = { activePostToEdit = null }
        )
    }

    if (activePostToDelete != null) {
        DeletePostConfirmDialog(
            onConfirm = {
                onDeletePost(activePostToDelete!!.id) {
                    activePostToDelete = null
                    onNotifySnackbar(strings.successSaved)
                }
            },
            onDismiss = { activePostToDelete = null }
        )
    }

    // Apply to Collaboration Dialog with Message
    if (applyingCollab != null) {
        val targetCollab = applyingCollab!!
        var appMessage by remember(targetCollab.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { applyingCollab = null },
            title = { Text(targetCollab.projectTitle, fontWeight = FontWeight.Bold) },
            text = {
                TextField(
                    value = appMessage,
                    onValueChange = { appMessage = it },
                    label = { Text(extStrings.collabMessageHint) },
                    minLines = 3,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onApplyCollaboration(targetCollab.id, appMessage) {
                        applyingCollab = null
                        onNotifySnackbar(strings.successSaved)
                    }
                }) { Text(strings.exploreApplyCollab) }
            },
            dismissButton = { TextButton(onClick = { applyingCollab = null }) { Text(strings.cancelText) } }
        )
    }

    // Owner Collaboration Applicants Review Sheet
    if (reviewingCollab != null) {
        val targetCollab = reviewingCollab!!
        val applicants = (selectedCollabApplicants as? UiState.Success)?.data ?: emptyList()
        ModalBottomSheet(
            onDismissRequest = {
                onSelectCollabForApplicants(null)
                reviewingCollab = null
            },
            containerColor = com.example.ui.theme.DeepNavy,
            scrimColor = com.example.ui.theme.SpaceBlack.copy(alpha = 0.72f),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(extStrings.collabReviewApplicantsButton, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(targetCollab.projectTitle, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                }
                if (applicants.isEmpty()) {
                    item { Text(extStrings.collabApplicantsEmpty, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(applicants, key = { it.applicantUid }) { app ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(app.applicantName, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    text = when (app.status) {
                                        "ACCEPTED" -> extStrings.collabStatusAccepted
                                        "REJECTED" -> extStrings.collabStatusRejected
                                        else -> extStrings.collabStatusPending
                                    },
                                    color = when (app.status) {
                                        "ACCEPTED" -> EmeraldSuccess
                                        "REJECTED" -> RoseError
                                        else -> ElectricBlue
                                    }
                                )
                            }
                            if (app.applicantUniversity.isNotBlank()) {
                                Text(app.applicantUniversity, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (app.message.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(app.message, style = MaterialTheme.typography.bodySmall)
                            }
                            if (app.status == "PENDING") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewCollabApplicant(targetCollab.id, app.applicantUid, targetCollab.projectTitle, "ACCEPTED") {} },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        modifier = Modifier.weight(1f)
                                    ) { Text(extStrings.collabAcceptAction, color = Color.White) }
                                    OutlinedButton(
                                        onClick = { onReviewCollabApplicant(targetCollab.id, app.applicantUid, targetCollab.projectTitle, "REJECTED") {} },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(extStrings.collabRejectAction, color = RoseError) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Institution Space Detail Modal + Community Discussion
    val selectedInstitution = (institutionsState as? UiState.Success)?.data
        ?.firstOrNull { it.id == selectedInstitutionId }
    if (selectedInstitution != null) {
        val inst = selectedInstitution
        val following = currentUserId in inst.followerUids
        val localizedName = when (language) {
            AppLanguage.AR -> inst.nameAr.ifBlank { inst.name }
            AppLanguage.FR -> inst.nameFr.ifBlank { inst.name }
            AppLanguage.EN -> inst.name
        }
        val discussions = (selectedInstitutionDiscussions as? UiState.Success)?.data ?: emptyList()
        var discussionInput by remember(inst.id) { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = {
                onSelectInstitutionForDiscussion(null)
                selectedInstitutionId = null
            },
            containerColor = com.example.ui.theme.DeepNavy,
            scrimColor = com.example.ui.theme.SpaceBlack.copy(alpha = 0.72f),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(localizedName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("${inst.type} • ${inst.city}, ${inst.country}", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(inst.description, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.exploreAnnouncement, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(inst.announcement, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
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
                    OutlinedButton(onClick = { onToggleFollowInstitution(inst) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (following) "${strings.exploreFollowing} (${inst.followerUids.size})" else "${strings.exploreFollow} (${inst.followerUids.size})")
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(extStrings.institutionDiscussionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                if (discussions.isEmpty()) {
                    item {
                        Text(extStrings.institutionDiscussionEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(discussions, key = { it.id }) { msg ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(msg.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CyanAccent)
                                if (msg.authorId == currentUserId) {
                                    IconButton(onClick = { onDeleteInstitutionDiscussion(inst.id, msg.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = RoseError, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = discussionInput,
                            onValueChange = { discussionInput = it },
                            placeholder = { Text(extStrings.institutionDiscussionHint) },
                            singleLine = true,
                            colors = com.example.ui.theme.innovaFloatingFieldColors(),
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
                        onClick = {
                            onSelectInstitutionForDiscussion(null)
                            selectedInstitutionId = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.closeText) }
                }
            }
        }
    }
}
