package com.example.domain.speech

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SpeechListenState {
    data object Idle : SpeechListenState
    data object Listening : SpeechListenState
    data class Unavailable(val reason: String) : SpeechListenState
    data class Error(val message: String, val errorCode: Int = -1) : SpeechListenState
}

internal enum class ErrorDisposition {
    SILENCE_RESTART,
    BUSY_RETRY,
    AUDIO_RETRY,
    RECOVERABLE_SWITCH_OR_BACKOFF,
    FATAL
}

internal sealed interface RecognizerStrategy {
    data object DefaultSystem : RecognizerStrategy
    data class ServiceComponent(val packageName: String, val className: String) : RecognizerStrategy
    data object OnDevice : RecognizerStrategy
}

internal object SpeechRecoveryPolicy {
    private val preferredPackages = listOf(
        "com.google.android.tts",
        "com.google.android.googlequicksearchbox",
        "com.google.android.as"
    )

    fun orderServiceComponents(candidates: List<Pair<String, String>>): List<Pair<String, String>> {
        if (candidates.isEmpty()) return emptyList()
        return candidates
            .distinct()
            .sortedWith(
                compareBy<Pair<String, String>>(
                    { (pkg, _) ->
                        val idx = preferredPackages.indexOf(pkg)
                        if (idx >= 0) idx else preferredPackages.size
                    },
                    { (pkg, _) -> pkg },
                    { (_, cls) -> cls }
                )
            )
    }

    fun buildStrategies(
        isSystemAvailable: Boolean,
        isOnDeviceAvailable: Boolean,
        discoveredServices: List<Pair<String, String>>
    ): List<RecognizerStrategy> {
        val result = mutableListOf<RecognizerStrategy>()
        if (isSystemAvailable) {
            result += RecognizerStrategy.DefaultSystem
        }
        orderServiceComponents(discoveredServices).forEach { (pkg, cls) ->
            result += RecognizerStrategy.ServiceComponent(pkg, cls)
        }
        if (isOnDeviceAvailable) {
            result += RecognizerStrategy.OnDevice
        }
        return result
    }

    fun classifyError(errorCode: Int): ErrorDisposition = when (errorCode) {
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ErrorDisposition.SILENCE_RESTART

        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> ErrorDisposition.BUSY_RETRY

        SpeechRecognizer.ERROR_AUDIO -> ErrorDisposition.AUDIO_RETRY

        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> ErrorDisposition.FATAL

        // 11 = ERROR_SERVER_DISCONNECTED, 12 = ERROR_LANGUAGE_NOT_SUPPORTED, 13 = ERROR_LANGUAGE_UNAVAILABLE
        11,
        12,
        13,
        SpeechRecognizer.ERROR_CLIENT,
        SpeechRecognizer.ERROR_SERVER,
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> ErrorDisposition.RECOVERABLE_SWITCH_OR_BACKOFF

        else -> ErrorDisposition.RECOVERABLE_SWITCH_OR_BACKOFF
    }

    fun backoffDelayMs(consecutiveFailures: Int): Long = when (consecutiveFailures.coerceAtLeast(1)) {
        1 -> 400L
        2 -> 800L
        3 -> 1300L
        else -> 1800L
    }
}

class LiveSpeechController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var boundStrategy: RecognizerStrategy? = null
    private var strategies: List<RecognizerStrategy> = emptyList()
    private var strategyIndex = 0
    private var shouldKeepListening = false
    private var activeLocaleTag = "en-US"
    private var sessionGeneration = 0
    private var consecutiveFatalFailures = 0
    private var busyRetries = 0
    private var audioRetries = 0
    private var hasSucceededInSession = false

    private val _listenState = MutableStateFlow<SpeechListenState>(SpeechListenState.Idle)
    val listenState: StateFlow<SpeechListenState> = _listenState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _finalUtterances = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val finalUtterances: SharedFlow<String> = _finalUtterances.asSharedFlow()

    private val _lastVocalActivityMs = MutableStateFlow(0L)
    val lastVocalActivityMs: StateFlow<Long> = _lastVocalActivityMs.asStateFlow()

    fun isRecognizerAvailable(): Boolean = resolveStrategies().isNotEmpty()

    fun startListening(localeTag: String) {
        activeLocaleTag = localeTag
        mainHandler.post {
            mainHandler.removeCallbacksAndMessages(null)
            strategies = resolveStrategies()

            if (strategies.isEmpty()) {
                _listenState.value = SpeechListenState.Unavailable(
                    "Speech Recognition service is not installed on this device or emulator. Use Practice Input or Example Takes below to test live analysis."
                )
                return@post
            }

            sessionGeneration += 1
            strategyIndex = 0
            consecutiveFatalFailures = 0
            busyRetries = 0
            audioRetries = 0
            hasSucceededInSession = false
            shouldKeepListening = true
            _lastVocalActivityMs.value = System.currentTimeMillis()
            _listenState.value = SpeechListenState.Listening
            startListeningCycle(reuseExisting = true, expectedGeneration = sessionGeneration)
        }
    }

    fun stopListening() {
        mainHandler.post {
            sessionGeneration += 1
            mainHandler.removeCallbacksAndMessages(null)
            shouldKeepListening = false
            _partialTranscript.value = ""
            _rmsLevel.value = 0f
            _listenState.value = SpeechListenState.Idle
            destroyRecognizerOnly()
        }
    }

    private fun resolveStrategies(): List<RecognizerStrategy> {
        val systemAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
        val onDeviceAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        val discoveredServices = queryRecognitionServices()
        return SpeechRecoveryPolicy.buildStrategies(
            isSystemAvailable = systemAvailable,
            isOnDeviceAvailable = onDeviceAvailable,
            discoveredServices = discoveredServices
        )
    }

    private fun queryRecognitionServices(): List<Pair<String, String>> {
        val intent = Intent(RecognitionService.SERVICE_INTERFACE)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.queryIntentServices(intent, 0)
            }
        }.getOrDefault(emptyList())

        return resolved.mapNotNull { info ->
            val serviceInfo = info.serviceInfo ?: return@mapNotNull null
            serviceInfo.packageName to serviceInfo.name
        }
    }

    private fun destroyRecognizerOnly() {
        val current = recognizer
        recognizer = null
        boundStrategy = null
        if (current != null) {
            runCatching { current.cancel() }
            runCatching { current.destroy() }
        }
    }

    private fun createRecognizerForStrategy(strategy: RecognizerStrategy): SpeechRecognizer {
        return when (strategy) {
            is RecognizerStrategy.OnDevice -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
                ) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                }
            }

            is RecognizerStrategy.ServiceComponent -> {
                SpeechRecognizer.createSpeechRecognizer(
                    appContext,
                    ComponentName(strategy.packageName, strategy.className)
                )
            }

            is RecognizerStrategy.DefaultSystem -> {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        }
    }

    private fun buildRecognitionIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLocaleTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeLocaleTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
    }

    private fun scheduleRestart(
        reuseExisting: Boolean,
        delayMs: Long,
        expectedGeneration: Int
    ) {
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            startListeningCycle(reuseExisting = reuseExisting, expectedGeneration = expectedGeneration)
        }, delayMs)
    }

    private fun startListeningCycle(
        reuseExisting: Boolean,
        expectedGeneration: Int
    ) {
        if (!shouldKeepListening || expectedGeneration != sessionGeneration) return
        if (strategies.isEmpty()) {
            strategies = resolveStrategies()
            if (strategies.isEmpty()) {
                _listenState.value = SpeechListenState.Unavailable(
                    "Speech Recognition service is not installed on this device or emulator. Use Practice Input or Example Takes below to test live analysis."
                )
                shouldKeepListening = false
                return
            }
        }

        val targetStrategy = strategies[strategyIndex.coerceIn(0, strategies.lastIndex)]
        val needsNewInstance = !reuseExisting || recognizer == null || boundStrategy != targetStrategy

        if (needsNewInstance) {
            destroyRecognizerOnly()
            val created = runCatching {
                createRecognizerForStrategy(targetStrategy)
            }.getOrNull()

            if (created == null) {
                handleBinderOrConnectFailure(errorCode = 11, expectedGeneration = expectedGeneration)
                return
            }

            recognizer = created
            boundStrategy = targetStrategy
            created.setRecognitionListener(createRecognitionListener(created, expectedGeneration))
        }

        val activeRecognizer = recognizer ?: return
        val started = runCatching {
            activeRecognizer.startListening(buildRecognitionIntent())
        }

        if (started.isFailure) {
            handleBinderOrConnectFailure(errorCode = 11, expectedGeneration = expectedGeneration)
        }
    }

    private fun createRecognitionListener(
        ownerRecognizer: SpeechRecognizer,
        expectedGeneration: Int
    ): RecognitionListener {
        return object : RecognitionListener {
            private fun isStale(): Boolean =
                !shouldKeepListening || expectedGeneration != sessionGeneration || recognizer !== ownerRecognizer

            override fun onReadyForSpeech(params: Bundle?) {
                if (isStale()) return
                busyRetries = 0
                audioRetries = 0
                _listenState.value = SpeechListenState.Listening
            }

            override fun onBeginningOfSpeech() {
                if (isStale()) return
                hasSucceededInSession = true
                consecutiveFatalFailures = 0
                _lastVocalActivityMs.value = System.currentTimeMillis()
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (isStale()) return
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
                if (rmsdB > 2.2f) {
                    _lastVocalActivityMs.value = System.currentTimeMillis()
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (isStale()) return
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                if (isStale()) return
                _rmsLevel.value = 0f

                when (SpeechRecoveryPolicy.classifyError(error)) {
                    ErrorDisposition.SILENCE_RESTART -> {
                        // Normal silence/no-match cycle: keep the same SpeechRecognizer bound so we do not trigger Error 11!
                        scheduleRestart(
                            reuseExisting = true,
                            delayMs = 150L,
                            expectedGeneration = expectedGeneration
                        )
                    }

                    ErrorDisposition.BUSY_RETRY -> {
                        busyRetries += 1
                        if (busyRetries <= 2) {
                            runCatching { ownerRecognizer.cancel() }
                            scheduleRestart(
                                reuseExisting = true,
                                delayMs = 380L,
                                expectedGeneration = expectedGeneration
                            )
                        } else {
                            busyRetries = 0
                            destroyRecognizerOnly()
                            scheduleRestart(
                                reuseExisting = false,
                                delayMs = 600L,
                                expectedGeneration = expectedGeneration
                            )
                        }
                    }

                    ErrorDisposition.AUDIO_RETRY -> {
                        audioRetries += 1
                        if (audioRetries <= 2) {
                            destroyRecognizerOnly()
                            scheduleRestart(
                                reuseExisting = false,
                                delayMs = 600L,
                                expectedGeneration = expectedGeneration
                            )
                        } else {
                            failSession(error)
                        }
                    }

                    ErrorDisposition.FATAL -> {
                        failSession(error)
                    }

                    ErrorDisposition.RECOVERABLE_SWITCH_OR_BACKOFF -> {
                        handleBinderOrConnectFailure(errorCode = error, expectedGeneration = expectedGeneration)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (isStale()) return
                hasSucceededInSession = true
                consecutiveFatalFailures = 0
                busyRetries = 0

                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    _lastVocalActivityMs.value = System.currentTimeMillis()
                    _finalUtterances.tryEmit(text)
                }
                _partialTranscript.value = ""
                if (shouldKeepListening) {
                    // Reuse the existing recognizer link rather than destroying & recreating every phrase
                    scheduleRestart(
                        reuseExisting = true,
                        delayMs = 140L,
                        expectedGeneration = expectedGeneration
                    )
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isStale()) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    hasSucceededInSession = true
                    consecutiveFatalFailures = 0
                    _partialTranscript.value = partial
                    _lastVocalActivityMs.value = System.currentTimeMillis()
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }

    private fun handleBinderOrConnectFailure(errorCode: Int, expectedGeneration: Int) {
        if (!shouldKeepListening || expectedGeneration != sessionGeneration) return

        destroyRecognizerOnly()
        consecutiveFatalFailures += 1

        val strategyCount = strategies.size.coerceAtLeast(1)
        val maxRetries = (strategyCount * 2).coerceIn(4, 10)

        if (consecutiveFatalFailures <= maxRetries) {
            // If this strategy already worked during this session and only had a single hiccup,
            // give it one quick reconnect first before cycling to the next available engine.
            val keepCurrentOnce = hasSucceededInSession && consecutiveFatalFailures == 1 &&
                errorCode != 12 && errorCode != 13
            if (!keepCurrentOnce && strategyCount > 1) {
                strategyIndex = (strategyIndex + 1) % strategyCount
            }
            val backoff = SpeechRecoveryPolicy.backoffDelayMs(consecutiveFatalFailures)
            scheduleRestart(
                reuseExisting = false,
                delayMs = backoff,
                expectedGeneration = expectedGeneration
            )
            return
        }

        failSession(errorCode)
    }

    private fun failSession(error: Int) {
        shouldKeepListening = false
        mainHandler.removeCallbacksAndMessages(null)
        destroyRecognizerOnly()

        val message = when (error) {
            11 -> "Live voice-to-text isn't connected on this device right now. Tap Try Mic Again, or use Practice Input, Voice Popup, or an example take."
            12, 13 -> "Voice recognition for $activeLocaleTag isn't downloaded on this device. Try Practice Input or an example take below."
            SpeechRecognizer.ERROR_AUDIO -> "Couldn't read audio from the microphone. Try again or use Practice Input."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Please allow microphone access to listen to your speech."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                "Voice recognition needs an internet connection on this device. You can still use Practice Input below."
            SpeechRecognizer.ERROR_SERVER ->
                "Voice service had a hiccup. Tap Try Mic Again or use Practice Input below."
            SpeechRecognizer.ERROR_CLIENT ->
                "Mic session was interrupted. Tap Try Mic Again to restart."
            else -> "Live voice recognition isn't available right now. Use Practice Input or an example take below."
        }
        _listenState.value = SpeechListenState.Error(message, error)
    }

    fun release() {
        stopListening()
    }
}
