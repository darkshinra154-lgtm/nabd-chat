package com.example.ui.calls

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalNabdhStrings
import com.example.core.UiState
import com.example.data.model.CallRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.NabdhAvatar
import com.example.ui.components.formatMessageTime
import com.example.ui.viewmodel.NabdhViewModel
import kotlinx.coroutines.delay

@Composable
fun CallsScreen(
    viewModel: NabdhViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalNabdhStrings.current
    val clipboard = LocalClipboardManager.current
    val callsState by viewModel.callsState.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfilesState.collectAsStateWithLifecycle()

    var activeCall by remember { mutableStateOf<CallRecord?>(null) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(false) }
    var isCameraOff by remember { mutableStateOf(false) }

    LaunchedEffect(activeCall?.id) {
        if (activeCall != null) {
            elapsedSec = 0L
            while (true) {
                delay(1000L)
                elapsedSec += 1L
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.callNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.startCall(
                            title = if (strings.isRtl) "مكالمة عبر رابط" else "Link call",
                            callType = "VIDEO",
                            participants = emptyList(),
                            linkCall = true
                        ) { record ->
                            record.linkCode?.let { code ->
                                clipboard.setText(AnnotatedString("https://nabdh.app/call/$code"))
                                viewModel.showToast(
                                    if (strings.isRtl) "تم نسخ رابط المكالمة: $code" else "Call link copied: $code"
                                )
                            }
                            activeCall = record
                        }
                    }
                    .testTag("create_call_link_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.createCallLink,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (strings.isRtl) "شارك رابطاً لبدء مكالمة صوتية أو مرئية"
                            else "Share a link for a voice or video call",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val quickProfiles = (profilesState as? UiState.Success)?.data.orEmpty().take(5)
        if (quickProfiles.isNotEmpty()) {
            item {
                Text(
                    text = if (strings.isRtl) "اتصال سريع" else "Quick call",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(quickProfiles, key = { "quick_${it.userId}" }) { profile ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NabdhAvatar(name = profile.displayName, size = 44.dp, isOnline = profile.onlineState == "ONLINE")
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text("@${profile.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        onClick = {
                            viewModel.startCall(profile.displayName, "VOICE", listOf(profile.userId)) { activeCall = it }
                        },
                        modifier = Modifier.testTag("voice_call_${profile.userId}")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Voice call", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = {
                            viewModel.startCall(profile.displayName, "VIDEO", listOf(profile.userId)) { activeCall = it }
                        },
                        modifier = Modifier.testTag("video_call_${profile.userId}")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video call", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            Text(
                text = if (strings.isRtl) "السجل الحديث" else "Recent calls",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        when (val state = callsState) {
            UiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorStateCard(message = state.message, retryLabel = strings.retry)
            }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Call,
                            title = strings.emptyCallsTitle,
                            subtitle = if (strings.isRtl) "أنشئ رابط مكالمة أو ابدأ اتصالاً سريعاً."
                            else "Create a call link or start a quick call."
                        )
                    }
                } else {
                    items(state.data, key = { it.id }) { call ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NabdhAvatar(name = call.title.ifBlank { call.callerName }, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = call.title.ifBlank { call.callerName },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${call.callType} • ${call.status} • ${call.durationSec}s • ${formatMessageTime(call.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (call.callType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = call.callType,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeCall != null) {
        val call = activeCall!!
        val mins = elapsedSec / 60
        val secs = elapsedSec % 60
        val formattedTime = "%02d:%02d".format(mins, secs)

        AlertDialog(
            onDismissRequest = {
                viewModel.endCall(call.id, elapsedSec)
                activeCall = null
            },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    NabdhAvatar(name = call.title, size = 68.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(call.title, textAlign = TextAlign.Center)
                    Text(
                        text = if (strings.isRtl) "${call.callType} • إشارة متصلة ($formattedTime)"
                        else "${call.callType} • Signaling ($formattedTime)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.callNotice,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isMuted) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(onClick = { isMuted = !isMuted }) {
                                Icon(if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic, contentDescription = "Mute")
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isSpeaker) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(onClick = { isSpeaker = !isSpeaker }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Speaker")
                            }
                        }
                        if (call.callType == "VIDEO") {
                            Surface(
                                shape = CircleShape,
                                color = if (isCameraOff) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(onClick = { isCameraOff = !isCameraOff }) {
                                    Icon(
                                        if (isCameraOff) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                                        contentDescription = "Camera"
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.endCall(call.id, elapsedSec)
                        activeCall = null
                    },
                    modifier = Modifier.testTag("end_call_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (strings.isRtl) "إنهاء" else "End")
                }
            }
        )
    }
}
