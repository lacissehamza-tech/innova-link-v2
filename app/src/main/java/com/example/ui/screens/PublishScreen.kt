package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Switch
import com.example.R
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.security.BiometricHelper
import com.example.core.security.ConfidentialScreenEffect
import com.example.core.security.HashUtils
import com.example.core.security.SecurityHashUtils
import com.example.core.storage.FirebaseStorageHelper
import com.example.core.storage.LocalAttachmentDraft
import com.example.core.storage.MediaUploadKind
import com.example.data.model.AccessLevel
import com.example.data.model.ApprovedViewer
import com.example.data.model.Institution
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.VaultAuditLog
import com.example.data.model.VaultProject
import com.example.data.model.VaultVersion
import com.example.ui.screens.profile.VaultVerifyDialog
import com.example.ui.screens.vault.VaultAuditTrailCard
import com.example.ui.screens.vault.VaultQrAndPdfCard
import com.example.ui.screens.vault.VaultVersionChainCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.InnovaGradients
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private fun isAudioAttachment(name: String, url: String): Boolean {
    val cleanName = name.lowercase()
    val cleanUrl = url.lowercase()
    return cleanName.endsWith(".m4a") ||
        cleanName.endsWith(".aac") ||
        cleanName.endsWith(".mp3") ||
        cleanName.endsWith(".wav") ||
        cleanUrl.contains(".m4a") ||
        cleanUrl.contains(".aac") ||
        cleanUrl.contains("audio%2f")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PublishScreen(
    initialMode: Int = 1,
    modeTrigger: Int = 0,
    currentUserId: String = "",
    biometricEnabled: Boolean = false,
    isUploadingMedia: Boolean = false,
    draftTitle: String,
    draftDescription: String,
    draftCategory: String,
    institutionsState: UiState<List<Institution>>,
    vaultProjectsState: UiState<List<VaultProject>>,
    publicProfilesState: UiState<List<PublicProfile>> = UiState.Success(emptyList()),
    approvedViewersState: UiState<List<ApprovedViewer>> = UiState.Success(emptyList()),
    vaultVersionsState: UiState<List<VaultVersion>> = UiState.Success(emptyList()),
    vaultAuditLogsState: UiState<List<VaultAuditLog>> = UiState.Success(emptyList()),
    onSelectVaultForReviewers: (String?) -> Unit = {},
    onAddApprovedViewer: (vaultId: String, viewerUid: String, viewerName: String, viewerRole: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onRemoveApprovedViewer: (vaultId: String, viewerUid: String, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onCreateVaultVersion: (context: Context, vault: VaultProject, newTitle: String, newDescription: String, notes: String, attachments: List<LocalAttachmentDraft>, onCreated: (VaultVersion) -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onVerifyVault: (String, (VaultProject?) -> Unit) -> Unit = { _, cb -> cb(null) },
    onDraftChange: (title: String, description: String, category: String) -> Unit,
    onOpenAiAssistant: (String) -> Unit,
    onCreatePost: (
        context: Context,
        title: String,
        content: String,
        category: String,
        hashtags: String,
        attachment: LocalAttachmentDraft?,
        onSuccess: () -> Unit
    ) -> Unit,
    onCreateVaultProject: (
        context: Context,
        title: String,
        description: String,
        category: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        coInventors: List<PublicProfile>,
        ndaRequired: Boolean,
        attachments: List<LocalAttachmentDraft>,
        disclaimerAccepted: Boolean,
        onCreated: (VaultProject) -> Unit
    ) -> Unit,
    onUpdateVaultAccess: (
        projectId: String,
        accessLevel: AccessLevel,
        sharedInstitutions: List<Institution>,
        onUpdated: () -> Unit
    ) -> Unit,
    onCreateCollaboration: (
        projectTitle: String,
        summary: String,
        rolesRaw: String,
        skillsRaw: String,
        targetAudience: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val extStrings = remember(currentLanguage) { profileExtendedStringsFor(currentLanguage) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMode by remember(initialMode, modeTrigger) { mutableIntStateOf(initialMode) }
    val title = draftTitle
    val description = draftDescription
    val category = draftCategory
    var hashtags by remember { mutableStateOf("#Algeria #Khenchela #InnovaLink") }

    // Vault states
    var accessLevel by remember { mutableStateOf(AccessLevel.PRIVATE) }
    var ndaRequired by remember { mutableStateOf(false) }
    var disclaimerAccepted by remember { mutableStateOf(false) }
    val attachmentDrafts = remember { mutableStateListOf<LocalAttachmentDraft>() }
    val selectedInstitutionIds = remember { mutableStateListOf<String>() }
    val selectedCoInventorUids = remember { mutableStateListOf<String>() }
    var activeCertificate by remember { mutableStateOf<VaultProject?>(null) }
    var showVerifyDialog by remember { mutableStateOf(false) }

    // Protect entire Innovation Vault workspace and certificate preview with FLAG_SECURE
    ConfidentialScreenEffect(enabled = selectedMode == 1 || activeCertificate != null)

    // In-Vault .m4a voice recorder + draft playback states
    var isRecordingVaultAudio by remember { mutableStateOf(false) }
    var recordingVaultSeconds by remember { mutableIntStateOf(0) }
    var vaultRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var vaultAudioFile by remember { mutableStateOf<File?>(null) }
    var draftPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingDraftId by remember { mutableStateOf<String?>(null) }

    fun stopDraftPlayer() {
        try { draftPlayer?.stop() } catch (_: Exception) {}
        try { draftPlayer?.release() } catch (_: Exception) {}
        draftPlayer = null
        playingDraftId = null
    }

    fun stopVaultRecorder(attachRecorded: Boolean) {
        try { vaultRecorder?.stop() } catch (_: Exception) {}
        try { vaultRecorder?.release() } catch (_: Exception) {}
        vaultRecorder = null
        isRecordingVaultAudio = false

        val recorded = vaultAudioFile
        if (attachRecorded && recorded != null && recorded.exists() && recorded.length() > 0L) {
            val draft = LocalAttachmentDraft(
                uri = Uri.fromFile(recorded),
                displayName = recorded.name,
                kind = MediaUploadKind.AUDIO
            )
            attachmentDrafts.add(draft)
            scope.launch {
                val digest = SecurityHashUtils.sha256Uri(context, draft.uri)
                val idx = attachmentDrafts.indexOfFirst { it.id == draft.id }
                if (idx >= 0 && digest != null) {
                    attachmentDrafts[idx] = attachmentDrafts[idx].copy(sha256Hex = digest)
                }
            }
        }
        vaultAudioFile = null
    }

    DisposableEffect(Unit) {
        onDispose {
            stopVaultRecorder(attachRecorded = false)
            stopDraftPlayer()
        }
    }

    LaunchedEffect(isRecordingVaultAudio) {
        if (isRecordingVaultAudio) {
            recordingVaultSeconds = 0
            while (isRecordingVaultAudio) {
                delay(1000)
                recordingVaultSeconds += 1
            }
        }
    }

    fun addAttachmentWithSha256(uri: Uri, name: String, kind: MediaUploadKind) {
        val draft = LocalAttachmentDraft(uri = uri, displayName = name, kind = kind)
        attachmentDrafts.add(draft)
        scope.launch {
            val digest = SecurityHashUtils.sha256Uri(context, uri)
            val idx = attachmentDrafts.indexOfFirst { it.id == draft.id }
            if (idx >= 0 && digest != null) {
                attachmentDrafts[idx] = attachmentDrafts[idx].copy(sha256Hex = digest)
            }
        }
    }

    // Collab states
    var neededRoles by remember { mutableStateOf("Developer, Researcher") }
    var neededSkills by remember { mutableStateOf("Kotlin, AI, Cloud") }
    var targetAudience by remember { mutableStateOf("ALL") }

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val name = FirebaseStorageHelper.queryDisplayName(context, uri, "image_${System.currentTimeMillis() % 10000}.jpg")
            addAttachmentWithSha256(uri = uri, name = name, kind = MediaUploadKind.IMAGE)
        }
    }

    // Document / Audio Picker via Storage Access Framework (no broad storage permissions)
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = FirebaseStorageHelper.queryDisplayName(context, uri, "document_${System.currentTimeMillis() % 10000}.pdf")
            val kind = FirebaseStorageHelper.inferVaultUploadKind(context, uri, name)
            addAttachmentWithSha256(uri = uri, name = name, kind = kind)
        }
    }

    // Audio (.m4a / voice note) Picker via Storage Access Framework
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = FirebaseStorageHelper.queryDisplayName(context, uri, "voice_${System.currentTimeMillis() % 10000}.m4a")
            addAttachmentWithSha256(uri = uri, name = name, kind = MediaUploadKind.AUDIO)
        }
    }

    // Vault Voice Recorder Permission Launcher
    val vaultMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val outFile = File(context.cacheDir, "vault_voice_${System.currentTimeMillis()}.m4a")
                vaultAudioFile = outFile
                val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                recorder.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setOutputFile(outFile.absolutePath)
                    prepare()
                    start()
                }
                vaultRecorder = recorder
                isRecordingVaultAudio = true
            } catch (e: Exception) {
                onNotifySnackbar(e.localizedMessage ?: strings.permissionMicDenied)
            }
        } else {
            onNotifySnackbar(strings.permissionMicDenied)
        }
    }

    // Camera capture with runtime CAMERA permission
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val uri = FirebaseStorageHelper.saveBitmapToTempUri(context, bitmap)
            if (uri != null) {
                val name = "camera_${System.currentTimeMillis() % 10000}.jpg"
                addAttachmentWithSha256(uri = uri, name = name, kind = MediaUploadKind.IMAGE)
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraPreviewLauncher.launch(null)
        else onNotifySnackbar(strings.permissionCameraDenied)
    }

    val modes = listOf(strings.publishModeFeed, strings.publishModeVault, strings.publishModeCollab)
    val institutions = (institutionsState as? UiState.Success)?.data ?: emptyList()
    val vaultProjects = (vaultProjectsState as? UiState.Success)?.data ?: emptyList()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data ?: emptyList()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.publishTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { onOpenAiAssistant("$title\n\n$description") },
                        modifier = Modifier.testTag("publish_ai_assist_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = DeepViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.publishEnhanceWithAi)
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedMode == idx,
                            onClick = { selectedMode = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size)
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (selectedMode == 1) {
                // Innovation Vault Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = ElectricBlue.copy(alpha = 0.35f))
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, InnovaGradients.GlassBorderDark, RoundedCornerShape(24.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_vault_seal),
                            contentDescription = strings.vaultHeaderTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF050814).copy(alpha = 0.92f), Color(0xFF0B1430).copy(alpha = 0.45f))
                                    )
                                )
                                .padding(18.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                StatusPill(text = "SHA-256 • FLAG_SECURE", color = CyanAccent)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.vaultHeaderTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.vaultHeaderSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // Shared Core Form Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { onDraftChange(it, description, category) },
                        label = { Text(strings.publishFieldTitle) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_title_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { onDraftChange(title, it, category) },
                        label = { Text(strings.publishFieldDescription) },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_description_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = category,
                        onValueChange = { onDraftChange(title, description, it) },
                        label = { Text(strings.publishFieldCategory) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Media & File Attachments (Photo Picker + SAF + Vault Audio Recorder + Camera)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.publishAttachImage)
                        }
                        if (selectedMode == 1) {
                            OutlinedButton(
                                onClick = { docPickerLauncher.launch(arrayOf("application/pdf", "image/*")) }
                            ) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.publishAttachDocument)
                            }
                            OutlinedButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/mp4", "audio/m4a", "audio/aac", "audio/*")) }
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.vaultAttachAudio)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isRecordingVaultAudio) {
                                        stopVaultRecorder(attachRecorded = true)
                                    } else {
                                        vaultMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isRecordingVaultAudio) RoseError else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Icon(
                                    imageVector = if (isRecordingVaultAudio) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = null,
                                    tint = if (isRecordingVaultAudio) RoseError else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isRecordingVaultAudio) "${strings.voiceStopPlay} (${recordingVaultSeconds}s)" else strings.vaultRecordVoice,
                                    color = if (isRecordingVaultAudio) RoseError else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.publishCapturePhoto)
                        }
                    }

                    if (attachmentDrafts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            attachmentDrafts.forEach { item ->
                                val isPlayingDraft = playingDraftId == item.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.25f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = when (item.kind) {
                                                        MediaUploadKind.AUDIO -> Icons.Filled.GraphicEq
                                                        MediaUploadKind.IMAGE -> Icons.Filled.Image
                                                        else -> Icons.Filled.AttachFile
                                                    },
                                                    contentDescription = null,
                                                    tint = CyanAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = item.displayName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (item.kind == MediaUploadKind.AUDIO || isAudioAttachment(item.displayName, item.uri.toString())) {
                                                IconButton(
                                                    onClick = {
                                                        if (isPlayingDraft) {
                                                            stopDraftPlayer()
                                                        } else {
                                                            stopDraftPlayer()
                                                            try {
                                                                val player = MediaPlayer().apply {
                                                                    setAudioAttributes(
                                                                        AudioAttributes.Builder()
                                                                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                                                            .setUsage(AudioAttributes.USAGE_MEDIA)
                                                                            .build()
                                                                    )
                                                                    setOnCompletionListener { stopDraftPlayer() }
                                                                    setOnErrorListener { _, _, _ ->
                                                                        stopDraftPlayer()
                                                                        true
                                                                    }
                                                                    setDataSource(context, item.uri)
                                                                    prepare()
                                                                    start()
                                                                }
                                                                draftPlayer = player
                                                                playingDraftId = item.id
                                                            } catch (_: Exception) {
                                                                stopDraftPlayer()
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlayingDraft) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                        contentDescription = if (isPlayingDraft) strings.vaultStopAudioAttachment else strings.vaultPlayAudioAttachment,
                                                        tint = if (isPlayingDraft) RoseError else CyanAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (isPlayingDraft) stopDraftPlayer()
                                                    attachmentDrafts.remove(item)
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = strings.cancelText, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (selectedMode == 1) {
                                            Text(
                                                text = if (item.sha256Hex != null) {
                                                    "${strings.vaultFileHashLabel}: ${item.sha256Hex}"
                                                } else {
                                                    strings.vaultHashingInProgress
                                                },
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (item.sha256Hex != null) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isUploadingMedia) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.uploadingMediaText,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (selectedMode) {
                        0 -> {
                            OutlinedTextField(
                                value = hashtags,
                                onValueChange = { hashtags = it },
                                label = { Text(strings.publishFieldHashtags) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            GradientActionButton(
                                text = strings.publishSubmitPost,
                                enabled = !isUploadingMedia && title.trim().length >= 2 && description.trim().length >= 2,
                                onClick = {
                                    onCreatePost(
                                        context,
                                        title,
                                        description,
                                        category,
                                        hashtags,
                                        attachmentDrafts.firstOrNull()
                                    ) {
                                        onDraftChange("", "", category)
                                        attachmentDrafts.clear()
                                        onNotifySnackbar(strings.successSaved)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_post_button")
                            )
                        }

                        1 -> {
                            // Vault Access Level & Institutions
                            Text(
                                text = strings.vaultAccessLevelLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    AccessLevel.PRIVATE to strings.vaultAccessPrivate,
                                    AccessLevel.INSTITUTIONAL to strings.vaultAccessInstitutional,
                                    AccessLevel.PUBLIC to strings.vaultAccessPublic
                                ).forEach { (lvl, lbl) ->
                                    FilterChip(
                                        selected = accessLevel == lvl,
                                        onClick = { accessLevel = lvl },
                                        label = { Text(lbl) }
                                    )
                                }
                            }

                            if (institutions.isNotEmpty() && accessLevel == AccessLevel.INSTITUTIONAL) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.vaultShareWithInstitutions,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    institutions.forEach { inst ->
                                        val checked = inst.id in selectedInstitutionIds
                                        FilterChip(
                                            selected = checked,
                                            onClick = {
                                                if (checked) selectedInstitutionIds.remove(inst.id)
                                                else selectedInstitutionIds.add(inst.id)
                                            },
                                            label = { Text(inst.name.take(28)) }
                                        )
                                    }
                                }
                            }

                            val coInventorCandidates = publicProfiles.filter { it.userId != currentUserId }
                            if (coInventorCandidates.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(extStrings.vaultCoInventorsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    coInventorCandidates.take(8).forEach { prof ->
                                        val picked = prof.userId in selectedCoInventorUids
                                        FilterChip(
                                            selected = picked,
                                            onClick = {
                                                if (picked) selectedCoInventorUids.remove(prof.userId)
                                                else selectedCoInventorUids.add(prof.userId)
                                            },
                                            label = { Text(prof.displayName.take(24)) }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(extStrings.vaultNdaRequiredLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Switch(checked = ndaRequired, onCheckedChange = { ndaRequired = it })
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AmberWarning.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = disclaimerAccepted,
                                        onCheckedChange = { disclaimerAccepted = it },
                                        modifier = Modifier.testTag("vault_disclaimer_checkbox")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.vaultDisclaimerText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            GradientActionButton(
                                text = strings.vaultSubmitButton,
                                enabled = !isUploadingMedia && disclaimerAccepted && title.trim().length >= 3 && description.trim().length >= 10,
                                leadingIcon = { Icon(Icons.Filled.Shield, contentDescription = null, tint = Color.White) },
                                onClick = {
                                    stopDraftPlayer()
                                    val chosenInsts = institutions.filter { it.id in selectedInstitutionIds }
                                    val chosenCoInventors = publicProfiles.filter { it.userId in selectedCoInventorUids }
                                    onCreateVaultProject(
                                        context,
                                        title,
                                        description,
                                        category,
                                        accessLevel,
                                        chosenInsts,
                                        chosenCoInventors,
                                        ndaRequired,
                                        attachmentDrafts.toList(),
                                        disclaimerAccepted
                                    ) { created ->
                                        onDraftChange("", "", category)
                                        attachmentDrafts.clear()
                                        selectedCoInventorUids.clear()
                                        ndaRequired = false
                                        disclaimerAccepted = false
                                        activeCertificate = created
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_vault_button")
                            )
                        }

                        else -> {
                            OutlinedTextField(
                                value = neededRoles,
                                onValueChange = { neededRoles = it },
                                label = { Text(strings.publishNeededRolesHint) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = neededSkills,
                                onValueChange = { neededSkills = it },
                                label = { Text(strings.publishNeededSkillsHint) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(strings.publishTargetAudience, style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("ALL", "STUDENTS", "RESEARCHERS", "DEVELOPERS", "INVESTORS", "INCUBATORS").forEach { aud ->
                                    FilterChip(
                                        selected = targetAudience == aud,
                                        onClick = { targetAudience = aud },
                                        label = { Text(aud) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            GradientActionButton(
                                text = strings.publishSubmitCollab,
                                enabled = title.trim().length >= 3 && description.trim().length >= 10,
                                onClick = {
                                    onCreateCollaboration(
                                        title,
                                        description,
                                        neededRoles,
                                        neededSkills,
                                        targetAudience
                                    ) {
                                        onDraftChange("", "", category)
                                        onNotifySnackbar(strings.successSaved)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_collab_button")
                            )
                        }
                    }
                }
            }

            if (selectedMode == 1) {
                item {
                    OutlinedButton(onClick = { showVerifyDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(extStrings.vaultVerifyButton)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.vaultMySubmissions,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (vaultProjects.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = strings.vaultEmptyTitle,
                            body = strings.vaultEmptyBody
                        )
                    }
                } else {
                    items(vaultProjects, key = { it.id }) { proj ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (biometricEnabled && BiometricHelper.isBiometricAvailable(context)) {
                                    BiometricHelper.authenticate(
                                        context = context,
                                        title = strings.biometricPromptTitle,
                                        subtitle = strings.biometricPromptSubtitle,
                                        negativeButtonText = strings.cancelText,
                                        onSuccess = { activeCertificate = proj },
                                        onError = { err -> onNotifySnackbar(err) }
                                    )
                                } else {
                                    activeCertificate = proj
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = proj.referenceCode,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(text = proj.accessLevel, color = ElectricBlue)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(proj.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${strings.vaultTimestampLabel}: ${HashUtils.formatTimestamp(proj.effectiveTimestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVerifyDialog) {
        VaultVerifyDialog(
            onVerify = onVerifyVault,
            onOpenCertificate = { proj ->
                showVerifyDialog = false
                activeCertificate = proj
            },
            onDismiss = { showVerifyDialog = false },
            strings = strings,
            extStrings = extStrings
        )
    }

    if (activeCertificate != null) {
        val currentCert = vaultProjects.firstOrNull { it.id == activeCertificate!!.id } ?: activeCertificate!!
        VaultCertificateSheet(
            project = currentCert,
            currentUserId = currentUserId,
            institutions = institutions,
            publicProfiles = publicProfiles,
            approvedViewersState = approvedViewersState,
            vaultVersionsState = vaultVersionsState,
            vaultAuditLogsState = vaultAuditLogsState,
            onLoadApprovedViewers = onSelectVaultForReviewers,
            onAddApprovedViewer = { viewerUid, viewerName, viewerRole, onDone ->
                onAddApprovedViewer(currentCert.id, viewerUid, viewerName, viewerRole) {
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onRemoveApprovedViewer = { viewerUid ->
                onRemoveApprovedViewer(currentCert.id, viewerUid) {
                    onNotifySnackbar(strings.successSaved)
                }
            },
            onCreateVersion = { newTitle, newDesc, notes, onDone ->
                onCreateVaultVersion(context, currentCert, newTitle, newDesc, notes, emptyList()) {
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onUpdateAccess = { newAccess, chosenInsts, onDone ->
                onUpdateVaultAccess(currentCert.id, newAccess, chosenInsts) {
                    activeCertificate = currentCert.copy(
                        accessLevel = newAccess.name,
                        sharedInstitutionIds = chosenInsts.map { it.id },
                        sharedInstitutionNames = chosenInsts.map { it.name }
                    )
                    onNotifySnackbar(strings.successSaved)
                    onDone()
                }
            },
            onDismiss = {
                onSelectVaultForReviewers(null)
                activeCertificate = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VaultCertificateSheet(
    project: VaultProject,
    currentUserId: String = "",
    institutions: List<Institution> = emptyList(),
    publicProfiles: List<PublicProfile> = emptyList(),
    approvedViewersState: UiState<List<ApprovedViewer>> = UiState.Success(emptyList()),
    vaultVersionsState: UiState<List<VaultVersion>> = UiState.Success(emptyList()),
    vaultAuditLogsState: UiState<List<VaultAuditLog>> = UiState.Success(emptyList()),
    onLoadApprovedViewers: ((String?) -> Unit)? = null,
    onAddApprovedViewer: ((viewerUid: String, viewerName: String, viewerRole: String, onDone: () -> Unit) -> Unit)? = null,
    onRemoveApprovedViewer: ((viewerUid: String) -> Unit)? = null,
    onCreateVersion: ((newTitle: String, newDescription: String, notes: String, onDone: () -> Unit) -> Unit)? = null,
    onUpdateAccess: ((accessLevel: AccessLevel, sharedInstitutions: List<Institution>, onDone: () -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val extStrings = remember(currentLanguage) { profileExtendedStringsFor(currentLanguage) }
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var copiedJustNow by remember(project.id) { mutableStateOf(false) }

    // Block screenshots & screen recording while viewing confidential Vault details
    ConfidentialScreenEffect(enabled = true)

    LaunchedEffect(project.id) {
        if (project.id.isNotBlank()) {
            onLoadApprovedViewers?.invoke(project.id)
        }
    }

    // Embedded MediaPlayer for Vault .m4a audio attachments
    var mediaPlayer by remember(project.id) { mutableStateOf<MediaPlayer?>(null) }
    var playingAttachmentIndex by remember(project.id) { mutableStateOf<Int?>(null) }

    fun stopVaultAudioPlayer() {
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        playingAttachmentIndex = null
    }

    DisposableEffect(project.id) {
        onDispose { stopVaultAudioPlayer() }
    }

    var editAccessLevel by remember(project.id, project.accessLevel) {
        mutableStateOf(AccessLevel.safeValueOf(project.accessLevel))
    }
    val editSharedIds = remember(project.id, project.sharedInstitutionIds) {
        mutableStateListOf<String>().apply { addAll(project.sharedInstitutionIds) }
    }
    var customReviewerUid by remember(project.id) { mutableStateOf("") }
    val resolvedHash = project.effectiveHash
    val resolvedTimestamp = project.effectiveTimestamp
    val approvedViewers = (approvedViewersState as? UiState.Success)?.data ?: emptyList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(26.dp), ambientColor = CyanAccent.copy(alpha = 0.35f))
                        .clip(RoundedCornerShape(26.dp))
                        .background(InnovaGradients.CertificateDark)
                        .border(1.2.dp, InnovaGradients.GlassBorderDark, RoundedCornerShape(26.dp))
                        .padding(22.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.vaultCertificateTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.brandName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CyanAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.vaultAntiLeakBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        )
                        Text(strings.vaultRefLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        Text(
                            text = project.referenceCode,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(project.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${strings.vaultTimestampLabel}: ${HashUtils.formatTimestamp(resolvedTimestamp)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(strings.vaultDigestLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.32f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = resolvedHash,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val copyPayload = "${project.referenceCode}\nSHA-256: $resolvedHash"
                                clipboardManager.setText(AnnotatedString(copyPayload))
                                copiedJustNow = true
                                Toast.makeText(context, strings.vaultCopiedToast, Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copy_vault_proof_button")
                        ) {
                            Icon(
                                imageVector = if (copiedJustNow) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = strings.vaultCopyReceiptButton,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (copiedJustNow) strings.vaultCopiedToast else strings.vaultCopyReceiptButton,
                                color = Color.White
                            )
                        }
                        if (project.sharedInstitutionNames.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${strings.vaultShareWithInstitutions}: ${project.sharedInstitutionNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }

                        // Attachments with per-file SHA-256 & built-in .m4a audio player
                        val maxItems = maxOf(project.attachmentUrls.size, project.attachmentNames.size)
                        if (maxItems > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (idx in 0 until maxItems) {
                                    val url = project.attachmentUrls.getOrNull(idx).orEmpty()
                                    val label = project.attachmentNames.getOrNull(idx) ?: strings.openAttachmentText
                                    val fileHash = project.attachmentHashes.getOrNull(idx).orEmpty()
                                    val audioAttachment = isAudioAttachment(label, url)
                                    val isPlayingThis = playingAttachmentIndex == idx

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (audioAttachment) {
                                                        Surface(
                                                            onClick = {
                                                                if (isPlayingThis) {
                                                                    stopVaultAudioPlayer()
                                                                } else {
                                                                    val localAudio = File(context.cacheDir, label).takeIf { it.exists() }
                                                                    val remoteAudio = url.takeIf { it.isNotBlank() }
                                                                    if (localAudio != null || remoteAudio != null) {
                                                                        stopVaultAudioPlayer()
                                                                        try {
                                                                            val player = MediaPlayer().apply {
                                                                                setAudioAttributes(
                                                                                    AudioAttributes.Builder()
                                                                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                                                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                                                                        .build()
                                                                                )
                                                                                setOnCompletionListener { stopVaultAudioPlayer() }
                                                                                setOnErrorListener { _, _, _ ->
                                                                                    stopVaultAudioPlayer()
                                                                                    Toast.makeText(context, strings.voiceLocalOnlyHint, Toast.LENGTH_SHORT).show()
                                                                                    true
                                                                                }
                                                                                if (localAudio != null) {
                                                                                    setDataSource(localAudio.absolutePath)
                                                                                    prepare()
                                                                                    start()
                                                                                } else {
                                                                                    setDataSource(remoteAudio)
                                                                                    setOnPreparedListener { it.start() }
                                                                                    prepareAsync()
                                                                                }
                                                                            }
                                                                            mediaPlayer = player
                                                                            playingAttachmentIndex = idx
                                                                        } catch (_: Exception) {
                                                                            stopVaultAudioPlayer()
                                                                            Toast.makeText(context, strings.voiceLocalOnlyHint, Toast.LENGTH_SHORT).show()
                                                                        }
                                                                    } else {
                                                                        Toast.makeText(context, strings.voiceLocalOnlyHint, Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = if (isPlayingThis) RoseError.copy(alpha = 0.85f) else CyanAccent.copy(alpha = 0.25f),
                                                            modifier = Modifier.testTag("vault_audio_play_$idx")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (isPlayingThis) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = if (isPlayingThis) strings.vaultStopAudioAttachment else strings.vaultPlayAudioAttachment,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = Color.White
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (url.isNotBlank()) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        IconButton(
                                                            onClick = {
                                                                try {
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                                } catch (_: ActivityNotFoundException) {
                                                                    Toast.makeText(context, strings.noBrowserError, Toast.LENGTH_SHORT).show()
                                                                }
                                                            },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.OpenInNew,
                                                                contentDescription = strings.openAttachmentText,
                                                                tint = CyanAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (fileHash.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "${strings.vaultFileHashLabel}: $fileHash",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CyanAccent.copy(alpha = 0.9f),
                                                    maxLines = 2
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

            if (onUpdateAccess != null && project.id.isNotBlank()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.vaultAccessLevelLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                AccessLevel.PRIVATE to strings.vaultAccessPrivate,
                                AccessLevel.INSTITUTIONAL to strings.vaultAccessInstitutional,
                                AccessLevel.PUBLIC to strings.vaultAccessPublic
                            ).forEach { (lvl, lbl) ->
                                FilterChip(
                                    selected = editAccessLevel == lvl,
                                    onClick = { editAccessLevel = lvl },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        if (institutions.isNotEmpty() && editAccessLevel == AccessLevel.INSTITUTIONAL) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.vaultShareWithInstitutions,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                institutions.forEach { inst ->
                                    val checked = inst.id in editSharedIds
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            if (checked) editSharedIds.remove(inst.id)
                                            else editSharedIds.add(inst.id)
                                        },
                                        label = { Text(inst.name.take(28)) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val chosen = if (editAccessLevel == AccessLevel.INSTITUTIONAL) {
                                    institutions.filter { it.id in editSharedIds }
                                } else emptyList()
                                onUpdateAccess(editAccessLevel, chosen) {}
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.vaultSaveAccessButton)
                        }
                    }
                }
            }

            // Authorized Reviewers (approved_viewers subcollection management)
            if (onAddApprovedViewer != null && onRemoveApprovedViewer != null && project.id.isNotBlank()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.vaultReviewersTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.vaultReviewersHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (approvedViewers.isEmpty()) {
                            Text(
                                text = strings.vaultReviewersEmpty,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                approvedViewers.forEach { viewer ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CyanAccent.copy(alpha = 0.1f),
                                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = viewer.viewerName.ifBlank { viewer.viewerUid },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${viewer.viewerRole.ifBlank { "REVIEWER" }} • ${viewer.viewerUid}",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            TextButton(
                                                onClick = { onRemoveApprovedViewer(viewer.viewerUid) },
                                                modifier = Modifier.testTag("revoke_viewer_${viewer.viewerUid}")
                                            ) {
                                                Text(strings.vaultRemoveReviewer, color = RoseError)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val candidateProfiles = publicProfiles.filter { prof ->
                            prof.userId != currentUserId &&
                                prof.userId != project.effectiveOwnerId &&
                                approvedViewers.none { it.viewerUid == prof.userId }
                        }
                        if (candidateProfiles.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                candidateProfiles.take(6).forEach { prof ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onAddApprovedViewer(prof.userId, prof.displayName, prof.profileType) {}
                                        },
                                        label = { Text("+ ${prof.displayName.take(22)}") }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customReviewerUid,
                                onValueChange = { customReviewerUid = it },
                                label = { Text(strings.vaultAddReviewerUidHint) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val cleanUid = customReviewerUid.trim()
                                    val matched = publicProfiles.firstOrNull { it.userId == cleanUid }
                                    onAddApprovedViewer(
                                        cleanUid,
                                        matched?.displayName ?: cleanUid,
                                        matched?.profileType ?: "REVIEWER"
                                    ) {
                                        customReviewerUid = ""
                                    }
                                },
                                enabled = customReviewerUid.trim().length >= 2,
                                modifier = Modifier.testTag("add_viewer_button")
                            ) {
                                Text(strings.vaultAddReviewerButton)
                            }
                        }
                    }
                }
            }

            item {
                VaultQrAndPdfCard(
                    context = context,
                    project = project,
                    strings = strings,
                    extStrings = extStrings,
                    onNotify = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                )
            }

            item {
                VaultVersionChainCard(
                    project = project,
                    currentUserId = currentUserId,
                    versionsState = vaultVersionsState,
                    onCreateVersion = onCreateVersion,
                    strings = strings,
                    extStrings = extStrings
                )
            }

            if (project.effectiveOwnerId == currentUserId && project.id.isNotBlank()) {
                item {
                    VaultAuditTrailCard(
                        auditLogsState = vaultAuditLogsState,
                        extStrings = extStrings
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarning.copy(alpha = 0.14f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(strings.vaultLegalNoticeTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(strings.vaultLegalNoticeBody, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                GradientActionButton(
                    text = strings.vaultExportReceipt,
                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White) },
                    onClick = {
                        val receipt = HashUtils.buildReceiptText(
                            project,
                            strings,
                            extStrings.certificateOwnerLabel,
                            extStrings.certificateAttachmentsLabel
                        )
                        HashUtils.shareText(context, "${project.referenceCode} Receipt", receipt)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_receipt_button")
                )
            }
        }
    }
}
