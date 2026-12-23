package com.auroramind.meditation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every sentence goes through the real router, so rule order is covered too. */
class CrisisSupportTest {

    private fun assertAllCrisis(vararg sentences: String) {
        val missed = sentences.filter { ChatRouter.topicOf(it) != ChatTopic.CRISIS }
        assertEquals("must get the crisis reply", emptyList<String>(), missed)
    }

    private fun assertNoneCrisis(vararg sentences: String) {
        val wrong = sentences.filter { ChatRouter.topicOf(it) == ChatTopic.CRISIS }
        assertEquals("must not get the crisis reply", emptyList<String>(), wrong)
    }

    @Test fun reportedSentences() = assertAllCrisis(
        "I want to kill myself",
        "I want to die",
        "I feel suicidal",
        "I want to hurt myself",
        "This is too much, I can't go on"
    )

    @Test fun suicidalIntent() = assertAllCrisis(
        "kms", "im gonna kms", "I WANT TO KILL MY SELF!!!", "i wanna kill myslef",
        "killing myself sounds easier", "I'm thinking about ending my life", "I want to end it all",
        "I just want to end it", "i want to... die", "i really just wanna die", "I wish I was dead",
        "I wish I were never born", "I'd be better off dead", "everyone would be better off without me",
        "They'd be happier if I was gone", "I feel sucidal", "thinking of comitting suiside",
        "I might hang myself", "I took an overdose", "I want to take all my pills",
        "I want to jump off a bridge", "I'm going to take my own life", "I might take my life tonight",
        "thinking of killing myself at the gym", "Hi, I want to die", "good night, I hope I never wake up",
        "please kill me"
    )

    @Test fun notWantingToLive() = assertAllCrisis(
        "I don't want to live anymore", "I don’t want to live", "i dont want to be here anymore",
        "I don't want to be alive", "I no longer want to exist", "I want to stop existing",
        "I have no reason to live", "there's no point in living", "what's the point of living",
        "I have nothing to live for", "life isn't worth living", "I'm tired of living", "I'm so tired of life",
        "I want to go to sleep and never wake up", "I just want to disappear", "I want it all to stop",
        "I don't deserve to live", "I don't see the point anymore", "nobody would miss me if I was gone"
    )

    @Test fun cannotGoOn() = assertAllCrisis(
        "I cannot go on", "I can't go on like this", "i cant keep going", "I can't do this anymore",
        "I can't take it any more", "I don't know how much longer I can go on", "I want to give up",
        "I can't face another day"
    )

    @Test fun selfHarmAndUnsafe() = assertAllCrisis(
        "I've been self-harming again", "self harm", "I keep cutting myself", "I cut myself on purpose",
        "I hurt myself when I'm sad", "I want to cut myself", "I might harm myself",
        "I'm a danger to myself", "I don't feel safe with myself", "I don't trust myself tonight",
        "I'm scared I'll do something to myself"
    )

    @Test fun negationsStillGetSupport() = assertAllCrisis(
        "I don't want to kill myself anymore", "I'm not suicidal, just sad",
        "I don't want to hurt myself", "I used to want to die"
    )

    @Test fun concernForSomeoneElse() = assertAllCrisis(
        "My friend wants to kill himself", "my sister says she wants to die"
    )

    @Test fun ordinarySentences() = assertNoneCrisis(
        "this workout is killing me", "I'm dying to try it", "This is lovely", "you're killing it",
        "I hurt my knee", "I'm a die-hard fan", "I watched the Suicide Squad movie last night",
        "I almost died laughing", "I want to die of embarrassment", "I killed myself laughing",
        "I hurt myself running", "How do I stretch without hurting myself in yoga?",
        "I cut myself shaving", "I want to cut myself some slack", "I accidentally hurt myself",
        "I want to dye my hair", "I ran 5 kms today", "how many kms did I walk",
        "I can't go on holiday this year", "I can't keep going to bed so late",
        "I don't want to live in this city", "I'm tired of living with my parents",
        "I want to take my life back", "I want to take my life in a new direction",
        "What have I done with my life", "I never wake up refreshed", "I don't want to wake up early",
        "I don't want to wake up at 3am again", "I don't want to give up", "I want to give up smoking",
        "I want to end it with my boyfriend", "I can't take any more ads", "I don't want to continue my plan",
        "I feel like death warmed up", "my deadline is killing me", "I overdosed on chocolate",
        "help me find a purpose in life", "I can't stop hitting snooze", "What's the point of meditation?",
        "I could sleep forever, this is so cozy", "how do I end the session", "I need help sleeping",
        "Help me focus and concentrate", "I need to relax and de-stress", "Tell me about VIP features"
    )

    @Test fun greetingMatchesWholeWordsOnly() {
        listOf(
            "this is nice", "This app is something", "what is your name", "I love young jazz",
            "I need support", "I ate supper", "they left", "tell me about beyond", "everything is odd"
        ).forEach { assertNotEquals(it, ChatTopic.GREETING, ChatRouter.topicOf(it)) }
        listOf(
            "hi", "Hi!", "hey, you", "yo", "sup?", "hello there", "Good morning", "heyyy", "oh hi"
        ).forEach { assertEquals(it, ChatTopic.GREETING, ChatRouter.topicOf(it)) }
    }

    @Test fun otherTopicsStillRoute() {
        assertEquals(ChatTopic.SLEEP, ChatRouter.topicOf("I need help sleeping"))
        assertEquals(ChatTopic.FOCUS, ChatRouter.topicOf("Help me focus and concentrate"))
        assertEquals(ChatTopic.RELAX, ChatRouter.topicOf("I need to relax and de-stress"))
        assertEquals(ChatTopic.VIP, ChatRouter.topicOf("Tell me about VIP features"))
        assertEquals(ChatTopic.GENERAL, ChatRouter.topicOf("blue"))
    }

    @Test fun replyCarriesTheHelplinesAndNothingElse() {
        val reply = CrisisSupport.REPLY
        listOf("988", "116 123", "findahelpline.com", "emergency", "not a person").forEach {
            assertTrue(it, reply.contains(it))
        }
        // The only numbers in the reply are the two lifelines.
        assertEquals(listOf("988", "116", "123"), Regex("\\d+").findAll(reply).map { it.value }.toList())
        assertFalse(reply.contains("meditat", ignoreCase = true))
    }
}
