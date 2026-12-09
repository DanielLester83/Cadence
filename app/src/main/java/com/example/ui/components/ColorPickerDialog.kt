package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppColorRole
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.toHexString

private val presetSwatches = listOf(
    Color(0xFF0B0F17),
    Color(0xFF0A2342),
    Color(0xFF131926),
    Color(0xFFFFFFFF),
    Color(0xFFF8F6F1),
    Color(0xFF62CFFF),
    Color(0xFF22D3EE),
    Color(0xFF3B82F6),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFF97316),
    Color(0xFFEF4444),
    Color(0xFFFF2E63),
    Color(0xFFA855F7)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    role: AppColorRole,
    initialColor: Color,
    defaultColor: Color,
    isCustomized: Boolean,
    onDismiss: () -> Unit,
    onResetDefault: () -> Unit,
    onApplyColor: (Int) -> Unit
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }

    val selectedColor = remember(hue, saturation, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value)))
    }
    var hexInput by remember(selectedColor) { mutableStateOf(selectedColor.toHexString()) }
    var hexInvalid by remember { mutableStateOf(false) }

    fun syncFromColor(color: Color) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        hexInput = color.toHexString()
        hexInvalid = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(role.label, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = role.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Old vs New Color Preview Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .height(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(initialColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Current",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contrastingInk(initialColor)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(selectedColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "New ${selectedColor.toHexString()}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contrastingInk(selectedColor)
                        )
                    }
                }

                // 2D Saturation / Brightness Canvas
                SaturationValueBox(
                    hue = hue,
                    saturation = saturation,
                    value = value,
                    onChange = { s, v ->
                        saturation = s
                        value = v
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )

                // Rainbow Hue Slider Bar
                HueSpectrumBar(
                    hue = hue,
                    onHueChange = { hue = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                )

                // Quick Swatches
                Text(
                    text = "Quick Swatches",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetSwatches.forEach { swatch ->
                        val isMatch = swatch.toArgb() == selectedColor.toArgb()
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isMatch) 2.5.dp else 1.dp,
                                    color = if (isMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { syncFromColor(swatch) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isMatch) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = contrastingInk(swatch),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Hex Code Input
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().take(7)
                        hexInput = cleaned
                        val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
                        if (normalized.length == 7) {
                            val parsed = runCatching { AndroidColor.parseColor(normalized) }.getOrNull()
                            if (parsed != null) {
                                val hsv = FloatArray(3)
                                AndroidColor.colorToHSV(parsed, hsv)
                                hue = hsv[0]
                                saturation = hsv[1]
                                value = hsv[2]
                                hexInvalid = false
                            } else {
                                hexInvalid = true
                            }
                        } else {
                            hexInvalid = false
                        }
                    },
                    label = { Text("Hex Color (e.g. #62CFFF)") },
                    isError = hexInvalid,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("color_hex_input")
                )
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCustomized || selectedColor.toArgb() != defaultColor.toArgb()) {
                    TextButton(
                        onClick = onResetDefault,
                        modifier = Modifier.testTag("color_reset_default_button")
                    ) {
                        Text("Default")
                    }
                    Spacer(Modifier.width(4.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyColor(selectedColor.toArgb()) },
                modifier = Modifier.testTag("color_apply_button")
            ) {
                Text("Apply")
            }
        }
    )
}

@Composable
private fun SaturationValueBox(
    hue: Float,
    saturation: Float,
    value: Float,
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val hueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width).coerceIn(0f, 1f)
                    val v = (1f - offset.y / size.height).coerceIn(0f, 1f)
                    onChange(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                    onChange(s, v)
                }
            }
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, hueColor)
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black)
            )
        )

        val thumbX = (saturation * size.width).coerceIn(0f, size.width)
        val thumbY = ((1f - value) * size.height).coerceIn(0f, size.height)
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = 11.dp.toPx(),
            center = Offset(thumbX, thumbY),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = Offset(thumbX, thumbY),
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val hueColors = remember {
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red
        )
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val h = ((offset.x / size.width) * 360f).coerceIn(0f, 359.9f)
                    onHueChange(h)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val h = ((change.position.x / size.width) * 360f).coerceIn(0f, 359.9f)
                    onHueChange(h)
                }
            }
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(colors = hueColors),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )

        val thumbX = ((hue / 360f) * size.width).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
        val centerY = size.height / 2f
        drawCircle(
            color = Color.Black.copy(alpha = 0.4f),
            radius = 11.dp.toPx(),
            center = Offset(thumbX, centerY),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = Offset(thumbX, centerY),
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}
