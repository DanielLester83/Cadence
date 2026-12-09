package com.example.domain.analysis

import com.example.data.ram.RamWordTokenizer

data class ScriptWord(
    val index: Int,
    val rawText: String,
    val normalized: String,
    val lineIndex: Int
)

data class ScriptLine(
    val lineIndex: Int,
    val words: List<ScriptWord>
)

object ScriptSyncEngine {

    /**
     * Parses raw script text into wrapped visual lines (~7 words per line or explicit newlines)
     * so Compose LazyColumn can smoothly animate-scroll line by line as words are heard.
     */
    fun parseScript(rawText: String, wordsPerLine: Int = 7): List<ScriptLine> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val paragraphs = trimmed.split(Regex("\\n+"))
        val lines = mutableListOf<ScriptLine>()
        var globalWordIndex = 0
        var lineIndex = 0

        for (paragraph in paragraphs) {
            val tokens = paragraph.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) continue

            var offset = 0
            while (offset < tokens.size) {
                val end = (offset + wordsPerLine).coerceAtMost(tokens.size)
                val slice = tokens.subList(offset, end)
                val scriptWords = slice.map { raw ->
                    val norm = raw.trim { !it.isLetterOrDigit() && it != '\'' }.lowercase()
                    ScriptWord(
                        index = globalWordIndex++,
                        rawText = raw,
                        normalized = norm,
                        lineIndex = lineIndex
                    )
                }
                lines.add(ScriptLine(lineIndex = lineIndex, words = scriptWords))
                lineIndex++
                offset = end
            }
        }
        return lines
    }

    /**
     * Advances the script cursor using a forward lookahead window so minor STT
     * misses or skipped filler words do not stall teleprompter auto-scroll.
     */
    fun advanceCursor(
        allWords: List<ScriptWord>,
        currentCursor: Int,
        newlyHeardWords: List<String>,
        lookaheadWindow: Int = 10
    ): Int {
        if (allWords.isEmpty() || newlyHeardWords.isEmpty()) return currentCursor
        var cursor = currentCursor.coerceIn(0, allWords.size)

        for (heardRaw in newlyHeardWords) {
            val heard = heardRaw.lowercase().trim()
            if (heard.isEmpty() || cursor >= allWords.size) continue

            val searchEnd = (cursor + lookaheadWindow).coerceAtMost(allWords.size - 1)
            var matchedAt = -1
            for (idx in cursor..searchEnd) {
                val target = allWords[idx].normalized
                if (target.isEmpty()) continue
                if (isFuzzyWordMatch(heard, target)) {
                    matchedAt = idx
                    break
                }
            }
            if (matchedAt >= 0) {
                cursor = matchedAt + 1
            }
        }
        return cursor
    }

    /**
     * Extracts only the newly appended words from a streaming partial STT hypothesis
     * compared to the previous partial transcript.
     */
    fun extractPartialDelta(previousPartial: String, newPartial: String): List<String> {
        val prevTokens = RamWordTokenizer.extractWords(previousPartial)
        val newTokens = RamWordTokenizer.extractWords(newPartial)
        if (newTokens.isEmpty()) return emptyList()

        var commonPrefix = 0
        val limit = minOf(prevTokens.size, newTokens.size)
        while (commonPrefix < limit && prevTokens[commonPrefix] == newTokens[commonPrefix]) {
            commonPrefix++
        }
        return newTokens.subList(commonPrefix, newTokens.size)
    }

    private fun isFuzzyWordMatch(heard: String, target: String): Boolean {
        if (heard == target) return true
        if (heard.length >= 4 && target.length >= 4) {
            // Simple prefix / plural tolerance
            if (heard.startsWith(target) || target.startsWith(heard)) {
                return kotlin.math.abs(heard.length - target.length) <= 2
            }
            if (kotlin.math.abs(heard.length - target.length) <= 1) {
                return editDistanceAtMostOne(heard, target)
            }
        }
        return false
    }

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                edits++
                if (edits > 1) return false
                if (a.length > b.length) i++
                else if (b.length > a.length) j++
                else {
                    i++
                    j++
                }
            }
        }
        if (i < a.length || j < b.length) edits++
        return edits <= 1
    }
}
