package com.auroramind.meditation

enum class ChatTopic {
    CRISIS, GREETING, SLEEP, FOCUS, RELAX, TINNITUS, BABY,
    MEDITATION, TECHNIQUES, VIP, RECOMMENDATION, POSITIVE, TIMER, AMBIENT, PLAY_REQUEST, GENERAL
}

/** Picks the topic of a chat message. Pure Kotlin so the rule order is unit-tested on the JVM. */
object ChatRouter {

    /** Whole words only: "hi" must not match inside "this", nor "yo" inside "you". */
    private val GREETING =
        Regex("\\b(?:hello|hi+|hiya|hey+|yo|sup|good (?:morning|evening|night))\\b")

    fun topicOf(message: String): ChatTopic {
        val lower = message.lowercase().trim()
        return when {
            // Safety first: no rule may be placed above this one.
            CrisisSupport.isCrisis(message) -> ChatTopic.CRISIS
            GREETING.containsMatchIn(lower) -> ChatTopic.GREETING
            any(lower, "sleep", "insomnia", "cant sleep", "can't sleep", "falling asleep",
                "bedtime", "tired", "fatigue", "exhausted") ->
                ChatTopic.SLEEP
            any(lower, "focus", "work", "study", "concentrate", "productivity",
                "read", "code", "writing", "attention", "adhd") ->
                ChatTopic.FOCUS
            any(lower, "relax", "calm", "stress", "anxiety", "anxious", "breathe",
                "unwind", "rest", "nervous", "tense", "panic") ->
                ChatTopic.RELAX
            any(lower, "tinnitus", "ringing", "ear ring", "hearing", "buzz in") ->
                ChatTopic.TINNITUS
            any(lower, "baby", "infant", "newborn", "toddler", "child", "kids", "crying") ->
                ChatTopic.BABY
            any(lower, "meditat", "mindful", "yoga", "zen", "chakra", "mantra") ->
                ChatTopic.MEDITATION
            any(lower, "technique", "breathwork", "breathing", "body scan", "loving-kindness",
                "loving kindness", "visualization", "visualisation", "how do i meditate",
                "how to meditate", "types of meditation") ->
                ChatTopic.TECHNIQUES
            any(lower, "vip", "upgrade", "pro plan", "subscription", "pricing",
                "plans", "cost", "buy", "purchase") ->
                ChatTopic.VIP
            any(lower, "recommend", "suggest", "what should", "which sound",
                "best sound", "what sound", "pick a sound", "help me choose") ->
                ChatTopic.RECOMMENDATION
            any(lower, "thank", "thanks", "awesome", "great", "perfect",
                "love it", "amazing", "nice") ->
                ChatTopic.POSITIVE
            any(lower, "timer", "sleep timer", "how long", "duration", "how many minutes") ->
                ChatTopic.TIMER
            any(lower, "track", "tracks", "session", "sessions", "library", "guided",
                "which track", "what track", "play list", "playlist") ->
                ChatTopic.AMBIENT
            any(lower, "play it", "play that", "start it", "queue it") ->
                ChatTopic.PLAY_REQUEST
            else -> ChatTopic.GENERAL
        }
    }

    private fun any(input: String, vararg kws: String) = kws.any { input.contains(it) }
}
