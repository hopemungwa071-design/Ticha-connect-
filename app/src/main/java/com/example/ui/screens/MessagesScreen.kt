package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CallSession
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.PublicProfile
import com.example.ui.components.BrandHeaderRow
import com.example.ui.components.ReportAndBlockDialog
import com.example.ui.components.TichaAvatar
import com.example.ui.components.VoiceNoteController
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.launchDialIntent
import com.example.ui.components.launchSmsIntent
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleGlow
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.HeartMagenta
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun MessagesScreen(
    currentUserId: String,
    conversations: List<Conversation>,
    activeConversation: Conversation?,
    activeMessages: List<ChatMessage>,
    callHistory: List<CallSession>,
    profiles: List<PublicProfile>,
    onOpenConversation: (Conversation?) -> Unit,
    onStartChatWith: (PublicProfile) -> Unit,
    onStartQuickContact: (name: String, phone: String) -> Unit,
    onSendMessage: (Conversation, String, String, Long) -> Unit,
    onStartCall: (calleeId: String, calleeName: String, calleePhone: String, callType: String) -> Unit,
    onReportUser: (String, String, String) -> Unit,
    onBlockUser: (String, String) -> Unit
) {
    val context = LocalContext.current
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showSmsDialog by remember { mutableStateOf(false) }
    var showDialerDialog by remember { mutableStateOf(false) }
    var reportPeer by remember { mutableStateOf<Conversation?>(null) }

    if (activeConversation != null) {
        BackHandler { onOpenConversation(null) }
        ChatDetailView(
            currentUserId = currentUserId,
            conversation = activeConversation,
            messages = activeMessages,
            onBack = { onOpenConversation(null) },
            onSendMessage = { text, type, duration ->
                onSendMessage(activeConversation, text, type, duration)
            },
            onVoiceCall = {
                val peerId = activeConversation.memberUids.firstOrNull { it != currentUserId } ?: ""
                onStartCall(peerId, activeConversation.peerName, activeConversation.peerPhone, "voice")
            },
            onVideoCall = {
                val peerId = activeConversation.memberUids.firstOrNull { it != currentUserId } ?: ""
                onStartCall(peerId, activeConversation.peerName, activeConversation.peerPhone, "video")
            },
            onSmsClick = {
                launchSmsIntent(
                    context,
                    activeConversation.peerPhone,
                    "Hey ${activeConversation.peerName}, let's connect on TICHA CONNECT!"
                )
            },
            onReportClick = { reportPeer = activeConversation }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
        ) {
            BrandHeaderRow(
                subtitle = "Messages • Voice • Video • SMS",
                actions = {
                    IconButton(
                        onClick = { showNewChatDialog = true },
                        modifier = Modifier.testTag("new_chat_button")
                    ) {
                        Icon(Icons.Rounded.AddComment, contentDescription = "New chat", tint = CyanPulse)
                    }
                }
            )

            // Quick Communication Action Grid: Voice Call | Video Call | SMS | New Chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CommQuickAction(
                    icon = Icons.Rounded.Call,
                    label = "Voice Call",
                    accent = EmeraldOnline,
                    modifier = Modifier.weight(1f).testTag("quick_voice_call_button"),
                    onClick = { showDialerDialog = true }
                )
                CommQuickAction(
                    icon = Icons.Rounded.Videocam,
                    label = "Video Call",
                    accent = ElectricPurpleGlow,
                    modifier = Modifier.weight(1f).testTag("quick_video_call_button"),
                    onClick = {
                        onStartCall("peer_room", "Ticha Video Room", "", "video")
                    }
                )
                CommQuickAction(
                    icon = Icons.Rounded.Sms,
                    label = "Send SMS",
                    accent = CyanPulse,
                    modifier = Modifier.weight(1f).testTag("quick_sms_button"),
                    onClick = { showSmsDialog = true }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (conversations.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddComment,
                                    contentDescription = null,
                                    tint = ElectricPurpleGlow,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Start your first conversation",
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Message friends privately, send voice notes, jump into voice or video calls, or send a direct SMS.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { showNewChatDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                                ) {
                                    Text("New Chat")
                                }
                            }
                        }
                    }
                } else {
                    items(conversations, key = { it.id }) { conv ->
                        Surface(
                            onClick = { onOpenConversation(conv) },
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TichaAvatar(
                                    avatarUrl = conv.peerAvatarUrl,
                                    displayName = conv.peerName,
                                    size = 48.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.peerName,
                                        style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (conv.lastMessageType == "voice") {
                                            Icon(Icons.Rounded.Mic, null, tint = CyanPulse, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = conv.lastMessage,
                                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = formatRelativeTime(conv.updatedAt),
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                )
                            }
                        }
                    }
                }

                // Recent Voice & Video Calls Section
                if (callHistory.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Recent Calls",
                            style = MaterialTheme.typography.titleSmall.copy(color = TextSecondary)
                        )
                    }
                    items(callHistory.take(6), key = { it.id }) { call ->
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (call.callType == "video") Icons.Rounded.Videocam else Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = if (call.callType == "video") ElectricPurpleGlow else EmeraldOnline,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (call.callerId == currentUserId) call.calleeName else call.callerName,
                                        style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary)
                                    )
                                    Text(
                                        text = "${call.callType.replaceFirstChar { it.uppercase() }} call • ${call.status} • ${call.durationSec}s",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val peerId = call.memberUids.firstOrNull { it != currentUserId } ?: ""
                                        val peerName = if (call.callerId == currentUserId) call.calleeName else call.callerName
                                        onStartCall(peerId, peerName, call.calleePhone, call.callType)
                                    }
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call again", tint = CyanPulse)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        NewChatDialog(
            peers = profiles.filter { it.userId != currentUserId },
            onDismiss = { showNewChatDialog = false },
            onSelectPeer = {
                showNewChatDialog = false
                onStartChatWith(it)
            },
            onCreateQuickContact = { name, phone ->
                showNewChatDialog = false
                onStartQuickContact(name, phone)
            }
        )
    }

    if (showSmsDialog) {
        QuickSmsDialog(
            onDismiss = { showSmsDialog = false },
            onSendSms = { phone, body ->
                showSmsDialog = false
                launchSmsIntent(context, phone, body)
            }
        )
    }

    if (showDialerDialog) {
        QuickCallDialog(
            onDismiss = { showDialerDialog = false },
            onInAppCall = { name, phone, type ->
                showDialerDialog = false
                onStartCall("peer_line", name.ifBlank { phone.ifBlank { "Contact" } }, phone, type)
            },
            onPhoneDialer = { phone ->
                showDialerDialog = false
                launchDialIntent(context, phone)
            }
        )
    }

    reportPeer?.let { conv ->
        val peerId = conv.memberUids.firstOrNull { it != currentUserId } ?: ""
        ReportAndBlockDialog(
            targetName = conv.peerName,
            targetType = "user",
            onDismiss = { reportPeer = null },
            onSubmitReport = { reason, details -> onReportUser(peerId, reason, details) },
            onBlockUser = { onBlockUser(peerId, conv.peerName) }
        )
    }
}

@Composable
private fun ChatDetailView(
    currentUserId: String,
    conversation: Conversation,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (text: String, type: String, durationSec: Long) -> Unit,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit,
    onSmsClick: () -> Unit,
    onReportClick: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableLongStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    val voiceController = remember(context) { VoiceNoteController(context) }

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSec = 0L
            while (isRecording) {
                delay(1000L)
                recordingSec += 1L
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val started = voiceController.startRecording()
            isRecording = true
            if (!started) {
                // Gracefully stay in timed note mode if emulator mic is absent
                recordingSec = 0L
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Chat Header with Voice Call, Video Call, SMS & Report actions
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                }
                TichaAvatar(
                    avatarUrl = conversation.peerAvatarUrl,
                    displayName = conversation.peerName,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conversation.peerName,
                        style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (conversation.peerPhone.isNotBlank()) conversation.peerPhone else "Active on Ticha Connect",
                        style = MaterialTheme.typography.labelSmall.copy(color = EmeraldOnline)
                    )
                }
                IconButton(onClick = onVoiceCall, modifier = Modifier.testTag("chat_voice_call_button")) {
                    Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.cd_voice_call), tint = EmeraldOnline)
                }
                IconButton(onClick = onVideoCall, modifier = Modifier.testTag("chat_video_call_button")) {
                    Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.cd_video_call), tint = ElectricPurpleGlow)
                }
                IconButton(onClick = onSmsClick, modifier = Modifier.testTag("chat_sms_button")) {
                    Icon(Icons.Rounded.Sms, contentDescription = stringResource(R.string.cd_send_sms), tint = CyanPulse)
                }
                IconButton(onClick = onReportClick) {
                    Icon(Icons.Rounded.Flag, contentDescription = "Report user", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Messages List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    val bubbleShape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isMine) 18.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 18.dp
                    )
                    Box(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clip(bubbleShape)
                            .background(
                                if (isMine) Brush.horizontalGradient(listOf(ElectricPurple, CobaltBlue))
                                else Brush.horizontalGradient(listOf(ObsidianSurfaceElevated, ObsidianSurfaceElevated))
                            )
                            .clickable(enabled = msg.messageType == "voice") {
                                if (playingMessageId == msg.id) {
                                    voiceController.stopPlayback()
                                    playingMessageId = null
                                } else {
                                    playingMessageId = msg.id
                                    voiceController.playVoiceNote(msg.text) {
                                        playingMessageId = null
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (msg.messageType == "voice") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (playingMessageId == msg.id) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play voice note",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(Icons.Rounded.GraphicEq, null, tint = CyanPulse, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Voice • ${msg.mediaDurationSec}s",
                                    style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary)
                                )
                            }
                        } else {
                            Column {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatRelativeTime(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = TextPrimary.copy(alpha = 0.65f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Composer Row (Text + Voice Note Recording)
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecording) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(HeartMagenta.copy(alpha = 0.2f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = HeartMagenta)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recording voice note... ${recordingSec}s",
                            style = MaterialTheme.typography.labelLarge.copy(color = HeartMagenta)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val (path, dur) = voiceController.stopRecording()
                            isRecording = false
                            val finalDuration = maxOf(dur, recordingSec, 1L)
                            onSendMessage(path ?: "voice_note_${System.currentTimeMillis()}", "voice", finalDuration)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HeartMagenta)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop and send voice message", tint = TextPrimary)
                    }
                } else {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(1000) },
                        placeholder = { Text("Type a message...", color = TextSecondary) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricPurple,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (draft.isBlank()) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceController.startRecording()
                                    isRecording = true
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianSurfaceElevated)
                                .testTag("chat_record_voice_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.cd_record_voice), tint = CyanPulse)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                onSendMessage(draft, "text", 0L)
                                draft = ""
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricPurple, CobaltBlue)))
                                .testTag("chat_send_message_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.cd_send_message), tint = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CallOverlayScreen(
    call: CallSession,
    onUpdateStatus: (status: String, durationSec: Long) -> Unit
) {
    val context = LocalContext.current
    var muted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(true) }
    var videoEnabled by remember { mutableStateOf(call.callType == "video") }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var isConnected by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        videoEnabled = granted
    }

    LaunchedEffect(call.id) {
        if (call.callType == "video") {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
        delay(2200L)
        isConnected = true
        onUpdateStatus("connected", 0L)
        while (true) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    val pulse = rememberInfiniteTransition(label = "call_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "ring_scale"
    )

    val displayTimer = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF170B33), ObsidianBlack, Color(0xFF0A1633))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = ObsidianSurfaceElevated.copy(alpha = 0.7f),
                    shape = CircleShape
                ) {
                    Text(
                        text = if (call.callType == "video") "VIDEO CALL • SIGNALING LIVE" else "VOICE CALL • SIGNALING LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(color = CyanPulse, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = call.calleeName,
                    style = MaterialTheme.typography.displaySmall.copy(color = TextPrimary)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isConnected) "Connected • $displayTimer" else "Ringing...",
                    style = MaterialTheme.typography.titleMedium.copy(color = if (isConnected) EmeraldOnline else CyanPulse)
                )
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(ElectricPurpleGlow.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .border(3.dp, Brush.linearGradient(listOf(ElectricPurpleGlow, CyanPulse)), CircleShape)
                        .background(ObsidianSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (videoEnabled) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Videocam, null, tint = CyanPulse, modifier = Modifier.size(44.dp))
                            Text("HD Video", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                        }
                    } else {
                        Icon(Icons.Rounded.Phone, null, tint = ElectricPurpleGlow, modifier = Modifier.size(48.dp))
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    CallControlBtn(
                        icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        label = if (muted) "Muted" else "Mute",
                        active = muted,
                        onClick = { muted = !muted }
                    )
                    CallControlBtn(
                        icon = Icons.Rounded.VolumeUp,
                        label = if (speakerOn) "Speaker" else "Earpiece",
                        active = speakerOn,
                        onClick = { speakerOn = !speakerOn }
                    )
                    if (call.callType == "video") {
                        CallControlBtn(
                            icon = if (videoEnabled) Icons.Rounded.Cameraswitch else Icons.Rounded.VideocamOff,
                            label = if (videoEnabled) "Camera" else "Cam Off",
                            active = videoEnabled,
                            onClick = { videoEnabled = !videoEnabled }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(HeartMagenta)
                        .clickable { onUpdateStatus("ended", elapsedSec) }
                        .testTag("end_call_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "End call",
                        tint = TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CallControlBtn(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) ElectricPurple else ObsidianSurfaceElevated)
        ) {
            Icon(icon, contentDescription = label, tint = TextPrimary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
    }
}

@Composable
private fun CommQuickAction(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary), maxLines = 1)
        }
    }
}

@Composable
private fun NewChatDialog(
    peers: List<PublicProfile>,
    onDismiss: () -> Unit,
    onSelectPeer: (PublicProfile) -> Unit,
    onCreateQuickContact: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = { Text("New Conversation", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (peers.isNotEmpty()) {
                    Text("Ticha Connect Creators", style = MaterialTheme.typography.labelMedium.copy(color = CyanPulse))
                    peers.take(4).forEach { peer ->
                        Surface(
                            onClick = { onSelectPeer(peer) },
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TichaAvatar(peer.avatarUrl, peer.displayName, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(peer.displayName, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                                    Text("@${peer.handle}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                Text("Or add a contact by name & phone", style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Contact name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(24) },
                    label = { Text("Phone number (optional for SMS/Calls)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreateQuickContact(name, phone) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Start Chat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun QuickSmsDialog(
    onDismiss: () -> Unit,
    onSendSms: (phone: String, body: String) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("Hey! Connect with me on TICHA CONNECT.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = { Text("Send Direct SMS", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(24) },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(300) },
                    label = { Text("Message") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendSms(phone, body) },
                colors = ButtonDefaults.buttonColors(containerColor = CobaltBlue)
            ) {
                Text("Open SMS App")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun QuickCallDialog(
    onDismiss: () -> Unit,
    onInAppCall: (name: String, phone: String, type: String) -> Unit,
    onPhoneDialer: (phone: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = { Text("Start Voice or Video Call", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Contact name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(24) },
                    label = { Text("Phone number (for carrier dialer)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onInAppCall(name, phone, "voice") },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Voice", color = ObsidianBlack, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onInAppCall(name, phone, "video") },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Video")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPhoneDialer(phone) },
                enabled = phone.isNotBlank()
            ) {
                Text("Dial Phone", color = CyanPulse)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
