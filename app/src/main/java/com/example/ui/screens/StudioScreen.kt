package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.analysis.SelectedWordDetail
import com.example.domain.speech.SpeechListenState
import com.example.ui.StudioUiState
import com.example.ui.TeleprompterMode
import com.example.ui.components.CompactListeningBar
import com.example.ui.components.RehearsalAndScriptPanel
import com.example.ui.components.StudioStatusHeader
import com.example.ui.components.SynonymAndRephraseCoachPanel
import com.example.ui.components.TeleprompterTranscriptCard
import com.example.ui.components.WordRedundancyPanel
import com.example.ui.theme.LocalCadenceColors

@Composable
fun StudioScreen(
    state: StudioUiState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onToggleListening: () -> Unit,
    onLaunchVoiceDialog: () -> Unit,
    onFlushRam: () -> Unit,
    onResetSession: () -> Unit,
    onCycleSpeaker: () -> Unit,
    onSetTeleprompterMode: (TeleprompterMode) -> Unit,
    onLoadScriptText: (String) -> Unit,
    onImportScriptFile: () -> Unit,
    onJumpScriptCursor: (Int) -> Unit,
    onResetScriptCursor: () -> Unit,
    onSimulateNextLine: () -> Unit,
    onWordClick: (String) -> Unit,
    onClearSelectedWord: () -> Unit,
    onSentenceClick: (Long) -> Unit,
    onToggleMirrorH: () -> Unit,
    onToggleMirrorV: () -> Unit,
    onToggleRotate180: () -> Unit,
    onAddToBlocklist: (String) -> Unit,
    onAddToAlwaysTrack: (String) -> Unit,
    onRunSample: (Int) -> Unit,
    onSubmitRehearsalText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = state.listenState is SpeechListenState.Listening
    var showToolsWhileListening by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isListening) {
        if (isListening) {
            showToolsWhileListening = false
        }
    }

    BackHandler(enabled = isListening && showToolsWhileListening) {
        showToolsWhileListening = false
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val isWideStudio = maxWidth >= 720.dp

        if (isListening && !showToolsWhileListening) {
            if (isWideStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.75f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactListeningBar(
                            state = state,
                            showToolsPanel = false,
                            onToggleListening = onToggleListening,
                            onToggleToolsPanel = { showToolsWhileListening = true }
                        )

                        TeleprompterTranscriptCard(
                            state = state,
                            onSetTeleprompterMode = onSetTeleprompterMode,
                            onJumpScriptCursor = onJumpScriptCursor,
                            onWordClick = onWordClick,
                            onSentenceClick = onSentenceClick,
                            onToggleMirrorH = onToggleMirrorH,
                            onToggleMirrorV = onToggleMirrorV,
                            onToggleRotate180 = onToggleRotate180,
                            onRunSample = onRunSample,
                            expandedForListening = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WordRedundancyPanel(
                            words = state.redundantWords,
                            selectedWord = state.selectedWord?.word,
                            onWordClick = onWordClick
                        )
                        SynonymAndRephraseCoachPanel(
                            state = state,
                            onWordClick = onWordClick,
                            onClearSelectedWord = onClearSelectedWord,
                            onAddToBlocklist = onAddToBlocklist,
                            onAddToAlwaysTrack = onAddToAlwaysTrack
                        )
                    }
                }
            } else {
                // Full-screen Listening Focus on phone: Compact Stop/Waveform Bar + Full-Height Live Transcription
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactListeningBar(
                        state = state,
                        showToolsPanel = false,
                        onToggleListening = onToggleListening,
                        onToggleToolsPanel = { showToolsWhileListening = true }
                    )

                    TeleprompterTranscriptCard(
                        state = state,
                        onSetTeleprompterMode = onSetTeleprompterMode,
                        onJumpScriptCursor = onJumpScriptCursor,
                        onWordClick = onWordClick,
                        onSentenceClick = onSentenceClick,
                        onToggleMirrorH = onToggleMirrorH,
                        onToggleMirrorV = onToggleMirrorV,
                        onToggleRotate180 = onToggleRotate180,
                        onRunSample = onRunSample,
                        expandedForListening = true,
                        modifier = Modifier.weight(1f)
                    )

                    state.selectedWord?.let { selected ->
                        InlineSelectedWordBanner(
                            detail = selected,
                            onOpenCoach = { showToolsWhileListening = true },
                            onDismiss = onClearSelectedWord
                        )
                    }
                }
            }
        } else if (isListening) {
            // Listening with Coach/Tools toggled open: keep CompactListeningBar pinned at top
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactListeningBar(
                    state = state,
                    showToolsPanel = true,
                    onToggleListening = onToggleListening,
                    onToggleToolsPanel = { showToolsWhileListening = false }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WordRedundancyPanel(
                        words = state.redundantWords,
                        selectedWord = state.selectedWord?.word,
                        onWordClick = onWordClick
                    )

                    SynonymAndRephraseCoachPanel(
                        state = state,
                        onWordClick = onWordClick,
                        onClearSelectedWord = onClearSelectedWord,
                        onAddToBlocklist = onAddToBlocklist,
                        onAddToAlwaysTrack = onAddToAlwaysTrack
                    )

                    RehearsalAndScriptPanel(
                        state = state,
                        onLoadScriptText = onLoadScriptText,
                        onImportScriptFile = onImportScriptFile,
                        onResetScriptCursor = onResetScriptCursor,
                        onSimulateNextLine = onSimulateNextLine,
                        onSubmitRehearsalText = onSubmitRehearsalText,
                        onRunSample = onRunSample
                    )

                    Spacer(Modifier.height(12.dp))
                }
            }
        } else if (isWideStudio) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left/Main Studio Column: Status -> Teleprompter -> Redundancy Heatmap -> Script & Rehearsal Lab
                Column(
                    modifier = Modifier
                        .weight(1.45f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    StudioStatusHeader(
                        state = state,
                        hasMicPermission = hasMicPermission,
                        onToggleListening = onToggleListening,
                        onFlushRam = onFlushRam,
                        onResetSession = onResetSession,
                        onCycleSpeaker = onCycleSpeaker
                    )

                    StudioPermissionOrErrorBanner(
                        hasMicPermission = hasMicPermission,
                        listenState = state.listenState,
                        onRequestMicPermission = onRequestMicPermission,
                        onRetryMic = onToggleListening,
                        onLaunchVoiceDialog = onLaunchVoiceDialog,
                        onRunSample = { onRunSample(0) }
                    )

                    TeleprompterTranscriptCard(
                        state = state,
                        onSetTeleprompterMode = onSetTeleprompterMode,
                        onJumpScriptCursor = onJumpScriptCursor,
                        onWordClick = onWordClick,
                        onSentenceClick = onSentenceClick,
                        onToggleMirrorH = onToggleMirrorH,
                        onToggleMirrorV = onToggleMirrorV,
                        onToggleRotate180 = onToggleRotate180,
                        onRunSample = onRunSample
                    )

                    WordRedundancyPanel(
                        words = state.redundantWords,
                        selectedWord = state.selectedWord?.word,
                        onWordClick = onWordClick
                    )

                    RehearsalAndScriptPanel(
                        state = state,
                        onLoadScriptText = onLoadScriptText,
                        onImportScriptFile = onImportScriptFile,
                        onResetScriptCursor = onResetScriptCursor,
                        onSimulateNextLine = onSimulateNextLine,
                        onSubmitRehearsalText = onSubmitRehearsalText,
                        onRunSample = onRunSample
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // Right Column: Most Frequently Spoken Words & Suggested Synonyms / Rephrase Coach
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SynonymAndRephraseCoachPanel(
                        state = state,
                        onWordClick = onWordClick,
                        onClearSelectedWord = onClearSelectedWord,
                        onAddToBlocklist = onAddToBlocklist,
                        onAddToAlwaysTrack = onAddToAlwaysTrack
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        } else {
            // Compact Portrait Phone Flow: Header -> Teleprompter -> Redundancy -> Synonym Coach -> Script & Rehearsal Lab
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StudioStatusHeader(
                    state = state,
                    hasMicPermission = hasMicPermission,
                    onToggleListening = onToggleListening,
                    onFlushRam = onFlushRam,
                    onResetSession = onResetSession,
                    onCycleSpeaker = onCycleSpeaker
                )

                StudioPermissionOrErrorBanner(
                    hasMicPermission = hasMicPermission,
                    listenState = state.listenState,
                    onRequestMicPermission = onRequestMicPermission,
                    onRetryMic = onToggleListening,
                    onLaunchVoiceDialog = onLaunchVoiceDialog,
                    onRunSample = { onRunSample(0) }
                )

                TeleprompterTranscriptCard(
                    state = state,
                    onSetTeleprompterMode = onSetTeleprompterMode,
                    onJumpScriptCursor = onJumpScriptCursor,
                    onWordClick = onWordClick,
                    onSentenceClick = onSentenceClick,
                    onToggleMirrorH = onToggleMirrorH,
                    onToggleMirrorV = onToggleMirrorV,
                    onToggleRotate180 = onToggleRotate180,
                    onRunSample = onRunSample
                )

                WordRedundancyPanel(
                    words = state.redundantWords,
                    selectedWord = state.selectedWord?.word,
                    onWordClick = onWordClick
                )

                SynonymAndRephraseCoachPanel(
                    state = state,
                    onWordClick = onWordClick,
                    onClearSelectedWord = onClearSelectedWord,
                    onAddToBlocklist = onAddToBlocklist,
                    onAddToAlwaysTrack = onAddToAlwaysTrack
                )

                RehearsalAndScriptPanel(
                    state = state,
                    onLoadScriptText = onLoadScriptText,
                    onImportScriptFile = onImportScriptFile,
                    onResetScriptCursor = onResetScriptCursor,
                    onSimulateNextLine = onSimulateNextLine,
                    onSubmitRehearsalText = onSubmitRehearsalText,
                    onRunSample = onRunSample
                )

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InlineSelectedWordBanner(
    detail: SelectedWordDetail,
    onOpenCoach: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCadenceColors.current
    val tipText = when {
        detail.synonyms.isNotEmpty() -> "Try: ${detail.synonyms.take(3).joinToString(" • ")}"
        detail.toneGuidance?.softerAlternatives?.isNotEmpty() == true ->
            "Softer: ${detail.toneGuidance.softerAlternatives.take(3).joinToString(" • ")}"
        detail.toneGuidance != null -> detail.toneGuidance.coachingNote
        else -> "Spoken ${detail.sessionCount}x this take"
    }

    Surface(
        onClick = onOpenCoach,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "\"${detail.word}\" (${detail.sessionCount}x)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tipText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear selected word tip",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioPermissionOrErrorBanner(
    hasMicPermission: Boolean,
    listenState: SpeechListenState,
    onRequestMicPermission: () -> Unit,
    onRetryMic: () -> Unit,
    onLaunchVoiceDialog: () -> Unit,
    onRunSample: () -> Unit
) {
    if (!hasMicPermission) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MicOff,
                    contentDescription = null,
                    tint = LocalCadenceColors.current.warningAccent,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mic_permission_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.mic_permission_rationale),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onRequestMicPermission,
                    modifier = Modifier.testTag("grant_mic_button")
                ) {
                    Text(stringResource(R.string.grant_permission))
                }
            }
        }
    } else if (listenState is SpeechListenState.Unavailable || listenState is SpeechListenState.Error) {
        val msg = when (listenState) {
            is SpeechListenState.Unavailable -> listenState.reason
            is SpeechListenState.Error -> listenState.message
            else -> ""
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRetryMic) {
                        Text("Try Mic Again")
                    }
                    OutlinedButton(onClick = onLaunchVoiceDialog) {
                        Text("Voice Popup")
                    }
                    Button(onClick = onRunSample) {
                        Text("Run Example")
                    }
                }
            }
        }
    }
}
