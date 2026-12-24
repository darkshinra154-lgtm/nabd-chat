package com.example.ui.chats

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.LocalNabdhStrings
import com.example.core.UiState
import com.example.data.model.Conversation
import com.example.data.model.Message
import com.example.data.model.Poll
import com.example.data.model.PollVote
import com.example.data.repository.AI_MENTION_ID
import com.example.ui.components.MessageTicks
import com.example.ui.components.NabdhAvatar
import com.example.ui.components.QrCodeMatrix
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.AiCyan
import com.example.ui.theme.LocalNabdhColors
import com.example.ui.viewmodel.NabdhViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    conversation: Conversation,
    viewModel: NabdhViewModel,
    onBack: () -> Unit,
    onStartCall: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val strings = LocalNabdhStrings.current
    val ext = LocalNabdhColors.current
    val context = LocalContext.current
    val uid = viewModel.currentUserId

    val messages by viewModel.observeMessages(conversation.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val pollsState by viewModel.pollsState.collectAsStateWithLifecycle()
    val aiTypingConvId by viewModel.groupAiTypingConvId.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<Message?>(null) }
    var editingMessage by remember { mutableStateOf<Message?>(null) }
    var selectedMessage by remember { mutableStateOf<Message?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showGroupInfo by remember { mutableStateOf(false) }
    var explicitMentions = remember { mutableStateListOf<String>() }
    var voiceRecording by remember { mutableStateOf(false) }
    var recordingStartMs by remember { mutableLongStateOf(0L) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }

    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.sendChatMessage(
                conversation = conversation,
                text = if (strings.isRtl) "صورة مرفقة" else "Shared photo",
                existingMessages = messages,
                messageType = "IMAGE",
                mediaLabel = uri.lastPathSegment ?: "image.jpg"
            )
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
                val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                rec.setAudioSource(MediaRecorder.AudioSource.MIC)
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                rec.setOutputFile(outFile.absolutePath)
                rec.prepare()
                rec.start()
                mediaRecorder = rec
                recordingStartMs = System.currentTimeMillis()
                voiceRecording = true
            } catch (e: Exception) {
                viewModel.showToast(e.localizedMessage ?: "Mic error")
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaRecorder?.release()
            } catch (_: Exception) { }
        }
    }

    LaunchedEffect(conversation.id) {
        viewModel.markConversationRead(conversation)
        val draft = viewModel.loadDraft(conversation.id)
        if (draft.isNotBlank() && inputText.isBlank()) inputText = draft
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    val showMentionSuggestions = remember(inputText) {
        val lastWord = inputText.substringAfterLast(" ")
        lastWord.startsWith("@")
    }

    val pinnedMessage = remember(messages) { messages.lastOrNull { it.pinned && !it.deletedForAll } }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(
                        modifier = Modifier.clickable { showGroupInfo = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NabdhAvatar(name = conversation.title, size = 38.dp, isOnline = conversation.type == "DIRECT")
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = conversation.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (aiTypingConvId == conversation.id) strings.aiThinking
                                else if (conversation.type == "GROUP") "${conversation.memberUids.size} ${if (strings.isRtl) "عضو" else "members"}"
                                else if (strings.isRtl) "متصل" else "Online",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (aiTypingConvId == conversation.id) AiCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { onStartCall("VIDEO") }) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video call")
                    }
                    IconButton(onClick = { onStartCall("VOICE") }) {
                        Icon(Icons.Rounded.Call, contentDescription = "Voice call")
                    }
                    IconButton(onClick = { showGroupInfo = true }) {
                        Icon(Icons.Rounded.Info, contentDescription = strings.groupInfo)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
        ) {
            if (!ext.isDark) {
                Image(
                    painter = painterResource(id = R.drawable.img_chat_wallpaper),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.7f)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(ext.chatCanvas))
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Pinned message bar
                if (pinnedMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = pinnedMessage.text,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Messages List
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val poll = if (msg.messageType == "POLL" && msg.pollId != null) {
                            (pollsState as? UiState.Success)?.data?.firstOrNull { it.id == msg.pollId }
                        } else null
                        MessageBubbleItem(
                            message = msg,
                            isMine = msg.senderId == uid && msg.senderType != "AI",
                            currentUserId = uid,
                            poll = poll,
                            viewModel = viewModel,
                            onLongClick = { selectedMessage = msg }
                        )
                    }
                    if (aiTypingConvId == conversation.id) {
                        item(key = "ai_typing") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                NabdhAvatar(name = strings.aiAssistantName, size = 28.dp, isAi = true)
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                        Text(strings.aiThinking, style = MaterialTheme.typography.labelMedium, color = AiCyan)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(modifier = Modifier.width(100.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // @ Mention Autocomplete Bar (supports @AI & @all!)
                AnimatedVisibility(visible = showMentionSuggestions) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val prefix = inputText.substringBeforeLast("@")
                                        inputText = "${prefix}@AI "
                                        if (!explicitMentions.contains(AI_MENTION_ID)) explicitMentions.add(AI_MENTION_ID)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("mention_ai_option"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NabdhAvatar(name = strings.aiAssistantName, size = 34.dp, isAi = true)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("@AI — ${strings.aiAssistantName}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(strings.aiPrivacyNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (conversation.type == "GROUP") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val prefix = inputText.substringBeforeLast("@")
                                            inputText = "${prefix}@all "
                                            if (!explicitMentions.contains("all")) explicitMentions.add("all")
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(if (strings.isRtl) "@all — إشارة لجميع الأعضاء" else "@all — Mention all members", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }

                // Reply / Edit preview banner
                if (replyTarget != null || editingMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(34.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (editingMessage != null) strings.edit else replyTarget?.senderName.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = (editingMessage ?: replyTarget)?.text.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { replyTarget = null; editingMessage = null; inputText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                            }
                        }
                    }
                }

                // Composer Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(onClick = { showAttachSheet = true }, modifier = Modifier.testTag("chat_attach_button")) {
                                Icon(Icons.Rounded.Add, contentDescription = "Attach")
                            }
                            OutlinedTextField(
                                value = if (voiceRecording) strings.recording else inputText,
                                onValueChange = {
                                    if (!voiceRecording) {
                                        inputText = it
                                        viewModel.saveDraft(conversation.id, it)
                                    }
                                },
                                placeholder = { Text(strings.messageHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                maxLines = 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input"),
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )
                            IconButton(
                                onClick = {
                                    if (editingMessage == null) {
                                        inputText = if (inputText.isBlank()) "@AI " else "$inputText @AI "
                                        if (!explicitMentions.contains(AI_MENTION_ID)) explicitMentions.add(AI_MENTION_ID)
                                    }
                                },
                                modifier = Modifier.testTag("quick_ai_mention_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "@AI", tint = AiCyan)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(50.dp)
                            .clickable {
                                if (voiceRecording) {
                                    val sec = ((System.currentTimeMillis() - recordingStartMs) / 1000L).coerceAtLeast(1L)
                                    try {
                                        mediaRecorder?.stop()
                                        mediaRecorder?.release()
                                    } catch (_: Exception) { }
                                    mediaRecorder = null
                                    voiceRecording = false
                                    viewModel.sendChatMessage(
                                        conversation = conversation,
                                        text = if (strings.isRtl) "رسالة صوتية" else "Voice note",
                                        existingMessages = messages,
                                        messageType = "VOICE",
                                        voiceDurationSec = sec
                                    )
                                } else if (inputText.isNotBlank()) {
                                    val editTarget = editingMessage
                                    if (editTarget != null) {
                                        viewModel.editMessage(conversation.id, editTarget.id, inputText)
                                        editingMessage = null
                                    } else {
                                        viewModel.sendChatMessage(
                                            conversation = conversation,
                                            text = inputText.trim(),
                                            existingMessages = messages,
                                            explicitMentions = explicitMentions.toList(),
                                            replyTarget = replyTarget
                                        )
                                        replyTarget = null
                                        explicitMentions.clear()
                                    }
                                    inputText = ""
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .testTag("chat_send_or_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    voiceRecording -> Icons.Rounded.Stop
                                    inputText.isNotBlank() -> Icons.AutoMirrored.Rounded.Send
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = if (inputText.isNotBlank()) strings.send else "Voice",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    // Attachment Sheet
    if (showAttachSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachSheet = false }) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (strings.isRtl) "إرفاق ومشاركة" else "Attach & share", style = MaterialTheme.typography.titleLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AttachOption(Icons.Rounded.Image, if (strings.isRtl) "صورة" else "Photo") {
                        showAttachSheet = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachOption(Icons.Rounded.LooksOne, strings.viewOnce) {
                        showAttachSheet = false
                        viewModel.sendChatMessage(
                            conversation = conversation,
                            text = if (strings.isRtl) "رسالة سرية للعرض مرة واحدة" else "View-once private message",
                            existingMessages = messages,
                            messageType = "VIEW_ONCE"
                        )
                    }
                    AttachOption(Icons.Rounded.Poll, strings.newPoll) {
                        showAttachSheet = false
                        showPollDialog = true
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AttachOption(Icons.Rounded.Event, strings.newEvent) {
                        showAttachSheet = false
                        showEventDialog = true
                    }
                    AttachOption(Icons.Rounded.Schedule, strings.scheduleMessage) {
                        showAttachSheet = false
                        showScheduleDialog = true
                    }
                    AttachOption(Icons.Rounded.AutoAwesome, "@AI") {
                        showAttachSheet = false
                        inputText = "@AI "
                        if (!explicitMentions.contains(AI_MENTION_ID)) explicitMentions.add(AI_MENTION_ID)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Message Long-Press Actions Sheet
    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("❤️", "👍", "😂", "😮", "😢", "🙏").forEach { emoji ->
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .clickable {
                                    viewModel.toggleReaction(conversation.id, msg, emoji)
                                    selectedMessage = null
                                }
                                .padding(8.dp)
                        )
                    }
                }
                ActionRow(strings.reply) { replyTarget = msg; selectedMessage = null }
                ActionRow(strings.copy) {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Nabdh", msg.text))
                    viewModel.showToast(if (strings.isRtl) "تم النسخ" else "Copied")
                    selectedMessage = null
                }
                ActionRow(strings.translateAi) { viewModel.runAiActionOnMessage(msg.text, summarize = false); selectedMessage = null }
                ActionRow(strings.summarizeAi) { viewModel.runAiActionOnMessage(msg.text, summarize = true); selectedMessage = null }
                ActionRow(strings.star) { viewModel.toggleStar(conversation.id, msg); selectedMessage = null }
                ActionRow(strings.pin) { viewModel.togglePin(conversation.id, msg); selectedMessage = null }
                if (msg.senderId == uid && msg.senderType == "USER" && !msg.deletedForAll) {
                    ActionRow(strings.edit) { editingMessage = msg; inputText = msg.text; selectedMessage = null }
                    ActionRow(strings.delete, color = MaterialTheme.colorScheme.error) {
                        viewModel.deleteMessageForAll(conversation.id, msg.id)
                        selectedMessage = null
                    }
                }
                ActionRow(strings.report, color = MaterialTheme.colorScheme.error) {
                    viewModel.submitReport("MESSAGE", msg.id, "Inappropriate content", msg.text.take(200))
                    selectedMessage = null
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onCreate = { q, opts, multi, anon ->
                showPollDialog = false
                viewModel.createPoll(conversation, q, opts, multi, anon)
            }
        )
    }

    if (showEventDialog) {
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text(strings.newEvent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (strings.isRtl) "عنوان الفعالية" else "Event title") })
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text(if (strings.isRtl) "المكان" else "Location") })
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank(), onClick = {
                    viewModel.createEvent(title, "", loc, System.currentTimeMillis() + 86_400_000L, true, conversation)
                    showEventDialog = false
                }) { Text(strings.create) }
            },
            dismissButton = { TextButton(onClick = { showEventDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showScheduleDialog) {
        var text by remember { mutableStateOf(inputText) }
        var hoursAhead by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text(strings.scheduleMessage) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text(if (strings.isRtl) "نص الرسالة" else "Message text") })
                    OutlinedTextField(value = hoursAhead, onValueChange = { hoursAhead = it.filter(Char::isDigit) }, label = { Text(if (strings.isRtl) "بعد كم ساعة؟" else "Send in hours") })
                }
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    val hrs = hoursAhead.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                    viewModel.scheduleMessage(conversation.id, conversation.title, text, System.currentTimeMillis() + hrs * 3_600_000L)
                    showScheduleDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showScheduleDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showGroupInfo) {
        val isPinned = conversation.pinnedByUids.contains(uid)
        val isArchived = conversation.archivedByUids.contains(uid)
        val isMuted = conversation.mutedByUids.contains(uid)
        AlertDialog(
            onDismissRequest = { showGroupInfo = false },
            title = { Text(strings.groupInfo) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NabdhAvatar(name = conversation.title, size = 60.dp)
                    Text(conversation.title, style = MaterialTheme.typography.titleMedium)
                    QrCodeMatrix(seedText = conversation.inviteCode.ifBlank { conversation.id }, size = 132.dp)
                    Text("Invite: nabdh.app/join/${conversation.inviteCode.ifBlank { conversation.id }}", style = MaterialTheme.typography.labelSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(if (strings.isRtl) "تثبيت المحادثة" else "Pin chat", modifier = Modifier.weight(1f))
                        Switch(checked = isPinned, onCheckedChange = { viewModel.toggleConvFlag(conversation, "pinnedByUids", it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(if (strings.isRtl) "كتم الإشعارات" else "Mute notifications", modifier = Modifier.weight(1f))
                        Switch(checked = isMuted, onCheckedChange = { viewModel.toggleConvFlag(conversation, "mutedByUids", it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(if (strings.isRtl) "أرشفة" else "Archive", modifier = Modifier.weight(1f))
                        Switch(checked = isArchived, onCheckedChange = { viewModel.toggleConvFlag(conversation, "archivedByUids", it) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGroupInfo = false }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    message: Message,
    isMine: Boolean,
    currentUserId: String,
    poll: Poll?,
    viewModel: NabdhViewModel,
    onLongClick: () -> Unit
) {
    val ext = LocalNabdhColors.current
    val strings = LocalNabdhStrings.current
    var playbackSpeed by remember { mutableStateOf("1x") }
    var revealedOnce by remember { mutableStateOf(false) }

    val bubbleColor = when {
        message.senderType == "AI" -> MaterialTheme.colorScheme.primaryContainer
        isMine -> ext.outgoingBubble
        else -> ext.incomingBubble
    }
    val align = if (isMine) Alignment.End else Alignment.Start

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = bubbleColor,
            tonalElevation = 1.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .combinedClickable(onClick = {}, onLongClick = onLongClick)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (!isMine) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (message.senderType == "AI") AiCyan else MaterialTheme.colorScheme.primary
                        )
                        if (message.senderType == "AI") {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI", tint = AiCyan, modifier = Modifier.size(13.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                if (!message.replyToPreview.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = message.replyToPreview.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }

                when {
                    message.deletedForAll -> Text(
                        text = if (strings.isRtl) "تم حذف هذه الرسالة" else "This message was deleted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    message.messageType == "VIEW_ONCE" -> {
                        val consumed = message.viewOnceConsumedByUids.contains(currentUserId)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(enabled = !consumed) {
                                revealedOnce = true
                                viewModel.consumeViewOnce(message.conversationId, message)
                            }
                        ) {
                            Icon(
                                if (consumed && !revealedOnce) Icons.Rounded.VisibilityOff else Icons.Rounded.LooksOne,
                                contentDescription = strings.viewOnce,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    revealedOnce -> message.text
                                    consumed -> if (strings.isRtl) "تم الفتح" else "Opened"
                                    else -> strings.viewOnce
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    message.messageType == "VOICE" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                            LinearProgressIndicator(progress = { 0.45f }, modifier = Modifier.width(120.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${message.voiceDurationSec}s", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable {
                                    playbackSpeed = when (playbackSpeed) { "1x" -> "1.5x"; "1.5x" -> "2x"; else -> "1x" }
                                }
                            ) {
                                Text(playbackSpeed, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    message.messageType == "POLL" && poll != null -> {
                        val votes by viewModel.observePollVotes(poll.id).collectAsStateWithLifecycle(initialValue = emptyList<PollVote>())
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("📊 ${poll.question}", style = MaterialTheme.typography.titleSmall)
                            poll.options.forEachIndexed { index, opt ->
                                val count = votes.count { it.selectedIndices.contains(index.toLong()) }
                                val myVote = votes.firstOrNull { it.voterId == currentUserId }?.selectedIndices?.contains(index.toLong()) == true
                                val ratio = if (votes.isNotEmpty()) count.toFloat() / votes.size.toFloat() else 0f
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (myVote) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.votePoll(poll.id, listOf(index)) }
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(opt, style = MaterialTheme.typography.bodySmall)
                                            Text("$count", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                    else -> Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
                }

                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (message.reactionSummary.isNotBlank()) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                            Text(message.reactionSummary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                        }
                    }
                    if (message.starredByUids.contains(currentUserId)) {
                        Icon(Icons.Rounded.Star, contentDescription = "Starred", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    if (message.edited) {
                        Text(if (strings.isRtl) "معدّلة" else "edited", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = formatMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine) MessageTicks(status = message.status)
                }
            }
        }
    }
}

@Composable
private fun AttachOption(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(8.dp)
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ActionRow(label: String, color: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

@Composable
private fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreate: (String, List<String>, Boolean, Boolean) -> Unit
) {
    val strings = LocalNabdhStrings.current
    var q by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var multi by remember { mutableStateOf(false) }
    var anon by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newPoll) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text(if (strings.isRtl) "السؤال" else "Question") })
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text(if (strings.isRtl) "خيار 1" else "Option 1") })
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text(if (strings.isRtl) "خيار 2" else "Option 2") })
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text(if (strings.isRtl) "خيار 3 (اختياري)" else "Option 3 (optional)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (strings.isRtl) "اختيار متعدد" else "Multiple answers", modifier = Modifier.weight(1f))
                    Switch(checked = multi, onCheckedChange = { multi = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (strings.isRtl) "تصويت مجهول" else "Anonymous", modifier = Modifier.weight(1f))
                    Switch(checked = anon, onCheckedChange = { anon = it })
                }
            }
        },
        confirmButton = {
            val opts = listOf(opt1, opt2, opt3).filter { it.isNotBlank() }
            TextButton(enabled = q.isNotBlank() && opts.size >= 2, onClick = { onCreate(q, opts, multi, anon) }) {
                Text(strings.create)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
