package com.photoslop.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.photoslop.app.AppState
import com.photoslop.app.R
import com.photoslop.app.model.BrushPreset
import com.photoslop.app.model.ProjectMeta
import com.photoslop.app.model.ToolType
import com.photoslop.app.paint.EditorState
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt

enum class EditorPanel { NONE, BRUSH, COLOR, STICKERS, LAYERS }

private val EditorTools = listOf(
    ToolType.PEN,
    ToolType.PENCIL,
    ToolType.MARKER,
    ToolType.ERASER,
    ToolType.SPRAY,
    ToolType.GLOW,
    ToolType.FILL,
    ToolType.STICKER
)

@Composable
fun EditorScreen(app: AppState, meta: ProjectMeta, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    val editor = remember(meta.id) {
        EditorState(
            context = context.applicationContext,
            store = app.store,
            projectStore = app.projectStore,
            stickerStore = app.stickerStore,
            scope = scope,
            meta = meta
        )
    }

    var panel by remember { mutableStateOf(EditorPanel.NONE) }
    var showMenu by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var showResize by remember { mutableStateOf(false) }
    var showStudio by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteLayerConfirm by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(editor.name) }
    var tipVisible by remember { mutableStateOf(app.settings.tips) }

    val stickerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) editor.importSticker(uri)
    }

    fun exit() {
        editor.flush { onExit() }
    }

    BackHandler { exit() }

    MessageHost(editor.toast) { editor.consumeToast() }

    LaunchedEffect(Unit) {
        if (tipVisible) {
            delay(4500)
            tipVisible = false
        }
    }

    Column(Modifier.fillMaxSize().background(theme.bg)) {
        EditorTopBar(
            editor = editor,
            onBack = { exit() },
            onUndo = { editor.undo() },
            onRedo = { editor.redo() },
            onExport = { showExport = true },
            onRename = {
                nameDraft = editor.name
                showNameDialog = true
            },
            menuExpanded = showMenu,
            onMenuExpandedChange = { showMenu = it },
            onMenuLayers = { panel = EditorPanel.LAYERS },
            onMenuAddLayer = {
                editor.addLayer()
                panel = EditorPanel.LAYERS
            },
            onMenuResize = { showResize = true },
            onMenuClear = { showClearConfirm = true },
            onMenuEffect = { showStudio = true },
            onMenuExport = { showExport = true }
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            DrawingCanvas(
                editor = editor,
                theme = theme,
                tipVisible = tipVisible,
                onDismissTip = { tipVisible = false }
            )
        }

        AnimatedVisibility(visible = panel != EditorPanel.NONE) {
            EditorPanelHost(
                editor = editor,
                panel = panel,
                presets = app.brushes,
                onNewEffect = { showStudio = true },
                onUploadSticker = { stickerPicker.launch("image/*") },
                onPickColor = { showColorPicker = true },
                onDeletePreset = { preset -> app.deleteBrush(preset.id) },
                onRequestDeleteLayer = { showDeleteLayerConfirm = true }
            )
        }

        EditorBottomBar(
            editor = editor,
            panel = panel,
            presets = app.brushes,
            onPanelChange = { next -> panel = if (panel == next) EditorPanel.NONE else next },
            onTool = { tool ->
                editor.selectTool(tool)
                if (tool == ToolType.STICKER) panel = EditorPanel.STICKERS
            },
            onPreset = { preset ->
                editor.selectPreset(preset)
                panel = EditorPanel.BRUSH
            }
        )
    }

    if (showColorPicker) {
        ColorPickerDialog(
            title = strings.tabColor,
            initial = editor.color,
            onDismiss = { showColorPicker = false },
            onPick = { editor.changeColor(it) }
        )
    }

    if (showNameDialog) {
        AppDialog(
            title = strings.rename,
            onDismiss = { showNameDialog = false },
            footer = {
                TextButton(onClick = { showNameDialog = false }) { Text(strings.cancel) }
                Button(onClick = {
                    val trimmed = nameDraft.trim()
                    if (trimmed.isNotEmpty()) editor.name = trimmed
                    showNameDialog = false
                }) { Text(strings.save) }
            }
        ) {
            OutlinedTextField(
                value = nameDraft,
                onValueChange = { nameDraft = it },
                label = { Text(strings.nameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showResize) {
        ResizeCanvasDialog(
            editor = editor,
            onDismiss = { showResize = false }
        )
    }

    if (showExport) {
        ExportDialog(
            editor = editor,
            onDismiss = { showExport = false }
        )
    }

    if (showStudio) {
        BrushStudioDialog(
            initial = null,
            onDismiss = { showStudio = false },
            onSave = { preset ->
                app.saveBrush(preset)
                editor.selectPreset(preset)
                showStudio = false
            }
        )
    }

    if (showClearConfirm) {
        val active = editor.activeLayer
        ConfirmDialog(
            title = strings.clearLayer,
            message = strings.clearLayerConfirm(active?.name ?: ""),
            confirmLabel = strings.clearLayer,
            onDismiss = { showClearConfirm = false },
            onConfirm = { editor.clearActiveLayer() }
        )
    }

    if (showDeleteLayerConfirm) {
        val active = editor.activeLayer
        val canDelete = active != null && !active.locked && editor.layers.size > 1
        if (canDelete) {
            ConfirmDialog(
                title = strings.deleteLayer,
                message = strings.deleteLayerConfirm(active?.name ?: ""),
                confirmLabel = strings.delete,
                onDismiss = { showDeleteLayerConfirm = false },
                onConfirm = { editor.deleteActiveLayer() }
            )
        } else {
            showDeleteLayerConfirm = false
        }
    }
}

@Composable
private fun EditorTopBar(
    editor: EditorState,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExport: () -> Unit,
    onRename: () -> Unit,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onMenuLayers: () -> Unit,
    onMenuAddLayer: () -> Unit,
    onMenuResize: () -> Unit,
    onMenuClear: () -> Unit,
    onMenuEffect: () -> Unit,
    onMenuExport: () -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
            Icon(
                painterResource(R.drawable.ic_back),
                contentDescription = strings.close,
                tint = theme.text
            )
        }
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRename)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                editor.name.ifBlank { strings.untitled },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = theme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (editor.saving) strings.saving else strings.pixels(editor.width, editor.height),
                style = MaterialTheme.typography.labelSmall,
                color = if (editor.saving) theme.accent else theme.muted,
                maxLines = 1
            )
        }
        IconButton(
            onClick = onUndo,
            enabled = editor.canUndo,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_undo),
                contentDescription = strings.undo,
                tint = if (editor.canUndo) theme.text else theme.muted.copy(alpha = 0.3f),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onRedo,
            enabled = editor.canRedo,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_redo),
                contentDescription = strings.redo,
                tint = if (editor.canRedo) theme.text else theme.muted.copy(alpha = 0.3f),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onExport, modifier = Modifier.size(40.dp)) {
            Icon(
                painterResource(R.drawable.ic_download),
                contentDescription = strings.export,
                tint = theme.accent,
                modifier = Modifier.size(21.dp)
            )
        }
        Box {
            IconButton(
                onClick = { onMenuExpandedChange(true) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_more),
                    contentDescription = strings.menuTitle,
                    tint = theme.text
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { onMenuExpandedChange(false) }
            ) {
                DropdownMenuItem(
                    text = { Text(strings.layers) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_layers), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuLayers()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.addLayer) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuAddLayer()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.resizeCanvas) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_resize), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuResize()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.clearLayer) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_broom), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuClear()
                    }
                )
                HorizontalDivider(color = theme.text.copy(alpha = 0.08f))
                DropdownMenuItem(
                    text = { Text(strings.newEffect) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_sparkles), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuEffect()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.export) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_download), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuExport()
                    }
                )
            }
        }
    }
}

@Composable
private fun EditorBottomBar(
    editor: EditorState,
    panel: EditorPanel,
    presets: List<BrushPreset>,
    onPanelChange: (EditorPanel) -> Unit,
    onTool: (ToolType) -> Unit,
    onPreset: (BrushPreset) -> Unit
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current

    Surface(color = theme.surface, tonalElevation = 0.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PanelTab(
                    label = strings.tabBrush,
                    icon = R.drawable.ic_brush,
                    selected = panel == EditorPanel.BRUSH,
                    modifier = Modifier.weight(1f),
                    onClick = { onPanelChange(EditorPanel.BRUSH) }
                )
                PanelTab(
                    label = strings.tabColor,
                    icon = R.drawable.ic_palette,
                    selected = panel == EditorPanel.COLOR,
                    modifier = Modifier.weight(1f),
                    onClick = { onPanelChange(EditorPanel.COLOR) }
                )
                PanelTab(
                    label = strings.tabStickers,
                    icon = R.drawable.ic_sticker,
                    selected = panel == EditorPanel.STICKERS,
                    modifier = Modifier.weight(1f),
                    onClick = { onPanelChange(EditorPanel.STICKERS) }
                )
                PanelTab(
                    label = strings.tabLayers,
                    icon = R.drawable.ic_layers,
                    selected = panel == EditorPanel.LAYERS,
                    modifier = Modifier.weight(1f),
                    onClick = { onPanelChange(EditorPanel.LAYERS) }
                )
            }
            LazyRow(
                Modifier.fillMaxWidth().padding(bottom = 5.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(EditorTools, key = { it.name }) { tool ->
                    ToolButton(
                        label = strings.toolName(tool),
                        icon = toolIconRes(tool),
                        selected = editor.tool == tool && editor.activePresetId == null,
                        onClick = { onTool(tool) }
                    )
                }
                items(presets, key = { it.id }) { preset ->
                    ToolButton(
                        label = preset.name,
                        icon = R.drawable.ic_sparkles,
                        selected = editor.activePresetId == preset.id,
                        onClick = { onPreset(preset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelTab(
    label: String,
    icon: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) theme.accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = if (selected) theme.accent else theme.muted,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) theme.text else theme.muted,
            maxLines = 1
        )
    }
}

@Composable
private fun ToolButton(
    label: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalAppTheme.current
    Column(
        Modifier
            .width(54.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (selected) theme.accent else theme.surfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(icon),
                contentDescription = label,
                tint = if (selected) {
                    if (theme.accent.luminance() > 0.5f) Color(0xFF14120A) else Color.White
                } else {
                    theme.text
                },
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) theme.accent else theme.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class FitRect(
    val left: Float,
    val top: Float,
    val scale: Float,
    val imageWidth: Int,
    val imageHeight: Int
) {
    val width: Float get() = imageWidth * scale
    val height: Float get() = imageHeight * scale

    fun toImage(position: Offset): Offset {
        val x = ((position.x - left) / scale).coerceIn(0f, (imageWidth - 1).toFloat())
        val y = ((position.y - top) / scale).coerceIn(0f, (imageHeight - 1).toFloat())
        return Offset(x, y)
    }
}

private fun computeFit(area: IntSize, width: Int, height: Int): FitRect {
    if (area.width <= 0 || area.height <= 0) {
        return FitRect(0f, 0f, 1f, width, height)
    }
    val padX = area.width * 0.045f
    val padY = area.height * 0.045f
    val availableWidth = (area.width - padX * 2f).coerceAtLeast(1f)
    val availableHeight = (area.height - padY * 2f).coerceAtLeast(1f)
    val scale = min(availableWidth / width, availableHeight / height)
    val drawWidth = width * scale
    val drawHeight = height * scale
    return FitRect(
        left = (area.width - drawWidth) / 2f,
        top = (area.height - drawHeight) / 2f,
        scale = scale,
        imageWidth = width,
        imageHeight = height
    )
}

@Composable
private fun DrawingCanvas(
    editor: EditorState,
    theme: ThemeSpec,
    tipVisible: Boolean,
    onDismissTip: () -> Unit
) {
    val strings = LocalStrings.current
    var areaSize by remember { mutableStateOf(IntSize.Zero) }
    val fit = remember(areaSize, editor.width, editor.height) {
        computeFit(areaSize, editor.width, editor.height)
    }
    val fitState = rememberUpdatedState(fit)

    Box(Modifier.fillMaxSize().background(theme.bg)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { areaSize = it }
                .pointerInput(editor.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val rect = fitState.value
                        val start = rect.toImage(down.position)
                        val pressure = if (down.type == PointerType.Stylus) {
                            down.pressure.coerceAtLeast(0.25f)
                        } else {
                            0.85f
                        }
                        editor.beginStroke(start.x, start.y, pressure)
                        down.consume()
                        var active = true
                        while (active) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                active = false
                            } else {
                                val point = rect.toImage(change.position)
                                val currentPressure = if (change.type == PointerType.Stylus) {
                                    change.pressure.coerceAtLeast(0.25f)
                                } else {
                                    0.85f
                                }
                                editor.moveStroke(point.x, point.y, currentPressure)
                                change.consume()
                            }
                        }
                        editor.endStroke()
                    }
                }
        ) {
            editor.revision
            drawArtboard(editor, fit, theme)
        }

        if (tipVisible) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .clickable(onClick = onDismissTip),
                shape = RoundedCornerShape(50),
                color = theme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, theme.text.copy(alpha = 0.1f))
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_sparkles),
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        strings.canvasTip,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.text
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawArtboard(editor: EditorState, fit: FitRect, theme: ThemeSpec) {
    val left = fit.left
    val top = fit.top
    val width = fit.width
    val height = fit.height
    if (width <= 0f || height <= 0f) return

    drawRect(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(left + 4f, top + 7f),
        size = Size(width, height)
    )
    if (editor.checker) {
        drawChecker(left, top, width, height, theme)
    } else {
        drawRect(Color.White, Offset(left, top), Size(width, height))
    }

    val dstOffset = IntOffset(left.roundToInt(), top.roundToInt())
    val dstSize = IntSize(
        (editor.width * fit.scale).roundToInt().coerceAtLeast(1),
        (editor.height * fit.scale).roundToInt().coerceAtLeast(1)
    )

    editor.layers.forEach { layer ->
        if (layer.visible && layer.opacity > 0.001f) {
            drawImage(
                image = layer.bitmap.asImageBitmap(),
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = layer.opacity,
                filterQuality = FilterQuality.Medium
            )
        }
    }

    editor.previewBitmap?.let { preview ->
        drawImage(
            image = preview.asImageBitmap(),
            dstOffset = dstOffset,
            dstSize = dstSize,
            alpha = editor.previewAlpha,
            filterQuality = FilterQuality.Low
        )
    }

    drawRect(
        color = theme.text.copy(alpha = 0.16f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawChecker(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    theme: ThemeSpec
) {
    drawRect(checkerLight(theme), Offset(left, top), Size(width, height))
    val cell = (min(width, height) / 18f).coerceIn(8f, 26f)
    var row = 0
    var y = 0f
    while (y < height) {
        var x = if (row % 2 == 0) 0f else cell
        while (x < width) {
            drawRect(
                checkerDark(theme),
                topLeft = Offset(left + x, top + y),
                size = Size(min(cell, width - x), min(cell, height - y))
            )
            x += cell * 2f
        }
        y += cell
        row++
    }
}
