package com.example.domain.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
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

class LiveSpeechController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var shouldKeepListening = false
    private var activeLocaleTag = "en-US"
    private var useOnDeviceRecognizer = false
    private var serverDisconnectRetries = 0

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

    fun isRecognizerAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext))

    fun startListening(localeTag: String) {
        activeLocaleTag = localeTag
        mainHandler.post {
            val cloudAvailable = SpeechRecognizer.isRecognitionAvailable(appContext)
            val onDeviceAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)

            if (!cloudAvailable && !onDeviceAvailable) {
                _listenState.value = SpeechListenState.Unavailable(
                    "Speech Recognition service is not installed on this device or emulator. Use Rehearsal Input or Sample Takes below to test live analysis."
                )
                return@post
            }

            useOnDeviceRecognizer = !cloudAvailable && onDeviceAvailable
            serverDisconnectRetries = 0
            shouldKeepListening = true
            _lastVocalActivityMs.value = System.currentTimeMillis()
            startInternal()
        }
    }

    fun stopListening() {
        mainHandler.post {
            shouldKeepListening = false
            _partialTranscript.value = ""
            _rmsLevel.value = 0f
            _listenState.value = SpeechListenState.Idle
            runCatching {
                recognizer?.stopListening()
                recognizer?.cancel()
                recognizer?.destroy()
            }
            recognizer = null
        }
    }

    private fun createRecognizer(): SpeechRecognizer {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            useOnDeviceRecognizer &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
    }

    private fun startInternal() {
        if (!shouldKeepListening) return
        runCatching {
            recognizer?.destroy()
        }
        val sr = createRecognizer()
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                serverDisconnectRetries = 0
                _listenState.value = SpeechListenState.Listening
            }

            override fun onBeginningOfSpeech() {
                _lastVocalActivityMs.value = System.currentTimeMillis()
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
                if (rmsdB > 2.2f) {
                    _lastVocalActivityMs.value = System.currentTimeMillis()
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _rmsLevel.value = 0f
                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY

                if (shouldKeepListening && recoverable) {
                    mainHandler.postDelayed({ startInternal() }, 250L)
                    return
                }

                // Error 11 = ERROR_SERVER_DISCONNECTED (API 31+), Error 2 = ERROR_NETWORK, Error 4 = ERROR_SERVER
                val isServerFailure = error == 11 ||
                    error == SpeechRecognizer.ERROR_NETWORK ||
                    error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_SERVER

                if (shouldKeepListening && isServerFailure) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !useOnDeviceRecognizer &&
                        SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
                    ) {
                        useOnDeviceRecognizer = true
                        mainHandler.postDelayed({ startInternal() }, 200L)
                        return
                    }
                    if (error == 11 && serverDisconnectRetries < 1) {
                        serverDisconnectRetries += 1
                        mainHandler.postDelayed({ startInternal() }, 350L)
                        return
                    }
                }

                if (shouldKeepListening) {
                    val message = when (error) {
                        11 -> "Live voice-to-text isn't connected on this device right now. You can still test everything using Practice Input, Voice Popup, or an example take."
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
                    shouldKeepListening = false
                }
            }

            override fun onResults(results: Bundle?) {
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
                    mainHandler.postDelayed({ startInternal() }, 120L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _partialTranscript.value = partial
                    _lastVocalActivityMs.value = System.currentTimeMillis()
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        sr.startListening(intent)
    }

    fun release() {
        stopListening()
    }
}
