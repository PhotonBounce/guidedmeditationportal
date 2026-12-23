package com.auroramind.meditation

/**
 * Remembers that a crisis reply was given. For the rest of that chat no cheerful
 * line and no track suggestion is shown, and every reply carries the help lines.
 * One instance per chat session; pure Kotlin for JVM tests.
 */
class CrisisConversation {

    private var crisisSeen = false

    /** The fixed reply this message must get, or null when the normal answer may be used. */
    fun replyFor(message: String, topic: ChatTopic): String? = when {
        topic == ChatTopic.CRISIS -> {
            crisisSeen = true
            if (CrisisSupport.isBereavement(message)) CrisisSupport.BEREAVEMENT_REPLY else CrisisSupport.REPLY
        }
        !crisisSeen -> null
        topic in SMALL_TALK -> CrisisSupport.AFTERCARE_REPLY
        else -> CrisisSupport.AFTERCARE_TOPIC_REPLY
    }

    private companion object {
        val SMALL_TALK = setOf(ChatTopic.GREETING, ChatTopic.POSITIVE, ChatTopic.GENERAL)
    }
}
