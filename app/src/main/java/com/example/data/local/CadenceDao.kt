package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class LifetimeAggregate(
    val totalWords: Int,
    val uniqueWords: Int,
    val totalCharacters: Long
)

@Dao
interface CadenceDao {

    // --- Word Frequencies (SQL store sorted by frequency) ---

    @Query("SELECT * FROM word_frequencies WHERE speakerId = :speakerId ORDER BY frequency DESC, word ASC")
    fun observeWordFrequenciesForSpeaker(speakerId: Long): Flow<List<WordFrequencyEntity>>

    @Query("SELECT * FROM word_frequencies ORDER BY frequency DESC, word ASC LIMIT :limit")
    fun observeTopGlobalWords(limit: Int = 100): Flow<List<WordFrequencyEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(frequency), 0) AS totalWords,
               COUNT(*) AS uniqueWords,
               COALESCE(SUM(frequency * charCount), 0) AS totalCharacters
        FROM word_frequencies
        WHERE (:speakerId <= 0 OR speakerId = :speakerId)
        """
    )
    fun observeLifetimeAggregate(speakerId: Long): Flow<LifetimeAggregate>

    @Query("SELECT * FROM word_frequencies WHERE speakerId = :speakerId AND word = :word LIMIT 1")
    suspend fun getWordFrequency(speakerId: Long, word: String): WordFrequencyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordFrequency(entity: WordFrequencyEntity)

    @Transaction
    suspend fun mergeWordDeltas(
        speakerId: Long,
        deltas: Map<String, Int>,
        alwaysTrackedWords: Set<String>,
        timestamp: Long = System.currentTimeMillis()
    ) {
        for ((rawWord, deltaCount) in deltas) {
            if (deltaCount <= 0) continue
            val normalized = rawWord.lowercase().trim()
            if (normalized.isEmpty()) continue
            val existing = getWordFrequency(speakerId, normalized)
            val newFrequency = (existing?.frequency ?: 0) + deltaCount
            upsertWordFrequency(
                WordFrequencyEntity(
                    speakerId = speakerId,
                    word = normalized,
                    frequency = newFrequency,
                    charCount = normalized.length,
                    isAlwaysTracked = normalized in alwaysTrackedWords || (existing?.isAlwaysTracked == true),
                    lastSpokenAt = timestamp
                )
            )
        }
    }

    @Query("DELETE FROM word_frequencies WHERE speakerId = :speakerId")
    suspend fun clearFrequenciesForSpeaker(speakerId: Long)

    @Query("DELETE FROM word_frequencies")
    suspend fun clearAllWordFrequencies()

    // --- Speaker Profiles ---

    @Query("SELECT * FROM speaker_profiles ORDER BY id ASC")
    fun observeSpeakerProfiles(): Flow<List<SpeakerProfileEntity>>

    @Query("SELECT * FROM speaker_profiles ORDER BY id ASC")
    suspend fun getAllSpeakersOnce(): List<SpeakerProfileEntity>

    @Query("SELECT * FROM speaker_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveSpeaker(): SpeakerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpeakerProfile(profile: SpeakerProfileEntity): Long

    @Query("UPDATE speaker_profiles SET isActive = (id = :speakerId)")
    suspend fun setActiveSpeaker(speakerId: Long)

    @Query("DELETE FROM speaker_profiles WHERE id = :speakerId")
    suspend fun deleteSpeakerProfile(speakerId: Long)

    @Transaction
    suspend fun ensureSingleDefaultSpeaker() {
        val all = getAllSpeakersOnce()
        if (all.isEmpty()) {
            insertSpeakerProfile(
                SpeakerProfileEntity(
                    name = "Host (Primary)",
                    role = "Main Mic",
                    targetWpm = 145,
                    voiceNote = "Default adlib speaker profile",
                    isActive = true
                )
            )
            return
        }
        // Clean up any duplicate default "Host (Primary)" rows created by prior startup race
        val defaultRows = all.filter {
            it.name == "Host (Primary)" && it.role == "Main Mic" && it.voiceNote == "Default adlib speaker profile"
        }
        if (defaultRows.size > 1) {
            val keep = defaultRows.first()
            defaultRows.drop(1).forEach { duplicate ->
                deleteSpeakerProfile(duplicate.id)
            }
            if (getActiveSpeaker() == null) {
                setActiveSpeaker(keep.id)
            }
        }
    }

    // --- Session Summaries ---

    @Query("SELECT * FROM session_summaries ORDER BY endedAt DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int = 30): Flow<List<SessionSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionSummary(summary: SessionSummaryEntity): Long

    @Query("DELETE FROM session_summaries")
    suspend fun clearSessionSummaries()

    // --- Custom Lexicon (Blocklist, Always-Track, Custom Synonyms, Tone Watch) ---

    @Query("SELECT * FROM custom_lexicon ORDER BY entryType ASC, word ASC")
    fun observeCustomLexicon(): Flow<List<CustomLexiconEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLexiconEntry(entry: CustomLexiconEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLexiconEntriesIgnore(entries: List<CustomLexiconEntity>)

    @Query("DELETE FROM custom_lexicon WHERE word = :word")
    suspend fun deleteLexiconEntry(word: String)
}
