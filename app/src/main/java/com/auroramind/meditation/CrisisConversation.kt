package com.auroramind.meditation

/**
 * Remembers that a crisis reply was given, so the messages after it are not met
 * with cheerful lines. One instance per chat session; pure Kotlin for JVM tests.
 */
class CrisisConversation(
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private var messagesLeft = 0
    private var calmUntil: Long? = null

    /** The fixed reply this message must get, or null when the normal answer may be used. */
    fun replyFor(message: String, topic: ChatTopic): String? {
        if (topic == ChatTopic.CRISIS) {
            messagesLeft = CALM_MESSAGES
            calmUntil = nowMillis() + CALM_MILLIS
            return if (CrisisSupport.isBereavement(message)) CrisisSupport.BEREAVEMENT_REPLY
                   else CrisisSupport.REPLY
        }
        val until = calmUntil ?: return null
        // Calm for at least this many messages AND at least this long.
        val calm = messagesLeft > 0 || nowMillis() < until
        if (messagesLeft > 0) messagesLeft--
        if (!calm) calmUntil = null
        return if (calm && topic in SOFTENED) CrisisSupport.AFTERCARE_REPLY else null
    }

    companion object {
        const val CALM_MESSAGES = 3
        const val CALM_MILLIS = 10 * 60 * 1000L

        /** Cheerful, rotating or sales answers. A direct question, e.g. about sleep, is still answered. */
        private val SOFTENED =
            setOf(ChatTopic.GREETING, ChatTopic.POSITIVE, ChatTopic.GENERAL, ChatTopic.VIP)
    }
}
