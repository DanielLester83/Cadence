package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LexiconEntryType {
    BLOCKLIST,
    ALWAYS_TRACK,
    CUSTOM_SYNONYM,
    TONE_WATCH
}

@Entity(
    tableName = "word_frequencies",
    primaryKeys = ["speakerId", "word"]
)
data class WordFrequencyEntity(
    val speakerId: Long,
    val word: String,
    val frequency: Int,
    val charCount: Int,
    val isAlwaysTracked: Boolean = false,
    val lastSpokenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "speaker_profiles")
data class SpeakerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String = "Host",
    val targetWpm: Int = 145,
    val voiceNote: String = "Primary Studio Mic",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_summaries")
data class SessionSummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val speakerId: Long,
    val speakerName: String,
    val startedAt: Long,
    val endedAt: Long,
    val totalWords: Int,
    val uniqueWords: Int,
    val fillerCount: Int,
    val runOnCount: Int,
    val toneAlertCount: Int,
    val longPauseCount: Int,
    val avgWordLength: Float,
    val wordsPerMinute: Int
)

@Entity(tableName = "custom_lexicon")
data class CustomLexiconEntity(
    @PrimaryKey val word: String,
    val entryType: LexiconEntryType,
    val synonymsCsv: String = "",
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
