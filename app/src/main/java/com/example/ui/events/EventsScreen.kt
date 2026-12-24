package com.example.ui.events

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.NabdhEvent
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.formatShortDate
import com.example.ui.viewmodel.NabdhViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    viewModel: NabdhViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalNabdhStrings.current
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.eventsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("events_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("create_event_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newEvent)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val state = eventsState) {
                UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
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
                                icon = Icons.Rounded.Event,
                                title = strings.emptyEventsTitle,
                                subtitle = if (strings.isRtl) "أنشئ فعالية مع رابط دعوة وتأكيد حضور (RSVP)."
                                else "Create an event with an invite code and RSVP tracking.",
                                actionLabel = strings.newEvent,
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(state.data, key = { it.id }) { event ->
                            EventCard(event = event, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var allowGuest by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.newEvent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (strings.isRtl) "عنوان الفعالية" else "Event title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_title_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (strings.isRtl) "الوصف" else "Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(if (strings.isRtl) "الموقع أو رابط اللقاء" else "Location or meeting link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (strings.isRtl) "السماح بالضيوف (+1)" else "Allow guests (+1)")
                        Switch(checked = allowGuest, onCheckedChange = { allowGuest = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val startMs = System.currentTimeMillis() + 86_400_000L
                            viewModel.createEvent(title.trim(), desc.trim(), location.trim(), startMs, allowGuest)
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_event")
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun EventCard(
    event: NabdhEvent,
    viewModel: NabdhViewModel
) {
    val strings = LocalNabdhStrings.current
    val rsvps by remember(event.id) { viewModel.observeEventRsvps(event.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val myStatus = rsvps.firstOrNull { it.userId == viewModel.currentUserId }?.status

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (event.description.isNotBlank()) {
                Text(event.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(formatShortDate(event.startTimeMs), style = MaterialTheme.typography.bodySmall)
            }
            if (event.locationText.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(event.locationText, style = MaterialTheme.typography.bodySmall)
                }
            }
            event.callLinkCode?.let { code ->
                Text(
                    text = if (strings.isRtl) "رابط المكالمة: $code" else "Call code: $code",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(
                    "GOING" to if (strings.isRtl) "حاضر" else "Going",
                    "MAYBE" to if (strings.isRtl) "ربما" else "Maybe",
                    "NOT_GOING" to if (strings.isRtl) "معتذر" else "Decline"
                )
                options.forEach { (code, label) ->
                    val count = rsvps.count { it.status == code }
                    FilterChip(
                        selected = myStatus == code,
                        onClick = { viewModel.rsvpEvent(event.id, code) },
                        label = { Text("$label ($count)") },
                        modifier = Modifier.testTag("rsvp_${event.id}_$code")
                    )
                }
            }
        }
    }
}
