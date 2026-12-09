package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SessionSummaryEntity
import com.example.data.local.WordFrequencyEntity
import com.example.ui.StudioUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    state: StudioUiState,
    onSwitchSpeaker: (Long) -> Unit,
    onAddSpeaker: (String, String, Int, String) -> Unit,
    onDeleteSpeaker: (Long) -> Unit,
    onFlushRamToSql: () -> Unit,
    onClearLifetimeStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showAddSpeakerDialog by remember { mutableStateOf(false) }

    val filteredSqlWords = remember(state.sqlWordFrequencies, searchQuery) {
        if (searchQuery.isBlank()) {
            state.sqlWordFrequencies
        } else {
            val q = searchQuery.lowercase().trim()
            state.sqlWordFrequencies.filter { it.word.contains(q) }
        }
    }
    val maxSqlFreq = remember(state.sqlWordFrequencies) {
        (state.sqlWordFrequencies.firstOrNull()?.frequency ?: 1).coerceAtLeast(1)
    }

    val lifetimeAvgWordLen = remember(state.lifetimeAggregate) {
        if (state.lifetimeAggregate.totalWords == 0) 0f
        else state.lifetimeAggregate.totalCharacters.toFloat() / state.lifetimeAggregate.totalWords.toFloat()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your Speaking Progress",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Your words are counted live while you speak and saved automatically when you stop or leave the app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Speaker Profiles
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.primaryAccent)
                            Text(
                                text = "Speakers",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryAccent
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddSpeakerDialog = true },
                            modifier = Modifier.testTag("add_speaker_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Add Speaker")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.speakers.forEach { speaker ->
                            FilterChip(
                                selected = speaker.isActive,
                                onClick = { onSwitchSpeaker(speaker.id) },
                                label = { Text("${speaker.name} (${speaker.role})") },
                                trailingIcon = if (state.speakers.size > 1) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${speaker.name}",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeleteSpeaker(speaker.id) }
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }
        }

        // All-Time Summary & Save Status
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            title = "Total Words Spoken",
                            value = "${state.lifetimeAggregate.totalWords}",
                            subtitle = "${state.lifetimeAggregate.uniqueWords} unique words",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = "Avg. Word Length",
                            value = String.format(Locale.US, "%.2f", lifetimeAvgWordLen),
                            subtitle = "letters per word",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = colors.warningAccent)
                            Column {
                                Text(
                                    text = if (state.ramStatus.pendingFlushTokens > 0) {
                                        "${state.ramStatus.pendingFlushTokens} new words ready to save"
                                    } else {
                                        "All spoken words saved"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Last saved: ${state.ramStatus.lastFlushReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onFlushRamToSql,
                            modifier = Modifier.testTag("analytics_flush_button")
                        ) {
                            Text("Save Now")
                        }
                    }
                }
            }
        }

        // Past Sessions
        if (state.recentSessions.isNotEmpty()) {
            item {
                Text(
                    text = "Past Sessions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent
                )
            }
            items(state.recentSessions.take(5), key = { it.id }) { session ->
                SessionHistoryCard(session = session)
            }
        }

        // Most Used Words
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = colors.primaryAccent)
                    Text(
                        text = "Most Used Words",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryAccent
                    )
                }
                TextButton(onClick = onClearLifetimeStats) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.alertAccent, modifier = Modifier.size(16.dp))
                    Text("Reset History", color = colors.alertAccent)
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search saved words...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("sql_word_search"),
                singleLine = true
            )
        }

        if (filteredSqlWords.isEmpty()) {
            item {
                Text(
                    text = "No saved words yet for ${state.activeSpeaker?.name ?: "this speaker"}. Start speaking or run an example, then tap Save Now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(filteredSqlWords, key = { "${it.speakerId}_${it.word}" }) { row ->
                SqlWordFrequencyRow(item = row, maxFreq = maxSqlFreq)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddSpeakerDialog) {
        AddSpeakerDialog(
            onDismiss = { showAddSpeakerDialog = false },
            onConfirm = { name, role, wpm, note ->
                onAddSpeaker(name, role, wpm, note)
                showAddSpeakerDialog = false
            }
        )
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = LocalCadenceColors.current.primaryAccent
        )
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SessionHistoryCard(session: SessionSummaryEntity) {
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${session.speakerName} • ${formatter.format(Date(session.endedAt))}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${session.totalWords} words • ${session.wordsPerMinute} wpm • ${String.format(Locale.US, "%.1f", session.avgWordLength)} letters/word",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                val colors = LocalCadenceColors.current
                Text(
                    text = "${session.fillerCount} fillers",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (session.fillerCount > 3) colors.warningAccent else colors.liveAccent
                )
                Text(
                    text = "${session.runOnCount} long • ${session.longPauseCount} pauses",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SqlWordFrequencyRow(item: WordFrequencyEntity, maxFreq: Int) {
    val colors = LocalCadenceColors.current
    val fraction = (item.frequency.toFloat() / maxFreq.toFloat()).coerceIn(0.05f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.word,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.isAlwaysTracked) {
                    Text(
                        text = "FILLER",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warningAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.warningAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "${item.frequency}x",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primaryAccent
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (item.isAlwaysTracked) colors.warningAccent else colors.primaryAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun AddSpeakerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Co-Host") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a Speaker") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Speaker Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role (Host, Guest, Narrator)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, role, 145, note) },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
