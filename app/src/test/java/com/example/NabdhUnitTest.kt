package com.example

import com.example.data.model.Message
import com.example.data.model.isValidE164
import com.example.data.repository.AI_MENTION_ID
import com.example.data.repository.AiMentionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NabdhUnitTest {

    @Test
    fun shouldTriggerAiReply_onStructuredMention() {
        val trigger = Message(
            id = "m1",
            senderType = "USER",
            senderName = "Ahmad",
            text = "@AI لخّص النقاط المهمة",
            mentions = listOf(AI_MENTION_ID)
        )
        assertTrue(AiMentionEngine.shouldTriggerAiReply(trigger, emptyList()))
    }

    @Test
    fun shouldTriggerAiReply_onReplyToAiMessage() {
        val aiPrev = Message(id = "ai1", senderType = "AI", text = "إجابة سابقة")
        val reply = Message(
            id = "m2",
            senderType = "USER",
            senderName = "Sara",
            text = "وضح أكثر لو سمحت",
            replyToMessageId = "ai1"
        )
        assertTrue(AiMentionEngine.shouldTriggerAiReply(reply, listOf(aiPrev), replyTarget = aiPrev))
    }

    @Test
    fun shouldIgnoreNormalGroupMessageWithoutMention() {
        val normal = Message(id = "m3", senderType = "USER", text = "صباح الخير للجميع")
        assertFalse(AiMentionEngine.shouldTriggerAiReply(normal, emptyList()))
    }

    @Test
    fun shouldPreventSelfReplyLoopForAiAndSystem() {
        val aiMsg = Message(
            id = "m4",
            senderType = "AI",
            text = "@AI test",
            mentions = listOf(AI_MENTION_ID)
        )
        val systemMsg = Message(
            id = "m5",
            senderType = "SYSTEM",
            text = "@AI system",
            mentions = listOf(AI_MENTION_ID)
        )
        assertFalse(AiMentionEngine.shouldTriggerAiReply(aiMsg, emptyList()))
        assertFalse(AiMentionEngine.shouldTriggerAiReply(systemMsg, emptyList()))
    }

    @Test
    fun shouldDeduplicateAlreadyRepliedTriggerMessage() {
        val trigger = Message(
            id = "m6",
            senderType = "USER",
            text = "@AI hello",
            mentions = listOf(AI_MENTION_ID)
        )
        val existingAiReply = Message(
            id = "ai_reply_m6",
            senderType = "AI",
            aiTriggerMessageId = "m6",
            text = "Hi!"
        )
        assertFalse(AiMentionEngine.shouldTriggerAiReply(trigger, listOf(existingAiReply)))
    }

    @Test
    fun stripAiMention_removesArabicAndEnglishTokens() {
        assertEquals("ما هي عاصمة مصر؟", AiMentionEngine.stripAiMention("@AI ما هي عاصمة مصر؟"))
        assertEquals("اشرح المفهوم", AiMentionEngine.stripAiMention("@نبض اشرح المفهوم"))
        assertEquals("Plan trip", AiMentionEngine.stripAiMention("@Nabdh AI Plan trip"))
    }

    @Test
    fun buildMinimalGroupPrompt_onlyIncludesTriggerAndQuotedReply() {
        val quoted = Message(id = "q1", senderType = "USER", text = "موعد الاجتماع الساعة 5")
        val trigger = Message(
            id = "t1",
            senderName = "Mona",
            senderType = "USER",
            text = "@AI أعد صياغة الموعد",
            mentions = listOf(AI_MENTION_ID)
        )
        val prompt = AiMentionEngine.buildMinimalGroupPrompt(trigger, quoted, "ar")
        assertTrue(prompt.contains("موعد الاجتماع الساعة 5"))
        assertTrue(prompt.contains("أعد صياغة الموعد"))
        assertTrue(prompt.contains("Mona"))
    }

    @Test
    fun validateE164PhoneNumbers() {
        assertTrue(isValidE164(""))
        assertTrue(isValidE164("+201001234567"))
        assertTrue(isValidE164("+966501234567"))
        assertFalse(isValidE164("01001234567"))
        assertFalse(isValidE164("+0123456"))
        assertFalse(isValidE164("abc"))
    }
}
