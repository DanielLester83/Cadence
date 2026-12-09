package com.example.data.repository

import com.example.data.local.CadenceDao
import com.example.data.local.CustomLexiconEntity
import com.example.data.local.LifetimeAggregate
import com.example.data.local.LexiconEntryType
import com.example.data.local.SessionSummaryEntity
import com.example.data.local.SpeakerProfileEntity
import com.example.data.local.WordFrequencyEntity
import com.example.data.preferences.AppearancePreferences
import com.example.data.preferences.StudioSettings
import kotlinx.coroutines.flow.Flow

class CadenceRepository(
    private val dao: CadenceDao,
    private val preferences: AppearancePreferences
) {
    val settingsFlow: Flow<StudioSettings> = preferences.settingsFlow

    fun observeSpeakerProfiles(): Flow<List<SpeakerProfileEntity>> = dao.observeSpeakerProfiles()

    fun observeWordFrequenciesForSpeaker(speakerId: Long): Flow<List<WordFrequencyEntity>> =
        dao.observeWordFrequenciesForSpeaker(speakerId)

    fun observeTopGlobalWords(limit: Int = 100): Flow<List<WordFrequencyEntity>> =
        dao.observeTopGlobalWords(limit)

    fun observeLifetimeAggregate(speakerId: Long): Flow<LifetimeAggregate> =
        dao.observeLifetimeAggregate(speakerId)

    fun observeRecentSessions(limit: Int = 30): Flow<List<SessionSummaryEntity>> =
        dao.observeRecentSessions(limit)

    fun observeCustomLexicon(): Flow<List<CustomLexiconEntity>> = dao.observeCustomLexicon()

    suspend fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        preferences.updateSettings(transform)
    }

    suspend fun getActiveSpeaker(): SpeakerProfileEntity? = dao.getActiveSpeaker()

    suspend fun addSpeakerProfile(name: String, role: String, targetWpm: Int, voiceNote: String): Long {
        val id = dao.insertSpeakerProfile(
            SpeakerProfileEntity(
                name = name.trim(),
                role = role.trim(),
                targetWpm = targetWpm,
                voiceNote = voiceNote.trim(),
                isActive = true
            )
        )
        dao.setActiveSpeaker(id)
        return id
    }

    suspend fun switchActiveSpeaker(speakerId: Long) {
        dao.setActiveSpeaker(speakerId)
    }

    suspend fun deleteSpeakerProfile(speakerId: Long) {
        dao.deleteSpeakerProfile(speakerId)
    }

    suspend fun flushWordDeltasToSql(
        speakerId: Long,
        deltas: Map<String, Int>,
        alwaysTrackedWords: Set<String>
    ) {
        if (deltas.isEmpty()) return
        dao.mergeWordDeltas(
            speakerId = speakerId,
            deltas = deltas,
            alwaysTrackedWords = alwaysTrackedWords
        )
    }

    suspend fun saveSessionSummary(summary: SessionSummaryEntity) {
        dao.insertSessionSummary(summary)
    }

    suspend fun upsertLexiconEntry(
        word: String,
        type: LexiconEntryType,
        synonymsCsv: String = "",
        note: String = ""
    ) {
        val normalized = word.lowercase().trim()
        if (normalized.isEmpty()) return
        dao.upsertLexiconEntry(
            CustomLexiconEntity(
                word = normalized,
                entryType = type,
                synonymsCsv = synonymsCsv,
                note = note
            )
        )
    }

    suspend fun removeLexiconEntry(word: String) {
        dao.deleteLexiconEntry(word.lowercase().trim())
    }

    suspend fun clearAllStats() {
        dao.clearAllWordFrequencies()
        dao.clearSessionSummaries()
    }
}
