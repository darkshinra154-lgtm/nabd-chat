package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.CachedConversationEntity
import com.example.data.local.CachedMessageEntity
import com.example.data.local.ChatDraftEntity
import com.example.data.local.NabdhLocalDao
import com.example.data.local.PendingOutboxEntity
import com.example.data.model.AiChatMessage
import com.example.data.model.BackupMetadata
import com.example.data.model.BlockedEntry
import com.example.data.model.CallRecord
import com.example.data.model.Channel
import com.example.data.model.ChannelPost
import com.example.data.model.Community
import com.example.data.model.ContactEntry
import com.example.data.model.Conversation
import com.example.data.model.EventRsvp
import com.example.data.model.LinkedDevice
import com.example.data.model.Message
import com.example.data.model.NabdhEvent
import com.example.data.model.Poll
import com.example.data.model.PollVote
import com.example.data.model.PublicProfile
import com.example.data.model.ScheduledMessage
import com.example.data.model.StatusUpdate
import com.example.data.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

class NabdhRepository(
    private val db: FirebaseFirestore,
    private val localDao: NabdhLocalDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, localDao: NabdhLocalDao) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDao
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { UUID.randomUUID().toString() }
    }

    private fun cleanMap(pairs: Map<String, Any?>): Map<String, Any> {
        @Suppress("UNCHECKED_CAST")
        return pairs.filterValues { it != null } as Map<String, Any>
    }

    private fun <T> Flow<T>.logAndRethrowFirestore(path: String, op: OperationType, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- User Account & Public Profile ---

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("users/$uid", OperationType.GET, uid)

    fun observePublicProfiles(uid: String): Flow<List<PublicProfile>> =
        db.collection("public_profiles")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("public_profiles", OperationType.LIST, uid)

    suspend fun saveUserProfile(
        displayName: String,
        username: String,
        countryCode: String,
        phoneE164: String?,
        about: String,
        language: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanName = displayName.trim().take(80)
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(40).ifBlank { "user_${uid.take(6)}" }
            require(cleanName.isNotEmpty()) { "Display name required" }

            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                val data = cleanMap(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "username" to cleanUsername,
                        "phoneE164" to phoneE164?.takeIf { it.isNotBlank() },
                        "countryCode" to countryCode,
                        "email" to auth.currentUser?.email,
                        "about" to about.trim().take(200),
                        "avatarUrl" to auth.currentUser?.photoUrl?.toString(),
                        "language" to language,
                        "themeMode" to "system",
                        "privacyLastSeen" to "contacts",
                        "privacyPhoto" to "everyone",
                        "privacyAbout" to "everyone",
                        "privacyStatus" to "contacts",
                        "readReceipts" to true,
                        "silenceUnknownCallers" to false,
                        "chatLockEnabled" to false,
                        "twoStepEnabled" to false,
                        "enterToSend" to false,
                        "muteAllMentions" to false,
                        "aiMemoryEnabled" to true,
                        "autoDownloadWifiOnly" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                userRef.set(data).await()
            } else {
                userRef.update(
                    cleanMap(
                        mapOf(
                            "displayName" to cleanName,
                            "username" to cleanUsername,
                            "phoneE164" to phoneE164?.takeIf { it.isNotBlank() },
                            "countryCode" to countryCode,
                            "about" to about.trim().take(200),
                            "language" to language,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            }

            val pubRef = db.collection("public_profiles").document(uid)
            val existingPub = pubRef.get().await()
            if (!existingPub.exists()) {
                pubRef.set(
                    cleanMap(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "username" to cleanUsername,
                            "about" to about.trim().take(200),
                            "avatarUrl" to auth.currentUser?.photoUrl?.toString(),
                            "onlineState" to "ONLINE",
                            "discoverable" to true,
                            "verified" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            } else {
                pubRef.update(
                    cleanMap(
                        mapOf(
                            "displayName" to cleanName,
                            "username" to cleanUsername,
                            "about" to about.trim().take(200),
                            "onlineState" to "ONLINE",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            }

            registerCurrentDevice()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateAccountFields(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun registerCurrentDevice() {
        val uid = auth.currentUser?.uid ?: return
        val deviceId = sanitizeId("android_${Build.MODEL}")
        val ref = db.collection("users").document(uid).collection("devices").document(deviceId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "deviceName" to "${Build.MANUFACTURER} ${Build.MODEL}".take(100),
                    "platform" to "Android ${Build.VERSION.RELEASE}",
                    "status" to "ACTIVE",
                    "lastActiveLabel" to "Online now",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "status" to "ACTIVE",
                    "lastActiveLabel" to "Online now",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeDevices(uid: String): Flow<List<LinkedDevice>> =
        db.collection("users").document(uid).collection("devices")
            .snapshots()
            .map { it.toObjects(LinkedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("users/$uid/devices", OperationType.LIST, uid)

    suspend fun linkNewDevice(deviceName: String, platform: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = sanitizeId("dev_${UUID.randomUUID().toString().take(8)}")
            db.collection("users").document(uid).collection("devices").document(id).set(
                mapOf(
                    "deviceName" to deviceName.trim().take(100),
                    "platform" to platform.trim().take(40),
                    "status" to "ACTIVE",
                    "lastActiveLabel" to "Linked via QR",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/devices")
            Result.failure(e)
        }
    }

    suspend fun revokeDevice(deviceId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("devices").document(deviceId)
                .update(mapOf("status" to "REVOKED", "lastActiveLabel" to "Revoked", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/devices/$deviceId")
            Result.failure(e)
        }
    }

    // --- Contacts & Blocked ---

    fun observeContacts(uid: String): Flow<List<ContactEntry>> =
        db.collection("users").document(uid).collection("contacts")
            .snapshots()
            .map { it.toObjects(ContactEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("users/$uid/contacts", OperationType.LIST, uid)

    suspend fun addContact(profile: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cid = sanitizeId(profile.userId)
            db.collection("users").document(uid).collection("contacts").document(cid).set(
                mapOf(
                    "contactUid" to profile.userId,
                    "displayName" to profile.displayName.take(80),
                    "username" to profile.username.take(40),
                    "about" to profile.about.take(200),
                    "favorite" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/contacts")
            Result.failure(e)
        }
    }

    fun observeBlocked(uid: String): Flow<List<BlockedEntry>> =
        db.collection("users").document(uid).collection("blocked")
            .snapshots()
            .map { it.toObjects(BlockedEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("users/$uid/blocked", OperationType.LIST, uid)

    suspend fun blockUser(blockedUid: String, reason: String = "Blocked by user"): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("blocked").document(sanitizeId(blockedUid)).set(
                mapOf(
                    "blockedUid" to blockedUid,
                    "reason" to reason.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/blocked")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("blocked").document(sanitizeId(blockedUid)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/blocked/$blockedUid")
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
                try {
                    localDao.upsertConversations(
                        list.map { c ->
                            CachedConversationEntity(
                                id = c.id,
                                title = c.title,
                                type = c.type,
                                lastMessageText = c.lastMessageText,
                                lastMessageEpochMs = c.lastMessageAt?.toDate()?.time ?: 0L,
                                unreadCount = if (c.unreadUids.contains(uid)) 1 else 0
                            )
                        }
                    )
                } catch (_: Exception) { }
                list
            }
            .logAndRethrowFirestore("conversations", OperationType.LIST, uid)

    fun observeMessages(conversationId: String, uid: String): Flow<List<Message>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Message::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                try {
                    localDao.upsertMessages(
                        list.map { m ->
                            CachedMessageEntity(
                                id = m.id,
                                conversationId = m.conversationId,
                                senderName = m.senderName,
                                senderType = m.senderType,
                                text = m.text,
                                status = m.status,
                                createdEpochMs = m.createdAt?.toDate()?.time ?: 0L
                            )
                        }
                    )
                } catch (_: Exception) { }
                list
            }
            .logAndRethrowFirestore("conversations/$conversationId/messages", OperationType.LIST, uid)

    fun observeOutbox(): Flow<List<PendingOutboxEntity>> = localDao.observeOutbox()

    suspend fun getDraft(conversationId: String): String = localDao.getDraft(conversationId)?.draftText.orEmpty()

    suspend fun saveDraft(conversationId: String, text: String) {
        if (text.isBlank()) localDao.clearDraft(conversationId)
        else localDao.saveDraft(ChatDraftEntity(conversationId, text, System.currentTimeMillis()))
    }

    suspend fun createConversation(
        type: String,
        title: String,
        description: String,
        otherMemberUids: List<String>,
        communityId: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val convId = sanitizeId("${type.lowercase()}_${UUID.randomUUID().toString().take(12)}")
            val allMembers = (listOf(uid) + otherMemberUids).distinct().take(50)
            val inviteCode = "nbd-${UUID.randomUUID().toString().take(8)}"
            val payload = cleanMap(
                mapOf(
                    "type" to type,
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(500),
                    "ownerId" to uid,
                    "memberUids" to allMembers,
                    "adminUids" to listOf(uid),
                    "onlyAdminsMessage" to (type == "ANNOUNCEMENT"),
                    "onlyAdminsEditInfo" to true,
                    "disappearingSeconds" to 0L,
                    "inviteCode" to inviteCode,
                    "communityId" to communityId,
                    "lastMessageText" to "",
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to "TEXT",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "pinnedByUids" to emptyList<String>(),
                    "archivedByUids" to emptyList<String>(),
                    "mutedByUids" to emptyList<String>(),
                    "unreadUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            db.collection("conversations").document(convId).set(payload).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        senderType: String = "USER",
        mentions: List<String> = emptyList(),
        replyToMessageId: String? = null,
        replyToPreview: String? = null,
        voiceDurationSec: Long = 0L,
        mediaLabel: String? = null,
        pollId: String? = null,
        eventId: String? = null,
        aiTriggerMessageId: String? = null,
        clientMessageId: String = UUID.randomUUID().toString()
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeMsgId = sanitizeId(
            if (aiTriggerMessageId != null) "ai_reply_${aiTriggerMessageId}" else "m_${clientMessageId}"
        )
        return try {
            val payload = cleanMap(
                mapOf(
                    "conversationId" to conversation.id,
                    "senderId" to uid,
                    "senderName" to senderName.take(80).ifBlank { "User" },
                    "senderType" to senderType,
                    "clientMessageId" to clientMessageId.take(128),
                    "text" to text.take(6000),
                    "messageType" to messageType,
                    "replyToMessageId" to replyToMessageId,
                    "replyToPreview" to replyToPreview?.take(240),
                    "mentions" to mentions.distinct().take(25),
                    "reactionSummary" to "",
                    "readByUids" to listOf(uid),
                    "starredByUids" to emptyList<String>(),
                    "pinned" to false,
                    "edited" to false,
                    "deletedForAll" to false,
                    "deletedForUids" to emptyList<String>(),
                    "viewOnceConsumedByUids" to emptyList<String>(),
                    "voiceDurationSec" to voiceDurationSec,
                    "mediaLabel" to mediaLabel?.take(120),
                    "pollId" to pollId,
                    "eventId" to eventId,
                    "aiTriggerMessageId" to aiTriggerMessageId,
                    "status" to "SENT",
                    "memberUids" to conversation.memberUids.take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val convRef = db.collection("conversations").document(conversation.id)
            convRef.collection("messages").document(safeMsgId).set(payload).await()
            val preview = when (messageType) {
                "VOICE" -> "🎤 Voice (${voiceDurationSec}s)"
                "IMAGE" -> "🖼️ ${text.ifBlank { mediaLabel ?: "Photo" }}"
                "VIEW_ONCE" -> "① View once"
                "POLL" -> "📊 $text"
                "EVENT" -> "📅 $text"
                else -> text.take(160)
            }
            convRef.update(
                mapOf(
                    "lastMessageText" to preview.take(400),
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to messageType,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadUids" to conversation.memberUids.filter { it != uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            localDao.removeOutbox(clientMessageId)
            localDao.clearDraft(conversation.id)
            Result.success(safeMsgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (senderType == "USER") {
                try {
                    localDao.enqueueOutbox(
                        PendingOutboxEntity(
                            clientMessageId = clientMessageId,
                            conversationId = conversation.id,
                            text = text,
                            messageType = messageType,
                            mentionsCsv = mentions.joinToString(","),
                            replyToMessageId = replyToMessageId,
                            replyToPreview = replyToPreview,
                            createdEpochMs = System.currentTimeMillis()
                        )
                    )
                } catch (_: Exception) { }
            }
            handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages/$safeMsgId")
            Result.failure(e)
        }
    }

    suspend fun toggleMessageReaction(conversationId: String, message: Message, emoji: String): Result<Unit> {
        return try {
            requireUserId()
            val current = message.reactionSummary
            val next = if (current == emoji) "" else emoji
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(mapOf("reactionSummary" to next, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun editMessage(conversationId: String, messageId: String, newText: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(mapOf("text" to newText.trim().take(6000), "edited" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForAll(conversationId: String, messageId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(mapOf("deletedForAll" to true, "text" to "", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun toggleStarMessage(conversationId: String, message: Message): Result<Unit> {
        return try {
            val uid = requireUserId()
            val updated = if (message.starredByUids.contains(uid)) message.starredByUids - uid else message.starredByUids + uid
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(mapOf("starredByUids" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun togglePinMessage(conversationId: String, message: Message): Result<Unit> {
        return try {
            requireUserId()
            val newPin = !message.pinned
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(mapOf("pinned" to newPin, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            db.collection("conversations").document(conversationId)
                .update(cleanMap(mapOf("pinnedMessageId" to if (newPin) message.id else "", "updatedAt" to FieldValue.serverTimestamp())))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (!conversation.unreadUids.contains(uid)) return Result.success(Unit)
        return try {
            db.collection("conversations").document(conversation.id)
                .update(mapOf("unreadUids" to (conversation.unreadUids - uid), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    suspend fun consumeViewOnce(conversationId: String, message: Message): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (message.viewOnceConsumedByUids.contains(uid)) return Result.success(Unit)
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(mapOf("viewOnceConsumedByUids" to (message.viewOnceConsumedByUids + uid), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun updateConversationToggle(conversation: Conversation, field: String, enable: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val currentList = when (field) {
                "pinnedByUids" -> conversation.pinnedByUids
                "archivedByUids" -> conversation.archivedByUids
                "mutedByUids" -> conversation.mutedByUids
                else -> emptyList()
            }
            val nextList = if (enable) (currentList + uid).distinct() else currentList - uid
            db.collection("conversations").document(conversation.id)
                .update(mapOf(field to nextList, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    suspend fun updateGroupSettings(
        conversationId: String,
        title: String,
        description: String,
        onlyAdminsMessage: Boolean,
        disappearingSeconds: Long
    ): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(500),
                    "onlyAdminsMessage" to onlyAdminsMessage,
                    "disappearingSeconds" to disappearingSeconds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    // --- Polls ---

    fun observePolls(uid: String): Flow<List<Poll>> =
        db.collection("polls")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(Poll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("polls", OperationType.LIST, uid)

    fun observePollVotes(pollId: String, uid: String): Flow<List<PollVote>> =
        db.collection("polls").document(pollId).collection("votes")
            .snapshots()
            .map { it.toObjects(PollVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("polls/$pollId/votes", OperationType.LIST, uid)

    suspend fun createPollInConversation(
        conversation: Conversation,
        senderName: String,
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        anonymous: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val pollId = sanitizeId("poll_${UUID.randomUUID().toString().take(10)}")
            db.collection("polls").document(pollId).set(
                mapOf(
                    "conversationId" to conversation.id,
                    "creatorId" to uid,
                    "question" to question.trim().take(300),
                    "options" to options.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(10),
                    "allowMultiple" to allowMultiple,
                    "anonymous" to anonymous,
                    "closed" to false,
                    "memberUids" to conversation.memberUids.take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = question.trim(),
                messageType = "POLL",
                pollId = pollId
            )
            Result.success(pollId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "polls")
            Result.failure(e)
        }
    }

    suspend fun votePoll(pollId: String, voterName: String, selectedIndices: List<Int>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("polls").document(pollId).collection("votes").document(sanitizeId(uid)).set(
                mapOf(
                    "voterId" to uid,
                    "voterName" to voterName.take(80),
                    "selectedIndices" to selectedIndices.map { it.toLong() }.take(10),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "polls/$pollId/votes/$uid")
            Result.failure(e)
        }
    }

    // --- Events ---

    fun observeEvents(uid: String): Flow<List<NabdhEvent>> =
        db.collection("events")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(NabdhEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.startTimeMs }
            }
            .logAndRethrowFirestore("events", OperationType.LIST, uid)

    fun observeEventRsvps(eventId: String, uid: String): Flow<List<EventRsvp>> =
        db.collection("events").document(eventId).collection("rsvps")
            .snapshots()
            .map { it.toObjects(EventRsvp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("events/$eventId/rsvps", OperationType.LIST, uid)

    suspend fun createEvent(
        title: String,
        description: String,
        locationText: String,
        startTimeMs: Long,
        allowGuest: Boolean,
        conversation: Conversation? = null,
        senderName: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val eventId = sanitizeId("ev_${UUID.randomUUID().toString().take(10)}")
            val members = conversation?.memberUids ?: listOf(uid)
            db.collection("events").document(eventId).set(
                cleanMap(
                    mapOf(
                        "conversationId" to conversation?.id,
                        "creatorId" to uid,
                        "title" to title.trim().take(120),
                        "description" to description.trim().take(600),
                        "locationText" to locationText.trim().take(200),
                        "callLinkCode" to "nbd-call-${eventId.takeLast(6)}",
                        "startTimeMs" to startTimeMs,
                        "endTimeMs" to (startTimeMs + 3_600_000L),
                        "allowGuest" to allowGuest,
                        "cancelled" to false,
                        "memberUids" to members.take(50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            if (conversation != null) {
                sendMessage(conversation, senderName, title.trim(), messageType = "EVENT", eventId = eventId)
            }
            Result.success(eventId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "events")
            Result.failure(e)
        }
    }

    suspend fun rsvpEvent(eventId: String, displayName: String, status: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("events").document(eventId).collection("rsvps").document(sanitizeId(uid)).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(80),
                    "status" to status,
                    "guestsCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "events/$eventId/rsvps/$uid")
            Result.failure(e)
        }
    }

    // --- Communities ---

    fun observeCommunities(uid: String): Flow<List<Community>> =
        db.collection("communities")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { it.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrowFirestore("communities", OperationType.LIST, uid)

    suspend fun createCommunity(name: String, description: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val comId = sanitizeId("com_${UUID.randomUUID().toString().take(10)}")
            val annResult = createConversation("ANNOUNCEMENT", "$name — الإعلانات", description, emptyList(), comId)
            val annId = annResult.getOrNull()
            db.collection("communities").document(comId).set(
                cleanMap(
                    mapOf(
                        "name" to name.trim().take(120),
                        "description" to description.trim().take(500),
                        "ownerId" to uid,
                        "adminUids" to listOf(uid),
                        "memberUids" to listOf(uid),
                        "groupIds" to if (annId != null) listOf(annId) else emptyList<String>(),
                        "announcementConversationId" to annId,
                        "allowDiscussion" to true,
                        "inviteCode" to "nbd-com-${comId.takeLast(6)}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            Result.success(comId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "communities")
            Result.failure(e)
        }
    }

    // --- Channels ---

    fun observeChannels(uid: String): Flow<List<Channel>> =
        db.collection("channels")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.followerCount }
            }
            .logAndRethrowFirestore("channels", OperationType.LIST, uid)

    fun observeChannelPosts(channelId: String, uid: String): Flow<List<ChannelPost>> =
        db.collection("channels").document(channelId).collection("posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(ChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrowFirestore("channels/$channelId/posts", OperationType.LIST, uid)

    suspend fun createChannel(name: String, handle: String, description: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val chId = sanitizeId("ch_${UUID.randomUUID().toString().take(10)}")
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(50).ifBlank { chId }
            db.collection("channels").document(chId).set(
                mapOf(
                    "name" to name.trim().take(120),
                    "handle" to cleanHandle,
                    "description" to description.trim().take(500),
                    "ownerId" to uid,
                    "adminUids" to listOf(uid),
                    "followerUids" to listOf(uid),
                    "followerCount" to 1L,
                    "verified" to false,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(chId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "channels")
            Result.failure(e)
        }
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val already = channel.followerUids.contains(uid)
            val nextUids = if (already) channel.followerUids - uid else (channel.followerUids + uid).distinct()
            val nextCount = (channel.followerCount + if (already) -1L else 1L).coerceAtLeast(0L)
            db.collection("channels").document(channel.id).update(
                mapOf("followerUids" to nextUids, "followerCount" to nextCount, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "channels/${channel.id}")
            Result.failure(e)
        }
    }

    suspend fun publishChannelPost(channelId: String, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val postId = sanitizeId("post_${UUID.randomUUID().toString().take(10)}")
            db.collection("channels").document(channelId).collection("posts").document(postId).set(
                mapOf(
                    "channelId" to channelId,
                    "authorId" to uid,
                    "text" to text.trim().take(4000),
                    "postType" to "TEXT",
                    "reactionCount" to 0L,
                    "pinned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "channels/$channelId/posts")
            Result.failure(e)
        }
    }

    // --- Statuses (24h ephemeral stories) ---

    fun observeStatuses(uid: String): Flow<List<StatusUpdate>> =
        db.collection("statuses")
            .whereEqualTo("privacy", "PUBLIC_CONTACTS")
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMs > now }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrowFirestore("statuses", OperationType.LIST, uid)

    suspend fun postStatus(authorName: String, text: String, bgColorHex: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val statusId = sanitizeId("st_${UUID.randomUUID().toString().take(10)}")
            db.collection("statuses").document(statusId).set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.take(80),
                    "statusType" to "TEXT",
                    "text" to text.trim().take(700),
                    "bgColorHex" to bgColorHex.take(12),
                    "privacy" to "PUBLIC_CONTACTS",
                    "viewerUids" to emptyList<String>(),
                    "likedByUids" to emptyList<String>(),
                    "expiresAtMs" to (System.currentTimeMillis() + 86_400_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "statuses")
            Result.failure(e)
        }
    }

    suspend fun markStatusViewedAndToggleLike(status: StatusUpdate, toggleLike: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val nextViews = (status.viewerUids + uid).distinct().take(50)
            val nextLikes = if (toggleLike) {
                if (status.likedByUids.contains(uid)) status.likedByUids - uid else (status.likedByUids + uid).distinct().take(50)
            } else status.likedByUids
            db.collection("statuses").document(status.id).update(
                mapOf("viewerUids" to nextViews, "likedByUids" to nextLikes, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "statuses/${status.id}")
            Result.failure(e)
        }
    }

    // --- Calls & Call Links ---

    fun observeCalls(uid: String): Flow<List<CallRecord>> =
        db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrowFirestore("calls", OperationType.LIST, uid)

    suspend fun createCall(
        callerName: String,
        title: String,
        callType: String,
        participantUids: List<String>,
        linkCall: Boolean = false
    ): Result<CallRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val callId = sanitizeId("call_${UUID.randomUUID().toString().take(10)}")
            val code = if (linkCall) "nbd-${UUID.randomUUID().toString().take(8)}" else null
            val participants = (listOf(uid) + participantUids).distinct().take(50)
            db.collection("calls").document(callId).set(
                cleanMap(
                    mapOf(
                        "callerId" to uid,
                        "callerName" to callerName.take(80),
                        "title" to title.take(120),
                        "callType" to callType,
                        "status" to if (linkCall) "ACTIVE" else "RINGING",
                        "participantUids" to participants,
                        "waitingUids" to emptyList<String>(),
                        "linkCall" to linkCall,
                        "linkCode" to code,
                        "durationSec" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            Result.success(
                CallRecord(
                    id = callId,
                    callerId = uid,
                    callerName = callerName,
                    title = title,
                    callType = callType,
                    status = if (linkCall) "ACTIVE" else "RINGING",
                    participantUids = participants,
                    linkCall = linkCall,
                    linkCode = code
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "calls")
            Result.failure(e)
        }
    }

    suspend fun endCall(callId: String, durationSec: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("calls").document(callId).update(
                mapOf("status" to "ENDED", "durationSec" to durationSec.coerceAtLeast(0L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
            Result.failure(e)
        }
    }

    // --- Personal AI History ---

    fun observeAiHistory(uid: String): Flow<List<AiChatMessage>> =
        db.collection("users").document(uid).collection("ai_messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(AiChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrowFirestore("users/$uid/ai_messages", OperationType.LIST, uid)

    suspend fun saveAiHistoryMessage(role: String, text: String, hasImage: Boolean = false): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = sanitizeId("ai_${UUID.randomUUID().toString().take(12)}")
            db.collection("users").document(uid).collection("ai_messages").document(id).set(
                mapOf(
                    "role" to role,
                    "text" to text.take(8000),
                    "hasImage" to hasImage,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/ai_messages")
            Result.failure(e)
        }
    }

    suspend fun clearAiHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val snap = db.collection("users").document(uid).collection("ai_messages").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/ai_messages")
            Result.failure(e)
        }
    }

    // --- Scheduled Messages ---

    fun observeScheduledMessages(uid: String): Flow<List<ScheduledMessage>> =
        db.collection("users").document(uid).collection("scheduled_messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(ScheduledMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sendAtEpochMs }
            }
            .logAndRethrowFirestore("users/$uid/scheduled_messages", OperationType.LIST, uid)

    suspend fun scheduleMessage(conversationId: String, conversationTitle: String, text: String, sendAtEpochMs: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = sanitizeId("sch_${UUID.randomUUID().toString().take(10)}")
            db.collection("users").document(uid).collection("scheduled_messages").document(id).set(
                mapOf(
                    "conversationId" to conversationId,
                    "conversationTitle" to conversationTitle.take(120),
                    "text" to text.trim().take(4000),
                    "sendAtEpochMs" to sendAtEpochMs,
                    "timezoneId" to java.util.TimeZone.getDefault().id,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/scheduled_messages")
            Result.failure(e)
        }
    }

    suspend fun deleteScheduledMessage(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("scheduled_messages").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/scheduled_messages/$id")
            Result.failure(e)
        }
    }

    // --- Backups Metadata (no raw secret keys stored) ---

    fun observeBackups(uid: String): Flow<List<BackupMetadata>> =
        db.collection("users").document(uid).collection("backups")
            .snapshots()
            .map { snap ->
                snap.toObjects(BackupMetadata::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logAndRethrowFirestore("users/$uid/backups", OperationType.LIST, uid)

    suspend fun createBackupMetadata(itemCount: Int, sizeBytes: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = sanitizeId("bkp_${UUID.randomUUID().toString().take(8)}")
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$uid:$itemCount:$sizeBytes:${System.currentTimeMillis()}".toByteArray())
                .joinToString("") { "%02x".format(it) }.take(24)
            db.collection("users").document(uid).collection("backups").document(id).set(
                mapOf(
                    "label" to "Encrypted Snapshot ($itemCount items)",
                    "encrypted" to true,
                    "itemCount" to itemCount.toLong(),
                    "sizeBytes" to sizeBytes,
                    "checksum" to digest,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/backups")
            Result.failure(e)
        }
    }

    // --- Reports ---

    suspend fun submitReport(targetType: String, targetId: String, reason: String, notes: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = sanitizeId("rep_${UUID.randomUUID().toString().take(10)}")
            db.collection("reports").document(id).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "reason" to reason.take(200),
                    "notes" to notes.take(1000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    suspend fun clearLocalCaches() {
        localDao.clearConversations()
        localDao.clearMessages()
        localDao.clearAllDrafts()
    }
}
