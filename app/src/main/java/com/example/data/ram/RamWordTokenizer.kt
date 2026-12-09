package com.example.data.ram

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class RamTokenSnapshot(
    val word: String,
    val sessionCount: Int,
    val pendingFlushDelta: Int,
    val isAlwaysTracked: Boolean,
    val lastSeenAt: Long
)

data class RamBufferStatus(
    val uniqueRamTokens: Int = 0,
    val pendingFlushTokens: Int = 0,
    val lastFlushReason: String = "Active in RAM",
    val lastFlushAt: Long = 0L
)

/**
 * High-speed in-RAM word tokenizer that tracks live speech frequencies at O(1) latency
 * and flushes pending deltas to Room SQLite on low-memory events, pause/exit, or manual sync.
 */
class RamWordTokenizer {
    private val tokenMap = ConcurrentHashMap<String, MutableEntry>()

    private class MutableEntry(
        var sessionCount: Int = 0,
        var pendingDelta: Int = 0,
        var isAlwaysTracked: Boolean = false,
        var lastSeenAt: Long = System.currentTimeMillis()
    )

    private val _status = MutableStateFlow(RamBufferStatus())
    val status: StateFlow<RamBufferStatus> = _status.asStateFlow()

    private val _sessionTokens = MutableStateFlow<List<RamTokenSnapshot>>(emptyList())
    val sessionTokens: StateFlow<List<RamTokenSnapshot>> = _sessionTokens.asStateFlow()

    private var lastFlushReason: String = "Active in RAM"
    private var lastFlushAt: Long = 0L

    fun tokenizeAndRecord(
        rawText: String,
        alwaysTrackedWords: Set<String>
    ): List<String> {
        val tokens = extractWords(rawText)
        if (tokens.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        synchronized(tokenMap) {
            for (word in tokens) {
                val entry = tokenMap.getOrPut(word) { MutableEntry() }
                entry.sessionCount += 1
                entry.pendingDelta += 1
                entry.isAlwaysTracked = word in alwaysTrackedWords
                entry.lastSeenAt = now
            }
            emitStateLocked()
        }
        return tokens
    }

    fun drainPendingDeltas(): Map<String, Int> {
        val deltas = HashMap<String, Int>()
        synchronized(tokenMap) {
            for ((word, entry) in tokenMap) {
                if (entry.pendingDelta > 0) {
                    deltas[word] = entry.pendingDelta
                    entry.pendingDelta = 0
                }
            }
            emitStateLocked()
        }
        return deltas
    }

    fun markFlushed(reason: String) {
        synchronized(tokenMap) {
            lastFlushReason = reason
            lastFlushAt = System.currentTimeMillis()
            emitStateLocked()
        }
    }

    fun getTotalSessionWords(): Int {
        synchronized(tokenMap) {
            return tokenMap.values.sumOf { it.sessionCount }
        }
    }

    fun getAverageWordLength(): Float {
        synchronized(tokenMap) {
            val totalCount = tokenMap.values.sumOf { it.sessionCount }
            if (totalCount == 0) return 0f
            val totalChars = tokenMap.entries.sumOf { (word, entry) -> word.length * entry.sessionCount }
            return totalChars.toFloat() / totalCount.toFloat()
        }
    }

    fun clearSession() {
        synchronized(tokenMap) {
            tokenMap.clear()
            emitStateLocked()
        }
    }

    private fun emitStateLocked() {
        val snapshots = tokenMap.entries.map { (word, entry) ->
            RamTokenSnapshot(
                word = word,
                sessionCount = entry.sessionCount,
                pendingFlushDelta = entry.pendingDelta,
                isAlwaysTracked = entry.isAlwaysTracked,
                lastSeenAt = entry.lastSeenAt
            )
        }.sortedByDescending { it.sessionCount }

        _sessionTokens.value = snapshots
        _status.value = RamBufferStatus(
            uniqueRamTokens = snapshots.size,
            pendingFlushTokens = snapshots.sumOf { it.pendingFlushDelta },
            lastFlushReason = lastFlushReason,
            lastFlushAt = lastFlushAt
        )
    }

    companion object {
        private val WORD_REGEX = Regex("[a-zA-Z0-9']+")

        fun extractWords(text: String): List<String> {
            return WORD_REGEX.findAll(text)
                .map { it.value.trim('\'').lowercase() }
                .filter { it.isNotEmpty() }
                .toList()
        }
    }
}
