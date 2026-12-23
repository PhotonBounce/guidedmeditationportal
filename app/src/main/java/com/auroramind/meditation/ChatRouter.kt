package com.auroramind.meditation

enum class ChatTopic {
    CRISIS, GREETING, SLEEP, FOCUS, RELAX, TINNITUS, BABY,
    MEDITATION, TECHNIQUES, VIP, RECOMMENDATION, POSITIVE, TIMER, AMBIENT, PLAY_REQUEST, GENERAL
}

/** Picks the topic of a chat message. Pure Kotlin so the rule order is unit-tested on the JVM. */
object ChatRouter {

    /**
     * Matches any of the given words or phrases as WHOLE words only: "hi" must not
     * match inside "this", nor "read" inside "already". Word forms are therefore
     * spelled out ("sleep(?:ing)?").
     */
    private fun words(vararg options: String) = Regex("\\b(?:${options.joinToString("|")})\\b")

    /** Checked in order; the first match wins. */
    private val RULES: List<Pair<ChatTopic, Regex>> = listOf(
        ChatTopic.GREETING to words(
            "hello+", "hi+", "hiya", "hey+", "yo", "sup", "good (?:morning|evening|night)"),
        ChatTopic.SLEEP to words(
            "sleep(?:s|y|ing|er|less|lessness)?", "asleep", "slept", "insomniac?", "bedtime",
            "tired(?:ness)?", "overtired", "fatigued?", "exhaust(?:ed|ing|ion)"),
        ChatTopic.FOCUS to words(
            "focus(?:ed|es|ing)?", "work(?:s|ed|ing)?", "homework", "stud(?:y|ies|ied|ying)",
            "concentrat(?:e|es|ed|ing|ion)", "productiv(?:e|ity)", "read(?:s|ing)?", "cod(?:e|ing)",
            "writ(?:e|ing)", "attention", "adhd"),
        ChatTopic.RELAX to words(
            "relax(?:ed|es|ing|ation)?", "calm(?:er|ed|ing|ness)?", "(?:de)?stress(?:ed|es|ful|ing)?",
            "anxiety", "anxious(?:ly|ness)?", "breathe", "unwind(?:ing)?", "rest(?:ed|ing|ful|less|lessness)?",
            "nervous(?:ness)?", "tense(?:d|ness)?", "tension", "panic(?:s|ky|ked|king)?"),
        ChatTopic.TINNITUS to words(
            "tinnitus", "ringing", "ear rings?", "hearing", "buzz(?:ing)? in"),
        ChatTopic.BABY to words(
            "bab(?:y|ies)", "infants?", "newborns?", "toddlers?", "child(?:ren)?", "kids?", "crying"),
        ChatTopic.MEDITATION to words(
            "meditat(?:e|es|ed|ing|ion|ions|ive|or)", "mindful(?:ly|ness)?", "yoga", "zen", "chakras?",
            "mantras?", "vipassana"),
        ChatTopic.TECHNIQUES to words(
            "techniques?", "breathwork", "breathing", "body scans?", "loving[- ]kindness",
            "visuali[sz]ations?"),
        ChatTopic.VIP to words(
            "vip", "upgrad(?:e|es|ed|ing)", "pro plan", "subscriptions?", "pricing", "plans",
            "costs?", "buy(?:ing)?", "purchas(?:e|es|ed|ing)"),
        ChatTopic.RECOMMENDATION to words(
            "recommend(?:s|ed|ation|ations)?", "suggest(?:s|ed|ion|ions)?", "what should", "which sounds?",
            "best sounds?", "what sounds?", "pick a sound", "help me choose"),
        ChatTopic.POSITIVE to words(
            "thanks?", "thank ?you", "thankful", "awesome", "great", "perfect(?:ly)?", "love it",
            "amazing", "nice(?:ly)?"),
        ChatTopic.TIMER to words("timers?", "how long", "duration", "how many minutes"),
        ChatTopic.AMBIENT to words(
            "tracks?", "sessions?", "library", "guided", "play ?lists?"),
        ChatTopic.PLAY_REQUEST to words("play it", "play that", "start it", "queue it")
    )

    fun topicOf(message: String): ChatTopic {
        // Safety first: no rule may be placed above this one.
        if (CrisisSupport.isCrisis(message)) return ChatTopic.CRISIS
        val lower = message.lowercase()
        return RULES.firstOrNull { (_, words) -> words.containsMatchIn(lower) }?.first
            ?: ChatTopic.GENERAL
    }
}
