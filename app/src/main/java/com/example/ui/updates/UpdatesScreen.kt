package com.example.ui.updates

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalNabdhStrings
import com.example.core.UiState
import com.example.data.model.Channel
import com.example.data.model.StatusUpdate
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NabdhAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatMessageTime
import com.example.ui.viewmodel.NabdhViewModel
import kotlinx.coroutines.delay

private val StatusColors = listOf("#036654", "#0F766E", "#4338CA", "#9333EA", "#BE123C", "#B45309")

@Composable
fun UpdatesScreen(
    viewModel: NabdhViewModel
) {
    val strings = LocalNabdhStrings.current
    val uid = viewModel.currentUserId
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()

    var activeStatus by remember { mutableStateOf<StatusUpdate?>(null) }
    var activeChannel by remember { mutableStateOf<Channel?>(null) }
    var showCreateStatus by remember { mutableStateOf(false) }
    var showCreateChannel by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.statusSection, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { showCreateStatus = true }, modifier = Modifier.testTag("create_status_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.newStatus)
                }
            }
        }

        item {
            val statuses = (statusesState as? UiState.Success)?.data.orEmpty()
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(72.dp).clickable { showCreateStatus = true }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.newStatus, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(if (strings.isRtl) "حالتي" else "My status", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                items(statuses, key = { it.id }) { st ->
                    val seen = st.viewerUids.contains(uid)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                activeStatus = st
                                viewModel.viewOrLikeStatus(st, toggleLike = false)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .border(2.5.dp, if (seen) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.secondary, CircleShape)
                                .padding(3.dp)
                        ) {
                            NabdhAvatar(name = st.authorName, size = 56.dp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(st.authorName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.channelsSection, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { showCreateChannel = true }, modifier = Modifier.testTag("create_channel_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.newChannel)
                }
            }
        }

        val channels = (channelsState as? UiState.Success)?.data.orEmpty()
        if (channels.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Campaign,
                    title = strings.emptyChannelsTitle,
                    subtitle = if (strings.isRtl) "أرقام هواتف المتابعين مخفية تماماً في القنوات." else "Follower phone numbers are never exposed in Channels.",
                    actionLabel = strings.newChannel,
                    onAction = { showCreateChannel = true }
                )
            }
        } else {
            items(channels, key = { it.id }) { ch ->
                val isFollowing = ch.followerUids.contains(uid)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { activeChannel = ch },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        NabdhAvatar(name = ch.name, size = 48.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                if (ch.verified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    VerifiedBadge()
                                }
                            }
                            Text(
                                text = "@${ch.handle} • ${ch.followerCount} ${if (strings.isRtl) "متابع" else "followers"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { viewModel.toggleFollowChannel(ch) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(if (isFollowing) strings.following else strings.follow, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    // Full-screen Status Viewer Dialog
    activeStatus?.let { st ->
        StatusStoryViewerDialog(
            status = st,
            currentUserId = uid,
            onLike = { viewModel.viewOrLikeStatus(st, toggleLike = true) },
            onDismiss = { activeStatus = null }
        )
    }

    // Channel Feed Dialog
    activeChannel?.let { ch ->
        ChannelFeedDialog(
            channel = ch,
            currentUserId = uid,
            viewModel = viewModel,
            onDismiss = { activeChannel = null }
        )
    }

    if (showCreateStatus) {
        var text by remember { mutableStateOf("") }
        var selectedHex by remember { mutableStateOf(StatusColors.first()) }
        AlertDialog(
            onDismissRequest = { showCreateStatus = false },
            title = { Text(strings.newStatus) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it.take(400) }, label = { Text(if (strings.isRtl) "اكتب حالتك..." else "What's on your mind?") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusColors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(hex)))
                                    .border(if (selectedHex == hex) 2.5.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    viewModel.postStatus(text, selectedHex)
                    showCreateStatus = false
                }) { Text(strings.send) }
            },
            dismissButton = { TextButton(onClick = { showCreateStatus = false }) { Text(strings.cancel) } }
        )
    }

    if (showCreateChannel) {
        var name by remember { mutableStateOf("") }
        var handle by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateChannel = false },
            title = { Text(strings.newChannel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (strings.isRtl) "اسم القناة" else "Channel name") })
                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text(if (strings.isRtl) "المعرّف (إنجليزي)" else "Handle") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (strings.isRtl) "الوصف" else "Description") })
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && handle.isNotBlank(), onClick = {
                    viewModel.createChannel(name, handle, desc)
                    showCreateChannel = false
                }) { Text(strings.create) }
            },
            dismissButton = { TextButton(onClick = { showCreateChannel = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun StatusStoryViewerDialog(
    status: StatusUpdate,
    currentUserId: String,
    onLike: () -> Unit,
    onDismiss: () -> Unit
) {
    var progress by remember(status.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(status.id) {
        while (progress < 1f) {
            delay(60)
            progress += 0.01f
        }
        onDismiss()
    }
    val bgColor = try { Color(android.graphics.Color.parseColor(status.bgColorHex)) } catch (_: Exception) { MaterialTheme.colorScheme.primary }
    val liked = status.likedByUids.contains(currentUserId)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = bgColor,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(340.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = Color.White)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        NabdhAvatar(name = status.authorName, size = 34.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(status.authorName, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White) }
                    }
                }
                Text(
                    text = status.text,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Visibility, contentDescription = "Views", tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${status.viewerUids.size}", color = Color.White)
                    }
                    IconButton(onClick = onLike) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "Like", tint = if (liked) Color(0xFFFF6B81) else Color.White)
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun ChannelFeedDialog(
    channel: Channel,
    currentUserId: String,
    viewModel: NabdhViewModel,
    onDismiss: () -> Unit
) {
    val strings = LocalNabdhStrings.current
    val posts by viewModel.observeChannelPosts(channel.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val canPost = channel.ownerId == currentUserId || channel.adminUids.contains(currentUserId)
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(channel.name, modifier = Modifier.weight(1f))
                if (channel.verified) VerifiedBadge()
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(posts, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(p.text, style = MaterialTheme.typography.bodyMedium)
                                Text(formatMessageTime(p.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (canPost) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text(if (strings.isRtl) "انشر تحديثاً..." else "Publish update...") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = {
                            if (draft.isNotBlank()) {
                                viewModel.publishChannelPost(channel.id, draft)
                                draft = ""
                            }
                        }) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
