package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val phoneE164: String? = null,
    val countryCode: String = "+20",
    val email: String? = null,
    val about: String = "أستخدم نبض",
    val avatarUrl: String? = null,
    val language: String = "ar",
    val themeMode: String = "system",
    val privacyLastSeen: String = "contacts",
    val privacyPhoto: String = "everyone",
    val privacyAbout: String = "everyone",
    val privacyStatus: String = "contacts",
    val readReceipts: Boolean = true,
    val silenceUnknownCallers: Boolean = false,
    val chatLockEnabled: Boolean = false,
    val twoStepEnabled: Boolean = false,
    val enterToSend: Boolean = false,
    val muteAllMentions: Boolean = false,
    val aiMemoryEnabled: Boolean = true,
    val autoDownloadWifiOnly: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val about: String = "",
    val avatarUrl: String? = null,
    val onlineState: String = "ONLINE",
    val discoverable: Boolean = true,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactEntry(
    @DocumentId val id: String = "",
    val contactUid: String = "",
    val displayName: String = "",
    val username: String = "",
    val about: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedEntry(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LinkedDevice(
    @DocumentId val id: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val status: String = "ACTIVE",
    val lastActiveLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val hasImage: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduledMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val conversationTitle: String = "",
    val text: String = "",
    val sendAtEpochMs: Long = 0L,
    val timezoneId: String = "Africa/Cairo",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupMetadata(
    @DocumentId val id: String = "",
    val label: String = "",
    val encrypted: Boolean = true,
    val itemCount: Long = 0L,
    val sizeBytes: Long = 0L,
    val checksum: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val type: String = "DIRECT",
    val title: String = "",
    val description: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val onlyAdminsMessage: Boolean = false,
    val onlyAdminsEditInfo: Boolean = true,
    val disappearingSeconds: Long = 0L,
    val inviteCode: String = "",
    val communityId: String? = null,
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageType: String = "TEXT",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val pinnedMessageId: String? = null,
    val pinnedByUids: List<String> = emptyList(),
    val archivedByUids: List<String> = emptyList(),
    val mutedByUids: List<String> = emptyList(),
    val unreadUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Message(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderType: String = "USER",
    val clientMessageId: String = "",
    val text: String = "",
    val messageType: String = "TEXT",
    val replyToMessageId: String? = null,
    val replyToPreview: String? = null,
    val mentions: List<String> = emptyList(),
    val reactionSummary: String = "",
    val readByUids: List<String> = emptyList(),
    val starredByUids: List<String> = emptyList(),
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val deletedForAll: Boolean = false,
    val deletedForUids: List<String> = emptyList(),
    val viewOnceConsumedByUids: List<String> = emptyList(),
    val voiceDurationSec: Long = 0L,
    val mediaLabel: String? = null,
    val pollId: String? = null,
    val eventId: String? = null,
    val aiTriggerMessageId: String? = null,
    val status: String = "SENT",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Poll(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val creatorId: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val allowMultiple: Boolean = false,
    val anonymous: Boolean = false,
    val closed: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PollVote(
    @DocumentId val id: String = "",
    val voterId: String = "",
    val voterName: String = "",
    val selectedIndices: List<Long> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NabdhEvent(
    @DocumentId val id: String = "",
    val conversationId: String? = null,
    val creatorId: String = "",
    val title: String = "",
    val description: String = "",
    val locationText: String = "",
    val mapUrl: String? = null,
    val callLinkCode: String? = null,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 0L,
    val allowGuest: Boolean = true,
    val cancelled: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventRsvp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val status: String = "GOING",
    val guestsCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerId: String = "",
    val adminUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val groupIds: List<String> = emptyList(),
    val announcementConversationId: String? = null,
    val allowDiscussion: Boolean = true,
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val name: String = "",
    val handle: String = "",
    val description: String = "",
    val ownerId: String = "",
    val adminUids: List<String> = emptyList(),
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val verified: Boolean = false,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val authorId: String = "",
    val text: String = "",
    val postType: String = "TEXT",
    val reactionCount: Long = 0L,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val statusType: String = "TEXT",
    val text: String = "",
    val bgColorHex: String = "#036654",
    val privacy: String = "PUBLIC_CONTACTS",
    val viewerUids: List<String> = emptyList(),
    val likedByUids: List<String> = emptyList(),
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val title: String = "",
    val callType: String = "VOICE",
    val status: String = "ACTIVE",
    val participantUids: List<String> = emptyList(),
    val waitingUids: List<String> = emptyList(),
    val linkCall: Boolean = false,
    val linkCode: String? = null,
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CountryDialCode(
    val iso: String,
    val nameAr: String,
    val nameEn: String,
    val dialCode: String,
    val flagEmoji: String
)

val SUPPORTED_COUNTRIES = listOf(
    CountryDialCode("EG", "مصر", "Egypt", "+20", "🇪🇬"),
    CountryDialCode("SA", "السعودية", "Saudi Arabia", "+966", "🇸🇦"),
    CountryDialCode("AE", "الإمارات", "UAE", "+971", "🇦🇪"),
    CountryDialCode("KW", "الكويت", "Kuwait", "+965", "🇰🇼"),
    CountryDialCode("QA", "قطر", "Qatar", "+974", "🇶🇦"),
    CountryDialCode("BH", "البحرين", "Bahrain", "+973", "🇧🇭"),
    CountryDialCode("OM", "عُمان", "Oman", "+968", "🇴🇲"),
    CountryDialCode("JO", "الأردن", "Jordan", "+962", "🇯🇴"),
    CountryDialCode("LB", "لبنان", "Lebanon", "+961", "🇱🇧"),
    CountryDialCode("IQ", "العراق", "Iraq", "+964", "🇮🇶"),
    CountryDialCode("MA", "المغرب", "Morocco", "+212", "🇲🇦"),
    CountryDialCode("DZ", "الجزائر", "Algeria", "+213", "🇩🇿"),
    CountryDialCode("TN", "تونس", "Tunisia", "+216", "🇹🇳"),
    CountryDialCode("SD", "السودان", "Sudan", "+249", "🇸🇩"),
    CountryDialCode("US", "الولايات المتحدة", "United States", "+1", "🇺🇸"),
    CountryDialCode("GB", "المملكة المتحدة", "United Kingdom", "+44", "🇬🇧"),
    CountryDialCode("DE", "ألمانيا", "Germany", "+49", "🇩🇪"),
    CountryDialCode("FR", "فرنسا", "France", "+33", "🇫🇷"),
    CountryDialCode("TR", "تركيا", "Turkey", "+90", "🇹🇷")
)

fun isValidE164(phone: String): Boolean {
    return phone.isBlank() || Regex("^\\+[1-9]\\d{7,14}$").matches(phone.trim())
}
