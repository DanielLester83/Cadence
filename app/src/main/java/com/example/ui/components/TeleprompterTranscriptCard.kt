package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.analysis.AnalyzedSentence
import com.example.domain.analysis.ScriptLine
import com.example.domain.analysis.TokenHighlightType
import com.example.domain.plugin.SentenceFlag
import com.example.ui.StudioUiState
import com.example.ui.TeleprompterMode
import com.example.ui.theme.LocalCadenceColors
import com.example.ui.theme.PlusJakartaSansFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeleprompterTranscriptCard(
    state: StudioUiState,
    onSetTeleprompterMode: (TeleprompterMode) -> Unit,
    onJumpScriptCursor: (Int) -> Unit,
    onWordClick: (String) -> Unit,
    onSentenceClick: (Long) -> Unit,
    onToggleMirrorH: () -> Unit,
    onToggleMirrorV: () -> Unit,
    onToggleRotate180: () -> Unit,
    onRunSample: (Int) -> Unit,
    expandedForListening: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandedForListening) Modifier.fillMaxHeight() else Modifier),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .then(if (expandedForListening) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                .padding(if (expandedForListening) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (expandedForListening) 8.dp else 10.dp)
        ) {
            if (expandedForListening) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        FilterChip(
                            selected = state.teleprompterMode == TeleprompterMode.ADLIB_ECHO,
                            onClick = { onSetTeleprompterMode(TeleprompterMode.ADLIB_ECHO) },
                            label = { Text("Live Speech") },
                            modifier = Modifier.testTag("mode_adlib_echo")
                        )
                        FilterChip(
                            selected = state.teleprompterMode == TeleprompterMode.SCRIPT_SYNC,
                            onClick = { onSetTeleprompterMode(TeleprompterMode.SCRIPT_SYNC) },
                            label = {
                                val wordTotal = state.scriptLines.sumOf { it.words.size }
                                Text(if (wordTotal > 0) "Script ($wordTotal)" else "Read Script")
                            },
                            modifier = Modifier.testTag("mode_script_sync")
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleMirrorH,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mirror_horizontal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = "Flip text left-to-right for teleprompter mirror",
                                tint = if (state.settings.mirrorHorizontal) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleMirrorV,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mirror_vertical_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Flip text top-to-bottom",
                                tint = if (state.settings.mirrorVertical) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleRotate180,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("rotate_180_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = "Rotate teleprompter 180 degrees",
                                tint = if (state.settings.rotate180) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Teleprompter",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryAccent
                        )
                        Text(
                            text = if (state.teleprompterMode == TeleprompterMode.SCRIPT_SYNC) {
                                "Scrolls automatically as you speak • tap any word to jump"
                            } else {
                                "Shows your last few sentences • tap a word or badge for tips"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleMirrorH,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mirror_horizontal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = "Flip text left-to-right for teleprompter mirror",
                                tint = if (state.settings.mirrorHorizontal) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleMirrorV,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("mirror_vertical_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Flip text top-to-bottom",
                                tint = if (state.settings.mirrorVertical) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleRotate180,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("rotate_180_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = "Rotate teleprompter 180 degrees",
                                tint = if (state.settings.rotate180) colors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.teleprompterMode == TeleprompterMode.ADLIB_ECHO,
                        onClick = { onSetTeleprompterMode(TeleprompterMode.ADLIB_ECHO) },
                        label = { Text("Live Speech") },
                        modifier = Modifier.testTag("mode_adlib_echo")
                    )
                    FilterChip(
                        selected = state.teleprompterMode == TeleprompterMode.SCRIPT_SYNC,
                        onClick = { onSetTeleprompterMode(TeleprompterMode.SCRIPT_SYNC) },
                        label = {
                            val wordTotal = state.scriptLines.sumOf { it.words.size }
                            Text(if (wordTotal > 0) "Read Script ($wordTotal words)" else "Read Script")
                        },
                        modifier = Modifier.testTag("mode_script_sync")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (expandedForListening) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                    .padding(14.dp)
                    .graphicsLayer {
                        scaleX = if (state.settings.mirrorHorizontal) -1f else 1f
                        scaleY = if (state.settings.mirrorVertical) -1f else 1f
                        rotationZ = if (state.settings.rotate180) 180f else 0f
                    }
                    .testTag("teleprompter_display_surface")
            ) {
                if (state.teleprompterMode == TeleprompterMode.SCRIPT_SYNC) {
                    VoiceSyncedScriptViewport(
                        lines = state.scriptLines,
                        matchedWordIndex = state.scriptMatchedWordIndex,
                        fontSizeSp = state.settings.teleprompterFontSizeSp,
                        lineHeightMultiplier = state.settings.lineHeightMultiplier,
                        partialTranscript = state.partialTranscript,
                        expandedForListening = expandedForListening,
                        onJumpAndInspectWord = { wordIndex, normalized ->
                            onJumpScriptCursor(wordIndex)
                            onWordClick(normalized)
                        }
                    )
                } else {
                    AdlibEchoViewport(
                        state = state,
                        expandedForListening = expandedForListening,
                        onWordClick = onWordClick,
                        onSentenceClick = onSentenceClick,
                        onRunSample = onRunSample
                    )
                }
            }

            if (state.teleprompterMode == TeleprompterMode.ADLIB_ECHO) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LegendDot(color = colors.warningAccent, label = "Repeated / Long")
                    LegendDot(color = colors.toneAccent, label = "Filler Word")
                    LegendDot(color = colors.alertAccent, label = "Harsh / Overused")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdlibEchoViewport(
    state: StudioUiState,
    expandedForListening: Boolean,
    onWordClick: (String) -> Unit,
    onSentenceClick: (Long) -> Unit,
    onRunSample: (Int) -> Unit
) {
    val displayedSentences = remember(state.recentSentences, expandedForListening) {
        if (expandedForListening) state.recentSentences else state.recentSentences.takeLast(3)
    }

    if (displayedSentences.isEmpty() && state.partialTranscript.isBlank()) {
        Column(
            modifier = Modifier
                .then(if (expandedForListening) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(vertical = 8.dp),
            verticalArrangement = if (expandedForListening) {
                Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            } else {
                Arrangement.spacedBy(10.dp)
            }
        ) {
            Text(
                text = if (expandedForListening) {
                    "Listening… start speaking"
                } else {
                    stringResource(R.string.empty_transcript_title)
                },
                style = if (expandedForListening) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = if (expandedForListening) {
                    LocalCadenceColors.current.primaryAccent
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = stringResource(R.string.empty_transcript_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!expandedForListening) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { onRunSample(0) },
                        label = { Text("Try Podcast Example") },
                        leadingIcon = {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("sample_podcast_intro")
                    )
                    AssistChip(
                        onClick = { onRunSample(1) },
                        label = { Text("Try Debate Example") },
                        leadingIcon = {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("sample_heated_debate")
                    )
                }
            }
        }
    } else if (expandedForListening) {
        val listState = rememberLazyListState()
        val hasPartial = state.partialTranscript.isNotBlank()
        val totalItems = displayedSentences.size + if (hasPartial) 1 else 0

        LaunchedEffect(totalItems, state.partialTranscript) {
            if (totalItems > 0) {
                listState.animateScrollToItem(totalItems - 1)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("live_adlib_lazy_column"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(displayedSentences, key = { it.id }) { sentence ->
                SentenceBlock(
                    sentence = sentence,
                    fontSizeSp = state.settings.teleprompterFontSizeSp,
                    lineHeightMultiplier = state.settings.lineHeightMultiplier,
                    isSelected = state.selectedSentence?.id == sentence.id,
                    onWordClick = onWordClick,
                    onSentenceClick = { onSentenceClick(sentence.id) }
                )
            }

            if (hasPartial) {
                item(key = "live_partial_transcript") {
                    val colors = LocalCadenceColors.current
                    Text(
                        text = "${state.partialTranscript} ...",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = state.settings.teleprompterFontSizeSp.sp,
                        lineHeight = (state.settings.teleprompterFontSizeSp * state.settings.lineHeightMultiplier).sp,
                        fontStyle = FontStyle.Italic,
                        color = colors.primaryAccent.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            displayedSentences.forEach { sentence ->
                SentenceBlock(
                    sentence = sentence,
                    fontSizeSp = state.settings.teleprompterFontSizeSp,
                    lineHeightMultiplier = state.settings.lineHeightMultiplier,
                    isSelected = state.selectedSentence?.id == sentence.id,
                    onWordClick = onWordClick,
                    onSentenceClick = { onSentenceClick(sentence.id) }
                )
            }

            if (state.partialTranscript.isNotBlank()) {
                val colors = LocalCadenceColors.current
                Text(
                    text = "${state.partialTranscript} ...",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = state.settings.teleprompterFontSizeSp.sp,
                    lineHeight = (state.settings.teleprompterFontSizeSp * state.settings.lineHeightMultiplier).sp,
                    fontStyle = FontStyle.Italic,
                    color = colors.primaryAccent.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun VoiceSyncedScriptViewport(
    lines: List<ScriptLine>,
    matchedWordIndex: Int,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    partialTranscript: String,
    expandedForListening: Boolean,
    onJumpAndInspectWord: (Int, String) -> Unit
) {
    if (lines.isEmpty()) {
        Column(
            modifier = Modifier
                .then(if (expandedForListening) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(vertical = 12.dp),
            verticalArrangement = if (expandedForListening) {
                Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
            } else {
                Arrangement.spacedBy(6.dp)
            }
        ) {
            Text(
                text = "No script loaded yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Type, paste, or import a text file in Script & Practice below. As you speak, the teleprompter will follow your voice and scroll automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val colors = LocalCadenceColors.current
    val listState = rememberLazyListState()
    val activeLineIndex = remember(lines, matchedWordIndex) {
        lines.indexOfFirst { line -> line.words.any { it.index >= matchedWordIndex } }
            .let { if (it == -1) (lines.lastIndex).coerceAtLeast(0) else it }
    }

    LaunchedEffect(activeLineIndex) {
        val scrollTarget = (activeLineIndex - 1).coerceAtLeast(0)
        listState.animateScrollToItem(index = scrollTarget)
    }

    Column(
        modifier = if (expandedForListening) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (expandedForListening) {
                        Modifier.weight(1f)
                    } else {
                        Modifier.heightIn(min = 170.dp, max = 280.dp)
                    }
                )
                .testTag("script_sync_lazy_column"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(lines, key = { it.lineIndex }) { line ->
                val isCurrentLine = line.lineIndex == activeLineIndex
                val annotatedLine = buildAnnotatedString {
                    line.words.forEachIndexed { idx, word ->
                        val style = when {
                            word.index < matchedWordIndex -> SpanStyle(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f)
                            )
                            word.index == matchedWordIndex -> SpanStyle(
                                color = colors.warningAccent,
                                fontWeight = FontWeight.Bold,
                                background = colors.warningAccent.copy(alpha = 0.22f),
                                textDecoration = TextDecoration.Underline
                            )
                            isCurrentLine -> SpanStyle(
                                color = colors.primaryAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            else -> SpanStyle(
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        pushStringAnnotation(tag = "SCRIPT_WORD", annotation = "${word.index}:${word.normalized}")
                        withStyle(style) {
                            append(word.rawText)
                        }
                        pop()
                        if (idx < line.words.lastIndex) append(" ")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (isCurrentLine) {
                                Modifier.background(colors.primaryAccent.copy(alpha = 0.08f))
                            } else Modifier
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    @Suppress("DEPRECATION")
                    ClickableText(
                        text = annotatedLine,
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        onClick = { offset ->
                            val ann = annotatedLine.getStringAnnotations("SCRIPT_WORD", offset, offset).firstOrNull()
                            if (ann != null) {
                                val parts = ann.item.split(":", limit = 2)
                                val wordIdx = parts.getOrNull(0)?.toIntOrNull() ?: 0
                                val wordNorm = parts.getOrNull(1).orEmpty()
                                onJumpAndInspectWord(wordIdx, wordNorm)
                            }
                        }
                    )
                }
            }
        }

        if (partialTranscript.isNotBlank()) {
            Text(
                text = "Hearing: \"$partialTranscript\"",
                style = MaterialTheme.typography.labelMedium,
                fontStyle = FontStyle.Italic,
                color = colors.primaryAccent
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceBlock(
    sentence: AnalyzedSentence,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    isSelected: Boolean,
    onWordClick: (String) -> Unit,
    onSentenceClick: () -> Unit
) {
    val colors = LocalCadenceColors.current
    val borderColor = when {
        SentenceFlag.NEGATIVE_TONE in sentence.flags -> colors.alertAccent.copy(alpha = 0.65f)
        SentenceFlag.RUN_ON in sentence.flags -> colors.warningAccent.copy(alpha = 0.65f)
        SentenceFlag.CONFUSING in sentence.flags -> colors.toneAccent.copy(alpha = 0.65f)
        isSelected -> colors.primaryAccent.copy(alpha = 0.5f)
        else -> Color.Transparent
    }

    val annotated = buildAnnotatedString {
        sentence.tokens.forEachIndexed { index, token ->
            val spanStyle = when (token.highlightType) {
                TokenHighlightType.NEGATIVE_TONE -> SpanStyle(
                    color = colors.alertAccent,
                    fontWeight = FontWeight.Bold,
                    background = colors.alertAccent.copy(alpha = 0.16f),
                    textDecoration = TextDecoration.Underline
                )
                TokenHighlightType.FILLER -> SpanStyle(
                    color = colors.toneAccent,
                    fontWeight = FontWeight.SemiBold,
                    background = colors.toneAccent.copy(alpha = 0.16f)
                )
                TokenHighlightType.REDUNDANT_HOT -> SpanStyle(
                    color = colors.alertAccent,
                    fontWeight = FontWeight.Bold,
                    background = colors.warningAccent.copy(alpha = 0.18f)
                )
                TokenHighlightType.REDUNDANT_WARM -> SpanStyle(
                    color = colors.warningAccent,
                    fontWeight = FontWeight.SemiBold
                )
                TokenHighlightType.NORMAL -> SpanStyle(
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            pushStringAnnotation(tag = "WORD", annotation = token.normalizedWord)
            withStyle(spanStyle) {
                append(token.rawText)
            }
            pop()
            if (index < sentence.tokens.lastIndex) {
                append(" ")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
                } else Modifier
            )
            .clickable(onClick = onSentenceClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        @Suppress("DEPRECATION")
        ClickableText(
            text = annotated,
            style = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                color = MaterialTheme.colorScheme.onBackground
            ),
            onClick = { offset ->
                val ann = annotated.getStringAnnotations("WORD", offset, offset).firstOrNull()
                if (ann != null) {
                    onWordClick(ann.item)
                } else {
                    onSentenceClick()
                }
            }
        )

        if (sentence.flags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sentence.flags.forEach { flag ->
                    val flagColor = when (flag) {
                        SentenceFlag.NEGATIVE_TONE -> colors.alertAccent
                        SentenceFlag.RUN_ON -> colors.warningAccent
                        SentenceFlag.CONFUSING -> colors.toneAccent
                        SentenceFlag.FILLER_HEAVY -> colors.primaryAccent
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(flagColor.copy(alpha = 0.18f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = flagColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${flag.badgeLabel} • ${sentence.wordCount} words",
                            style = MaterialTheme.typography.labelSmall,
                            color = flagColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
