package com.photoslop.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.photoslop.app.AppState
import com.photoslop.app.model.MAX_CANVAS_PIXELS
import com.photoslop.app.model.MAX_CANVAS_SIDE
import com.photoslop.app.model.ProjectMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class CanvasPreset(
    val id: String,
    val label: String,
    val width: Int,
    val height: Int
)

private enum class BgMode { TRANSPARENT, WHITE, COLOR }

@Composable
fun NewCanvasDialog(
    app: AppState,
    onDismiss: () -> Unit,
    onCreated: (ProjectMeta) -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    val scope = rememberCoroutineScope()

    val defaultName = remember { app.defaultCanvasName() }
    var name by remember { mutableStateOf(defaultName) }
    var widthText by remember { mutableStateOf("1080") }
    var heightText by remember { mutableStateOf("1080") }
    var selectedPreset by remember { mutableStateOf("square") }
    var bgMode by remember { mutableStateOf(BgMode.WHITE) }
    var customColor by remember { mutableStateOf(Color(0xFFF3EFE7)) }
    var showPicker by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }

    val presets = listOf(
        CanvasPreset("square", strings.presetSquare, 1080, 1080),
        CanvasPreset("story", strings.presetStory, 1080, 1920),
        CanvasPreset("screen", strings.presetScreen, 1920, 1080),
        CanvasPreset("a4", strings.presetA4, 1240, 1754)
    )

    val w = widthText.toIntOrNull() ?: 0
    val h = heightText.toIntOrNull() ?: 0
    val valid = w in 64..MAX_CANVAS_SIDE &&
        h in 64..MAX_CANVAS_SIDE &&
        w.toLong() * h.toLong() <= MAX_CANVAS_PIXELS

    fun applyPreset(preset: CanvasPreset) {
        selectedPreset = preset.id
        widthText = preset.width.toString()
        heightText = preset.height.toString()
    }

    AppDialog(
        title = strings.newCanvas,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
            Button(
                enabled = valid && !creating,
                onClick = {
                    if (!valid) return@Button
                    creating = true
                    scope.launch {
                        val background = when (bgMode) {
                            BgMode.TRANSPARENT -> null
                            BgMode.WHITE -> Color.White
                            BgMode.COLOR -> customColor
                        }
                        val meta = withContext(Dispatchers.IO) {
                            app.projectStore.createProject(
                                name = name.trim().ifBlank { defaultName },
                                width = w,
                                height = h,
                                background = background,
                                baseLayerName = strings.baseLayer
                            )
                        }
                        creating = false
                        onCreated(meta)
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                )
            ) {
                Text(
                    if (creating) strings.saving else strings.createCanvas,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {
        Text(
            strings.newCanvasSub,
            style = MaterialTheme.typography.bodySmall,
            color = theme.muted
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(strings.nameLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                strings.presets,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = theme.text
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    SelectChip(
                        label = preset.label,
                        selected = selectedPreset == preset.id,
                        onClick = { applyPreset(preset) }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = widthText,
                onValueChange = { widthText = it.filter { ch -> ch.isDigit() }.take(4) },
                label = { Text(strings.width) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = { heightText = it.filter { ch -> ch.isDigit() }.take(4) },
                label = { Text(strings.height) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            if (valid) strings.sizeRange else "${strings.sizeRange} — ${strings.width}/${strings.height}",
            style = MaterialTheme.typography.labelSmall,
            color = if (valid) theme.muted else MaterialTheme.colorScheme.error
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                strings.background,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = theme.text
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip(
                    label = strings.transparent,
                    selected = bgMode == BgMode.TRANSPARENT,
                    onClick = { bgMode = BgMode.TRANSPARENT }
                )
                SelectChip(
                    label = strings.white,
                    selected = bgMode == BgMode.WHITE,
                    onClick = { bgMode = BgMode.WHITE }
                )
                SelectChip(
                    label = strings.customColor,
                    selected = bgMode == BgMode.COLOR,
                    onClick = { bgMode = BgMode.COLOR }
                )
            }
            if (bgMode == BgMode.COLOR) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showPicker = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(customColor)
                            .border(1.dp, theme.text.copy(alpha = 0.2f), CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(customColor.toHexString(), color = theme.muted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }

    if (showPicker) {
        ColorPickerDialog(
            title = strings.customColor,
            initial = customColor,
            onDismiss = { showPicker = false },
            onPick = { customColor = it }
        )
    }
}

@Composable
fun SelectChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) theme.accent.copy(alpha = 0.18f) else theme.surfaceAlt)
            .border(
                1.dp,
                if (selected) theme.accent else theme.text.copy(alpha = 0.1f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) theme.text else theme.muted
        )
    }
}
