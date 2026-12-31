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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.profileExtendedStringsFor
import com.example.core.storage.FirebaseStorageHelper
import com.example.data.model.AttachmentType
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.theme.AvatarBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.ErrorStateBanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientActionButton
import com.example.ui.theme.LoadingStatePanel
import com.example.ui.theme.RoseError
import com.example.ui.theme.StatusPill
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MessagesScreen(
    currentUserId: String,
    isUploadingMedia: Boolean = false,
    blockedUids: Set<String> = emptySet(),
    messagesLimit: Long = 40L,
    conversationsState: UiState<List<Conversation>>,
    selectedConversationId: String?,
    messagesState: UiState<List<ChatMessage>>,
    callSessionsState: UiState<List<CallSession>> = UiState.Success(emptyList()),
    publicProfilesState: UiState<List<PublicProfile>>,
    onLoadMoreMessages: () -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    onSelectConversation: (String?) -> Unit,
    onCreateConversation: (title: String, type: String, memberUids: List<String>, memberNames: List<String>, onCreated: (String) -> Unit) -> Unit,
    onSendMessage: (
        context: Context,
        conversation: Conversation,
        text: String,
        type: AttachmentType,
        attachmentLabel: String?,
        attachmentUri: Uri?,
        audioFile: File?,
        onSent: () -> Unit
    ) -> Unit,
    onMarkMessageRead: (conversationId: String, message: ChatMessage) -> Unit,
    onStartCall: (conversation: Conversation, callType: CallType, onStarted: (CallSession) -> Unit) -> Unit = { _, _, _ -> },
    onUpdateCallStatus: (conversationId: String, callId: String, status: CallStatus) -> Unit = { _, _, _ -> },
    onNotifySnackbar: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val extStrings = remember(currentLanguage) { profileExtendedStringsFor(currentLanguage) }
    val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val activeConversation = conversations.firstOrNull { it.id == selectedConversationId }

    val publicProfiles = (publicProfilesState as? UiState.Success)?.data ?: emptyList()

    var showNewChatSheet by remember { mutableStateOf(false) }

    if (activeConversation != null) {
        BackHandler { onSelectConversation(null) }
        val activeDisplayTitle = resolveConversationDisplayTitle(
            conversation = activeConversation,
            currentUserId = currentUserId,
            publicProfiles = publicProfiles
        )
        val partnerUid = if (activeConversation.type == "PRIVATE") {
            activeConversation.memberUids.firstOrNull { it != currentUserId }
        } else null
        val partnerProfile = partnerUid?.let { uid -> publicProfiles.firstOrNull { it.userId == uid } }
        val isPartnerBlocked = partnerUid != null && partnerUid in blockedUids
        val isPartnerOnline = partnerProfile?.showOnlineStatus == true &&
            partnerProfile.lastActiveAt != null &&
            (System.currentTimeMillis() - partnerProfile.lastActiveAt.toDate().time) < 5 * 60 * 1000L

        ChatThreadView(
            currentUserId = currentUserId,
            isUploadingMedia = isUploadingMedia,
            messagesLimit = messagesLimit,
            conversation = activeConversation,
            displayTitle = activeDisplayTitle,
            partnerUid = partnerUid,
            isPartnerOnline = isPartnerOnline,
            isPartnerBlocked = isPartnerBlocked,
            onlineNowText = extStrings.onlineNowBadge,
            loadMoreText = extStrings.loadMoreButton,
            blockedNotice = extStrings.blockedConversationNotice,
            messagesState = messagesState,
            callSessionsState = callSessionsState,
            onBack = { onSelectConversation(null) },
            onLoadMoreMessages = onLoadMoreMessages,
            onOpenProfile = onOpenProfile,
            onSendMessage = onSendMessage,
            onMarkMessageRead = onMarkMessageRead,
            onStartCall = onStartCall,
            onUpdateCallStatus = onUpdateCallStatus,
            onNotifySnackbar = onNotifySnackbar
        )
    } else {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.messagesTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(text = strings.messagesOnline, color = EmeraldSuccess)
                        }
                        FloatingActionButton(
                            onClick = { showNewChatSheet = true },
                            containerColor = ElectricBlue,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("new_chat_fab")
                        ) {
                            Icon(Icons.Filled.AddComment, contentDescription = strings.messagesNewChat)
                        }
                    }
                }

                when (conversationsState) {
                    is UiState.Loading -> item { LoadingStatePanel() }
                    is UiState.Error -> item { ErrorStateBanner(conversationsState.message) }
                    is UiState.Success -> {
                        if (conversationsState.data.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    title = strings.messagesEmptyTitle,
                                    body = strings.messagesEmptyBody,
                                    actionText = strings.messagesNewChat,
                                    onAction = { showNewChatSheet = true }
                                )
                            }
                        } else {
                            items(conversationsState.data, key = { it.id }) { conv ->
                                val displayTitle = resolveConversationDisplayTitle(
                                    conversation = conv,
                                    currentUserId = currentUserId,
                                    publicProfiles = publicProfiles
                                )
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSelectConversation(conv.id) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (conv.type == "GROUP") {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(CyanAccent.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.Group, contentDescription = null, tint = CyanAccent)
                                            }
                                        } else {
                                            AvatarBadge(initials = displayTitle)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                StatusPill(
                                                    text = if (conv.type == "GROUP") strings.messagesGroupType else strings.messagesPrivateType,
                                                    color = ElectricBlue
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = conv.lastMessage.ifBlank { strings.messagesOnline },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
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

    if (showNewChatSheet) {
        val profiles = ((publicProfilesState as? UiState.Success)?.data ?: emptyList())
            .filter { it.userId != currentUserId && it.userId !in blockedUids }
        var chatType by remember { mutableStateOf("PRIVATE") }
        var chatTitle by remember { mutableStateOf("") }
        val selectedUids = remember { mutableStateListOf<String>() }

        ModalBottomSheet(
            onDismissRequest = { showNewChatSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(strings.messagesNewChat, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = chatType == "PRIVATE",
                        onClick = { chatType = "PRIVATE" },
                        label = { Text(strings.messagesPrivateType) }
                    )
                    FilterChip(
                        selected = chatType == "GROUP",
                        onClick = { chatType = "GROUP" },
                        label = { Text(strings.messagesGroupType) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                TextField(
                    value = chatTitle,
                    onValueChange = { chatTitle = it },
                    label = { Text(strings.messagesChatTitleHint) },
                    singleLine = true,
                    colors = com.example.ui.theme.innovaFloatingFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (profiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.messagesRecipientLabel, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profiles.take(10).forEach { p ->
                            val chosen = p.userId in selectedUids
                            FilterChip(
                                selected = chosen,
                                onClick = {
                                    if (chosen) selectedUids.remove(p.userId)
                                    else {
                                        if (chatType == "PRIVATE") selectedUids.clear()
                                        selectedUids.add(p.userId)
                                        if (chatTitle.isBlank()) chatTitle = p.displayName
                                    }
                                },
                                label = { Text(p.displayName) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                GradientActionButton(
                    text = strings.messagesNewChat,
                    enabled = chatTitle.trim().isNotEmpty(),
                    onClick = {
                        val names = profiles.filter { it.userId in selectedUids }.map { it.displayName }
                        onCreateConversation(
                            chatTitle.ifBlank { "Innovation Room" },
                            chatType,
                            selectedUids.toList(),
                            names
                        ) {
                            showNewChatSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun resolveConversationDisplayTitle(
    conversation: Conversation,
    currentUserId: String,
    publicProfiles: List<PublicProfile>
): String {
    if (conversation.type != "PRIVATE") return conversation.title
    val otherUid = conversation.memberUids.firstOrNull { it != currentUserId } ?: return conversation.title
    publicProfiles.firstOrNull { it.userId == otherUid }?.displayName
        ?.takeIf { it.isNotBlank() }
        ?.let { return it }
    val otherIdx = conversation.memberUids.indexOf(otherUid)
    if (otherIdx in conversation.memberNames.indices) {
        conversation.memberNames[otherIdx].takeIf { it.isNotBlank() }?.let { return it }
    }
    return conversation.title
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatThreadView(
    currentUserId: String,
    isUploadingMedia: Boolean,
    messagesLimit: Long,
    conversation: Conversation,
    displayTitle: String,
    partnerUid: String?,
    isPartnerOnline: Boolean,
    isPartnerBlocked: Boolean,
    onlineNowText: String,
    loadMoreText: String,
    blockedNotice: String,
    messagesState: UiState<List<ChatMessage>>,
    callSessionsState: UiState<List<CallSession>>,
    onBack: () -> Unit,
    onLoadMoreMessages: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onSendMessage: (
        context: Context,
        conversation: Conversation,
        text: String,
        type: AttachmentType,
        attachmentLabel: String?,
        attachmentUri: Uri?,
        audioFile: File?,
        onSent: () -> Unit
    ) -> Unit,
    onMarkMessageRead: (conversationId: String, message: ChatMessage) -> Unit,
    onStartCall: (conversation: Conversation, callType: CallType, onStarted: (CallSession) -> Unit) -> Unit,
    onUpdateCallStatus: (conversationId: String, callId: String, status: CallStatus) -> Unit,
    onNotifySnackbar: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var messageText by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentAudioFile by remember { mutableStateOf<File?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    fun stopAndReleaseRecorder() {
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
        isRecording = false
    }

    fun stopAndReleasePlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        playingMessageId = null
    }

    DisposableEffect(Unit) {
        onDispose {
            stopAndReleaseRecorder()
            stopAndReleasePlayer()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000)
                recordingSeconds += 1
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val fileName = FirebaseStorageHelper.queryDisplayName(context, uri, "chat_image.jpg")
            onSendMessage(
                context,
                conversation,
                strings.attachImageLabel,
                AttachmentType.IMAGE,
                fileName,
                uri,
                null
            ) {}
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = FirebaseStorageHelper.queryDisplayName(context, uri, "document.pdf")
            onSendMessage(
                context,
                conversation,
                strings.attachDocLabel,
                AttachmentType.DOCUMENT,
                fileName,
                uri,
                null
            ) {}
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
                currentAudioFile = outFile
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
                mediaRecorder = recorder
                isRecording = true
            } catch (e: Exception) {
                onNotifySnackbar(e.localizedMessage ?: strings.permissionMicDenied)
            }
        } else {
            onNotifySnackbar(strings.permissionMicDenied)
        }
    }

    var pendingCallType by remember { mutableStateOf<CallType?>(null) }
    var activeCallSheetSession by remember { mutableStateOf<CallSession?>(null) }

    val callSessions = (callSessionsState as? UiState.Success)?.data ?: emptyList()
    val liveCall = callSessions.firstOrNull {
        it.status == CallStatus.RINGING.name || it.status == CallStatus.ACTIVE.name
    }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        val callType = pendingCallType ?: CallType.AUDIO
        pendingCallType = null
        val micGranted = resultMap[Manifest.permission.RECORD_AUDIO] == true
        val camGranted = callType == CallType.AUDIO || resultMap[Manifest.permission.CAMERA] == true
        if (micGranted && camGranted) {
            onStartCall(conversation, callType) { session ->
                activeCallSheetSession = session
            }
        } else {
            onNotifySnackbar(strings.permissionCallDenied)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Chat Header
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backText)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (partnerUid != null) Modifier.clickable { onOpenProfile(partnerUid) } else Modifier)
                ) {
                    AvatarBadge(initials = displayTitle, size = 38.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(displayTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (isPartnerOnline) {
                            Text(onlineNowText, style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                        } else if (isPartnerBlocked) {
                            Text(blockedNotice, style = MaterialTheme.typography.labelSmall, color = RoseError)
                        } else {
                            Text(strings.messagesOnline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                IconButton(
                    onClick = {
                        pendingCallType = CallType.AUDIO
                        callPermissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                    },
                    modifier = Modifier.testTag("chat_audio_call_button")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = strings.callAudioButton, tint = CyanAccent)
                }
                IconButton(
                    onClick = {
                        pendingCallType = CallType.VIDEO
                        callPermissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
                    },
                    modifier = Modifier.testTag("chat_video_call_button")
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = strings.callVideoButton, tint = ElectricBlue)
                }
            }
        }

        if (liveCall != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                onClick = { activeCallSheetSession = liveCall },
                shape = RoundedCornerShape(16.dp),
                color = EmeraldSuccess.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (liveCall.callType == CallType.VIDEO.name) Icons.Filled.Videocam else Icons.Filled.Call,
                            contentDescription = null,
                            tint = EmeraldSuccess
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (liveCall.status == CallStatus.ACTIVE.name) strings.callActiveLabel else strings.callRingingLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${liveCall.initiatorName} • ${liveCall.provider}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onUpdateCallStatus(conversation.id, liveCall.id, CallStatus.ENDED)
                        }
                    ) {
                        Icon(Icons.Filled.CallEnd, contentDescription = strings.callEndButton, tint = RoseError)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Messages list
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> LoadingStatePanel()
                is UiState.Error -> ErrorStateBanner(messagesState.message)
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (messagesState.data.size >= messagesLimit) {
                            item {
                                OutlinedButton(onClick = onLoadMoreMessages, modifier = Modifier.fillMaxWidth()) {
                                    Text(loadMoreText)
                                }
                            }
                        }
                        items(messagesState.data, key = { it.id }) { msg ->
                            LaunchedEffect(msg.id) {
                                if (currentUserId !in msg.readByUids) {
                                    onMarkMessageRead(conversation.id, msg)
                                }
                            }
                            val mine = msg.senderId == currentUserId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (mine) 18.dp else 6.dp,
                                        bottomEnd = if (mine) 6.dp else 18.dp
                                    ),
                                    color = if (mine) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                                    shadowElevation = if (mine) 4.dp else 1.dp,
                                    modifier = Modifier.widthIn(max = 296.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        if (!mine) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CyanAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (msg.attachmentLabel.isNotBlank() || msg.attachmentUrl.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            when (msg.attachmentType) {
                                                AttachmentType.VOICE.name -> {
                                                    val isPlayingThis = playingMessageId == msg.id
                                                    Surface(
                                                        onClick = {
                                                            if (isPlayingThis) {
                                                                stopAndReleasePlayer()
                                                            } else {
                                                                val localAudioFile = msg.attachmentLabel.takeIf { it.isNotBlank() }
                                                                    ?.let { File(context.cacheDir, it) }
                                                                    ?.takeIf { it.exists() }
                                                                val remoteUrl = msg.attachmentUrl.takeIf { it.isNotBlank() }

                                                                if (localAudioFile != null || remoteUrl != null) {
                                                                    stopAndReleasePlayer()
                                                                    try {
                                                                        val player = MediaPlayer().apply {
                                                                            setAudioAttributes(
                                                                                AudioAttributes.Builder()
                                                                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                                                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                                                                    .build()
                                                                            )
                                                                            setOnCompletionListener { stopAndReleasePlayer() }
                                                                            setOnErrorListener { _, _, _ ->
                                                                                stopAndReleasePlayer()
                                                                                onNotifySnackbar(strings.voiceLocalOnlyHint)
                                                                                true
                                                                            }
                                                                            if (localAudioFile != null) {
                                                                                setDataSource(localAudioFile.absolutePath)
                                                                                prepare()
                                                                                start()
                                                                            } else {
                                                                                setDataSource(remoteUrl)
                                                                                setOnPreparedListener { it.start() }
                                                                                prepareAsync()
                                                                            }
                                                                        }
                                                                        mediaPlayer = player
                                                                        playingMessageId = msg.id
                                                                    } catch (_: Exception) {
                                                                        stopAndReleasePlayer()
                                                                        onNotifySnackbar(strings.voiceLocalOnlyHint)
                                                                    }
                                                                } else {
                                                                    onNotifySnackbar(strings.voiceLocalOnlyHint)
                                                                }
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (mine) Color.White.copy(alpha = 0.18f) else ElectricBlue.copy(alpha = 0.12f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isPlayingThis) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                                contentDescription = if (isPlayingThis) strings.voiceStopPlay else strings.voicePlayLocal,
                                                                tint = if (mine) Color.White else CyanAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = when {
                                                                    isPlayingThis -> strings.voiceStopPlay
                                                                    msg.attachmentUrl.isNotBlank() -> strings.voiceStreamingText
                                                                    else -> "${strings.voicePlayLocal} • ${msg.attachmentLabel}"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (mine) Color.White else MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }

                                                AttachmentType.IMAGE.name -> {
                                                    if (msg.attachmentUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = msg.attachmentUrl,
                                                            contentDescription = msg.attachmentLabel.ifBlank { strings.attachImageLabel },
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 100.dp, max = 180.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .clickable {
                                                                    try {
                                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(msg.attachmentUrl)))
                                                                    } catch (_: ActivityNotFoundException) {
                                                                    }
                                                                }
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "📷 ${msg.attachmentLabel}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (mine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }

                                                else -> {
                                                    Surface(
                                                        onClick = {
                                                            if (msg.attachmentUrl.isNotBlank()) {
                                                                try {
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(msg.attachmentUrl)))
                                                                } catch (_: ActivityNotFoundException) {
                                                                    onNotifySnackbar(strings.noBrowserError)
                                                                }
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (mine) Color.White.copy(alpha = 0.16f) else ElectricBlue.copy(alpha = 0.10f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (msg.attachmentUrl.isNotBlank()) Icons.Filled.OpenInNew else Icons.Filled.AttachFile,
                                                                contentDescription = null,
                                                                tint = if (mine) Color.White else CyanAccent,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = msg.attachmentLabel.ifBlank { strings.openAttachmentText },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (mine) Color.White else MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (mine) {
                                            Row(
                                                modifier = Modifier.align(Alignment.End),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DoneAll,
                                                    contentDescription = strings.messagesReadReceipt,
                                                    tint = if (msg.readByUids.size > 1) CyanAccent else Color.White.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(14.dp)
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

        if (isUploadingMedia) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            )
        }

        if (isRecording) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoseError.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.messagesRecordingActive} (${recordingSeconds}s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoseError
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            val sec = recordingSeconds
                            val file = currentAudioFile
                            val label = file?.name ?: "voice_note.m4a"
                            stopAndReleaseRecorder()
                            onSendMessage(
                                context,
                                conversation,
                                "🎙 ${strings.messagesVoiceNote} (0:${sec.toString().padStart(2, '0')})",
                                AttachmentType.VOICE,
                                label,
                                null,
                                file
                            ) {}
                        }
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = strings.messagesRecordingStop, tint = RoseError)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.messagesRecordingStop, style = MaterialTheme.typography.labelMedium, color = RoseError)
                    }
                }
            }
        }

        // Composer row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                enabled = !isUploadingMedia,
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) {
                Icon(Icons.Filled.Image, contentDescription = strings.publishAttachImage)
            }
            IconButton(
                enabled = !isUploadingMedia,
                onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) }
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = strings.publishAttachDocument)
            }
            IconButton(
                enabled = !isUploadingMedia,
                onClick = {
                    if (isRecording) {
                        val sec = recordingSeconds
                        val file = currentAudioFile
                        val label = file?.name ?: "voice_note.m4a"
                        stopAndReleaseRecorder()
                        onSendMessage(
                            context,
                            conversation,
                            "🎙 ${strings.messagesVoiceNote} (0:${sec.toString().padStart(2, '0')})",
                            AttachmentType.VOICE,
                            label,
                            null,
                            file
                        ) {}
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = strings.messagesVoiceNote,
                    tint = if (isRecording) RoseError else MaterialTheme.colorScheme.onSurface
                )
            }
            TextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text(strings.messagesInputHint) },
                singleLine = true,
                colors = com.example.ui.theme.innovaFloatingFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            IconButton(
                enabled = !isUploadingMedia,
                onClick = {
                    if (messageText.isNotBlank()) {
                        onSendMessage(context, conversation, messageText, AttachmentType.TEXT, null, null, null) {
                            messageText = ""
                        }
                    }
                },
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.messagesSend, tint = ElectricBlue)
            }
        }
    }

    val sheetSession = activeCallSheetSession?.let { active ->
        callSessions.firstOrNull { it.id == active.id } ?: active
    }
    if (sheetSession != null && sheetSession.status != CallStatus.ENDED.name) {
        ModalBottomSheet(
            onDismissRequest = { activeCallSheetSession = null },
            containerColor = MaterialTheme.colorScheme.surface,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (sheetSession.callType == CallType.VIDEO.name) Icons.Filled.Videocam else Icons.Filled.Call,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (sheetSession.callType == CallType.VIDEO.name) strings.callVideoButton else strings.callAudioButton,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.callJitsiSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = sheetSession.status,
                        color = if (sheetSession.status == CallStatus.ACTIVE.name) EmeraldSuccess else CyanAccent
                    )
                }

                Text(
                    text = "${conversation.title} • ${sheetSession.roomSlug}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent
                )

                Button(
                    onClick = {
                        onUpdateCallStatus(conversation.id, sheetSession.id, CallStatus.ACTIVE)
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sheetSession.roomUrl)))
                        } catch (_: ActivityNotFoundException) {
                            onNotifySnackbar(strings.noBrowserError)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("join_live_call_button")
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.callJoinRoomButton, color = Color.White, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = {
                        onUpdateCallStatus(conversation.id, sheetSession.id, CallStatus.ENDED)
                        activeCallSheetSession = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("end_live_call_button")
                ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = null, tint = RoseError)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.callEndButton, color = RoseError, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
