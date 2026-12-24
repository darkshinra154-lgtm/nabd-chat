package com.example.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalNabdhStrings
import com.example.core.UiState
import com.example.data.model.Conversation
import com.example.ui.ai.AiAssistantScreen
import com.example.ui.calls.CallsScreen
import com.example.ui.chats.ChatDetailScreen
import com.example.ui.chats.ChatsListScreen
import com.example.ui.communities.CommunitiesScreen
import com.example.ui.components.NabdhAvatar
import com.example.ui.events.EventsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.updates.UpdatesScreen
import com.example.ui.viewmodel.NabdhViewModel

private sealed interface NabdhRoute {
    data object Home : NabdhRoute
    data class Chat(val conversationId: String) : NabdhRoute
    data object AiAssistant : NabdhRoute
    data object Events : NabdhRoute
    data object Settings : NabdhRoute
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NabdhMainScaffold(
    viewModel: NabdhViewModel,
    onSignOut: () -> Unit
) {
    val strings = LocalNabdhStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfilesState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val outboxCount by viewModel.outboxCount.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf<NabdhRoute>(NabdhRoute.Home) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewChatSheet by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val allConversations: List<Conversation> = (conversationsState as? UiState.Success)?.data.orEmpty()
    val unreadChatsCount = allConversations.count { viewModel.currentUserId in it.unreadUids }
    val statusCount = (statusesState as? UiState.Success)?.data?.size ?: 0

    when (val route = currentRoute) {
        is NabdhRoute.Chat -> {
            val conv = allConversations.firstOrNull { it.id == route.conversationId }
                ?: Conversation(id = route.conversationId, title = strings.appName)
            ChatDetailScreen(
                conversation = conv,
                viewModel = viewModel,
                onBack = { currentRoute = NabdhRoute.Home },
                onStartCall = {
                    currentRoute = NabdhRoute.Home
                    selectedTab = 3
                }
            )
            return
        }
        NabdhRoute.AiAssistant -> {
            AiAssistantScreen(
                viewModel = viewModel,
                onBack = { currentRoute = NabdhRoute.Home }
            )
            return
        }
        NabdhRoute.Events -> {
            EventsScreen(
                viewModel = viewModel,
                onBack = { currentRoute = NabdhRoute.Home }
            )
            return
        }
        NabdhRoute.Settings -> {
            SettingsScreen(
                viewModel = viewModel,
                onSignOut = onSignOut,
                onBack = { currentRoute = NabdhRoute.Home }
            )
            return
        }
        NabdhRoute.Home -> Unit
    }

    val tabs = listOf(
        Triple(0, strings.tabChats, Icons.Rounded.Chat),
        Triple(1, strings.tabUpdates, Icons.Rounded.Update),
        Triple(2, strings.tabCommunities, Icons.Rounded.Groups),
        Triple(3, strings.tabCalls, Icons.Rounded.Call)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { currentRoute = NabdhRoute.Events },
                            modifier = Modifier.testTag("top_events_button")
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = strings.eventsTitle)
                        }
                        IconButton(
                            onClick = { currentRoute = NabdhRoute.AiAssistant },
                            modifier = Modifier.testTag("top_ai_button")
                        ) {
                            NabdhAvatar(name = "AI", size = 30.dp, isAi = true)
                        }
                        IconButton(
                            onClick = { currentRoute = NabdhRoute.Settings },
                            modifier = Modifier.testTag("top_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle)
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEach { (index, label, icon) ->
                            val badgeCount = when (index) {
                                0 -> unreadChatsCount
                                1 -> statusCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    if (badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(badgeCount.coerceAtMost(99).toString()) } }) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_$index")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab == 0) {
                    FloatingActionButton(
                        onClick = { showNewChatSheet = true },
                        modifier = Modifier.testTag("new_chat_fab")
                    ) {
                        Icon(Icons.Rounded.AddComment, contentDescription = strings.newChat)
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        Spacer(modifier = Modifier.size(8.dp))
                        tabs.forEach { (index, label, icon) ->
                            val badgeCount = when (index) {
                                0 -> unreadChatsCount
                                1 -> statusCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = {
                                    if (badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(badgeCount.coerceAtMost(99).toString()) } }) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_$index")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = { currentRoute = NabdhRoute.AiAssistant },
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = strings.aiAssistantName) },
                            label = { Text("AI") }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> ChatsListScreen(
                            currentUserId = viewModel.currentUserId,
                            conversationsState = conversationsState,
                            profilesState = profilesState,
                            outboxCount = outboxCount,
                            onOpenConversation = { conv -> currentRoute = NabdhRoute.Chat(conv.id) },
                            onOpenAiAssistant = { currentRoute = NabdhRoute.AiAssistant },
                            onStartDirectChat = { profile ->
                                viewModel.createDirectChat(profile) { convId ->
                                    showNewChatSheet = false
                                    currentRoute = NabdhRoute.Chat(convId)
                                }
                            },
                            onCreateGroup = { title, desc, members ->
                                viewModel.createGroup(title, desc, members) { convId ->
                                    showNewChatSheet = false
                                    currentRoute = NabdhRoute.Chat(convId)
                                }
                            },
                            showNewChatSheet = showNewChatSheet,
                            onDismissNewChatSheet = { showNewChatSheet = false }
                        )
                        1 -> UpdatesScreen(viewModel = viewModel)
                        2 -> CommunitiesScreen(
                            viewModel = viewModel,
                            onOpenAnnouncementConversation = { convId ->
                                currentRoute = NabdhRoute.Chat(convId)
                            }
                        )
                        3 -> CallsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
