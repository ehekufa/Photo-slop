package com.photoslop.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.photoslop.app.AppState
import com.photoslop.app.data.BitmapTools
import com.photoslop.app.model.BrushParams
import com.photoslop.app.model.BrushPreset
import com.photoslop.app.model.GuideType
import com.photoslop.app.model.MAX_CANVAS_PIXELS
import com.photoslop.app.model.MAX_CANVAS_SIDE
import com.photoslop.app.model.ToolType
import com.photoslop.app.model.newId
import com.photoslop.app.paint.BrushStroke
import com.photoslop.app.paint.EditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ExportFormat(
    val ext: String,
    val label: String,
    val supportsAlpha: Boolean,
    val lossy: Boolean
) {
    PNG("png", "PNG", true, false),
    JPEG("jpg", "JPEG", false, true),
    WEBP("webp", "WEBP", true, true);

    fun compressFormat(): Bitmap.CompressFormat = when (this) {
        PNG -> Bitmap.CompressFormat.PNG
        JPEG -> Bitmap.CompressFormat.JPEG
        WEBP -> Bitmap.CompressFormat.WEBP
    }
}

private data class PendingExport(
    val bitmap: Bitmap,
    val format: Bitmap.CompressFormat,
    val quality: Int
)

private fun safeFileName(input: String): String {
    val cleaned = input.trim().replace(Regex("[\\\\/:*?\"<>|]"), "-")
    return cleaned.ifBlank { "photo-slop" }.take(48)
}

@Composable
fun ExportDialog(editor: EditorState, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var scale by remember { mutableFloatStateOf(1f) }
    var transparent by remember { mutableStateOf(true) }
    var quality by remember { mutableFloatStateOf(0.92f) }
    var backgroundColor by remember { mutableStateOf(Color.White) }
    var baseName by remember { mutableStateOf(safeFileName(editor.name)) }
    var showColorPicker by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var pending by remember { mutableStateOf<PendingExport?>(null) }

    val supportsDouble = editor.width.toLong() * editor.height.toLong() * 4L <= 12_000_000L
    val useTransparent = transparent && format.supportsAlpha

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
    ) { uri ->
        val export = pending
        pending = null
        if (export == null) return@rememberLauncherForActivityResult
        if (uri == null) {
            export.bitmap.recycle()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        export.bitmap.compress(export.format, export.quality, out)
                    } != null
                }.getOrDefault(false)
            }
            export.bitmap.recycle()
            Toast.makeText(
                context,
                if (ok) strings.exported else strings.exportFailed,
                Toast.LENGTH_SHORT
            ).show()
            if (ok) onDismiss()
        }
    }

    LaunchedEffect(format, transparent, backgroundColor, editor.revision) {
        preview = withContext(Dispatchers.Default) {
            val targetScale = 360f / max(editor.width, editor.height).toFloat()
            val bg = if (transparent && format.supportsAlpha) null else backgroundColor
            BitmapTools.compose(editor.layers, editor.width, editor.height, targetScale, bg)
                .asImageBitmap()
        }
    }

    fun runExport() {
        val bg = if (useTransparent) null else backgroundColor
        val targetScale = if (scale >= 2f && supportsDouble) 2f else 1f
        val bitmap = BitmapTools.compose(editor.layers, editor.width, editor.height, targetScale, bg)
        pending = PendingExport(
            bitmap = bitmap,
            format = format.compressFormat(),
            quality = (quality * 100f).roundToInt().coerceIn(10, 100)
        )
        launcher.launch(safeFileName(baseName) + "." + format.ext)
    }

    AppDialog(
        title = strings.exportTitle,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
            Button(
                onClick = { runExport() },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                )
            ) {
                Text(strings.export, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        CheckerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            cell = 10.dp
        ) {
            preview?.let {
                Image(
                    bitmap = it,
                    contentDescription = strings.preview,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                strings.format,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = theme.text
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormat.entries.forEach { candidate ->
                    SelectChip(
                        label = candidate.label,
                        selected = format == candidate,
                        onClick = { format = candidate }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                strings.scale,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = theme.text
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip(
                    label = "1×",
                    selected = scale < 2f,
                    onClick = { scale = 1f }
                )
                SelectChip(
                    label = "2×",
                    selected = scale >= 2f,
                    onClick = { if (supportsDouble) scale = 2f }
                )
                if (!supportsDouble) {
                    Text(
                        "≤ 12 MP",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.muted,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    strings.transparentBg,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.text
                )
                Text(
                    strings.transparentHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.muted
                )
            }
            Switch(
                checked = useTransparent,
                onCheckedChange = { transparent = it },
                enabled = format.supportsAlpha
            )
        }

        if (!useTransparent) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.background,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.text
                )
                Spacer(Modifier.width(10.dp))
                listOf(Color.White, Color.Black, theme.surface).forEach { candidate ->
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(candidate)
                            .border(
                                if (backgroundColor == candidate) 2.dp else 1.dp,
                                if (backgroundColor == candidate) theme.accent else theme.text.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { backgroundColor = candidate }
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(backgroundColor)
                        .border(1.dp, theme.text.copy(alpha = 0.2f), CircleShape)
                        .clickable { showColorPicker = true }
                )
            }
        }

        if (format.lossy) {
            SliderRow(
                label = strings.quality,
                value = quality,
                valueText = "${(quality * 100f).toInt()}%",
                range = 0.2f..1f
            ) { quality = it }
        }

        OutlinedTextField(
            value = baseName,
            onValueChange = { baseName = it },
            label = { Text(strings.fileName) },
            singleLine = true,
            trailingIcon = {
                Text(
                    "." + format.ext,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.muted
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showColorPicker) {
        ColorPickerDialog(
            title = strings.background,
            initial = backgroundColor,
            onDismiss = { showColorPicker = false },
            onPick = { backgroundColor = it }
        )
    }
}

@Composable
fun ResizeCanvasDialog(editor: EditorState, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    var widthText by remember { mutableStateOf(editor.width.toString()) }
    var heightText by remember { mutableStateOf(editor.height.toString()) }

    val width = widthText.toIntOrNull() ?: 0
    val height = heightText.toIntOrNull() ?: 0
    val valid = width in 64..MAX_CANVAS_SIDE &&
        height in 64..MAX_CANVAS_SIDE &&
        width.toLong() * height.toLong() <= MAX_CANVAS_PIXELS

    AppDialog(
        title = strings.resizeCanvas,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
            Button(
                enabled = valid,
                onClick = {
                    if (editor.resizeCanvas(width, height)) onDismiss()
                }
            ) { Text(strings.save) }
        }
    ) {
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
            strings.sizeRange,
            style = MaterialTheme.typography.labelSmall,
            color = if (valid) theme.muted else MaterialTheme.colorScheme.error
        )
        Text(
            strings.resizeHint,
            style = MaterialTheme.typography.bodySmall,
            color = theme.muted
        )
    }
}

@Composable
fun BrushStudioDialog(
    initial: BrushPreset?,
    onDismiss: () -> Unit,
    onSave: (BrushPreset) -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    var name by remember { mutableStateOf(initial?.name ?: strings.newEffect) }
    var base by remember { mutableStateOf(initial?.base ?: ToolType.PEN) }
    var params by remember {
        mutableStateOf(initial?.params ?: BrushParams(tool = ToolType.PEN, size = 28f, opacity = 0.9f, hardness = 0.6f))
    }

    val preview by produceState<ImageBitmap?>(initialValue = null, base, params) {
        delay(90)
        value = withContext(Dispatchers.Default) {
            renderBrushPreview(params.copy(tool = base), theme.text).asImageBitmap()
        }
    }

    val presetChips = listOf(
        Triple(strings.presetNeon, ToolType.GLOW, BrushParams(ToolType.GLOW, 46f, 0.95f, 0.3f, 0.07f, 0f, 0f, 0.9f)),
        Triple(strings.presetWatercolor, ToolType.PEN, BrushParams(ToolType.PEN, 70f, 0.5f, 0.12f, 0.09f, 0.25f, 0.25f, 0f)),
        Triple(strings.presetChalk, ToolType.PENCIL, BrushParams(ToolType.PENCIL, 26f, 0.95f, 0.55f, 0.12f, 0.45f, 0.9f, 0f)),
        Triple(strings.presetGlitter, ToolType.SPRAY, BrushParams(ToolType.SPRAY, 80f, 0.85f, 0.3f, 0.05f, 0.7f, 0.85f, 0f)),
        Triple(strings.presetCloud, ToolType.PEN, BrushParams(ToolType.PEN, 120f, 0.28f, 0.04f, 0.06f, 0.08f, 0f, 0f))
    )

    AppDialog(
        title = strings.brushStudio,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
            Button(
                onClick = {
                    val preset = BrushPreset(
                        id = initial?.id ?: newId("brush"),
                        name = name.trim().ifBlank { strings.newEffect },
                        base = base,
                        params = params.copy(tool = base)
                    )
                    onSave(preset)
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                )
            ) { Text(strings.saveBrush, fontWeight = FontWeight.Bold) }
        }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(theme.bg)
                .border(1.dp, theme.text.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
        ) {
            preview?.let {
                Image(
                    bitmap = it,
                    contentDescription = strings.preview,
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            presetChips.forEach { (label, presetBase, presetParams) ->
                SelectChip(
                    label = label,
                    selected = false,
                    onClick = {
                        base = presetBase
                        params = presetParams.copy(tool = presetBase)
                    }
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(strings.brushName) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            strings.baseType,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = theme.text
        )
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(ToolType.PEN, ToolType.PENCIL, ToolType.MARKER, ToolType.SPRAY, ToolType.GLOW)
                .forEach { candidate ->
                    SelectChip(
                        label = strings.toolName(candidate),
                        selected = base == candidate,
                        onClick = {
                            base = candidate
                            params = params.copy(tool = candidate)
                        }
                    )
                }
        }

        SliderRow(
            label = strings.size,
            value = params.size.coerceIn(1f, 300f),
            valueText = "${params.size.toInt()} px",
            range = 1f..300f
        ) { params = params.copy(size = it) }

        SliderRow(
            label = strings.opacity,
            value = params.opacity,
            valueText = percentText(params.opacity),
            range = 0.02f..1f
        ) { params = params.copy(opacity = it) }

        SliderRow(
            label = strings.hardness,
            value = params.hardness,
            valueText = percentText(params.hardness),
            range = 0.02f..1f
        ) { params = params.copy(hardness = it) }

        SliderRow(
            label = strings.spacing,
            value = params.spacing,
            valueText = percentText(params.spacing),
            range = 0.02f..1f
        ) { params = params.copy(spacing = it) }

        SliderRow(
            label = strings.jitter,
            value = params.jitter,
            valueText = percentText(params.jitter),
            range = 0f..1f
        ) { params = params.copy(jitter = it) }

        SliderRow(
            label = strings.grain,
            value = params.grain,
            valueText = percentText(params.grain),
            range = 0f..1f
        ) { params = params.copy(grain = it) }

        SliderRow(
            label = strings.glow,
            value = params.glow,
            valueText = percentText(params.glow),
            range = 0f..1f
        ) { params = params.copy(glow = it) }
    }
}

private fun renderBrushPreview(params: BrushParams, color: Color): Bitmap {
    val width = 640
    val height = 220
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val stroke = BrushStroke(params, color.toArgb())
    val steps = 280
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = 32f + t * (width - 64f)
        val y = height / 2f + sin(t * PI * 2.2).toFloat() * height * 0.16f
        stroke.dab(canvas, x, y, 0.95f)
    }
    return bitmap
}


/** Stroke stabilizer: live control over the smoothing that the paint engine applies. */
@Composable
fun StabilizerDialog(app: AppState, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    val smoothing = app.settings.smoothing

    AppDialog(
        title = strings.stabilizer,
        onDismiss = onDismiss,
        footer = {
            Button(onClick = onDismiss) { Text(strings.done) }
        }
    ) {
        Text(
            strings.stabilizerHint,
            style = MaterialTheme.typography.bodySmall,
            color = theme.muted
        )
        Spacer(Modifier.height(14.dp))
        SliderRow(
            label = strings.smoothing,
            value = smoothing.coerceIn(0f, 0.9f),
            valueText = percentText(smoothing.coerceIn(0f, 0.9f)),
            range = 0f..0.9f
        ) { value ->
            app.updateSettings(app.settings.copy(smoothing = value))
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0f, 0.35f, 0.6f, 0.85f).forEach { level ->
                SelectChip(
                    label = "${(level * 100f).roundToInt()}%",
                    selected = abs(smoothing - level) < 0.04f,
                    onClick = { app.updateSettings(app.settings.copy(smoothing = level)) }
                )
            }
        }
    }
}

/** Picks the shape guide that constrains strokes on the canvas. */
@Composable
fun ShapesDialog(editor: EditorState, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    AppDialog(
        title = strings.shapes,
        onDismiss = onDismiss,
        footer = {
            Button(onClick = onDismiss) { Text(strings.done) }
        }
    ) {
        Text(
            strings.shapesHint,
            style = MaterialTheme.typography.bodySmall,
            color = theme.muted
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectChip(
                label = strings.shapeNone,
                selected = editor.guideType == null,
                onClick = { editor.applyGuide(null) }
            )
            GuideType.values().forEach { type ->
                SelectChip(
                    label = strings.shapeName(type),
                    selected = editor.guideType == type,
                    onClick = { editor.applyGuide(type) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            strings.guideHint,
            style = MaterialTheme.typography.labelSmall,
            color = theme.muted
        )
    }
}


/** Creates a text layer from a caption and a font size. */
@Composable
fun TextLayerDialog(onDismiss: () -> Unit, onAdd: (String, Float) -> Unit) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    var text by remember { mutableStateOf("") }
    var size by remember { mutableFloatStateOf(120f) }

    AppDialog(
        title = strings.addText,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
            Button(
                onClick = {
                    onAdd(text, size)
                    onDismiss()
                },
                enabled = text.isNotBlank()
            ) { Text(strings.save) }
        }
    ) {
        Text(
            strings.textHint,
            style = MaterialTheme.typography.bodySmall,
            color = theme.muted
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(strings.textPlaceholder) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        SliderRow(
            label = strings.textSize,
            value = size,
            valueText = "${size.roundToInt()} px",
            range = 24f..300f
        ) { size = it }
    }
}
