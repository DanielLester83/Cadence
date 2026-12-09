package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.analysis.AnalyzedSentence
import com.example.domain.analysis.RedundantWordItem
import com.example.domain.analysis.SelectedWordDetail
import com.example.ui.StudioUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordRedundancyPanel(
    words: List<RedundantWordItem>,
    selectedWord: String?,
    onWordClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Repeated Words",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LocalCadenceColors.current.warningAccent
                    )
                    Text(
                        text = "Words glow brighter the more you repeat them. Tap any word for alternatives.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (words.isNotEmpty()) {
                    Text(
                        text = "${words.size}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (words.isEmpty()) {
                Text(
                    text = "Words you repeat—plus filler words like \"um\" and \"like\"—will light up here as you speak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    words.take(36).forEach { item ->
                        RedundancyWordChip(
                            item = item,
                            isSelected = item.word == selectedWord,
                            onClick = { onWordClick(item.word) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RedundancyWordChip(
    item: RedundantWordItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalCadenceColors.current
    val targetGlow = when (item.intensityTier) {
        5 -> colors.repeatLevel5
        4 -> colors.repeatLevel4
        3 -> colors.repeatLevel3
        2 -> colors.repeatLevel2
        else -> if (item.isAlwaysTracked) colors.toneAccent else colors.repeatLevel1
    }
    val containerColor by animateColorAsState(
        targetValue = if (item.count == 1 && !item.isAlwaysTracked) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            lerp(
                MaterialTheme.colorScheme.surfaceVariant,
                targetGlow,
                (0.22f + 0.55f * item.intensityFraction).coerceIn(0f, 0.85f)
            )
        },
        label = "chipColor"
    )

    val borderColor = when {
        isSelected -> colors.primaryAccent
        item.intensityTier >= 3 -> targetGlow
        item.isAlwaysTracked -> colors.toneAccent.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .testTag("redundancy_word_${item.word}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = item.word,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (item.count >= 3) FontWeight.Bold else FontWeight.Medium,
            color = if (item.intensityTier >= 3) Color.White else MaterialTheme.colorScheme.onSurface
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.25f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = "${item.count}x",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (item.intensityTier >= 2) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SynonymAndRephraseCoachPanel(
    state: StudioUiState,
    onWordClick: (String) -> Unit,
    onClearSelectedWord: () -> Unit,
    onAddToBlocklist: (String) -> Unit,
    onAddToAlwaysTrack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
            val colors = LocalCadenceColors.current
            Column {
                Text(
                    text = "Better Word Choices",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent
                )
                Text(
                    text = "Fresh alternatives for repeated words and smoother ways to rephrase",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            state.selectedWord?.let { detail ->
                SelectedWordCoachCard(
                    detail = detail,
                    onClose = onClearSelectedWord,
                    onAddToBlocklist = { onAddToBlocklist(detail.word) },
                    onAddToAlwaysTrack = { onAddToAlwaysTrack(detail.word) }
                )
            }

            state.selectedSentence?.let { sentence ->
                if (sentence.flags.isNotEmpty() || sentence.rephraseSuggestions.isNotEmpty()) {
                    SentenceRephraseCard(sentence = sentence)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Text(
                text = "Most Repeated Words -> Try Instead",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.topSynonymWords.isEmpty()) {
                Text(
                    text = "As you speak, your most repeated words will appear here with stronger alternatives.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.topSynonymWords.forEach { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onWordClick(item.word) }
                                .testTag("synonym_row_${item.word}"),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "\"${item.word}\"",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.intensityTier >= 3) colors.warningAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Used ${item.count}x",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primaryAccent
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    item.synonyms.forEach { syn ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = syn,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedWordCoachCard(
    detail: SelectedWordDetail,
    onClose: () -> Unit,
    onAddToBlocklist: () -> Unit,
    onAddToAlwaysTrack: () -> Unit
) {
    val colors = LocalCadenceColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.primaryAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "\"${detail.word}\"",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryAccent
                    )
                    Text(
                        text = "This take: ${detail.sessionCount}x • All-time: ${detail.lifetimeCount}x",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close word details")
                }
            }

            detail.toneGuidance?.let { tone ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.alertAccent.copy(alpha = 0.14f))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.alertAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${tone.category} tone: ${tone.coachingNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (detail.synonyms.isNotEmpty()) {
                Text(
                    text = "Try saying instead:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detail.synonyms.forEach { syn ->
                        AssistChip(
                            onClick = {},
                            label = { Text(syn) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddToBlocklist,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_blocklist_action")
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (detail.isBlocklisted) "Ignored" else "Ignore Word")
                }
                OutlinedButton(
                    onClick = onAddToAlwaysTrack,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_always_track_action")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (detail.isAlwaysTracked) "Watching" else "Watch Filler")
                }
            }
        }
    }
}

@Composable
private fun SentenceRephraseCard(sentence: AnalyzedSentence) {
    val colors = LocalCadenceColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.warningAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = colors.warningAccent, modifier = Modifier.size(18.dp))
                Text(
                    text = "Ways to Say That Better",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.warningAccent
                )
            }

            sentence.confusingReason?.let { reason ->
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.toneAccent
                )
            }

            sentence.rephraseSuggestions.forEach { suggestion ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "\"${suggestion.rewrittenText}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = suggestion.rationale,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
