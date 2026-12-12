package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CadenceApplication
import com.example.data.local.CustomLexiconEntity
import com.example.data.local.LexiconEntryType
import com.example.data.local.LifetimeAggregate
import com.example.data.local.SessionSummaryEntity
import com.example.data.local.SpeakerProfileEntity
import com.example.data.local.WordFrequencyEntity
import com.example.data.preferences.StudioSettings
import com.example.data.ram.RamBufferStatus
import com.example.data.ram.RamWordTokenizer
import android.net.Uri
import com.example.domain.analysis.AnalyzedSentence
import com.example.domain.analysis.RedundantWordItem
import com.example.domain.analysis.ScriptLine
import com.example.domain.analysis.ScriptSyncEngine
import com.example.domain.analysis.ScriptWord
import com.example.domain.analysis.SelectedWordDetail
import com.example.domain.analysis.SpeechAnalyzer
import com.example.domain.plugin.LanguageAnalyzerPlugin
import com.example.domain.plugin.SentenceFlag
import com.example.domain.speech.LiveSpeechController
import com.example.domain.speech.SpeechListenState
import com.example.ui.theme.AppColorRole
import com.example.ui.theme.CustomColorOverrides
import com.example.ui.theme.StudioThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination {
    STUDIO,
    ANALYTICS,
    LEXICON,
    SETTINGS
}

enum class TeleprompterMode {
    ADLIB_ECHO,
    SCRIPT_SYNC
}

data class StudioUiState(
    val settings: StudioSettings = StudioSettings(),
    val listenState: SpeechListenState = SpeechListenState.Idle,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val recentSentences: List<AnalyzedSentence> = emptyList(),
    val teleprompterMode: TeleprompterMode = TeleprompterMode.ADLIB_ECHO,
    val scriptRawText: String = "",
    val scriptLines: List<ScriptLine> = emptyList(),
    val scriptMatchedWordIndex: Int = 0,
    val redundantWords: List<RedundantWordItem> = emptyList(),
    val topSynonymWords: List<RedundantWordItem> = emptyList(),
    val selectedWord: SelectedWordDetail? = null,
    val selectedSentence: AnalyzedSentence? = null,
    val sessionWordCount: Int = 0,
    val wordsRemaining: Int? = 250,
    val sessionAvgWordLength: Float = 0f,
    val sessionWpm: Int = 0,
    val longPauseCount: Int = 0,
    val currentSilenceSeconds: Float = 0f,
    val isLongPauseActive: Boolean = false,
    val ramStatus: RamBufferStatus = RamBufferStatus(),
    val speakers: List<SpeakerProfileEntity> = emptyList(),
    val activeSpeaker: SpeakerProfileEntity? = null,
    val sqlWordFrequencies: List<WordFrequencyEntity> = emptyList(),
    val lifetimeAggregate: LifetimeAggregate = LifetimeAggregate(0, 0, 0L),
    val recentSessions: List<SessionSummaryEntity> = emptyList(),
    val customLexicon: List<CustomLexiconEntity> = emptyList(),
    val availablePlugins: List<LanguageAnalyzerPlugin> = emptyList(),
    val shouldShowTutorial: Boolean = false
)

class CadenceViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CadenceApplication
    private val repository = app.repository
    private val ramTokenizer = app.ramTokenizer
    private val pluginRegistry = app.pluginRegistry
    private val speechController = LiveSpeechController(application)

    private val _sessionSentences = MutableStateFlow<List<AnalyzedSentence>>(emptyList())
    private val _selectedWordString = MutableStateFlow<String?>(null)
    private val _selectedSentenceId = MutableStateFlow<Long?>(null)
    private val _longPauseCount = MutableStateFlow(0)
    private val _currentSilenceSec = MutableStateFlow(0f)
    private val _isLongPauseActive = MutableStateFlow(false)
    private val _sessionWpm = MutableStateFlow(0)
    private val _teleprompterMode = MutableStateFlow(TeleprompterMode.ADLIB_ECHO)
    private val _scriptRawText = MutableStateFlow("")
    private val _scriptLines = MutableStateFlow<List<ScriptLine>>(emptyList())
    private val _scriptMatchedWordIndex = MutableStateFlow(0)
    private val _forceShowTutorial = MutableStateFlow(false)

    private var allScriptWords: List<ScriptWord> = emptyList()
    private var cursorAtUtteranceStart: Int = 0
    private var hasActivePartialUtterance: Boolean = false

    private var sessionStartMs: Long = 0L
    private var nextSentenceId: Long = 1L
    private var pauseMonitorJob: Job? = null
    private var pauseFlaggedForCurrentSilence = false
    private var demoStreamJob: Job? = null

    private val speakersFlow = repository.observeSpeakerProfiles()
    private val activeSpeakerFlow = speakersFlow.combine(MutableStateFlow(Unit)) { list, _ ->
        list.firstOrNull { it.isActive } ?: list.firstOrNull()
    }

    @Suppress("OPT_IN_USAGE")
    private val sqlWordsForActiveSpeakerFlow = activeSpeakerFlow.flatMapLatest { speaker ->
        repository.observeWordFrequenciesForSpeaker(speaker?.id ?: 1L)
    }

    @Suppress("OPT_IN_USAGE")
    private val lifetimeForActiveSpeakerFlow = activeSpeakerFlow.flatMapLatest { speaker ->
        repository.observeLifetimeAggregate(speaker?.id ?: 1L)
    }

    private data class CoreTelemetry(
        val settings: StudioSettings,
        val listenState: SpeechListenState,
        val rms: Float,
        val partial: String,
        val sentences: List<AnalyzedSentence>,
        val ramTokens: List<com.example.data.ram.RamTokenSnapshot>,
        val ramStatus: RamBufferStatus,
        val lexicon: List<CustomLexiconEntity>
    )

    private val coreTelemetryFlow = combine(
        repository.settingsFlow,
        speechController.listenState,
        speechController.rmsLevel,
        speechController.partialTranscript,
        _sessionSentences,
        ramTokenizer.sessionTokens,
        ramTokenizer.status,
        repository.observeCustomLexicon()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        CoreTelemetry(
            settings = arr[0] as StudioSettings,
            listenState = arr[1] as SpeechListenState,
            rms = arr[2] as Float,
            partial = arr[3] as String,
            sentences = arr[4] as List<AnalyzedSentence>,
            ramTokens = arr[5] as List<com.example.data.ram.RamTokenSnapshot>,
            ramStatus = arr[6] as RamBufferStatus,
            lexicon = arr[7] as List<CustomLexiconEntity>
        )
    }

    private data class PersistenceState(
        val speakers: List<SpeakerProfileEntity>,
        val activeSpeaker: SpeakerProfileEntity?,
        val sqlWords: List<WordFrequencyEntity>,
        val lifetime: LifetimeAggregate,
        val sessions: List<SessionSummaryEntity>
    )

    private val persistenceFlow = combine(
        speakersFlow,
        activeSpeakerFlow,
        sqlWordsForActiveSpeakerFlow,
        lifetimeForActiveSpeakerFlow,
        repository.observeRecentSessions()
    ) { speakers, active, sqlWords, lifetime, sessions ->
        PersistenceState(speakers, active, sqlWords, lifetime, sessions)
    }

    private data class ScriptState(
        val mode: TeleprompterMode,
        val rawText: String,
        val lines: List<ScriptLine>,
        val matchedWordIndex: Int
    )

    private val scriptStateFlow = combine(
        _teleprompterMode,
        _scriptRawText,
        _scriptLines,
        _scriptMatchedWordIndex
    ) { mode, rawText, lines, idx ->
        ScriptState(mode, rawText, lines, idx)
    }

    val uiState: StateFlow<StudioUiState> = combine(
        coreTelemetryFlow,
        persistenceFlow,
        _selectedWordString,
        _selectedSentenceId,
        combine(
            combine(_longPauseCount, _currentSilenceSec, _isLongPauseActive, _sessionWpm) { p, s, a, w ->
                listOf(p, s, a, w)
            },
            scriptStateFlow,
            _forceShowTutorial
        ) { metrics, script, forceTutorial -> Triple(metrics, script, forceTutorial) }
    ) { core, persist, selWord, selSentenceId, triple ->
        val pauseMetrics = triple.first
        val scriptState = triple.second
        val forceTutorial = triple.third
        val plugin = pluginRegistry.getPlugin(core.settings.activePluginId)
        val (blocklist, alwaysTrack, customSynonyms) = SpeechAnalyzer.extractLexiconMaps(core.lexicon)

        val redundantList = SpeechAnalyzer.buildRedundancyList(
            ramTokens = core.ramTokens,
            blocklist = blocklist,
            alwaysTrack = alwaysTrack,
            customSynonyms = customSynonyms,
            plugin = plugin
        )

        val topWithSynonyms = redundantList.filter { it.synonyms.isNotEmpty() }.take(8)
        val totalWords = core.ramTokens.sumOf { it.sessionCount }
        val avgLen = if (totalWords == 0) 0f else {
            core.ramTokens.sumOf { it.word.length * it.sessionCount }.toFloat() / totalWords.toFloat()
        }
        val wordsRemaining = if (core.settings.wordCountdownTarget > 0) {
            core.settings.wordCountdownTarget - totalWords
        } else null

        val sqlWordMap = persist.sqlWords.associateBy { it.word }
        val selectedWordDetail = selWord?.let { target ->
            val norm = target.lowercase().trim()
            val ramCount = core.ramTokens.firstOrNull { it.word == norm }?.sessionCount ?: 0
            val sqlCount = sqlWordMap[norm]?.frequency ?: 0
            SelectedWordDetail(
                word = norm,
                sessionCount = ramCount,
                lifetimeCount = sqlCount + (core.ramTokens.firstOrNull { it.word == norm }?.pendingFlushDelta ?: 0),
                isAlwaysTracked = norm in alwaysTrack,
                isBlocklisted = norm in blocklist,
                toneGuidance = plugin.aggressiveToneWords[norm],
                synonyms = SpeechAnalyzer.resolveSynonyms(norm, customSynonyms, plugin)
            )
        }

        val selectedSentenceObj = selSentenceId?.let { id ->
            core.sentences.firstOrNull { it.id == id }
        } ?: core.sentences.lastOrNull { it.flags.isNotEmpty() }

        StudioUiState(
            settings = core.settings,
            listenState = core.listenState,
            rmsLevel = core.rms,
            partialTranscript = core.partial,
            recentSentences = core.sentences.takeLast(12),
            teleprompterMode = scriptState.mode,
            scriptRawText = scriptState.rawText,
            scriptLines = scriptState.lines,
            scriptMatchedWordIndex = scriptState.matchedWordIndex,
            redundantWords = redundantList,
            topSynonymWords = topWithSynonyms,
            selectedWord = selectedWordDetail,
            selectedSentence = selectedSentenceObj,
            sessionWordCount = totalWords,
            wordsRemaining = wordsRemaining,
            sessionAvgWordLength = avgLen,
            sessionWpm = pauseMetrics[3] as Int,
            longPauseCount = pauseMetrics[0] as Int,
            currentSilenceSeconds = pauseMetrics[1] as Float,
            isLongPauseActive = pauseMetrics[2] as Boolean,
            ramStatus = core.ramStatus,
            speakers = persist.speakers,
            activeSpeaker = persist.activeSpeaker,
            sqlWordFrequencies = persist.sqlWords,
            lifetimeAggregate = persist.lifetime,
            recentSessions = persist.sessions,
            customLexicon = core.lexicon,
            availablePlugins = pluginRegistry.getAllPlugins(),
            shouldShowTutorial = (core.settings.isLoaded && !core.settings.hasCompletedTutorial) || forceTutorial
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState(availablePlugins = pluginRegistry.getAllPlugins())
    )

    init {
        viewModelScope.launch {
            speechController.partialTranscript.collect { partial ->
                if (partial.isNotBlank() && allScriptWords.isNotEmpty()) {
                    if (!hasActivePartialUtterance) {
                        cursorAtUtteranceStart = _scriptMatchedWordIndex.value
                        hasActivePartialUtterance = true
                    }
                    val words = RamWordTokenizer.extractWords(partial)
                    _scriptMatchedWordIndex.value = ScriptSyncEngine.advanceCursor(
                        allWords = allScriptWords,
                        currentCursor = cursorAtUtteranceStart,
                        newlyHeardWords = words
                    )
                }
            }
        }
        viewModelScope.launch {
            speechController.finalUtterances.collect { utterance ->
                processFinalUtterance(utterance)
            }
        }
    }

    fun startListening() {
        demoStreamJob?.cancel()
        if (sessionStartMs == 0L) {
            sessionStartMs = System.currentTimeMillis()
        }
        val localeTag = pluginRegistry.getPlugin(uiState.value.settings.activePluginId).localeTag
        speechController.startListening(localeTag)
        startPauseMonitor()
    }

    fun stopListening() {
        speechController.stopListening()
        pauseMonitorJob?.cancel()
        _isLongPauseActive.value = false
        _currentSilenceSec.value = 0f
        flushRamToSql("Listening Stopped")
        saveCurrentSessionSnapshot()
    }

    fun submitManualUtterance(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        if (sessionStartMs == 0L) {
            sessionStartMs = System.currentTimeMillis()
        }
        viewModelScope.launch {
            val sentences = SpeechAnalyzer.splitIntoSentences(cleaned)
            if (sentences.isEmpty()) {
                processFinalUtterance(cleaned)
            } else {
                for (sentence in sentences) {
                    processFinalUtterance(sentence)
                }
            }
        }
    }

    fun runRehearsalSample(sampleIndex: Int) {
        demoStreamJob?.cancel()
        if (sessionStartMs == 0L) {
            sessionStartMs = System.currentTimeMillis()
        }
        val samples = when (sampleIndex) {
            0 -> listOf(
                "So like, welcome back to the podcast and basically I think this new microphone setup is actually really good for like everyday creators.",
                "And we tried to record in a quiet room and it was kind of sort of hard because the echo was huge and then we moved the desk and fixed the whole thing.",
                "Honestly, this thing is really awesome when you want a good sound without spending a lot of time."
            )
            1 -> listOf(
                "I hate how terrible that legacy software feels because it is always slow and the interface is frankly useless.",
                "People say the old workflow is fine, right, um, actually it is a huge problem that makes good teams feel stuck.",
                "Let's unpack a better way to build clear systems that help creators work fast."
            )
            else -> listOf(
                "Today we are breaking down why concise adlib speaking matters for podcast hosts.",
                "Notice how trimming filler words like um and basically makes every point land with authority.",
                "Instead of saying a thing is good twice, try specific words like compelling or foundational."
            )
        }
        demoStreamJob = viewModelScope.launch {
            for (line in samples) {
                processFinalUtterance(line)
                delay(650L)
            }
        }
    }

    private suspend fun processFinalUtterance(utterance: String) {
        if (allScriptWords.isNotEmpty()) {
            val baseCursor = if (hasActivePartialUtterance) cursorAtUtteranceStart else _scriptMatchedWordIndex.value
            val nextCursor = ScriptSyncEngine.advanceCursor(
                allWords = allScriptWords,
                currentCursor = baseCursor,
                newlyHeardWords = RamWordTokenizer.extractWords(utterance)
            )
            _scriptMatchedWordIndex.value = nextCursor
            cursorAtUtteranceStart = nextCursor
            hasActivePartialUtterance = false
        }

        val settings = repository.settingsFlow.first()
        val lexicon = repository.observeCustomLexicon().first()
        val plugin = pluginRegistry.getPlugin(settings.activePluginId)
        val (blocklist, alwaysTrack, _) = SpeechAnalyzer.extractLexiconMaps(lexicon)

        ramTokenizer.tokenizeAndRecord(utterance, alwaysTrack)

        val sessionCountMap = ramTokenizer.sessionTokens.value.associate { it.word to it.sessionCount }
        val splitSentences = SpeechAnalyzer.splitIntoSentences(utterance)
            .ifEmpty { listOf(utterance) }

        val newAnalyzed = splitSentences.map { sentenceText ->
            SpeechAnalyzer.analyzeSentence(
                id = nextSentenceId++,
                rawText = sentenceText,
                sessionCounts = sessionCountMap,
                blocklist = blocklist,
                alwaysTrack = alwaysTrack,
                runOnWordThreshold = settings.runOnWordThreshold,
                highlightTone = settings.highlightAggressiveTone,
                highlightRunOn = settings.highlightRunOnSentences,
                plugin = plugin
            )
        }

        // Re-evaluate existing last sentences with updated session counts so redundancy highlights stay live
        val combined = (_sessionSentences.value + newAnalyzed).takeLast(12).map { existing ->
            SpeechAnalyzer.analyzeSentence(
                id = existing.id,
                rawText = existing.rawText,
                sessionCounts = sessionCountMap,
                blocklist = blocklist,
                alwaysTrack = alwaysTrack,
                runOnWordThreshold = settings.runOnWordThreshold,
                highlightTone = settings.highlightAggressiveTone,
                highlightRunOn = settings.highlightRunOnSentences,
                plugin = plugin
            )
        }
        _sessionSentences.value = combined
        updateWpm()
    }

    // --- Voice-Synced Script Controls ---

    fun setTeleprompterMode(mode: TeleprompterMode) {
        _teleprompterMode.value = mode
    }

    fun loadScriptText(text: String, switchToScriptMode: Boolean = true) {
        val cleaned = text.trim()
        _scriptRawText.value = cleaned
        val parsedLines = ScriptSyncEngine.parseScript(cleaned)
        _scriptLines.value = parsedLines
        allScriptWords = parsedLines.flatMap { it.words }
        _scriptMatchedWordIndex.value = 0
        cursorAtUtteranceStart = 0
        hasActivePartialUtterance = false
        if (switchToScriptMode && parsedLines.isNotEmpty()) {
            _teleprompterMode.value = TeleprompterMode.SCRIPT_SYNC
        }
    }

    fun importScriptFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val imported = runCatching {
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader().readText().take(200_000)
                }
            }.getOrNull()
            if (!imported.isNullOrBlank()) {
                loadScriptText(imported, switchToScriptMode = true)
            }
        }
    }

    fun jumpScriptCursor(wordIndex: Int) {
        val clamped = wordIndex.coerceIn(0, allScriptWords.size)
        _scriptMatchedWordIndex.value = clamped
        cursorAtUtteranceStart = clamped
        hasActivePartialUtterance = false
    }

    fun resetScriptCursor() {
        jumpScriptCursor(0)
    }

    fun simulateNextScriptLine() {
        val lines = _scriptLines.value
        if (lines.isEmpty()) return
        val currentIdx = _scriptMatchedWordIndex.value
        val nextLine = lines.firstOrNull { line -> line.words.any { it.index >= currentIdx } } ?: return
        val spokenLine = nextLine.words.joinToString(" ") { it.rawText }
        submitManualUtterance(spokenLine)
    }

    private fun updateWpm() {
        val totalWords = ramTokenizer.getTotalSessionWords()
        if (sessionStartMs == 0L || totalWords == 0) {
            _sessionWpm.value = 0
            return
        }
        val elapsedMinutes = ((System.currentTimeMillis() - sessionStartMs).coerceAtLeast(3000L)) / 60_000f
        _sessionWpm.value = (totalWords / elapsedMinutes).toInt().coerceIn(0, 350)
    }

    private fun startPauseMonitor() {
        pauseMonitorJob?.cancel()
        pauseMonitorJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val lastVoice = speechController.lastVocalActivityMs.value
                val state = speechController.listenState.value
                if (state is SpeechListenState.Listening && lastVoice > 0L) {
                    val silenceSec = (System.currentTimeMillis() - lastVoice) / 1000f
                    _currentSilenceSec.value = silenceSec
                    val threshold = uiState.value.settings.longPauseThresholdSec
                    if (silenceSec >= threshold) {
                        _isLongPauseActive.value = true
                        if (!pauseFlaggedForCurrentSilence) {
                            pauseFlaggedForCurrentSilence = true
                            _longPauseCount.value += 1
                        }
                    } else {
                        _isLongPauseActive.value = false
                        pauseFlaggedForCurrentSilence = false
                    }
                } else {
                    _isLongPauseActive.value = false
                    _currentSilenceSec.value = 0f
                }
            }
        }
    }

    fun selectWord(word: String) {
        val cleaned = word.lowercase().trim { !it.isLetterOrDigit() && it != '\'' }
        if (cleaned.isNotEmpty()) {
            _selectedWordString.value = cleaned
        }
    }

    fun clearSelectedWord() {
        _selectedWordString.value = null
    }

    fun selectSentence(sentenceId: Long) {
        _selectedSentenceId.value = sentenceId
    }

    fun flushRamToSql(reason: String = "Manual Flush") {
        app.flushRamBufferToSql(reason)
    }

    fun resetCurrentSession() {
        demoStreamJob?.cancel()
        if (ramTokenizer.getTotalSessionWords() > 0) {
            flushRamToSql("Session Reset")
            saveCurrentSessionSnapshot()
        }
        ramTokenizer.clearSession()
        _sessionSentences.value = emptyList()
        _selectedWordString.value = null
        _selectedSentenceId.value = null
        _longPauseCount.value = 0
        _currentSilenceSec.value = 0f
        _isLongPauseActive.value = false
        _sessionWpm.value = 0
        sessionStartMs = 0L
    }

    private fun saveCurrentSessionSnapshot() {
        val totalWords = ramTokenizer.getTotalSessionWords()
        if (totalWords < 3) return
        val sentences = _sessionSentences.value
        val activeSpeaker = uiState.value.activeSpeaker
        val fillers = uiState.value.redundantWords.filter { it.isAlwaysTracked }.sumOf { it.count }
        val runOns = sentences.count { SentenceFlag.RUN_ON in it.flags }
        val toneAlerts = sentences.count { SentenceFlag.NEGATIVE_TONE in it.flags }
        val uniqueCount = ramTokenizer.sessionTokens.value.size
        val avgLen = ramTokenizer.getAverageWordLength()
        val wpm = _sessionWpm.value
        val pauses = _longPauseCount.value
        val start = if (sessionStartMs > 0L) sessionStartMs else System.currentTimeMillis() - 10_000L

        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSessionSummary(
                SessionSummaryEntity(
                    speakerId = activeSpeaker?.id ?: 1L,
                    speakerName = activeSpeaker?.name ?: "Host (Primary)",
                    startedAt = start,
                    endedAt = System.currentTimeMillis(),
                    totalWords = totalWords,
                    uniqueWords = uniqueCount,
                    fillerCount = fillers,
                    runOnCount = runOns,
                    toneAlertCount = toneAlerts,
                    longPauseCount = pauses,
                    avgWordLength = avgLen,
                    wordsPerMinute = wpm
                )
            )
        }
    }

    // --- Dictionary / Lexicon & Speaker Actions ---

    fun addBlocklistWord(word: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertLexiconEntry(word, LexiconEntryType.BLOCKLIST, note = "User blocklist")
        }
    }

    fun addAlwaysTrackWord(word: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertLexiconEntry(word, LexiconEntryType.ALWAYS_TRACK, note = "Always-track filler")
        }
    }

    fun addCustomSynonym(word: String, synonymsCsv: String, note: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertLexiconEntry(
                word = word,
                type = LexiconEntryType.CUSTOM_SYNONYM,
                synonymsCsv = synonymsCsv,
                note = note.ifBlank { "Custom dictionary" }
            )
        }
    }

    fun removeLexiconWord(word: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeLexiconEntry(word)
        }
    }

    fun switchSpeaker(speakerId: Long) {
        flushRamToSql("Speaker Switch")
        viewModelScope.launch(Dispatchers.IO) {
            repository.switchActiveSpeaker(speakerId)
        }
    }

    fun addSpeakerProfile(name: String, role: String, targetWpm: Int, voiceNote: String) {
        if (name.isBlank()) return
        flushRamToSql("New Speaker Created")
        viewModelScope.launch(Dispatchers.IO) {
            repository.addSpeakerProfile(name, role.ifBlank { "Guest" }, targetWpm, voiceNote)
        }
    }

    fun deleteSpeakerProfile(speakerId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val speakers = uiState.value.speakers
            if (speakers.size <= 1) return@launch
            val remaining = speakers.firstOrNull { it.id != speakerId }
            if (remaining != null && uiState.value.activeSpeaker?.id == speakerId) {
                repository.switchActiveSpeaker(remaining.id)
            }
            repository.deleteSpeakerProfile(speakerId)
        }
    }

    fun clearAllLifetimeStats() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllStats()
        }
    }

    // --- Appearance & Settings ---

    fun toggleMirrorHorizontal() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(mirrorHorizontal = !it.mirrorHorizontal) }
        }
    }

    fun toggleMirrorVertical() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(mirrorVertical = !it.mirrorVertical) }
        }
    }

    fun toggleRotate180() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(rotate180 = !it.rotate180) }
        }
    }

    fun setThemeMode(mode: StudioThemeMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun setCustomColor(role: AppColorRole, argb: Int?) {
        viewModelScope.launch {
            repository.updateSettings { settings ->
                settings.copy(customColors = settings.customColors.withOverride(role, argb))
            }
        }
    }

    fun resetAllCustomColors() {
        viewModelScope.launch {
            repository.updateSettings { settings ->
                settings.copy(customColors = CustomColorOverrides())
            }
        }
    }

    fun setTeleprompterFontSize(sizeSp: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(teleprompterFontSizeSp = sizeSp.coerceIn(16f, 44f)) }
        }
    }

    fun setLineHeightMultiplier(multiplier: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(lineHeightMultiplier = multiplier.coerceIn(1.15f, 2.0f)) }
        }
    }

    fun setWordCountdownTarget(target: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(wordCountdownTarget = target.coerceAtLeast(0)) }
        }
    }

    fun setLongPauseThreshold(seconds: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(longPauseThresholdSec = seconds.coerceIn(1.0f, 8.0f)) }
        }
    }

    fun setRunOnWordThreshold(words: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(runOnWordThreshold = words.coerceIn(12, 45)) }
        }
    }

    fun setActivePlugin(pluginId: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(activePluginId = pluginId) }
        }
    }

    fun toggleHighlightTone() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(highlightAggressiveTone = !it.highlightAggressiveTone) }
        }
    }

    fun toggleHighlightRunOn() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(highlightRunOnSentences = !it.highlightRunOnSentences) }
        }
    }

    fun toggleShowExtendedMetrics() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(showExtendedMetrics = !it.showExtendedMetrics) }
        }
    }

    fun completeTutorial() {
        _forceShowTutorial.value = false
        viewModelScope.launch {
            repository.updateSettings { it.copy(hasCompletedTutorial = true) }
        }
    }

    fun replayTutorial() {
        _forceShowTutorial.value = true
    }

    override fun onCleared() {
        super.onCleared()
        flushRamToSql("ViewModel Cleared")
        speechController.release()
    }
}
