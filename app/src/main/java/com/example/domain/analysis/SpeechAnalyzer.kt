package com.example.domain.analysis

import com.example.data.local.CustomLexiconEntity
import com.example.data.local.LexiconEntryType
import com.example.data.ram.RamTokenSnapshot
import com.example.data.ram.RamWordTokenizer
import com.example.domain.plugin.LanguageAnalyzerPlugin
import com.example.domain.plugin.RephraseSuggestion
import com.example.domain.plugin.SentenceFlag
import com.example.domain.plugin.ToneGuidance

enum class TokenHighlightType {
    NORMAL,
    REDUNDANT_WARM,
    REDUNDANT_HOT,
    FILLER,
    NEGATIVE_TONE
}

data class AnalyzedToken(
    val rawText: String,
    val normalizedWord: String,
    val highlightType: TokenHighlightType,
    val sessionCount: Int
)

data class AnalyzedSentence(
    val id: Long,
    val rawText: String,
    val wordCount: Int,
    val flags: Set<SentenceFlag>,
    val tokens: List<AnalyzedToken>,
    val confusingReason: String? = null,
    val toneNotes: List<Pair<String, ToneGuidance>> = emptyList(),
    val rephraseSuggestions: List<RephraseSuggestion> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis()
)

data class RedundantWordItem(
    val word: String,
    val count: Int,
    val isAlwaysTracked: Boolean,
    val intensityFraction: Float, // 0f..1f
    val intensityTier: Int,       // 1..5
    val synonyms: List<String>
)

data class SelectedWordDetail(
    val word: String,
    val sessionCount: Int,
    val lifetimeCount: Int,
    val isAlwaysTracked: Boolean,
    val isBlocklisted: Boolean,
    val toneGuidance: ToneGuidance?,
    val synonyms: List<String>
)

object SpeechAnalyzer {

    fun analyzeSentence(
        id: Long,
        rawText: String,
        sessionCounts: Map<String, Int>,
        blocklist: Set<String>,
        alwaysTrack: Set<String>,
        runOnWordThreshold: Int,
        highlightTone: Boolean,
        highlightRunOn: Boolean,
        plugin: LanguageAnalyzerPlugin
    ): AnalyzedSentence {
        val trimmed = rawText.trim()
        val rawParts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val flags = mutableSetOf<SentenceFlag>()
        val toneNotes = mutableListOf<Pair<String, ToneGuidance>>()
        var fillerCount = 0

        val analyzedTokens = rawParts.map { part ->
            val norm = part.trim { !it.isLetterOrDigit() && it != '\'' }.lowercase()
            val count = sessionCounts[norm] ?: 0
            val tone = plugin.aggressiveToneWords[norm]
            val isFiller = norm in alwaysTrack
            if (isFiller) fillerCount++
            if (tone != null) {
                toneNotes.add(norm to tone)
            }

            val highlight = when {
                highlightTone && tone != null -> TokenHighlightType.NEGATIVE_TONE
                isFiller -> TokenHighlightType.FILLER
                norm !in blocklist && count >= 5 -> TokenHighlightType.REDUNDANT_HOT
                norm !in blocklist && count >= 3 -> TokenHighlightType.REDUNDANT_WARM
                else -> TokenHighlightType.NORMAL
            }
            AnalyzedToken(
                rawText = part,
                normalizedWord = norm,
                highlightType = highlight,
                sessionCount = count
            )
        }

        if (highlightRunOn && rawParts.size >= runOnWordThreshold) {
            flags.add(SentenceFlag.RUN_ON)
        }
        val confusingMatch = plugin.detectConfusingPattern(trimmed)
        if (confusingMatch != null) {
            flags.add(SentenceFlag.CONFUSING)
        }
        if (highlightTone && toneNotes.isNotEmpty()) {
            flags.add(SentenceFlag.NEGATIVE_TONE)
        }
        if (fillerCount >= 2) {
            flags.add(SentenceFlag.FILLER_HEAVY)
        }

        val suggestions = plugin.suggestRephrases(trimmed, flags)

        return AnalyzedSentence(
            id = id,
            rawText = trimmed,
            wordCount = rawParts.size,
            flags = flags,
            tokens = analyzedTokens,
            confusingReason = confusingMatch?.reason,
            toneNotes = toneNotes.distinctBy { it.first },
            rephraseSuggestions = suggestions
        )
    }

    fun buildRedundancyList(
        ramTokens: List<RamTokenSnapshot>,
        blocklist: Set<String>,
        alwaysTrack: Set<String>,
        customSynonyms: Map<String, List<String>>,
        plugin: LanguageAnalyzerPlugin
    ): List<RedundantWordItem> {
        val visible = ramTokens.filter { snap ->
            val word = snap.word
            word.length >= 2 && (word in alwaysTrack || word !in blocklist)
        }
        if (visible.isEmpty()) return emptyList()

        val maxCount = visible.maxOf { it.sessionCount }.coerceAtLeast(2)
        return visible.map { snap ->
            val ratio = ((snap.sessionCount - 1).toFloat() / (maxCount - 1).coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
            val tier = when {
                snap.sessionCount >= 6 -> 5
                snap.sessionCount >= 4 -> 4
                snap.sessionCount == 3 -> 3
                snap.sessionCount == 2 -> 2
                else -> 1
            }
            val synonyms = resolveSynonyms(snap.word, customSynonyms, plugin)
            RedundantWordItem(
                word = snap.word,
                count = snap.sessionCount,
                isAlwaysTracked = snap.word in alwaysTrack,
                intensityFraction = if (snap.sessionCount == 1) 0.1f else (0.28f + 0.72f * ratio),
                intensityTier = tier,
                synonyms = synonyms
            )
        }.sortedWith(
            compareByDescending<RedundantWordItem> { it.count }
                .thenByDescending { it.isAlwaysTracked }
                .thenBy { it.word }
        )
    }

    fun resolveSynonyms(
        word: String,
        customSynonyms: Map<String, List<String>>,
        plugin: LanguageAnalyzerPlugin
    ): List<String> {
        val normalized = word.lowercase().trim()
        val custom = customSynonyms[normalized].orEmpty()
        val builtIn = plugin.synonymDictionary[normalized].orEmpty()
        val toneAlts = plugin.aggressiveToneWords[normalized]?.softerAlternatives.orEmpty()
        return (custom + builtIn + toneAlts).distinct().take(6)
    }

    fun extractLexiconMaps(entries: List<CustomLexiconEntity>): Triple<Set<String>, Set<String>, Map<String, List<String>>> {
        val blocklist = mutableSetOf<String>()
        val alwaysTrack = mutableSetOf<String>()
        val customSynonyms = mutableMapOf<String, List<String>>()
        for (entry in entries) {
            when (entry.entryType) {
                LexiconEntryType.BLOCKLIST -> blocklist.add(entry.word.lowercase())
                LexiconEntryType.ALWAYS_TRACK -> alwaysTrack.add(entry.word.lowercase())
                LexiconEntryType.CUSTOM_SYNONYM -> {
                    val syns = entry.synonymsCsv.split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    if (syns.isNotEmpty()) {
                        customSynonyms[entry.word.lowercase()] = syns
                    }
                }
                LexiconEntryType.TONE_WATCH -> Unit
            }
        }
        return Triple(blocklist, alwaysTrack, customSynonyms)
    }

    fun splitIntoSentences(text: String): List<String> {
        return text.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun countWords(text: String): Int = RamWordTokenizer.extractWords(text).size
}
