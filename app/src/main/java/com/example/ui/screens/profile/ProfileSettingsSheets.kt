package com.example.ui.screens.profile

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.AuthAccountStrings
import com.example.core.i18n.ProfileExtendedStrings
import com.example.core.i18n.localizedLabel
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BlockedUserRecord
import com.example.data.model.ProfileEntry
import com.example.data.model.ProfileType
import com.example.data.model.VaultProject
import com.example.data.remote.EmailAuthValidator
import com.example.data.remote.LinkedAuthProviders
import com.example.ui.screens.roleLabel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import com.example.ui.viewmodel.UsernameCheckState
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditBottomSheet(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    usernameCheckState: UsernameCheckState,
    profileType: ProfileType,
    onProfileTypeChange: (ProfileType) -> Unit,
    university: String,
    onUniversityChange: (String) -> Unit,
    specialization: String,
    onSpecializationChange: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    country: String,
    onCountryChange: (String) -> Unit,
    availabilityStatus: AvailabilityStatus,
    onAvailabilityChange: (AvailabilityStatus) -> Unit,
    spokenLanguages: List<String>,
    onSpokenLanguagesChange: (List<String>) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit,
    skillsRaw: String,
    onSkillsRawChange: (String) -> Unit,
    interestsRaw: String,
    onInterestsRawChange: (String) -> Unit,
    experience: List<ProfileEntry>,
    onExperienceChange: (List<ProfileEntry>) -> Unit,
    education: List<ProfileEntry>,
    onEducationChange: (List<ProfileEntry>) -> Unit,
    externalLinks: Map<String, String>,
    onExternalLinksChange: (Map<String, String>) -> Unit,
    isUploadingMedia: Boolean,
    onPickAvatar: () -> Unit,
    onPickCover: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings
) {
    var addEntryKind by remember { mutableStateOf<String?>(null) } // "EXP" | "EDU"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(strings.profileEdit, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickAvatar, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(extStrings.changeAvatarLabel, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = onPickCover, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(extStrings.changeCoverLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            item {
                TextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text(extStrings.fullNameLabel) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = username,
                    onValueChange = onUsernameChange,
                    label = { Text(extStrings.usernameLabel) },
                    placeholder = { Text(extStrings.usernameHint) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val (uLabel, uColor) = when (usernameCheckState) {
                    UsernameCheckState.IDLE -> null to null
                    UsernameCheckState.CHECKING -> extStrings.usernameChecking to ElectricBlue
                    UsernameCheckState.AVAILABLE -> extStrings.usernameAvailable to EmeraldSuccess
                    UsernameCheckState.TAKEN -> extStrings.usernameTaken to RoseError
                    UsernameCheckState.INVALID -> extStrings.usernameInvalid to AmberWarning
                }
                if (uLabel != null && uColor != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    StatusPill(text = uLabel, color = uColor)
                }
            }

            item {
                Text(strings.authAccountTypeLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileType.entries.forEach { role ->
                        FilterChip(
                            selected = profileType == role,
                            onClick = { onProfileTypeChange(role) },
                            label = { Text(roleLabel(role, strings)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = university,
                    onValueChange = onUniversityChange,
                    label = { Text(strings.authUniversityLabel) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = specialization,
                    onValueChange = onSpecializationChange,
                    label = { Text(strings.authSpecializationLabel) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = city,
                        onValueChange = onCityChange,
                        label = { Text(extStrings.cityLabel) },
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    TextField(
                        value = country,
                        onValueChange = onCountryChange,
                        label = { Text(extStrings.countryLabel) },
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(extStrings.availabilityLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AvailabilityStatus.entries.forEach { status ->
                        FilterChip(
                            selected = availabilityStatus == status,
                            onClick = { onAvailabilityChange(status) },
                            label = { Text(status.localizedLabel(extStrings)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(extStrings.spokenLanguagesLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                val choices = listOf("العربية", "Français", "English", "Tamazight", "Español", "Deutsch")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    choices.forEach { lang ->
                        val selected = lang in spokenLanguages
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onSpokenLanguagesChange(
                                    if (selected) spokenLanguages - lang else spokenLanguages + lang
                                )
                            },
                            label = { Text(lang) }
                        )
                    }
                }
            }

            item {
                TextField(
                    value = bio,
                    onValueChange = onBioChange,
                    label = { Text(strings.profileBioLabel) },
                    minLines = 2,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = skillsRaw,
                    onValueChange = onSkillsRawChange,
                    label = { Text(strings.profileSkillsLabel) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = interestsRaw,
                    onValueChange = onInterestsRawChange,
                    label = { Text(strings.profileInterestsLabel) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                TimelineEditorSection(
                    title = extStrings.experienceTitle,
                    entries = experience,
                    addLabel = extStrings.addEntryButton,
                    onAddClick = { addEntryKind = "EXP" },
                    onRemoveEntry = { entry -> onExperienceChange(experience.filterNot { it.id == entry.id }) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                TimelineEditorSection(
                    title = extStrings.educationTitle,
                    entries = education,
                    addLabel = extStrings.addEntryButton,
                    onAddClick = { addEntryKind = "EDU" },
                    onRemoveEntry = { entry -> onEducationChange(education.filterNot { it.id == entry.id }) }
                )
            }

            item {
                Text(extStrings.externalLinksTitle, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                listOf(
                    "github" to extStrings.linkGithubLabel,
                    "linkedin" to extStrings.linkLinkedInLabel,
                    "scholar" to extStrings.linkScholarLabel,
                    "orcid" to extStrings.linkOrcidLabel,
                    "website" to extStrings.linkWebsiteLabel
                ).forEach { (key, label) ->
                    TextField(
                        value = externalLinks[key].orEmpty(),
                        onValueChange = { v -> onExternalLinksChange(externalLinks + (key to v)) },
                        label = { Text(label) },
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    )
                }
            }

            item {
                if (isUploadingMedia) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                }
                GradientActionButton(
                    text = strings.profileSave,
                    enabled = !isUploadingMedia && usernameCheckState != UsernameCheckState.TAKEN && usernameCheckState != UsernameCheckState.INVALID,
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth().testTag("profile_save_button")
                )
            }
        }
    }

    if (addEntryKind != null) {
        AddProfileEntryDialog(
            extStrings = extStrings,
            strings = strings,
            onAdd = { entry ->
                if (addEntryKind == "EXP") onExperienceChange(experience + entry)
                else onEducationChange(education + entry)
                addEntryKind = null
            },
            onDismiss = { addEntryKind = null }
        )
    }
}

@Composable
private fun TimelineEditorSection(
    title: String,
    entries: List<ProfileEntry>,
    addLabel: String,
    onAddClick: () -> Unit,
    onRemoveEntry: (ProfileEntry) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        TextButton(onClick = onAddClick) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(addLabel)
        }
    }
    entries.forEach { entry ->
        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), contentPadding = PaddingValues(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("${entry.organization} • ${entry.startYear}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                }
                IconButton(onClick = { onRemoveEntry(entry) }) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = RoseError, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AddProfileEntryDialog(
    extStrings: ProfileExtendedStrings,
    strings: AppStrings,
    onAdd: (ProfileEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var startYear by remember { mutableStateOf("2024") }
    var endYear by remember { mutableStateOf("") }
    var isCurrent by remember { mutableStateOf(true) }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(extStrings.addEntryButton, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(value = title, onValueChange = { title = it }, label = { Text(extStrings.entryTitleLabel) }, singleLine = true, colors = com.example.ui.theme.innovaFloatingFieldColors())
                TextField(value = org, onValueChange = { org = it }, label = { Text(extStrings.entryOrgLabel) }, singleLine = true, colors = com.example.ui.theme.innovaFloatingFieldColors())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = startYear, onValueChange = { startYear = it }, label = { Text(extStrings.entryStartYearLabel) }, singleLine = true, colors = com.example.ui.theme.innovaFloatingFieldColors(), modifier = Modifier.weight(1f))
                    if (!isCurrent) {
                        TextField(value = endYear, onValueChange = { endYear = it }, label = { Text(extStrings.entryEndYearLabel) }, singleLine = true, colors = com.example.ui.theme.innovaFloatingFieldColors(), modifier = Modifier.weight(1f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isCurrent, onCheckedChange = { isCurrent = it })
                    Text(extStrings.entryCurrentLabel, style = MaterialTheme.typography.bodySmall)
                }
                TextField(value = desc, onValueChange = { desc = it }, label = { Text(extStrings.entryDescLabel) }, minLines = 2, colors = com.example.ui.theme.innovaFloatingFieldColors())
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && org.isNotBlank(),
                onClick = {
                    onAdd(
                        ProfileEntry(
                            id = UUID.randomUUID().toString(),
                            title = title.trim(),
                            organization = org.trim(),
                            startYear = startYear.trim(),
                            endYear = if (isCurrent) "" else endYear.trim(),
                            isCurrent = isCurrent,
                            description = desc.trim()
                        )
                    )
                }
            ) { Text(extStrings.addEntryButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelText) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSecuritySheet(
    linkedProviders: LinkedAuthProviders,
    onLinkGoogle: (onSuccess: () -> Unit) -> Unit,
    onLinkEmailPassword: (email: String, password: String, onSuccess: () -> Unit) -> Unit,
    onUnlinkProvider: (String) -> Unit,
    onChangePassword: (currentPassword: String?, newPassword: String, onSuccess: () -> Unit) -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings,
    authStrings: AuthAccountStrings
) {
    var showLinkEmailForm by remember { mutableStateOf(false) }
    var linkEmail by remember(linkedProviders.email) { mutableStateOf(linkedProviders.email) }
    var linkPassword by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var isLinkingEmail by remember { mutableStateOf(false) }
    var isChangingPassword by remember { mutableStateOf(false) }
    val isLinkEmailValid = EmailAuthValidator.isValidEmail(linkEmail) && EmailAuthValidator.isValidPassword(linkPassword)
    val isNewPasswordValid = EmailAuthValidator.isValidPassword(newPassword)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(extStrings.accountSecurityTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(extStrings.linkedMethodsLabel, style = MaterialTheme.typography.labelLarge, color = CyanAccent)

            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(extStrings.googleLinkedBadge, style = MaterialTheme.typography.bodyMedium)
                    }
                    when {
                        linkedProviders.hasGoogle && linkedProviders.providerCount > 1 -> {
                            TextButton(onClick = { onUnlinkProvider(GoogleAuthProvider.PROVIDER_ID) }) {
                                Text(extStrings.unlinkButton, color = RoseError)
                            }
                        }
                        linkedProviders.hasGoogle -> StatusPill(text = extStrings.providerActiveBadge, color = EmeraldSuccess)
                        else -> OutlinedButton(onClick = { onLinkGoogle {} }) { Text(extStrings.linkGoogleButton) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Email, contentDescription = null, tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(extStrings.emailLinkedBadge, style = MaterialTheme.typography.bodyMedium)
                    }
                    when {
                        linkedProviders.hasPassword && linkedProviders.providerCount > 1 -> {
                            TextButton(onClick = { onUnlinkProvider(EmailAuthProvider.PROVIDER_ID) }) {
                                Text(extStrings.unlinkButton, color = RoseError)
                            }
                        }
                        linkedProviders.hasPassword -> StatusPill(text = extStrings.providerActiveBadge, color = EmeraldSuccess)
                        else -> OutlinedButton(onClick = { showLinkEmailForm = !showLinkEmailForm }) {
                            Text(extStrings.linkEmailButton)
                        }
                    }
                }
                if (showLinkEmailForm && !linkedProviders.hasPassword) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = linkEmail,
                        onValueChange = { linkEmail = it },
                        label = { Text(authStrings.emailLabel) },
                        isError = linkEmail.isNotBlank() && !EmailAuthValidator.isValidEmail(linkEmail),
                        supportingText = if (linkEmail.isNotBlank() && !EmailAuthValidator.isValidEmail(linkEmail)) {
                            { Text(authStrings.errorInvalidEmail) }
                        } else null,
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextField(
                        value = linkPassword,
                        onValueChange = { linkPassword = it },
                        label = { Text(extStrings.newPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            isLinkingEmail = true
                            onLinkEmailPassword(linkEmail.trim(), linkPassword) {
                                isLinkingEmail = false
                                linkPassword = ""
                                showLinkEmailForm = false
                            }
                        },
                        enabled = isLinkEmailValid,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isLinkingEmail) strings.authLoading else extStrings.linkEmailButton) }
                }
            }

            if (linkedProviders.hasPassword) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LockReset, contentDescription = null, tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(extStrings.changePasswordButton, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text(extStrings.currentPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(extStrings.newPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GradientActionButton(
                        text = if (isChangingPassword) strings.authLoading else extStrings.changePasswordButton,
                        enabled = isNewPasswordValid,
                        onClick = {
                            isChangingPassword = true
                            onChangePassword(currentPassword.takeIf { it.isNotBlank() }, newPassword) {
                                isChangingPassword = false
                                currentPassword = ""
                                newPassword = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(strings.closeText)
            }
        }
    }
}

@Composable
fun ReauthRequiredDialog(
    hasPasswordProvider: Boolean,
    hasGoogleProvider: Boolean,
    onReauthPassword: (String) -> Unit,
    onReauthGoogle: () -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(extStrings.reauthDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(extStrings.reauthDialogSubtitle, style = MaterialTheme.typography.bodySmall)
                if (hasPasswordProvider) {
                    TextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(extStrings.reauthWithPasswordHint) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = com.example.ui.theme.innovaFloatingFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (hasGoogleProvider) {
                    OutlinedButton(onClick = onReauthGoogle, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(extStrings.verifyGoogleButton)
                    }
                }
            }
        },
        confirmButton = {
            if (hasPasswordProvider) {
                Button(enabled = password.length >= 6, onClick = { onReauthPassword(password) }) {
                    Text(extStrings.reauthConfirmButton)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelText) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedMutedUsersSheet(
    blockedUsers: List<BlockedUserRecord>,
    mutedUsers: List<BlockedUserRecord>,
    onUnblock: (String) -> Unit,
    onUnmute: (String) -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface, scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f), sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text(extStrings.blockedMutedManagerTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (blockedUsers.isEmpty() && mutedUsers.isEmpty()) {
                item { Text(extStrings.blockedMutedEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            if (blockedUsers.isNotEmpty()) {
                item { Text(extStrings.blockedUsersTitle, style = MaterialTheme.typography.labelLarge, color = RoseError) }
                items(blockedUsers.size) { idx ->
                    val rec = blockedUsers[idx]
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(rec.displayName.ifBlank { rec.blockedUid }, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUnblock(rec.blockedUid) }) { Text(extStrings.unblockUserAction) }
                    }
                }
            }
            if (mutedUsers.isNotEmpty()) {
                item { Text(extStrings.mutedUsersTitle, style = MaterialTheme.typography.labelLarge, color = AmberWarning) }
                items(mutedUsers.size) { idx ->
                    val rec = mutedUsers[idx]
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(rec.displayName.ifBlank { rec.blockedUid }, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUnmute(rec.blockedUid) }) { Text(extStrings.unmuteUserAction) }
                    }
                }
            }
            item { OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(strings.closeText) } }
        }
    }
}

@Composable
fun VaultVerifyDialog(
    onVerify: (String, (VaultProject?) -> Unit) -> Unit,
    onOpenCertificate: (VaultProject) -> Unit,
    onDismiss: () -> Unit,
    strings: AppStrings,
    extStrings: ProfileExtendedStrings
) {
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
    var match by remember { mutableStateOf<VaultProject?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = CyanAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(extStrings.vaultVerifyButton, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(extStrings.vaultVerifyHint) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (searched) {
                    if (match != null) {
                        StatusPill(text = extStrings.vaultVerifyMatchFound, color = EmeraldSuccess)
                        Text("${match!!.referenceCode} • ${match!!.title}", fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily)
                        Text("${extStrings.certificateOwnerLabel}: ${match!!.ownerName}", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { onOpenCertificate(match!!) }) { Text(strings.vaultCertificateTitle) }
                    } else {
                        StatusPill(text = extStrings.vaultVerifyNotFound, color = RoseError)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = query.trim().length >= 4,
                onClick = {
                    onVerify(query.trim()) { result ->
                        match = result
                        searched = true
                    }
                }
            ) { Text(extStrings.vaultVerifyButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.closeText) } }
    )
}
