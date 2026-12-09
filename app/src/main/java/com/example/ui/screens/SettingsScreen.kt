package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.StudioUiState
import com.example.ui.components.ColorPickerDialog
import com.example.ui.theme.AppColorRole
import com.example.ui.theme.ColorGroup
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceColors
import com.example.ui.theme.StudioThemeMode
import com.example.ui.theme.defaultPaletteForTheme
import com.example.ui.theme.toHexString
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: StudioUiState,
    onSetThemeMode: (StudioThemeMode) -> Unit,
    onSetCustomColor: (AppColorRole, Int?) -> Unit,
    onResetAllColors: () -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onToggleMirrorH: () -> Unit,
    onToggleMirrorV: () -> Unit,
    onToggleRotate180: () -> Unit,
    onSetCountdownTarget: (Int) -> Unit,
    onSetPauseThreshold: (Float) -> Unit,
    onSetRunOnThreshold: (Int) -> Unit,
    onToggleHighlightTone: () -> Unit,
    onToggleHighlightRunOn: () -> Unit,
    onToggleShowExtendedMetrics: () -> Unit,
    onReplayTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val colors = LocalCadenceColors.current
    val defaultPalette = remember(settings.themeMode) { defaultPaletteForTheme(settings.themeMode) }
    var activePickerRole by remember { mutableStateOf<AppColorRole?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Display & Coaching Settings", style = MaterialTheme.typography.headlineMedium)

        SettingsSectionCard(title = "Color Theme", accentColor = colors.primaryAccent) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onSetThemeMode(mode) },
                        label = { Text(mode.displayName) },
                        modifier = Modifier.testTag("theme_${mode.name}")
                    )
                }
            }
        }

        SettingsSectionCard(
            title = "Custom Color Pickers",
            accentColor = colors.primaryAccent,
            headerTrailing = if (settings.customColors.hasAnyOverrides) {
                {
                    TextButton(
                        onClick = onResetAllColors,
                        modifier = Modifier.testTag("reset_all_colors_button")
                    ) {
                        Text("Reset Colors", color = colors.warningAccent)
                    }
                }
            } else null
        ) {
            Text(
                text = "Tap any color below to pick a custom shade, use swatches, or type a hex code.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ColorGroup.entries.forEachIndexed { groupIdx, group ->
                if (groupIdx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryAccent
                )
                AppColorRole.entries
                    .filter { it.group == group }
                    .forEach { role ->
                        val activeColor = colors.colorFor(role)
                        val isCustomized = settings.customColors.getOverride(role) != null
                        ColorPickerRow(
                            role = role,
                            color = activeColor,
                            isCustomized = isCustomized,
                            accentColor = colors.primaryAccent,
                            onClick = { activePickerRole = role }
                        )
                    }
            }
        }

        SettingsSectionCard(title = "Teleprompter Text & Mirror", accentColor = colors.primaryAccent) {
            Text(
                text = "Text Size: ${settings.teleprompterFontSizeSp.roundToInt()} pt",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = settings.teleprompterFontSizeSp,
                onValueChange = onSetFontSize,
                valueRange = 16f..44f
            )

            Text(
                text = "Line Spacing: ${String.format(Locale.US, "%.2fx", settings.lineHeightMultiplier)}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = settings.lineHeightMultiplier,
                onValueChange = onSetLineHeight,
                valueRange = 1.15f..2.0f
            )

            SettingToggleRow("Flip Left-to-Right (Mirror Glass)", settings.mirrorHorizontal, onToggleMirrorH)
            SettingToggleRow("Flip Top-to-Bottom", settings.mirrorVertical, onToggleMirrorV)
            SettingToggleRow("Rotate Screen 180°", settings.rotate180, onToggleRotate180)
        }

        SettingsSectionCard(title = "Word Goal & Pause Alerts", accentColor = colors.primaryAccent) {
            Text("Word Budget Countdown", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "No Limit", 100 to "100", 250 to "250", 500 to "500", 1000 to "1000").forEach { (target, label) ->
                    FilterChip(
                        selected = settings.wordCountdownTarget == target,
                        onClick = { onSetCountdownTarget(target) },
                        label = { Text(label) }
                    )
                }
            }

            Text(
                text = "Warn on Pauses Longer Than: ${String.format(Locale.US, "%.1f sec", settings.longPauseThresholdSec)}",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = settings.longPauseThresholdSec,
                onValueChange = onSetPauseThreshold,
                valueRange = 1.0f..8.0f
            )

            Text(
                text = "Warn on Sentences Longer Than: ${settings.runOnWordThreshold} words",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = settings.runOnWordThreshold.toFloat(),
                onValueChange = { onSetRunOnThreshold(it.roundToInt()) },
                valueRange = 12f..45f
            )
        }

        SettingsSectionCard(title = "What to Highlight", accentColor = colors.primaryAccent) {
            SettingToggleRow("Highlight harsh or negative tone", settings.highlightAggressiveTone, onToggleHighlightTone)
            SettingToggleRow("Highlight long or unclear sentences", settings.highlightRunOnSentences, onToggleHighlightRunOn)
            SettingToggleRow("Show live speed and word stats", settings.showExtendedMetrics, onToggleShowExtendedMetrics)
        }

        SettingsSectionCard(title = "Help & Walkthrough", accentColor = colors.primaryAccent) {
            Text(
                text = "Need a quick refresher on the teleprompter, repeated word tracking, or custom word lists?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onReplayTutorial,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replay_tutorial_button")
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Replay App Tutorial")
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    activePickerRole?.let { role ->
        ColorPickerDialog(
            role = role,
            initialColor = colors.colorFor(role),
            defaultColor = defaultPalette.colorFor(role),
            isCustomized = settings.customColors.getOverride(role) != null,
            onDismiss = { activePickerRole = null },
            onResetDefault = {
                onSetCustomColor(role, null)
                activePickerRole = null
            },
            onApplyColor = { argb ->
                onSetCustomColor(role, argb)
                activePickerRole = null
            }
        )
    }
}

@Composable
private fun ColorPickerRow(
    role: AppColorRole,
    color: Color,
    isCustomized: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("color_picker_${role.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = role.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (isCustomized) {
                    Text(
                        text = "Custom",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = role.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = color.toHexString(),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Rounded.Colorize,
                contentDescription = "Pick ${role.label}",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    accentColor: Color,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                headerTrailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = { onCheckedChange() })
    }
}
