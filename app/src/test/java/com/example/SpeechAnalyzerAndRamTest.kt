package com.example

import com.example.data.ram.RamWordTokenizer
import com.example.domain.analysis.SpeechAnalyzer
import com.example.domain.analysis.TokenHighlightType
import com.example.domain.plugin.EnglishPodcastProPlugin
import com.example.domain.plugin.LanguagePluginRegistry
import com.example.domain.plugin.SentenceFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechAnalyzerAndRamTest {

    @Test
    fun ramTokenizerTracksCountsAndDrainsDeltasAtomically() {
        val tokenizer = RamWordTokenizer()
        val fillers = setOf("like", "um")

        tokenizer.tokenizeAndRecord("Like, this thing is like good, um, really good.", fillers)
        assertEquals(9, tokenizer.getTotalSessionWords())

        val deltas = tokenizer.drainPendingDeltas()
        assertEquals(2, deltas["like"])
        assertEquals(2, deltas["good"])
        assertEquals(1, deltas["um"])

        // Pending deltas should now be zero, while session counts remain live
        val secondDrain = tokenizer.drainPendingDeltas()
        assertTrue(secondDrain.isEmpty())
        assertEquals(9, tokenizer.getTotalSessionWords())
    }

    @Test
    fun redundancyListHidesBlocklistAndKeepsAlwaysTrackFillers() {
        val tokenizer = RamWordTokenizer()
        val plugin = EnglishPodcastProPlugin()
        val blocklist = setOf("the", "is")
        val alwaysTrack = setOf("like", "um")

        tokenizer.tokenizeAndRecord("the the the is is like like um podcast podcast podcast podcast", alwaysTrack)

        val list = SpeechAnalyzer.buildRedundancyList(
            ramTokens = tokenizer.sessionTokens.value,
            blocklist = blocklist,
            alwaysTrack = alwaysTrack,
            customSynonyms = mapOf("podcast" to listOf("broadcast", "show")),
            plugin = plugin
        )

        assertFalse(list.any { it.word == "the" || it.word == "is" })
        val podcastItem = list.first { it.word == "podcast" }
        assertEquals(4, podcastItem.count)
        assertTrue(podcastItem.intensityTier >= 4)
        assertTrue(podcastItem.synonyms.contains("broadcast"))

        val likeItem = list.first { it.word == "like" }
        assertTrue(likeItem.isAlwaysTracked)
    }

    @Test
    fun analyzerDetectsRunOnToneConfusingAndGeneratesRephrases() {
        val plugin = EnglishPodcastProPlugin()
        val sentence = "I hate how terrible this kind of sort of slow thing is because we always try to fix it and then it breaks and so we waste time."
        val analyzed = SpeechAnalyzer.analyzeSentence(
            id = 1L,
            rawText = sentence,
            sessionCounts = mapOf("thing" to 5),
            blocklist = plugin.defaultStopWords,
            alwaysTrack = plugin.defaultFillers,
            runOnWordThreshold = 20,
            highlightTone = true,
            highlightRunOn = true,
            plugin = plugin
        )

        assertTrue(SentenceFlag.RUN_ON in analyzed.flags)
        assertTrue(SentenceFlag.NEGATIVE_TONE in analyzed.flags)
        assertTrue(SentenceFlag.CONFUSING in analyzed.flags)
        assertTrue(analyzed.tokens.any { it.highlightType == TokenHighlightType.NEGATIVE_TONE })
        assertTrue(analyzed.rephraseSuggestions.isNotEmpty())
    }

    @Test
    fun pluginRegistrySupportsMultiplePlugins() {
        val registry = LanguagePluginRegistry()
        val plugins = registry.getAllPlugins()
        assertTrue(plugins.size >= 2)
        assertEquals("en_executive_concise", registry.getPlugin("en_executive_concise").id)
    }

    @Test
    fun scriptSyncEngineParsesLinesAndAdvancesCursorWithLookahead() {
        val script = "Welcome back to Cadence studio today we explore deliberate podcast pacing and crisp delivery."
        val lines = com.example.domain.analysis.ScriptSyncEngine.parseScript(script, wordsPerLine = 5)
        assertEquals(3, lines.size)

        val allWords = lines.flatMap { it.words }
        assertEquals(14, allWords.size)

        // Even if STT misses "to", lookahead matches "cadence" and "studio" cleanly
        val cursorAfterFirst = com.example.domain.analysis.ScriptSyncEngine.advanceCursor(
            allWords = allWords,
            currentCursor = 0,
            newlyHeardWords = listOf("welcome", "back", "cadence", "studio")
        )
        assertEquals(5, cursorAfterFirst)

        // Plural/minor mismatch tolerance ("explore" vs "explores")
        val cursorAfterSecond = com.example.domain.analysis.ScriptSyncEngine.advanceCursor(
            allWords = allWords,
            currentCursor = cursorAfterFirst,
            newlyHeardWords = listOf("today", "we", "explores", "deliberate")
        )
        assertEquals(9, cursorAfterSecond)
    }

    @Test
    fun speechRecoveryPolicyOrdersGoogleServicesFirstAndClassifiesError11AsRecoverable() {
        val ordered = com.example.domain.speech.SpeechRecoveryPolicy.orderServiceComponents(
            listOf(
                "com.oem.stt" to "com.oem.stt.Service",
                "com.google.android.googlequicksearchbox" to "com.google.Recognition",
                "com.google.android.tts" to "com.google.android.apps.speech.tts.googletts.service.GoogleTTSRecognitionService",
                "com.google.android.tts" to "com.google.android.apps.speech.tts.googletts.service.GoogleTTSRecognitionService"
            )
        )
        assertEquals(3, ordered.size)
        assertEquals("com.google.android.tts", ordered.first().first)
        assertEquals("com.oem.stt", ordered.last().first)

        val strategies = com.example.domain.speech.SpeechRecoveryPolicy.buildStrategies(
            isSystemAvailable = true,
            isOnDeviceAvailable = true,
            discoveredServices = ordered
        )
        assertEquals(com.example.domain.speech.RecognizerStrategy.DefaultSystem, strategies.first())
        assertEquals(com.example.domain.speech.RecognizerStrategy.OnDevice, strategies.last())

        assertEquals(
            com.example.domain.speech.ErrorDisposition.RECOVERABLE_SWITCH_OR_BACKOFF,
            com.example.domain.speech.SpeechRecoveryPolicy.classifyError(11)
        )
        assertEquals(
            com.example.domain.speech.ErrorDisposition.SILENCE_RESTART,
            com.example.domain.speech.SpeechRecoveryPolicy.classifyError(android.speech.SpeechRecognizer.ERROR_NO_MATCH)
        )
        assertEquals(
            com.example.domain.speech.ErrorDisposition.FATAL,
            com.example.domain.speech.SpeechRecoveryPolicy.classifyError(android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS)
        )
        assertTrue(com.example.domain.speech.SpeechRecoveryPolicy.backoffDelayMs(3) > com.example.domain.speech.SpeechRecoveryPolicy.backoffDelayMs(1))
    }
}
