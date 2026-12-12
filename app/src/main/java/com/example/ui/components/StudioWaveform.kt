package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.speech.SpeechListenState
import com.example.ui.StudioUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceColors
import java.util.Locale

@Composable
fun StudioStatusHeader(
    state: StudioUiState,
    hasMicPermission: Boolean,
    onToggleListening: () -> Unit,
    onFlushRam: () -> Unit,
    onResetSession: () -> Unit,
    onCycleSpeaker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    val isListening = state.listenState is SpeechListenState.Listening
    val pillColor by animateColorAsState(
        targetValue = when {
            state.isLongPauseActive -> colors.warningAccent
            isListening -> colors.liveAccent
            else -> MaterialTheme.colorScheme.outline
        },
        label = "micStatusColor"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onToggleListening,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) colors.alertAccent else MaterialTheme.colorScheme.primary,
                        contentColor = if (isListening) Color.White else MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mic_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isListening) {
                            stringResource(R.string.stop_listening)
                        } else {
                            stringResource(R.string.start_listening)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onFlushRam,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("flush_ram_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = "Save current words",
                            tint = colors.primaryAccent
                        )
                    }
                    IconButton(
                        onClick = onResetSession,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Start a fresh take",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Status & active speaker bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(pillColor)
                    )
                    Text(
                        text = when {
                            state.isLongPauseActive -> "Long pause (${String.format(Locale.US, "%.1fs", state.currentSilenceSeconds)})"
                            isListening -> "Listening to you..."
                            !hasMicPermission -> "Microphone access needed"
                            else -> "Ready to listen"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (state.isLongPauseActive) colors.warningAccent else MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onCycleSpeaker)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("speaker_cycle_chip")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Current speaker",
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = state.activeSpeaker?.name ?: "Host",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LiveAudioWaveform(
                rmsLevel = state.rmsLevel,
                isListening = isListening,
                isLongPause = state.isLongPauseActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            )

            if (state.settings.showExtendedMetrics) {
                TelemetryMetricStrip(state = state)
            }
        }
    }
}

@Composable
fun CompactListeningBar(
    state: StudioUiState,
    showToolsPanel: Boolean,
    onToggleListening: () -> Unit,
    onToggleToolsPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    val pillColor by animateColorAsState(
        targetValue = if (state.isLongPauseActive) colors.warningAccent else colors.liveAccent,
        label = "compactMicStatusColor"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onToggleListening,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.alertAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mic_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = stringResource(R.string.stop_listening),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.stop_listening),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pillColor)
                    )
                    Text(
                        text = if (state.isLongPauseActive) {
                            "Pause ${String.format(Locale.US, "%.1fs", state.currentSilenceSeconds)}"
                        } else {
                            "${state.sessionWordCount}w • ${state.sessionWpm} wpm"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.isLongPauseActive) colors.warningAccent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LiveAudioWaveform(
                    rmsLevel = state.rmsLevel,
                    isListening = true,
                    isLongPause = state.isLongPauseActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (showToolsPanel) {
                    colors.primaryAccent.copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleToolsPanel)
                    .testTag("toggle_listening_tools")
            ) {
                Text(
                    text = if (showToolsPanel) "Focus" else "Coach",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showToolsPanel) colors.primaryAccent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun LiveAudioWaveform(
    rmsLevel: Float,
    isListening: Boolean,
    isLongPause: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    val animatedRms by animateFloatAsState(
        targetValue = if (isListening) rmsLevel.coerceIn(0.08f, 1f) else 0.06f,
        animationSpec = spring(stiffness = 500f),
        label = "rmsAnim"
    )
    val activeColor = when {
        isLongPause -> colors.warningAccent
        isListening -> colors.primaryAccent
        else -> MaterialTheme.colorScheme.outline
    }
    val mutedColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = modifier) {
        val barCount = 32
        val gap = 4.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val distanceFromCenter = kotlin.math.abs(i - barCount / 2f) / (barCount / 2f)
            val envelope = (1f - distanceFromCenter * 0.65f)
            val waveOffset = kotlin.math.sin(i * 0.85f + animatedRms * 10f).toFloat() * 0.25f + 0.75f
            val heightFraction = if (isListening) {
                (animatedRms * envelope * waveOffset).coerceIn(0.14f, 1f)
            } else {
                0.15f + 0.08f * (1f - distanceFromCenter)
            }
            val barHeight = size.height * heightFraction
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = if (isListening && heightFraction > 0.25f) activeColor else mutedColor,
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelemetryMetricStrip(state: StudioUiState) {
    val colors = LocalCadenceColors.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val remaining = state.wordsRemaining
        if (remaining != null) {
            val overBudget = remaining < 0
            MetricPill(
                label = if (overBudget) "Over Goal" else "Words Left",
                value = if (overBudget) "+${-remaining}" else "$remaining",
                accent = when {
                    overBudget -> colors.alertAccent
                    remaining <= 35 -> colors.warningAccent
                    else -> colors.primaryAccent
                }
            )
        } else {
            MetricPill(
                label = "Words Spoken",
                value = "${state.sessionWordCount}",
                accent = colors.primaryAccent
            )
        }

        MetricPill(
            label = "Word Length",
            value = String.format(Locale.US, "%.1f letters", state.sessionAvgWordLength),
            accent = MaterialTheme.colorScheme.onSurface
        )

        MetricPill(
            label = "Speed",
            value = "${state.sessionWpm} wpm",
            accent = if (state.sessionWpm > 175) colors.warningAccent else colors.liveAccent
        )

        MetricPill(
            label = "Pauses",
            value = "${state.longPauseCount}",
            accent = if (state.longPauseCount > 0) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
        )

        MetricPill(
            label = "Saved Total",
            value = "${state.lifetimeAggregate.totalWords}",
            accent = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
    }
}
