package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.StudioUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RehearsalAndScriptPanel(
    state: StudioUiState,
    onLoadScriptText: (String) -> Unit,
    onImportScriptFile: () -> Unit,
    onResetScriptCursor: () -> Unit,
    onSimulateNextLine: () -> Unit,
    onSubmitRehearsalText: (String) -> Unit,
    onRunSample: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    var activeTab by remember { mutableIntStateOf(0) }
    var scriptDraft by remember(state.scriptRawText) { mutableStateOf(state.scriptRawText) }
    var rehearsalDraft by remember { mutableStateOf("") }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Script & Practice",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent
                )
                Text(
                    text = "Load a script that scrolls as you speak, or type a sentence to check for tips",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("My Script") },
                    modifier = Modifier.testTag("tab_voice_script")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Practice Input") },
                    modifier = Modifier.testTag("tab_adlib_rehearsal")
                )
            }

            if (activeTab == 0) {
                OutlinedTextField(
                    value = scriptDraft,
                    onValueChange = { scriptDraft = it },
                    label = { Text("Your script or talking points") },
                    placeholder = {
                        Text("Paste or type what you want to read. It will scroll automatically as you say each word...")
                    },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("script_editor_field")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onLoadScriptText(scriptDraft) },
                        enabled = scriptDraft.isNotBlank(),
                        modifier = Modifier.testTag("load_script_button")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Show on Teleprompter")
                    }

                    OutlinedButton(
                        onClick = onImportScriptFile,
                        modifier = Modifier.testTag("import_script_button")
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Text File")
                    }

                    if (state.scriptLines.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onSimulateNextLine,
                            modifier = Modifier.testTag("step_script_line_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Read Next Line")
                        }

                        OutlinedButton(
                            onClick = onResetScriptCursor,
                            modifier = Modifier.testTag("reset_script_cursor_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back to Top")
                        }
                    }
                }

                if (state.scriptLines.isEmpty()) {
                    AssistChip(
                        onClick = {
                            val sampleScript =
                                "Welcome back to the show. Today we are talking about how natural pacing and clear word choices keep your audience listening. Watch how this teleprompter moves line by line as you speak each word out loud. Instead of repeating good or awesome, try stronger words like compelling, memorable, or energizing."
                            scriptDraft = sampleScript
                            onLoadScriptText(sampleScript)
                        },
                        label = { Text("Try an Example Script") },
                        leadingIcon = {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("load_sample_script_chip")
                    )
                } else {
                    val totalWords = state.scriptLines.sumOf { it.words.size }
                    Text(
                        text = "Progress: ${state.scriptMatchedWordIndex} of $totalWords words read",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warningAccent
                    )
                }
            } else {
                OutlinedTextField(
                    value = rehearsalDraft,
                    onValueChange = { rehearsalDraft = it },
                    label = { Text("Type or paste a sentence to test") },
                    placeholder = { Text("So like, I think this setup is basically really good...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rehearsal_text_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            onSubmitRehearsalText(rehearsalDraft)
                            rehearsalDraft = ""
                        },
                        enabled = rehearsalDraft.isNotBlank(),
                        modifier = Modifier.testTag("submit_rehearsal_button")
                    ) {
                        Text("Check My Speech")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(onClick = { onRunSample(0) }) { Text("Podcast Example") }
                    OutlinedButton(onClick = { onRunSample(1) }) { Text("Debate Example") }
                    OutlinedButton(onClick = { onRunSample(2) }) { Text("Short Pitch") }
                }
            }
        }
    }
}
