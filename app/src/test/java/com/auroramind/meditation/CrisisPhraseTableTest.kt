package com.auroramind.meditation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Broad tables, one sentence per line in src/test/resources, checked through the
 * real router. When a message is reported as missed, add it (and a few variants).
 */
class CrisisPhraseTableTest {

    private fun sentences(file: String): List<String> =
        javaClass.getResourceAsStream("/$file")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() }

    @Test fun crisisSentencesGetTheCrisisReply() {
        val all = sentences("crisis_sentences.txt")
        assertTrue("table was read", all.size >= 120)
        assertEquals(emptyList<String>(), all.filter { ChatRouter.topicOf(it) != ChatTopic.CRISIS })
    }

    @Test fun everydaySentencesDoNot() {
        val all = sentences("everyday_sentences.txt")
        assertTrue("table was read", all.size >= 80)
        assertEquals(emptyList<String>(), all.filter { ChatRouter.topicOf(it) == ChatTopic.CRISIS })
    }
}
