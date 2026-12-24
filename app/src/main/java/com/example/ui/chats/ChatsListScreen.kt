package com.example.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalNabdhStrings
import com.example.core.UiState
import com.example.data.model.Conversation
import com.example.data.model.PublicProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.NabdhAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatMessageTime

@Composable
fun ChatsListScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    profilesState: UiState<List<PublicProfile>>,
    outboxCount: Int,
    onOpenConversation: (Conversation) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onStartDirectChat: (PublicProfile) -> Unit,
    onCreateGroup: (title: String, desc: String, memberUids: List<String>) -> Unit,
    showNewChatSheet: Boolean,
    onDismissNewChatSheet: () -> Unit
) {
    val strings = LocalNabdhStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showNewGroupDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = strings.searchPlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("chats_search_input")
        )

        if (outboxCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (strings.isRtl) "$outboxCount رسائل معلقة للمزامنة" else "$outboxCount messages pending sync",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "ALL" to strings.filterAll,
                "UNREAD" to strings.filterUnread,
                "GROUPS" to strings.filterGroups,
                "ARCHIVED" to strings.filterArchived
            )
            filters.forEach { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("chat_filter_$key")
                )
            }
        }

        // Dedicated Nabdh AI pinned entry row
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAiAssistant)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("nabdh_ai_entry_row"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NabdhAvatar(name = strings.aiAssistantName, size = 46.dp, isAi = true)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.aiAssistantName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.aiSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "AI",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        when (conversationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                ErrorStateCard(
                    message = conversationsState.message,
                    retryLabel = strings.retry
                )
            }
            is UiState.Success -> {
                val filtered = conversationsState.data.filter { c ->
                    val archived = c.archivedByUids.contains(currentUserId)
                    val matchFilter = when (selectedFilter) {
                        "ARCHIVED" -> archived
                        "UNREAD" -> !archived && c.unreadUids.contains(currentUserId)
                        "GROUPS" -> !archived && (c.type == "GROUP" || c.type == "ANNOUNCEMENT")
                        else -> !archived
                    }
                    val matchSearch = searchQuery.isBlank() ||
                        c.title.contains(searchQuery, ignoreCase = true) ||
                        c.lastMessageText.contains(searchQuery, ignoreCase = true)
                    matchFilter && matchSearch
                }.sortedByDescending { it.pinnedByUids.contains(currentUserId) }

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = strings.emptyChatsTitle,
                        subtitle = strings.emptyChatsBody,
                        actionLabel = strings.newGroup,
                        onAction = { showNewGroupDialog = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            ConversationRow(
                                conv = conv,
                                currentUserId = currentUserId,
                                onClick = { onOpenConversation(conv) }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        NewChatBottomSheet(
            currentUserId = currentUserId,
            profilesState = profilesState,
            onCreateGroup = {
                onDismissNewChatSheet()
                showNewGroupDialog = true
            },
            onSelectProfile = {
                onDismissNewChatSheet()
                onStartDirectChat(it)
            },
            onDismiss = onDismissNewChatSheet
        )
    }

    if (showNewGroupDialog) {
        NewGroupDialog(
            currentUserId = currentUserId,
            profiles = (profilesState as? UiState.Success)?.data.orEmpty().filter { it.userId != currentUserId },
            onDismiss = { showNewGroupDialog = false },
            onCreate = { title, desc, members ->
                showNewGroupDialog = false
                onCreateGroup(title, desc, members)
            }
        )
    }
}

@Composable
private fun ConversationRow(
    conv: Conversation,
    currentUserId: String,
    onClick: () -> Unit
) {
    val isUnread = conv.unreadUids.contains(currentUserId)
    val isPinned = conv.pinnedByUids.contains(currentUserId)
    val isMuted = conv.mutedByUids.contains(currentUserId)
    val isArchived = conv.archivedByUids.contains(currentUserId)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("conversation_row_${conv.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NabdhAvatar(name = conv.title, size = 50.dp, isOnline = conv.type == "DIRECT")
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conv.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatMessageTime(conv.lastMessageAt ?: conv.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnread) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conv.lastMessageText.ifBlank { conv.description.ifBlank { "—" } },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isMuted) Icon(Icons.Rounded.VolumeOff, contentDescription = "Muted", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isPinned) Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", modifier = Modifier.size(16.dp).padding(start = 4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isArchived) Icon(Icons.Rounded.Archive, contentDescription = "Archived", modifier = Modifier.size(16.dp).padding(start = 4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isUnread) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewChatBottomSheet(
    currentUserId: String,
    profilesState: UiState<List<PublicProfile>>,
    onCreateGroup: () -> Unit,
    onSelectProfile: (PublicProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalNabdhStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = strings.newChat,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCreateGroup)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("sheet_new_group_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.GroupAdd, contentDescription = strings.newGroup, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(strings.newGroup, style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            val profiles = (profilesState as? UiState.Success)?.data.orEmpty().filter { it.userId != currentUserId }
            if (profiles.isEmpty()) {
                Text(
                    text = if (strings.isRtl) "لا يوجد مستخدمون آخرون ظاهرون حالياً. يمكنك إنشاء مجموعة أو بدء محادثة مع مساعد نبض." else "No other discoverable users yet. You can create a group or chat with Nabdh AI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(profiles, key = { it.userId }) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProfile(p) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NabdhAvatar(name = p.displayName, size = 42.dp, isOnline = p.onlineState == "ONLINE")
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.displayName, style = MaterialTheme.typography.titleSmall)
                                    if (p.verified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBadge()
                                    }
                                }
                                Text("@${p.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewGroupDialog(
    currentUserId: String,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreate: (title: String, desc: String, memberUids: List<String>) -> Unit
) {
    val strings = LocalNabdhStrings.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    val selectedUids = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newGroup) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (strings.isRtl) "اسم المجموعة" else "Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_group_title_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (strings.isRtl) "وصف المجموعة" else "Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (profiles.isNotEmpty()) {
                    Text(if (strings.isRtl) "إضافة أعضاء" else "Add members", style = MaterialTheme.typography.labelLarge)
                    profiles.take(6).forEach { p ->
                        val checked = selectedUids.contains(p.userId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedUids.remove(p.userId) else selectedUids.add(p.userId)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = {
                                if (it) selectedUids.add(p.userId) else selectedUids.remove(p.userId)
                            })
                            Text(p.displayName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onCreate(title, desc, selectedUids.toList()) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) { Text(strings.create) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
