package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.speech.SpeechListenState
import com.example.ui.AppDestination
import com.example.ui.CadenceViewModel
import com.example.ui.components.TutorialOverlay
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.LexiconAndPluginsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CadenceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CadenceRootApp()
        }
    }
}

@Composable
fun CadenceRootApp(
    viewModel: CadenceViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by remember { mutableStateOf(AppDestination.STUDIO) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.startListening()
        }
    }

    val voiceDialogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.submitManualUtterance(spoken)
            }
        }
    }

    val importScriptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importScriptFromUri(uri)
        }
    }

    // Flush RAM token buffer to Room SQLite automatically whenever the app stops/exits
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.flushRamToSql("Activity Exit / Background")
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // BackHandler returns from secondary destinations back to Studio
    BackHandler(enabled = currentDestination != AppDestination.STUDIO) {
        currentDestination = AppDestination.STUDIO
    }

    val onToggleListening: () -> Unit = {
        if (uiState.listenState is SpeechListenState.Listening) {
            viewModel.stopListening()
        } else if (hasMicPermission) {
            viewModel.startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val onLaunchVoiceDialog: () -> Unit = {
        val localeTag = uiState.availablePlugins
            .firstOrNull { it.id == uiState.settings.activePluginId }
            ?.localeTag ?: "en-US"
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak your adlib take...")
        }
        runCatching { voiceDialogLauncher.launch(intent) }
    }

    val onCycleSpeaker: () -> Unit = {
        val list = uiState.speakers
        if (list.size > 1) {
            val idx = list.indexOfFirst { it.isActive }
            val next = list[(idx + 1) % list.size]
            viewModel.switchSpeaker(next.id)
        } else {
            currentDestination = AppDestination.ANALYTICS
        }
    }

    CadenceTheme(
        themeMode = uiState.settings.themeMode,
        customColors = uiState.settings.customColors
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 840.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest, selected),
                                            contentDescription = destinationLabel(dest)
                                        )
                                    },
                                    label = { Text(destinationLabel(dest)) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = destinationIcon(dest, selected),
                                            contentDescription = destinationLabel(dest)
                                        )
                                    },
                                    label = { Text(destinationLabel(dest)) },
                                    modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentDestination) {
                            AppDestination.STUDIO -> StudioScreen(
                                state = uiState,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onToggleListening = onToggleListening,
                                onLaunchVoiceDialog = onLaunchVoiceDialog,
                                onFlushRam = { viewModel.flushRamToSql("Manual Sync") },
                                onResetSession = { viewModel.resetCurrentSession() },
                                onCycleSpeaker = onCycleSpeaker,
                                onSetTeleprompterMode = { viewModel.setTeleprompterMode(it) },
                                onLoadScriptText = { viewModel.loadScriptText(it) },
                                onImportScriptFile = {
                                    runCatching {
                                        importScriptLauncher.launch(arrayOf("text/plain", "text/markdown", "text/*"))
                                    }
                                },
                                onJumpScriptCursor = { viewModel.jumpScriptCursor(it) },
                                onResetScriptCursor = { viewModel.resetScriptCursor() },
                                onSimulateNextLine = { viewModel.simulateNextScriptLine() },
                                onWordClick = { viewModel.selectWord(it) },
                                onClearSelectedWord = { viewModel.clearSelectedWord() },
                                onSentenceClick = { viewModel.selectSentence(it) },
                                onToggleMirrorH = { viewModel.toggleMirrorHorizontal() },
                                onToggleMirrorV = { viewModel.toggleMirrorVertical() },
                                onToggleRotate180 = { viewModel.toggleRotate180() },
                                onAddToBlocklist = { viewModel.addBlocklistWord(it) },
                                onAddToAlwaysTrack = { viewModel.addAlwaysTrackWord(it) },
                                onRunSample = { viewModel.runRehearsalSample(it) },
                                onSubmitRehearsalText = { viewModel.submitManualUtterance(it) }
                            )

                            AppDestination.ANALYTICS -> AnalyticsScreen(
                                state = uiState,
                                onSwitchSpeaker = { viewModel.switchSpeaker(it) },
                                onAddSpeaker = { name, role, wpm, note ->
                                    viewModel.addSpeakerProfile(name, role, wpm, note)
                                },
                                onDeleteSpeaker = { viewModel.deleteSpeakerProfile(it) },
                                onFlushRamToSql = { viewModel.flushRamToSql("Analytics Manual Flush") },
                                onClearLifetimeStats = { viewModel.clearAllLifetimeStats() }
                            )

                            AppDestination.LEXICON -> LexiconAndPluginsScreen(
                                state = uiState,
                                onAddBlocklistWord = { viewModel.addBlocklistWord(it) },
                                onAddAlwaysTrackWord = { viewModel.addAlwaysTrackWord(it) },
                                onAddCustomSynonym = { word, syns -> viewModel.addCustomSynonym(word, syns) },
                                onRemoveLexiconWord = { viewModel.removeLexiconWord(it) },
                                onSelectPlugin = { viewModel.setActivePlugin(it) }
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                state = uiState,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetCustomColor = { role, argb -> viewModel.setCustomColor(role, argb) },
                                onResetAllColors = { viewModel.resetAllCustomColors() },
                                onSetFontSize = { viewModel.setTeleprompterFontSize(it) },
                                onSetLineHeight = { viewModel.setLineHeightMultiplier(it) },
                                onToggleMirrorH = { viewModel.toggleMirrorHorizontal() },
                                onToggleMirrorV = { viewModel.toggleMirrorVertical() },
                                onToggleRotate180 = { viewModel.toggleRotate180() },
                                onSetCountdownTarget = { viewModel.setWordCountdownTarget(it) },
                                onSetPauseThreshold = { viewModel.setLongPauseThreshold(it) },
                                onSetRunOnThreshold = { viewModel.setRunOnWordThreshold(it) },
                                onToggleHighlightTone = { viewModel.toggleHighlightTone() },
                                onToggleHighlightRunOn = { viewModel.toggleHighlightRunOn() },
                                onToggleShowExtendedMetrics = { viewModel.toggleShowExtendedMetrics() },
                                onReplayTutorial = {
                                    currentDestination = AppDestination.STUDIO
                                    viewModel.replayTutorial()
                                }
                            )
                        }
                    }
                }
            }

            if (uiState.shouldShowTutorial) {
                TutorialOverlay(
                    onFinish = { viewModel.completeTutorial() }
                )
            }
        }
    }
}

@Composable
private fun destinationLabel(dest: AppDestination): String = when (dest) {
    AppDestination.STUDIO -> stringResource(R.string.nav_studio)
    AppDestination.ANALYTICS -> stringResource(R.string.nav_analytics)
    AppDestination.LEXICON -> stringResource(R.string.nav_dictionaries)
    AppDestination.SETTINGS -> stringResource(R.string.nav_settings)
}

private fun destinationIcon(dest: AppDestination, selected: Boolean) = when (dest) {
    AppDestination.STUDIO -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
    AppDestination.ANALYTICS -> if (selected) Icons.Rounded.Analytics else Icons.Outlined.Analytics
    AppDestination.LEXICON -> if (selected) Icons.Rounded.Book else Icons.Outlined.Book
    AppDestination.SETTINGS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
}
