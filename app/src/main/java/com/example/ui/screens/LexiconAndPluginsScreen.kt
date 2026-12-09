package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LexiconEntryType
import com.example.ui.StudioUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LexiconAndPluginsScreen(
    state: StudioUiState,
    onAddBlocklistWord: (String) -> Unit,
    onAddAlwaysTrackWord: (String) -> Unit,
    onAddCustomSynonym: (String, String) -> Unit,
    onRemoveLexiconWord: (String) -> Unit,
    onSelectPlugin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var newWordInput by remember { mutableStateOf("") }
    var newSynonymsInput by remember { mutableStateOf("") }
    var showDeveloperApi by remember { mutableStateOf(false) }

    val blocklistWords = remember(state.customLexicon) {
        state.customLexicon.filter { it.entryType == LexiconEntryType.BLOCKLIST }
    }
    val alwaysTrackWords = remember(state.customLexicon) {
        state.customLexicon.filter { it.entryType == LexiconEntryType.ALWAYS_TRACK }
    }
    val customDictionaries = remember(state.customLexicon) {
        state.customLexicon.filter { it.entryType == LexiconEntryType.CUSTOM_SYNONYM }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Text("Word Lists & Style", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Decide which everyday words to ignore, which fillers to always watch, your own word swaps, and your coaching style.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Ignore") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Fillers") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("My Swaps") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Style") })
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Text(
                        text = "Everyday words like \"the\" or \"is\" are hidden from your Repeated Words list. Tap any chip to stop ignoring it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LexiconInputRow(
                        label = "Word to ignore (e.g. 'the', 'is')",
                        value = newWordInput,
                        onValueChange = { newWordInput = it },
                        onAdd = {
                            onAddBlocklistWord(newWordInput)
                            newWordInput = ""
                        }
                    )
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        blocklistWords.forEach { entry ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveLexiconWord(entry.word) },
                                label = { Text(entry.word) },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${entry.word}", modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                item {
                    Text(
                        text = "Crutch words like \"like\", \"um\", and \"ah\" are always highlighted and counted, even if they are short.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LexiconInputRow(
                        label = "Filler word to watch (e.g. 'like', 'um')",
                        value = newWordInput,
                        onValueChange = { newWordInput = it },
                        onAdd = {
                            onAddAlwaysTrackWord(newWordInput)
                            newWordInput = ""
                        }
                    )
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        alwaysTrackWords.forEach { entry ->
                            InputChip(
                                selected = true,
                                onClick = { onRemoveLexiconWord(entry.word) },
                                label = { Text(entry.word, color = colors.toneAccent, fontWeight = FontWeight.SemiBold) },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${entry.word}", modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }

            2 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Add Custom Word Swaps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.primaryAccent)
                            OutlinedTextField(
                                value = newWordInput,
                                onValueChange = { newWordInput = it },
                                label = { Text("Word you overuse (e.g. 'awesome')") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newSynonymsInput,
                                onValueChange = { newSynonymsInput = it },
                                label = { Text("Better words to suggest (comma separated)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    onAddCustomSynonym(newWordInput, newSynonymsInput)
                                    newWordInput = ""
                                    newSynonymsInput = ""
                                },
                                enabled = newWordInput.isNotBlank() && newSynonymsInput.isNotBlank(),
                                modifier = Modifier.testTag("add_custom_synonym_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Save Word Swap")
                            }
                        }
                    }
                }

                items(customDictionaries.size) { idx ->
                    val entry = customDictionaries[idx]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.word, style = MaterialTheme.typography.titleMedium, color = colors.warningAccent)
                                Text(entry.synonymsCsv, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete custom swap",
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRemoveLexiconWord(entry.word) }
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }

            3 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.availablePlugins.forEach { plugin ->
                            val selected = plugin.id == state.settings.activePluginId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectPlugin(plugin.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RadioButton(selected = selected, onClick = { onSelectPlugin(plugin.id) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(plugin.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${plugin.localeTag} • ${plugin.synonymDictionary.size} word swaps • ${plugin.aggressiveToneWords.size} tone checks",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primaryAccent
                                        )
                                        Text(
                                            text = plugin.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showDeveloperApi = !showDeveloperApi }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = colors.warningAccent)
                                        Text(
                                            text = "For Developers: Language Plugin API",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.warningAccent
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showDeveloperApi) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle plugin API details"
                                    )
                                }
                                if (showDeveloperApi) {
                                    Text(
                                        text = "interface LanguageAnalyzerPlugin {\n  val id: String\n  val localeTag: String\n  val defaultStopWords: Set<String>\n  val defaultFillers: Set<String>\n  val aggressiveToneWords: Map<String, ToneGuidance>\n  val synonymDictionary: Map<String, List<String>>\n  fun detectConfusingPattern(sentence: String): ConfusingMatch?\n  fun suggestRephrases(sentence: String, flags: Set<SentenceFlag>): List<RephraseSuggestion>\n}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LexiconInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        Button(
            onClick = onAdd,
            enabled = value.isNotBlank(),
            modifier = Modifier.testTag("lexicon_add_button")
        ) {
            Text("Add")
        }
    }
}
