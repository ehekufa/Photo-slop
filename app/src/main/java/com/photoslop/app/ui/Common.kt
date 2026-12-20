package com.photoslop.app.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.photoslop.app.R
import com.photoslop.app.model.Ru
import com.photoslop.app.model.Strings
import com.photoslop.app.model.ToolType
import kotlin.math.min

val LocalStrings = staticCompositionLocalOf<Strings> { Ru }

fun Color.toHexString(): String = String.format("#%06X", 0xFFFFFF and toArgb())

fun parseHexColor(input: String): Color? {
    var value = input.trim()
    if (value.isEmpty()) return null
    if (!value.startsWith("#")) value = "#$value"
    if (value.length != 7 && value.length != 9) return null
    return runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrNull()
}

fun percentText(value: Float): String = "${(value * 100f).toInt()}%"

fun toolIconRes(tool: ToolType): Int = when (tool) {
    ToolType.PEN -> R.drawable.ic_brush
    ToolType.PENCIL -> R.drawable.ic_pencil
    ToolType.MARKER -> R.drawable.ic_marker
    ToolType.ERASER -> R.drawable.ic_eraser
    ToolType.SPRAY -> R.drawable.ic_spray
    ToolType.GLOW -> R.drawable.ic_glow
    ToolType.FILL -> R.drawable.ic_fill
    ToolType.STICKER -> R.drawable.ic_sticker
    ToolType.EYEDROPPER -> R.drawable.ic_pipette
    ToolType.LASSO -> R.drawable.ic_lasso
    ToolType.CUSTOM -> R.drawable.ic_sparkles
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    valueText: String,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onChange: (Float) -> Unit
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Spacer(Modifier.weight(1f))
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    footer: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalAppTheme.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = theme.surface,
            contentColor = theme.text
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 18.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = LocalStrings.current.close,
                            tint = theme.muted
                        )
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    content()
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    footer()
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    danger: Boolean = true
) {
    val theme = LocalAppTheme.current
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = theme.muted) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (danger) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
        containerColor = theme.surface,
        titleContentColor = theme.text,
        textContentColor = theme.muted
    )
}

@Composable
fun ColorPickerDialog(
    title: String,
    initial: Color,
    onDismiss: () -> Unit,
    onPick: (Color) -> Unit
) {
    var color by remember { mutableStateOf(initial) }
    var hex by remember { mutableStateOf(initial.toHexString()) }
    val strings = LocalStrings.current

    fun update(next: Color) {
        color = next
        hex = next.toHexString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                OutlinedTextField(
                    value = hex,
                    onValueChange = { value ->
                        hex = value
                        parseHexColor(value)?.let { color = it }
                    },
                    label = { Text("HEX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.fillMaxWidth()
                )
                SliderRow(
                    label = "R",
                    value = color.red * 255f,
                    valueText = "${(color.red * 255).toInt()}",
                    range = 0f..255f
                ) { v ->
                    update(Color(v.toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()))
                }
                SliderRow(
                    label = "G",
                    value = color.green * 255f,
                    valueText = "${(color.green * 255).toInt()}",
                    range = 0f..255f
                ) { v ->
                    update(Color((color.red * 255).toInt(), v.toInt(), (color.blue * 255).toInt()))
                }
                SliderRow(
                    label = "B",
                    value = color.blue * 255f,
                    valueText = "${(color.blue * 255).toInt()}",
                    range = 0f..255f
                ) { v ->
                    update(Color((color.red * 255).toInt(), (color.green * 255).toInt(), v.toInt()))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onPick(color)
                onDismiss()
            }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
        containerColor = LocalAppTheme.current.surface,
        titleContentColor = LocalAppTheme.current.text,
        textContentColor = LocalAppTheme.current.text
    )
}

@Composable
fun MessageHost(message: String?, onShown: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onShown()
        }
    }
}

@Composable
fun CheckerBlock(
    modifier: Modifier = Modifier,
    cell: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val theme = LocalAppTheme.current
    Box(modifier.clip(RoundedCornerShape(14.dp))) {
        Canvas(Modifier.matchParentSize()) {
            val c = cell.toPx()
            drawRect(checkerLight(theme))
            var row = 0
            var y = 0f
            while (y < size.height) {
                var x = if (row % 2 == 0) 0f else c
                while (x < size.width) {
                    drawRect(
                        checkerDark(theme),
                        topLeft = Offset(x, y),
                        size = Size(min(c, size.width - x), min(c, size.height - y))
                    )
                    x += c * 2f
                }
                y += c
                row++
            }
        }
        content()
    }
}
