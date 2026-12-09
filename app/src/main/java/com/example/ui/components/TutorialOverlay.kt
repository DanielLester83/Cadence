package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CadenceColorPalette
import com.example.ui.theme.LocalCadenceColors
import kotlinx.coroutines.launch

private data class TutorialStep(
    val title: String,
    val summary: String,
    val bullets: List<String>,
    val tip: String,
    val icon: ImageVector,
    val accentSelector: (CadenceColorPalette) -> Color
)

private val tutorialSteps = listOf(
    TutorialStep(
        title = "Speak & Follow Along",
        summary = "Watch your words on screen as you talk.",
        bullets = listOf(
            "Tap Start Speaking to see your last few sentences live.",
            "Switch to Read Script to type or import text that scrolls with your voice.",
            "Use the flip and rotate icons above the screen for mirror-glass rigs."
        ),
        tip = "Practicing quietly? You can also type lines in Practice Input or test an example.",
        icon = Icons.Rounded.GraphicEq,
        accentSelector = { it.primaryAccent }
    ),
    TutorialStep(
        title = "Spot Repeated Words",
        summary = "Catch crutch words before they turn into habits.",
        bullets = listOf(
            "Words you repeat often glow brighter in Repeated Words.",
            "Fillers like \"like\", \"um\", and \"ah\" are always tracked.",
            "Everyday words like \"the\" and \"is\" are skipped automatically."
        ),
        tip = "Tap any glowing word to ignore it, watch it, or see synonyms.",
        icon = Icons.Rounded.Whatshot,
        accentSelector = { it.warningAccent }
    ),
    TutorialStep(
        title = "Clean Up Tone & Flow",
        summary = "Keep every point clear, natural, and easy to follow.",
        bullets = listOf(
            "Color tags flag Long Sentences, Unclear phrasing, and Harsh Tone.",
            "Open Better Word Choices for quick synonyms and softer rewrites.",
            "Add your own custom word swaps anytime in Word Lists."
        ),
        tip = "Tap a flagged sentence to read why it was highlighted.",
        icon = Icons.Rounded.AutoFixHigh,
        accentSelector = { it.toneAccent }
    ),
    TutorialStep(
        title = "Save & Customize",
        summary = "Track your speaking habits and tune the display.",
        bullets = listOf(
            "Words and session summaries save when you stop or leave the app.",
            "Switch speaker profiles and view top words in Progress.",
            "Change text size, colors, word goals, and pause alerts in Settings."
        ),
        tip = "You can replay this guide anytime from Settings.",
        icon = Icons.Rounded.Insights,
        accentSelector = { it.liveAccent }
    )
)

@Composable
fun TutorialOverlay(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCadenceColors.current
    val pagerState = rememberPagerState(pageCount = { tutorialSteps.size })
    val scope = rememberCoroutineScope()

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Guide · ${pagerState.currentPage + 1} of ${tutorialSteps.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryAccent
                    )
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text("Skip")
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { pageIndex ->
                    val step = tutorialSteps[pageIndex]
                    val accent = step.accentSelector(colors)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.5.dp, accent.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = step.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = step.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            step.bullets.forEach { bullet ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = step.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = accent,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Step indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(tutorialSteps.size) { index ->
                        val active = pagerState.currentPage == index
                        val dotColor by animateColorAsState(
                            targetValue = if (active) colors.primaryAccent else MaterialTheme.colorScheme.outline,
                            label = "dotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .size(width = if (active) 24.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                // Navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Back")
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    val isLast = pagerState.currentPage == tutorialSteps.lastIndex
                    Button(
                        onClick = {
                            if (isLast) {
                                onFinish()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("tutorial_next_button")
                    ) {
                        Text(if (isLast) "Get Started" else "Next")
                    }
                }
            }
        }
    }
}
