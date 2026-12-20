package com.photoslop.app.ui

import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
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
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEvent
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
import com.photoslop.app.data.BitmapTools
import com.photoslop.app.model.GuideType
import com.photoslop.app.model.LayerBlend
import com.photoslop.app.model.WallpaperScreen
import com.photoslop.app.model.ProjectMeta
import com.photoslop.app.model.ToolType
import com.photoslop.app.paint.EditorState
import com.photoslop.app.paint.GuideGeometry
import com.photoslop.app.sound.StrokeSounds
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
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
    ToolType.STICKER,
    ToolType.EYEDROPPER,
    ToolType.LASSO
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
    var showStabilizer by remember { mutableStateOf(false) }
    var showShapes by remember { mutableStateOf(false) }
    var showText by remember { mutableStateOf(false) }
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

    val layerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) editor.importLayer(uri)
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
            onMenuStabilizer = { showStabilizer = true },
            onMenuShapes = { showShapes = true },
            onMenuImportLayer = { layerPicker.launch("image/*") },
            onMenuText = { showText = true },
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
            WallpaperBackdrop(
                app = app,
                screen = WallpaperScreen.EDITOR,
                modifier = Modifier.fillMaxSize()
            )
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
                onRequestDeleteLayer = { showDeleteLayerConfirm = true },
                onImportLayer = { layerPicker.launch("image/*") }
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

    if (showStabilizer) {
        StabilizerDialog(app = app, onDismiss = { showStabilizer = false })
    }

    if (showShapes) {
        ShapesDialog(editor = editor, onDismiss = { showShapes = false })
    }

    if (showText) {
        TextLayerDialog(
            onDismiss = { showText = false },
            onAdd = { text, size -> editor.addTextLayer(text, size) }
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
    onMenuStabilizer: () -> Unit,
    onMenuShapes: () -> Unit,
    onMenuImportLayer: () -> Unit,
    onMenuText: () -> Unit,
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
                    text = { Text(strings.stabilizer) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_stabilizer), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuStabilizer()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.shapes) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_shapes), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuShapes()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.importLayer) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_photo), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuImportLayer()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.addText) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                    onClick = {
                        onMenuExpandedChange(false)
                        onMenuText()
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

    fun toScreen(position: Offset): Offset = Offset(left + position.x * scale, top + position.y * scale)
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

private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 12f

/** Fits the artboard into [area] and then applies the user's zoom / pan. */
private fun FitRect.zoomed(area: IntSize, zoom: Float, pan: Offset): FitRect {
    if (zoom == 1f && pan == Offset.Zero) return this
    val zoomedScale = scale * zoom
    return FitRect(
        left = area.width / 2f + pan.x - imageWidth * zoomedScale / 2f,
        top = area.height / 2f + pan.y - imageHeight * zoomedScale / 2f,
        scale = zoomedScale,
        imageWidth = imageWidth,
        imageHeight = imageHeight
    )
}

private fun clampPan(pan: Offset, area: IntSize, fit: FitRect, zoom: Float): Offset {
    if (area.width <= 0 || area.height <= 0) return Offset.Zero
    if (zoom <= 1.001f) return Offset.Zero
    val width = fit.imageWidth * fit.scale * zoom
    val height = fit.imageHeight * fit.scale * zoom
    val margin = min(area.width, area.height) * 0.12f
    val limitX = (area.width / 2f + width / 2f - margin).coerceAtLeast(0f)
    val limitY = (area.height / 2f + height / 2f - margin).coerceAtLeast(0f)
    return Offset(
        pan.x.coerceIn(-limitX, limitX),
        pan.y.coerceIn(-limitY, limitY)
    )
}

private enum class GestureMode { DRAW, TAP, PINCH, LASSO, MOVE_SELECTION }

@Composable
private fun DrawingCanvas(
    editor: EditorState,
    theme: ThemeSpec,
    tipVisible: Boolean,
    onDismissTip: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var areaSize by remember { mutableStateOf(IntSize.Zero) }
    val fit = remember(areaSize, editor.width, editor.height) {
        computeFit(areaSize, editor.width, editor.height)
    }
    var zoom by remember(editor.id) { mutableStateOf(1f) }
    var pan by remember(editor.id) { mutableStateOf(Offset.Zero) }

    val view = remember(fit, zoom, pan) { fit.zoomed(areaSize, zoom, pan) }
    val viewState = rememberUpdatedState(view)
    val fitState = rememberUpdatedState(fit)

    val sounds = remember(editor.id) { StrokeSounds(context.applicationContext) }
    DisposableEffect(editor.id) {
        onDispose { sounds.release() }
    }

    fun applyZoom(target: Float, focus: Offset) {
        val next = target.coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (kotlin.math.abs(next - zoom) < 0.0005f) return
        val center = Offset(areaSize.width / 2f, areaSize.height / 2f)
        val factor = next / zoom
        var nextPan = focus - center - (focus - center - pan) * factor
        if (next <= 1.001f) nextPan = Offset.Zero
        zoom = next
        pan = clampPan(nextPan, areaSize, fit, next)
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { areaSize = it }
                .pointerInput(editor.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tool = editor.tool
                        val isTapTool = tool == ToolType.FILL ||
                            tool == ToolType.STICKER ||
                            tool == ToolType.EYEDROPPER
                        val isLassoTool = tool == ToolType.LASSO
                        var mode = when {
                            isTapTool -> GestureMode.TAP
                            isLassoTool -> GestureMode.LASSO
                            else -> GestureMode.DRAW
                        }
                        var moved = false
                        val startPosition = down.position
                        var lastImage = viewState.value.toImage(down.position)

                        if (isLassoTool) {
                            if (editor.selectionHitTest(lastImage)) {
                                mode = GestureMode.MOVE_SELECTION
                            } else {
                                if (editor.selection != null) editor.commitSelection()
                                editor.clearLassoPath()
                                editor.addLassoPoint(lastImage.x, lastImage.y)
                            }
                        }

                        val activeGuide = editor.guide
                        val handleHit = if (activeGuide != null) {
                            val hitRadius = 26.dp.toPx()
                            guideHandles(activeGuide, viewState.value, 34.dp.toPx())
                                .firstOrNull { hit ->
                                    (hit.position - down.position).getDistance() <= hitRadius
                                }
                        } else {
                            null
                        }

                        if (activeGuide != null && handleHit != null) {
                            val guideView = viewState.value
                            val guideCenter = guideView.toScreen(activeGuide.center)
                            val pointerAngle = atan2(
                                down.position.y - guideCenter.y,
                                down.position.x - guideCenter.x
                            )
                            val angleOffset = activeGuide.angle - pointerAngle
                            var previous = down.position
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                val position = change.position
                                when (handleHit.handle) {
                                    GuideHandle.MOVE -> editor.moveGuide(
                                        (position.x - previous.x) / guideView.scale,
                                        (position.y - previous.y) / guideView.scale
                                    )
                                    GuideHandle.ROTATE -> editor.rotateGuide(
                                        atan2(
                                            position.y - guideCenter.y,
                                            position.x - guideCenter.x
                                        ) + angleOffset
                                    )
                                    GuideHandle.SIZE -> editor.resizeGuide(
                                        hypot(
                                            position.x - guideCenter.x,
                                            position.y - guideCenter.y
                                        ) / guideView.scale
                                    )
                                }
                                previous = position
                                change.consume()
                            }
                            return@awaitEachGesture
                        }

                        fun pressureOf(change: androidx.compose.ui.input.pointer.PointerInputChange): Float =
                            if (change.type == PointerType.Stylus) {
                                change.pressure.coerceAtLeast(0.25f)
                            } else {
                                0.85f
                            }


                        // Pinch handler, kept local so it can read/write zoom & pan.
                        fun handlePinch(event: PointerEvent) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val old = zoom
                            val next = (old * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val factor = next / old
                            var nextPan = centroid - center -
                                (centroid - center - pan) * factor + panChange
                            if (next <= 1.001f) nextPan = Offset.Zero
                            zoom = next
                            pan = clampPan(nextPan, size, fitState.value, next)
                        }

                        if (mode == GestureMode.DRAW) {
                            val start = viewState.value.toImage(down.position)
                            editor.beginStroke(start.x, start.y, pressureOf(down))
                            if (editor.isDrawingNow && editor.soundEnabled) sounds.start(tool)
                            down.consume()
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                if (mode == GestureMode.LASSO) {
                                    editor.clearLassoPath()
                                }
                                if (mode == GestureMode.DRAW) {
                                    editor.cancelStroke()
                                    sounds.stop()
                                }
                                mode = GestureMode.PINCH
                                moved = true
                                handlePinch(event)
                                event.changes.forEach { change ->
                                    if (change.pressed) change.consume()
                                }
                            } else if (pressed.size == 1 && mode != GestureMode.PINCH) {
                                val change = pressed.first()
                                if ((change.position - startPosition).getDistance() >
                                    viewConfiguration.touchSlop
                                ) {
                                    moved = true
                                }
                                when (mode) {
                                    GestureMode.DRAW -> {
                                        val point = viewState.value.toImage(change.position)
                                        editor.moveStroke(point.x, point.y, pressureOf(change))
                                    }
                                    GestureMode.LASSO -> {
                                        val point = viewState.value.toImage(change.position)
                                        editor.addLassoPoint(point.x, point.y)
                                        lastImage = point
                                    }
                                    GestureMode.MOVE_SELECTION -> {
                                        val point = viewState.value.toImage(change.position)
                                        editor.moveSelection(
                                            point.x - lastImage.x,
                                            point.y - lastImage.y
                                        )
                                        lastImage = point
                                    }
                                    else -> Unit
                                }
                                change.consume()
                            }
                            if (event.changes.none { it.pressed }) break
                        }

                        when (mode) {
                            GestureMode.DRAW -> {
                                editor.endStroke()
                                sounds.stop()
                            }
                            GestureMode.TAP -> if (!moved) {
                                val point = viewState.value.toImage(startPosition)
                                if (tool == ToolType.EYEDROPPER) {
                                    editor.pickColorAt(point.x, point.y)
                                } else {
                                    editor.beginStroke(point.x, point.y, 0.85f)
                                }
                            }
                            GestureMode.LASSO -> editor.captureLasso()
                            GestureMode.MOVE_SELECTION -> Unit
                            GestureMode.PINCH -> Unit
                        }
                    }
                }
        ) {
            editor.revision
            drawArtboard(editor, view, theme)
        }

        ZoomControls(
            zoom = zoom,
            onZoomIn = {
                applyZoom(
                    zoom * 1.6f,
                    Offset(areaSize.width / 2f, areaSize.height / 2f)
                )
            },
            onZoomOut = {
                applyZoom(
                    zoom / 1.6f,
                    Offset(areaSize.width / 2f, areaSize.height / 2f)
                )
            },
            onReset = { applyZoom(1f, Offset.Zero) },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 10.dp)
        )

        editor.guide?.let { guide ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 10.dp),
                shape = RoundedCornerShape(50),
                color = theme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_shapes),
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        strings.shapeName(guide.type),
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.text
                    )
                    IconButton(
                        onClick = { editor.applyGuide(null) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = strings.close,
                            tint = theme.muted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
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

@Composable
private fun ZoomControls(
    zoom: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val theme = LocalAppTheme.current
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(theme.surface.copy(alpha = 0.92f))
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onZoomOut,
            enabled = zoom > MIN_ZOOM + 0.001f,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_minus),
                contentDescription = strings.zoomOut,
                tint = if (zoom > MIN_ZOOM + 0.001f) theme.text else theme.muted.copy(alpha = 0.35f),
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = "${(zoom * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (zoom > 1.001f) theme.accent else theme.muted,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onReset)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        )
        IconButton(
            onClick = onZoomIn,
            enabled = zoom < MAX_ZOOM - 0.001f,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = strings.zoomIn,
                tint = if (zoom < MAX_ZOOM - 0.001f) theme.text else theme.muted.copy(alpha = 0.35f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

private fun DrawScope.drawArtboard(editor: EditorState, view: FitRect, theme: ThemeSpec) {
    val left = view.left
    val top = view.top
    val width = view.width
    val height = view.height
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
        width.roundToInt().coerceAtLeast(1),
        height.roundToInt().coerceAtLeast(1)
    )

    editor.layers.forEachIndexed { index, layer ->
        if (!layer.visible || layer.opacity <= 0.001f) return@forEachIndexed
        if (layer.clipToBelow && index > 0) {
            val maskLayer = editor.layers[index - 1]
            if (!maskLayer.visible || maskLayer.opacity <= 0f) return@forEachIndexed
            drawClippedLayer(
                content = layer.bitmap,
                mask = maskLayer.bitmap,
                alpha = layer.opacity,
                blend = layer.blend,
                view = view
            )
        } else {
            drawImage(
                image = layer.bitmap.asImageBitmap(),
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = layer.opacity,
                blendMode = layer.blend.composeBlend(),
                filterQuality = FilterQuality.Medium
            )
        }
    }

    editor.selection?.let { selected ->
        val selectedOffset = IntOffset(
            (view.left + selected.position.x * view.scale).roundToInt(),
            (view.top + selected.position.y * view.scale).roundToInt()
        )
        val selectedSize = IntSize(
            (selected.bitmap.width * view.scale).roundToInt().coerceAtLeast(1),
            (selected.bitmap.height * view.scale).roundToInt().coerceAtLeast(1)
        )
        drawImage(
            image = selected.bitmap.asImageBitmap(),
            dstOffset = selectedOffset,
            dstSize = selectedSize,
            filterQuality = FilterQuality.Medium
        )
        drawRect(
            color = theme.accent.copy(alpha = 0.85f),
            topLeft = Offset(selectedOffset.x.toFloat(), selectedOffset.y.toFloat()),
            size = Size(selectedSize.width.toFloat(), selectedSize.height.toFloat()),
            style = Stroke(1.5.dp.toPx())
        )
    }

    if (editor.lassoPath.size > 1) {
        val lassoPath = Path()
        editor.lassoPath.forEachIndexed { index, point ->
            val screen = view.toScreen(point)
            if (index == 0) lassoPath.moveTo(screen.x, screen.y)
            else lassoPath.lineTo(screen.x, screen.y)
        }
        drawPath(
            path = lassoPath,
            color = theme.accent.copy(alpha = 0.85f),
            style = Stroke(
                width = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
        )
    }

    editor.previewBitmap?.let { preview ->
        drawImage(
            image = preview.asImageBitmap(),
            dstOffset = dstOffset,
            dstSize = dstSize,
            alpha = editor.previewAlpha,
            blendMode = (editor.activeLayer?.blend ?: LayerBlend.NORMAL).composeBlend(),
            filterQuality = FilterQuality.Low
        )
    }

    drawGuide(editor.guide, view, theme)

    drawRect(
        color = theme.text.copy(alpha = 0.16f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        style = Stroke(width = 1.dp.toPx())
    )
}

private enum class GuideHandle { MOVE, ROTATE, SIZE }

private data class GuideHandleHit(val handle: GuideHandle, val position: Offset)

private fun guideHandles(
    guide: GuideGeometry,
    view: FitRect,
    offsetPx: Float
): List<GuideHandleHit> {
    val center = view.toScreen(guide.center)
    val radius = guide.radius * view.scale
    val knobs = mutableListOf(GuideHandleHit(GuideHandle.MOVE, center))
    if (guide.type != GuideType.CIRCLE) {
        knobs += GuideHandleHit(
            GuideHandle.ROTATE,
            center + guide.direction * (radius + offsetPx)
        )
    }
    knobs += GuideHandleHit(
        GuideHandle.SIZE,
        center + guide.normal * (radius + offsetPx)
    )
    return knobs
}

private fun DrawScope.drawGuide(guide: GuideGeometry?, view: FitRect, theme: ThemeSpec) {
    if (guide == null || guide.radius <= 0f) return
    val center = view.toScreen(guide.center)
    val radius = (guide.radius * view.scale).coerceAtLeast(1f)
    val outline = theme.accent.copy(alpha = 0.8f)
    val soft = theme.accent.copy(alpha = 0.10f)
    val line = 1.4.dp.toPx()

    when (guide.type) {
        GuideType.RULER -> {
            val bar = 34.dp.toPx()
            withTransform({
                rotate(degrees = guide.angle * 180f / PI.toFloat(), pivot = center)
            }) {
                drawRect(soft, Offset(center.x - radius, center.y - bar), Size(radius * 2f, bar))
                drawRect(
                    outline.copy(alpha = 0.5f),
                    Offset(center.x - radius, center.y - bar),
                    Size(radius * 2f, bar),
                    style = Stroke(line)
                )
                var tick = center.x - radius
                val step = 18.dp.toPx()
                while (tick < center.x + radius) {
                    drawLine(
                        outline.copy(alpha = 0.55f),
                        Offset(tick, center.y),
                        Offset(tick, center.y - bar * 0.42f),
                        strokeWidth = 1.dp.toPx()
                    )
                    tick += step
                }
                drawLine(
                    theme.accent,
                    Offset(center.x - radius, center.y),
                    Offset(center.x + radius, center.y),
                    strokeWidth = line * 1.5f
                )
            }
        }
        GuideType.CIRCLE -> {
            drawCircle(soft, radius, center)
            drawCircle(outline, radius, center, style = Stroke(line))
        }
        else -> {
            val points = guide.vertices().map { view.toScreen(it) }
            if (points.size >= 3) {
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (index in 1 until points.size) {
                        lineTo(points[index].x, points[index].y)
                    }
                    close()
                }
                drawPath(path, soft)
                drawPath(path, outline, style = Stroke(line))
            }
        }
    }

    guideHandles(guide, view, 34.dp.toPx()).forEach { knob ->
        val color = when (knob.handle) {
            GuideHandle.MOVE -> theme.accent
            GuideHandle.ROTATE -> theme.text
            GuideHandle.SIZE -> theme.accent2
        }
        drawCircle(theme.surface, 10.dp.toPx(), knob.position)
        drawCircle(color, 10.dp.toPx(), knob.position, style = Stroke(2.dp.toPx()))
        drawCircle(color, 4.dp.toPx(), knob.position)
    }
}

private fun LayerBlend.composeBlend(): androidx.compose.ui.graphics.BlendMode = when (this) {
    LayerBlend.NORMAL -> androidx.compose.ui.graphics.BlendMode.SrcOver
    LayerBlend.MULTIPLY -> androidx.compose.ui.graphics.BlendMode.Multiply
    LayerBlend.SCREEN -> androidx.compose.ui.graphics.BlendMode.Screen
    LayerBlend.ADD -> androidx.compose.ui.graphics.BlendMode.Plus
    LayerBlend.OVERLAY -> androidx.compose.ui.graphics.BlendMode.Overlay
}

/** Renders a clipped layer: its content is masked by the layer right below it. */
private fun DrawScope.drawClippedLayer(
    content: android.graphics.Bitmap,
    mask: android.graphics.Bitmap,
    alpha: Float,
    blend: LayerBlend,
    view: FitRect
) {
    val left = view.left.roundToInt()
    val top = view.top.roundToInt()
    val right = (view.left + view.width).roundToInt().coerceAtLeast(left + 1)
    val bottom = (view.top + view.height).roundToInt().coerceAtLeast(top + 1)
    val destination = android.graphics.Rect(left, top, right, bottom)

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val layerPaint = AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
            this.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
            BitmapTools.blendMode(blend)?.let { xfermode = PorterDuffXfermode(it) }
        }
        val save = native.saveLayer(
            left.toFloat(),
            top.toFloat(),
            right.toFloat(),
            bottom.toFloat(),
            layerPaint
        )
        native.drawBitmap(
            content,
            null,
            destination,
            AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG)
        )
        native.drawBitmap(
            mask,
            null,
            destination,
            AndroidPaint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
        )
        native.restoreToCount(save)
    }
}

private fun DrawScope.drawChecker(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    theme: ThemeSpec
) {
    val clipLeft = left.coerceAtLeast(0f)
    val clipTop = top.coerceAtLeast(0f)
    val clipRight = (left + width).coerceAtMost(size.width)
    val clipBottom = (top + height).coerceAtMost(size.height)
    if (clipRight <= clipLeft || clipBottom <= clipTop) return

    drawRect(
        checkerLight(theme),
        Offset(clipLeft, clipTop),
        Size(clipRight - clipLeft, clipBottom - clipTop)
    )
    val cell = (min(size.width, size.height) / 18f).coerceIn(8f, 26f)
    var row = floor((clipTop - top) / cell).toInt()
    var y = top + row * cell
    while (y < clipBottom) {
        var col = floor((clipLeft - left) / cell).toInt()
        var x = left + col * cell
        while (x < clipRight) {
            if ((row + col) % 2 != 0) {
                val x0 = max(x, clipLeft)
                val y0 = max(y, clipTop)
                val x1 = min(x + cell, clipRight)
                val y1 = min(y + cell, clipBottom)
                if (x1 > x0 && y1 > y0) {
                    drawRect(checkerDark(theme), Offset(x0, y0), Size(x1 - x0, y1 - y0))
                }
            }
            x += cell
            col++
        }
        y += cell
        row++
    }
}
