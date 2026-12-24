package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiUiState
import com.example.core.LocalPrefs
import com.example.core.PreferencesStore
import com.example.core.UiState
import com.example.data.local.PendingOutboxEntity
import com.example.data.model.AiChatMessage
import com.example.data.model.BackupMetadata
import com.example.data.model.BlockedEntry
import com.example.data.model.CallRecord
import com.example.data.model.Channel
import com.example.data.model.Community
import com.example.data.model.ContactEntry
import com.example.data.model.Conversation
import com.example.data.model.LinkedDevice
import com.example.data.model.Message
import com.example.data.model.NabdhEvent
import com.example.data.model.Poll
import com.example.data.model.PublicProfile
import com.example.data.model.ScheduledMessage
import com.example.data.model.StatusUpdate
import com.example.data.model.UserAccount
import com.example.data.repository.AI_DISPLAY_NAME_AR
import com.example.data.repository.AI_DISPLAY_NAME_EN
import com.example.data.repository.AI_MENTION_ID
import com.example.data.repository.AiMentionEngine
import com.example.data.repository.AiRepository
import com.example.data.repository.NabdhRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "NabdhViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class NabdhViewModel(
    private val repository: NabdhRepository,
    private val aiRepository: AiRepository,
    private val prefsStore: PreferencesStore,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(VM_TAG, "Flow error", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val prefs: StateFlow<LocalPrefs> = prefsStore.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = LocalPrefs()
    )

    val accountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toUiState()

    val publicProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles(currentUserId).toUiState()

    val contactsState: StateFlow<UiState<List<ContactEntry>>> =
        repository.observeContacts(currentUserId).toUiState()

    val blockedState: StateFlow<UiState<List<BlockedEntry>>> =
        repository.observeBlocked(currentUserId).toUiState()

    val devicesState: StateFlow<UiState<List<LinkedDevice>>> =
        repository.observeDevices(currentUserId).toUiState()

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toUiState()

    val pollsState: StateFlow<UiState<List<Poll>>> =
        repository.observePolls(currentUserId).toUiState()

    val eventsState: StateFlow<UiState<List<NabdhEvent>>> =
        repository.observeEvents(currentUserId).toUiState()

    val communitiesState: StateFlow<UiState<List<Community>>> =
        repository.observeCommunities(currentUserId).toUiState()

    val channelsState: StateFlow<UiState<List<Channel>>> =
        repository.observeChannels(currentUserId).toUiState()

    val statusesState: StateFlow<UiState<List<StatusUpdate>>> =
        repository.observeStatuses(currentUserId).toUiState()

    val callsState: StateFlow<UiState<List<CallRecord>>> =
        repository.observeCalls(currentUserId).toUiState()

    val aiHistoryState: StateFlow<UiState<List<AiChatMessage>>> =
        repository.observeAiHistory(currentUserId).toUiState()

    val scheduledState: StateFlow<UiState<List<ScheduledMessage>>> =
        repository.observeScheduledMessages(currentUserId).toUiState()

    val backupsState: StateFlow<UiState<List<BackupMetadata>>> =
        repository.observeBackups(currentUserId).toUiState()

    val outboxCount: StateFlow<Int> = repository.observeOutbox()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    private val _groupAiTypingConvId = MutableStateFlow<String?>(null)
    val groupAiTypingConvId: StateFlow<String?> = _groupAiTypingConvId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun currentDisplayName(): String {
        val acc = (accountState.value as? UiState.Success)?.data
        return acc?.displayName?.ifBlank { null } ?: "مستخدم نبض"
    }

    fun observeMessages(conversationId: String): Flow<List<Message>> =
        repository.observeMessages(conversationId, currentUserId)

    fun observePollVotes(pollId: String) = repository.observePollVotes(pollId, currentUserId)
    fun observeEventRsvps(eventId: String) = repository.observeEventRsvps(eventId, currentUserId)
    fun observeChannelPosts(channelId: String) = repository.observeChannelPosts(channelId, currentUserId)

    // --- Profile & Settings ---

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsStore.setLanguage(lang)
            repository.updateAccountFields(mapOf("language" to lang))
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
            repository.updateAccountFields(mapOf("themeMode" to mode))
        }
    }

    fun updatePreferenceToggle(key: String, value: Boolean) {
        viewModelScope.launch {
            when (key) {
                "enterToSend" -> prefsStore.setEnterToSend(value)
                "autoDownloadWifiOnly" -> prefsStore.setAutoDownloadWifiOnly(value)
                "chatLockEnabled" -> prefsStore.setChatLockEnabled(value)
                "muteAllMentions" -> prefsStore.setMuteAllMentions(value)
                "aiMemoryEnabled" -> prefsStore.setAiMemoryEnabled(value)
                "notificationsEnabled" -> prefsStore.setNotificationsEnabled(value)
            }
            if (key != "notificationsEnabled") {
                repository.updateAccountFields(mapOf(key to value))
            }
        }
    }

    fun updatePrivacyOption(field: String, value: String) {
        viewModelScope.launch {
            repository.updateAccountFields(mapOf(field to value))
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { prefsStore.setFontScale(scale) }
    }

    fun saveUserProfile(
        displayName: String,
        username: String,
        countryCode: String,
        phoneE164: String?,
        about: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.saveUserProfile(displayName, username, countryCode, phoneE164, about, prefs.value.language)
                .onSuccess { onSuccess() }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save profile" }
        }
    }

    // --- Conversations & Messaging (including @AI group mention!) ---

    fun createDirectChat(target: PublicProfile, onOpen: (String) -> Unit) {
        viewModelScope.launch {
            repository.addContact(target)
            repository.createConversation("DIRECT", target.displayName, target.about, listOf(target.userId))
                .onSuccess { onOpen(it) }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun createGroup(title: String, description: String, memberUids: List<String>, onOpen: (String) -> Unit) {
        viewModelScope.launch {
            repository.createConversation("GROUP", title, description, memberUids)
                .onSuccess { onOpen(it) }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun sendChatMessage(
        conversation: Conversation,
        text: String,
        existingMessages: List<Message>,
        messageType: String = "TEXT",
        explicitMentions: List<String> = emptyList(),
        replyTarget: Message? = null,
        voiceDurationSec: Long = 0L,
        mediaLabel: String? = null
    ) {
        viewModelScope.launch {
            val detectedMentions = explicitMentions.toMutableList()
            if (Regex("@(?:AI|Nabdh\\s*AI|نبض|مساعد\\s*نبض)", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
                if (!detectedMentions.contains(AI_MENTION_ID)) detectedMentions.add(AI_MENTION_ID)
            }
            if (text.contains("@all", ignoreCase = true) && !detectedMentions.contains("all")) {
                detectedMentions.add("all")
            }

            val sendRes = repository.sendMessage(
                conversation = conversation,
                senderName = currentDisplayName(),
                text = text,
                messageType = messageType,
                mentions = detectedMentions,
                replyToMessageId = replyTarget?.id,
                replyToPreview = replyTarget?.text?.take(120),
                voiceDurationSec = voiceDurationSec,
                mediaLabel = mediaLabel
            )

            sendRes.onSuccess { savedMessageId ->
                val sentMessage = Message(
                    id = savedMessageId,
                    conversationId = conversation.id,
                    senderId = currentUserId,
                    senderName = currentDisplayName(),
                    senderType = "USER",
                    text = text,
                    messageType = messageType,
                    mentions = detectedMentions,
                    replyToMessageId = replyTarget?.id
                )
                if (AiMentionEngine.shouldTriggerAiReply(sentMessage, existingMessages, replyTarget)) {
                    triggerGroupAiReply(conversation, sentMessage, replyTarget)
                }
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Message queued offline"
            }
        }
    }

    private fun triggerGroupAiReply(
        conversation: Conversation,
        triggerMessage: Message,
        replyTarget: Message?
    ) {
        viewModelScope.launch {
            _groupAiTypingConvId.value = conversation.id
            try {
                val prompt = AiMentionEngine.buildMinimalGroupPrompt(
                    triggerMessage = triggerMessage,
                    replyTarget = replyTarget,
                    language = prefs.value.language
                )
                val result = aiRepository.generateQuickReply(prompt)
                result.onSuccess { replyText ->
                    val aiName = if (prefs.value.language == "ar") AI_DISPLAY_NAME_AR else AI_DISPLAY_NAME_EN
                    repository.sendMessage(
                        conversation = conversation,
                        senderName = aiName,
                        text = replyText,
                        messageType = "AI_REPLY",
                        senderType = "AI",
                        replyToMessageId = triggerMessage.id,
                        replyToPreview = triggerMessage.text.take(120),
                        aiTriggerMessageId = triggerMessage.id
                    )
                }.onFailure { err ->
                    _toastMessage.value = err.localizedMessage ?: "AI reply failed"
                }
            } finally {
                if (_groupAiTypingConvId.value == conversation.id) {
                    _groupAiTypingConvId.value = null
                }
            }
        }
    }

    fun runAiActionOnMessage(text: String, summarize: Boolean) {
        viewModelScope.launch {
            val lang = prefs.value.language
            val res = if (summarize) aiRepository.summarizeMessage(text, lang)
            else aiRepository.translateMessage(text, if (lang == "ar") "en" else "ar")
            res.onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "AI action failed" }
        }
    }

    fun markConversationRead(c: Conversation) { viewModelScope.launch { repository.markConversationRead(c) } }
    fun saveDraft(convId: String, text: String) { viewModelScope.launch { repository.saveDraft(convId, text) } }
    suspend fun loadDraft(convId: String): String = repository.getDraft(convId)
    fun toggleReaction(convId: String, m: Message, emoji: String) { viewModelScope.launch { repository.toggleMessageReaction(convId, m, emoji) } }
    fun editMessage(convId: String, msgId: String, text: String) { viewModelScope.launch { repository.editMessage(convId, msgId, text) } }
    fun deleteMessageForAll(convId: String, msgId: String) { viewModelScope.launch { repository.deleteMessageForAll(convId, msgId) } }
    fun toggleStar(convId: String, m: Message) { viewModelScope.launch { repository.toggleStarMessage(convId, m) } }
    fun togglePin(convId: String, m: Message) { viewModelScope.launch { repository.togglePinMessage(convId, m) } }
    fun consumeViewOnce(convId: String, m: Message) { viewModelScope.launch { repository.consumeViewOnce(convId, m) } }
    fun toggleConvFlag(c: Conversation, field: String, enable: Boolean) { viewModelScope.launch { repository.updateConversationToggle(c, field, enable) } }
    fun updateGroupSettings(id: String, title: String, desc: String, onlyAdmins: Boolean, disappearingSec: Long) {
        viewModelScope.launch {
            repository.updateGroupSettings(id, title, desc, onlyAdmins, disappearingSec)
                .onSuccess { _toastMessage.value = if (prefs.value.language == "ar") "تم حفظ الإعدادات" else "Saved" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    // --- Polls, Events, Communities, Channels, Statuses, Calls ---

    fun createPoll(c: Conversation, q: String, opts: List<String>, multi: Boolean, anon: Boolean) {
        viewModelScope.launch {
            repository.createPollInConversation(c, currentDisplayName(), q, opts, multi, anon)
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun votePoll(pollId: String, indices: List<Int>) {
        viewModelScope.launch {
            repository.votePoll(pollId, currentDisplayName(), indices)
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun createEvent(title: String, desc: String, loc: String, startMs: Long, allowGuest: Boolean, conv: Conversation? = null) {
        viewModelScope.launch {
            repository.createEvent(title, desc, loc, startMs, allowGuest, conv, currentDisplayName())
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun rsvpEvent(eventId: String, status: String) {
        viewModelScope.launch {
            repository.rsvpEvent(eventId, currentDisplayName(), status)
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun createCommunity(name: String, desc: String) {
        viewModelScope.launch {
            repository.createCommunity(name, desc).onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun createChannel(name: String, handle: String, desc: String) {
        viewModelScope.launch {
            repository.createChannel(name, handle, desc).onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun toggleFollowChannel(ch: Channel) {
        viewModelScope.launch { repository.toggleFollowChannel(ch).onFailure { _toastMessage.value = it.localizedMessage } }
    }

    fun publishChannelPost(channelId: String, text: String) {
        viewModelScope.launch { repository.publishChannelPost(channelId, text).onFailure { _toastMessage.value = it.localizedMessage } }
    }

    fun postStatus(text: String, bgHex: String) {
        viewModelScope.launch { repository.postStatus(currentDisplayName(), text, bgHex).onFailure { _toastMessage.value = it.localizedMessage } }
    }

    fun viewOrLikeStatus(status: StatusUpdate, toggleLike: Boolean) {
        viewModelScope.launch { repository.markStatusViewedAndToggleLike(status, toggleLike) }
    }

    fun startCall(title: String, callType: String, participants: List<String>, linkCall: Boolean = false, onStarted: (CallRecord) -> Unit) {
        viewModelScope.launch {
            repository.createCall(currentDisplayName(), title, callType, participants, linkCall)
                .onSuccess { onStarted(it) }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun endCall(callId: String, durationSec: Long) {
        viewModelScope.launch { repository.endCall(callId, durationSec) }
    }

    // --- Scheduled, Devices, Backups, Reports ---

    fun scheduleMessage(convId: String, convTitle: String, text: String, sendAtMs: Long) {
        viewModelScope.launch {
            repository.scheduleMessage(convId, convTitle, text, sendAtMs)
                .onSuccess { _toastMessage.value = if (prefs.value.language == "ar") "تمت الجدولة" else "Scheduled" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun deleteScheduled(id: String) { viewModelScope.launch { repository.deleteScheduledMessage(id) } }
    fun linkDevice(name: String, platform: String) { viewModelScope.launch { repository.linkNewDevice(name, platform) } }
    fun revokeDevice(id: String) { viewModelScope.launch { repository.revokeDevice(id) } }
    fun unblockUser(uid: String) { viewModelScope.launch { repository.unblockUser(uid) } }
    fun createBackup() {
        viewModelScope.launch {
            val convCount = (conversationsState.value as? UiState.Success)?.data?.size ?: 0
            repository.createBackupMetadata(convCount, (convCount * 2048L).coerceAtLeast(1024L))
                .onSuccess { _toastMessage.value = if (prefs.value.language == "ar") "تم إنشاء نسخة مشفّرة" else "Encrypted backup saved" }
        }
    }
    fun clearCache() {
        viewModelScope.launch {
            repository.clearLocalCaches()
            _toastMessage.value = if (prefs.value.language == "ar") "تم مسح الذاكرة المؤقتة" else "Cache cleared"
        }
    }
    fun submitReport(targetType: String, targetId: String, reason: String, notes: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, reason, notes)
                .onSuccess { _toastMessage.value = if (prefs.value.language == "ar") "تم إرسال البلاغ للمراجعة" else "Report submitted" }
        }
    }

    // --- Dedicated Nabdh AI Assistant ---

    fun sendAiPrompt(prompt: String, image: Bitmap? = null) {
        if (prompt.isBlank() && image == null) return
        viewModelScope.launch {
            val history = if (prefs.value.aiMemoryEnabled) {
                (aiHistoryState.value as? UiState.Success)?.data?.map { it.role to it.text }.orEmpty()
            } else emptyList()

            val effectivePrompt = prompt.ifBlank {
                if (prefs.value.language == "ar") "حلل هذه الصورة واشرح محتواها باختصار." else "Analyze this image clearly and concisely."
            }
            if (prefs.value.aiMemoryEnabled) {
                repository.saveAiHistoryMessage("user", effectivePrompt, hasImage = image != null)
            }
            _aiUiState.value = AiUiState.Loading
            try {
                var finalText = ""
                aiRepository.streamChat(history, effectivePrompt, image).collect { partial ->
                    finalText = partial
                    _aiUiState.value = AiUiState.Streaming(partial)
                }
                if (finalText.isNotBlank()) {
                    _aiUiState.value = AiUiState.Success(finalText)
                    if (prefs.value.aiMemoryEnabled) {
                        repository.saveAiHistoryMessage("model", finalText)
                    }
                } else {
                    _aiUiState.value = AiUiState.Error("Empty AI response.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI Assistant streaming error", e)
                _aiUiState.value = AiUiState.Error(e.localizedMessage ?: "AI Assistant error")
            }
        }
    }

    fun clearAiMemory() {
        viewModelScope.launch {
            repository.clearAiHistory()
            _aiUiState.value = AiUiState.Idle
        }
    }

    suspend fun clearLocalOnSignOut() {
        repository.clearLocalCaches()
    }
}
