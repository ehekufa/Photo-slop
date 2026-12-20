package com.photoslop.app.paint

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.photoslop.app.data.BitmapTools
import com.photoslop.app.data.ProjectStore
import com.photoslop.app.data.StickerStore
import com.photoslop.app.data.Store
import com.photoslop.app.model.BrushParams
import com.photoslop.app.model.BrushPreset
import com.photoslop.app.model.GuideType
import com.photoslop.app.model.LayerBlend
import com.photoslop.app.model.Lang
import com.photoslop.app.model.Layer
import com.photoslop.app.model.LayerMeta
import com.photoslop.app.model.MAX_CANVAS_PIXELS
import com.photoslop.app.model.MAX_CANVAS_SIDE
import com.photoslop.app.model.ProjectMeta
import com.photoslop.app.model.ToolType
import com.photoslop.app.model.defaultBrush
import com.photoslop.app.model.newId
import com.photoslop.app.model.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

class EditorState(
    private val context: Context,
    private val store: Store,
    private val projectStore: ProjectStore,
    private val stickerStore: StickerStore,
    private val scope: CoroutineScope,
    meta: ProjectMeta
) {
    val id: String = meta.id
    var name by mutableStateOf(meta.name)
    var width by mutableIntStateOf(meta.width)
        private set
    var height by mutableIntStateOf(meta.height)
        private set
    private val createdAt: Long = meta.created

    val layers = mutableStateListOf<Layer>()
    var activeIndex by mutableIntStateOf(0)
        private set
    var revision by mutableIntStateOf(0)
        private set

    var tool by mutableStateOf(ToolType.PEN)
        private set
    var brush by mutableStateOf(defaultBrush(ToolType.PEN))
        private set
    var activePresetId by mutableStateOf<String?>(null)
        private set
    var color by mutableStateOf(Color(0xFFFFFFFF))
    val recentColors = mutableStateListOf<Color>()

    var stickerSize by mutableFloatStateOf(160f)
    var selectedEmoji by mutableStateOf<String?>(null)
        private set
    var selectedStickerFile by mutableStateOf<File?>(null)
        private set
    var selectedStickerImage by mutableStateOf<Bitmap?>(null)
        private set
    var stickersVersion by mutableIntStateOf(0)
        private set

    var saving by mutableStateOf(false)
        private set
    var savedAt by mutableLongStateOf(0L)
        private set
    var toast by mutableStateOf<String?>(null)
        private set

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private val undoStack = ArrayDeque<PixelUndo>()
    private val redoStack = ArrayDeque<PixelUndo>()
    private val savedToolParams = mutableMapOf<ToolType, BrushParams>()

    var isDrawingNow by mutableStateOf(false)
        private set
    private var strokeBitmap: Bitmap? = null
    private var strokeEngine: BrushStroke? = null
    private var strokeTarget: Canvas? = null
    private var pendingUndo: Bitmap? = null
    private var pendingLayerId: String? = null
    private var lastX = 0f
    private var lastY = 0f
    private var smoothX = 0f
    private var smoothY = 0f
    private var carry = 0f
    private var strokeIsEraser = false
    private var strokeOpacity = 1f

    private var saveJob: Job? = null
    private val saveMutex = Mutex()

    init {
        layers.addAll(projectStore.loadLayers(meta))
        activeIndex = meta.activeIndex.coerceIn(0, (layers.size - 1).coerceAtLeast(0))
    }

    val activeLayer: Layer? get() = layers.getOrNull(activeIndex)
    val lang: Lang get() = store.lang
    val smoothing: Float get() = store.settings.smoothing
    val checker: Boolean get() = store.settings.checker
    val soundEnabled: Boolean get() = store.settings.sounds

    // ── Shape guides (ruler / circle / polygon) ──────────────────
    var guideType by mutableStateOf<GuideType?>(null)
        private set
    var guideCenter by mutableStateOf(Offset.Zero)
        private set
    var guideRadius by mutableStateOf(0f)
        private set
    var guideAngle by mutableStateOf(0f)
        private set

    val guide: GuideGeometry?
        get() = guideType?.let { GuideGeometry(it, guideCenter, guideRadius, guideAngle) }

    fun applyGuide(type: GuideType?) {
        if (type == null) {
            guideType = null
            return
        }
        val keepPlacement = guideType != null && guideRadius > 1f
        guideType = type
        if (!keepPlacement) {
            guideCenter = Offset(width / 2f, height / 2f)
            guideRadius = when (type) {
                GuideType.RULER -> min(width, height) * 0.42f
                else -> min(width, height) * 0.32f
            }
            guideAngle = 0f
        }
    }

    fun moveGuide(dx: Float, dy: Float) {
        if (guideType == null) return
        guideCenter = Offset(
            (guideCenter.x + dx).coerceIn(0f, width.toFloat()),
            (guideCenter.y + dy).coerceIn(0f, height.toFloat())
        )
    }

    fun rotateGuide(angle: Float) {
        if (guideType == null) return
        guideAngle = angle
    }

    fun resizeGuide(radius: Float) {
        if (guideType == null) return
        val limit = hypot(width.toFloat(), height.toFloat())
        guideRadius = radius.coerceIn(16f, limit)
    }

    private fun constrain(x: Float, y: Float): Offset {
        val current = guide ?: return Offset(x, y)
        return snapToGuide(current, Offset(x, y))
    }

    // ── Lasso selection ─────────────────────────────────────────
    class Selection(
        val bitmap: Bitmap,
        val layerId: String,
        var position: Offset
    )

    var selection by mutableStateOf<Selection?>(null)
        private set
    val lassoPath = mutableStateListOf<Offset>()

    fun addLassoPoint(x: Float, y: Float) {
        lassoPath.add(Offset(x, y))
        revision++
    }

    fun clearLassoPath() {
        if (lassoPath.isNotEmpty()) {
            lassoPath.clear()
            revision++
        }
    }

    fun selectionHitTest(point: Offset): Boolean {
        val selected = selection ?: return false
        return point.x >= selected.position.x &&
            point.x <= selected.position.x + selected.bitmap.width &&
            point.y >= selected.position.y &&
            point.y <= selected.position.y + selected.bitmap.height
    }

    fun moveSelection(dx: Float, dy: Float) {
        val selected = selection ?: return
        selected.position = Offset(selected.position.x + dx, selected.position.y + dy)
        revision++
    }

    /** Lifts the pixels inside the drawn path into a floating selection. */
    fun captureLasso() {
        if (lassoPath.size < 3) {
            clearLassoPath()
            return
        }
        val layer = activeLayer
        if (layer == null || layer.locked) {
            clearLassoPath()
            return
        }
        val points = lassoPath.toList()
        clearLassoPath()

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        points.forEach { point ->
            minX = minOf(minX, point.x)
            minY = minOf(minY, point.y)
            maxX = maxOf(maxX, point.x)
            maxY = maxOf(maxY, point.y)
        }
        val left = floor(minX).toInt().coerceIn(0, width - 1)
        val top = floor(minY).toInt().coerceIn(0, height - 1)
        val right = ceil(maxX).toInt().coerceIn(left + 1, width)
        val bottom = ceil(maxY).toInt().coerceIn(top + 1, height)
        val w = right - left
        val h = bottom - top
        if (w < 2 || h < 2) return

        val clipPath = Path().apply {
            moveTo(points[0].x - left, points[0].y - top)
            for (index in 1 until points.size) {
                lineTo(points[index].x - left, points[index].y - top)
            }
            close()
        }

        val extracted = BitmapTools.blank(w, h, null)
        val extractCanvas = Canvas(extracted)
        extractCanvas.clipPath(clipPath)
        extractCanvas.drawBitmap(layer.bitmap, -left.toFloat(), -top.toFloat(), null)

        val snapshot = BitmapTools.copyOf(layer.bitmap)
        Canvas(layer.bitmap).apply {
            clipPath(clipPath)
            drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        }
        pushUndo(PixelUndo(layer.id, snapshot))
        selection = Selection(extracted, layer.id, Offset(left.toFloat(), top.toFloat()))
        notify(stringsFor(store.lang).lassoHint)
        revision++
        scheduleSave()
    }

    /** Drops the floating selection back onto its layer. */
    fun commitSelection() {
        val selected = selection ?: return
        selection = null
        val layer = layers.firstOrNull { it.id == selected.layerId }
        if (layer != null && !layer.bitmap.isRecycled) {
            Canvas(layer.bitmap).drawBitmap(
                selected.bitmap,
                selected.position.x,
                selected.position.y,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            revision++
            scheduleSave()
        }
        selected.bitmap.recycle()
    }

    val previewBitmap: Bitmap?
        get() = if (isDrawingNow && !strokeIsEraser) strokeBitmap else null
    val previewAlpha: Float get() = strokeOpacity

    fun consumeToast() {
        toast = null
    }

    private fun notify(text: String) {
        toast = text
    }

    // ── Tools & brush ───────────────────────────────────────────

    fun selectTool(type: ToolType) {
        if (selection != null) commitSelection()
        if (type == ToolType.FILL || type == ToolType.STICKER || type == ToolType.EYEDROPPER) {
            tool = type
            activePresetId = null
            return
        }
        if (tool != type) savedToolParams[tool] = brush
        tool = type
        activePresetId = null
        brush = (savedToolParams[type] ?: defaultBrush(type)).copy(tool = type)
    }

    fun selectPreset(preset: BrushPreset) {
        if (tool != preset.base) savedToolParams[tool] = brush
        tool = preset.base
        brush = preset.params.copy(tool = preset.base)
        activePresetId = preset.id
    }

    private fun mutateBrush(transform: (BrushParams) -> BrushParams) {
        brush = transform(brush)
        savedToolParams[tool] = brush
        savedToolParams[brush.tool] = brush
    }

    fun setBrushSize(value: Float) = mutateBrush { it.copy(size = value.coerceIn(1f, 300f)) }
    fun setBrushOpacity(value: Float) = mutateBrush { it.copy(opacity = value.coerceIn(0.02f, 1f)) }
    fun setBrushHardness(value: Float) = mutateBrush { it.copy(hardness = value.coerceIn(0.02f, 1f)) }
    fun setBrushSpacing(value: Float) = mutateBrush { it.copy(spacing = value.coerceIn(0.02f, 1f)) }
    fun setBrushJitter(value: Float) = mutateBrush { it.copy(jitter = value.coerceIn(0f, 1f)) }
    fun setBrushGrain(value: Float) = mutateBrush { it.copy(grain = value.coerceIn(0f, 1f)) }
    fun setBrushGlow(value: Float) = mutateBrush { it.copy(glow = value.coerceIn(0f, 1f)) }

    fun changeColor(value: Color) {
        color = value
    }

    fun addRecentColor(value: Color) {
        recentColors.remove(value)
        recentColors.add(0, value)
        while (recentColors.size > 10) recentColors.removeAt(recentColors.lastIndex)
    }

    fun changeStickerSize(value: Float) {
        stickerSize = value.coerceIn(16f, 600f)
    }

    // ── Drawing ─────────────────────────────────────────────────

    fun beginStroke(x: Float, y: Float, pressure: Float) {
        if (isDrawingNow) return
        val layer = activeLayer ?: return
        when (tool) {
            ToolType.FILL -> {
                floodFill(layer, x.toInt(), y.toInt())
                return
            }
            ToolType.STICKER -> {
                stampSticker(layer, x, y)
                return
            }
            else -> Unit
        }
        addRecentColor(color)
        val startPoint = constrain(x, y)
        isDrawingNow = true
        pendingLayerId = layer.id
        pendingUndo = BitmapTools.copyOf(layer.bitmap)
        strokeIsEraser = brush.tool == ToolType.ERASER
        strokeOpacity = brush.opacity
        strokeEngine = BrushStroke(brush, color.toArgb())
        if (strokeIsEraser) {
            strokeTarget = Canvas(layer.bitmap)
        } else {
            val buffer = ensureBuffer()
            buffer.eraseColor(android.graphics.Color.TRANSPARENT)
            strokeTarget = Canvas(buffer)
        }
        lastX = startPoint.x
        lastY = startPoint.y
        smoothX = startPoint.x
        smoothY = startPoint.y
        carry = 0f
        strokeEngine?.dab(strokeTarget!!, startPoint.x, startPoint.y, pressure)
        revision++
    }

    fun moveStroke(x: Float, y: Float, pressure: Float) {
        if (!isDrawingNow) return
        val point = constrain(x, y)
        val factor = 1f - smoothing.coerceIn(0f, 0.9f) * 0.85f
        smoothX += (point.x - smoothX) * factor
        smoothY += (point.y - smoothY) * factor
        strokeAlong(smoothX, smoothY, pressure)
        revision++
    }

    fun endStroke() {
        if (!isDrawingNow) return
        isDrawingNow = false
        val layer = layers.firstOrNull { it.id == pendingLayerId }
        val snapshot = pendingUndo
        if (layer != null && snapshot != null && !layer.bitmap.isRecycled) {
            if (!strokeIsEraser) {
                val buffer = strokeBitmap
                if (buffer != null && !buffer.isRecycled) {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = (strokeOpacity * 255f).roundToInt().coerceIn(0, 255)
                    }
                    val target = if (layer.alphaLock) maskedByAlpha(buffer, layer.bitmap) else buffer
                    Canvas(layer.bitmap).drawBitmap(target, 0f, 0f, paint)
                    if (target !== buffer) target.recycle()
                    buffer.eraseColor(android.graphics.Color.TRANSPARENT)
                }
            }
            pushUndo(PixelUndo(layer.id, snapshot))
        } else {
            snapshot?.recycle()
        }
        pendingUndo = null
        pendingLayerId = null
        strokeEngine = null
        strokeTarget = null
        revision++
        scheduleSave()
    }

    /** Aborts the current stroke (e.g. the second finger started a pinch-zoom). */
    fun cancelStroke() {
        if (!isDrawingNow) return
        isDrawingNow = false
        val layer = layers.firstOrNull { it.id == pendingLayerId }
        val snapshot = pendingUndo
        if (layer != null && snapshot != null && !layer.bitmap.isRecycled) {
            if (strokeIsEraser) restore(layer.bitmap, snapshot)
            snapshot.recycle()
        } else {
            snapshot?.recycle()
        }
        strokeBitmap?.eraseColor(android.graphics.Color.TRANSPARENT)
        pendingUndo = null
        pendingLayerId = null
        strokeEngine = null
        strokeTarget = null
        revision++
    }

    /** Keeps only the pixels that already exist in [mask] (alpha lock). */
    private fun maskedByAlpha(buffer: Bitmap, mask: Bitmap): Bitmap {
        val masked = buffer.copy(Bitmap.Config.ARGB_8888, true) ?: return buffer
        Canvas(masked).drawBitmap(
            mask,
            0f,
            0f,
            Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        )
        return masked
    }

    private fun ensureBuffer(): Bitmap {
        val current = strokeBitmap
        if (current != null && !current.isRecycled && current.width == width && current.height == height) {
            return current
        }
        current?.recycle()
        val fresh = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        strokeBitmap = fresh
        return fresh
    }

    private fun strokeAlong(targetX: Float, targetY: Float, pressure: Float) {
        val engine = strokeEngine ?: return
        val canvas = strokeTarget ?: return
        val dx = targetX - lastX
        val dy = targetY - lastY
        val distance = hypot(dx, dy)
        if (distance < 0.01f) return
        val step = (brush.size * brush.spacing).coerceAtLeast(0.8f)
        val ux = dx / distance
        val uy = dy / distance
        var travelled = 0f
        var needed = step - carry
        var placed = false
        while (travelled + needed <= distance) {
            travelled += needed
            engine.dab(canvas, lastX + ux * travelled, lastY + uy * travelled, pressure)
            placed = true
            needed = step
        }
        carry = if (placed) distance - travelled else carry + distance
        lastX = targetX
        lastY = targetY
    }

    // ── History ─────────────────────────────────────────────────

    private data class PixelUndo(val layerId: String, val bitmap: Bitmap)

    private fun maxUndoSteps(): Int {
        val bytes = width.toLong() * height.toLong() * 4L
        return (48L * 1024L * 1024L / bytes.coerceAtLeast(1L)).toInt().coerceIn(2, 8)
    }

    private fun pushUndo(entry: PixelUndo) {
        while (redoStack.isNotEmpty()) redoStack.removeLast().bitmap.recycle()
        undoStack.addLast(entry)
        while (undoStack.size > maxUndoSteps()) undoStack.removeFirst().bitmap.recycle()
        updateHistoryFlags()
    }

    private fun trimRedo() {
        while (redoStack.size > maxUndoSteps()) redoStack.removeFirst().bitmap.recycle()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val entry = undoStack.removeLast()
        val layer = layers.firstOrNull { it.id == entry.layerId }
        if (layer == null) {
            entry.bitmap.recycle()
            updateHistoryFlags()
            return
        }
        redoStack.addLast(PixelUndo(layer.id, BitmapTools.copyOf(layer.bitmap)))
        restore(layer.bitmap, entry.bitmap)
        entry.bitmap.recycle()
        trimRedo()
        updateHistoryFlags()
        revision++
        scheduleSave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val entry = redoStack.removeLast()
        val layer = layers.firstOrNull { it.id == entry.layerId }
        if (layer == null) {
            entry.bitmap.recycle()
            updateHistoryFlags()
            return
        }
        undoStack.addLast(PixelUndo(layer.id, BitmapTools.copyOf(layer.bitmap)))
        restore(layer.bitmap, entry.bitmap)
        entry.bitmap.recycle()
        while (undoStack.size > maxUndoSteps()) undoStack.removeFirst().bitmap.recycle()
        updateHistoryFlags()
        revision++
        scheduleSave()
    }

    private fun restore(destination: Bitmap, source: Bitmap) {
        val canvas = Canvas(destination)
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        canvas.drawBitmap(source, 0f, 0f, null)
    }

    private fun updateHistoryFlags() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    private fun clearHistory() {
        while (undoStack.isNotEmpty()) undoStack.removeLast().bitmap.recycle()
        while (redoStack.isNotEmpty()) redoStack.removeLast().bitmap.recycle()
        updateHistoryFlags()
    }

    // ── Layers ──────────────────────────────────────────────────

    fun selectLayer(index: Int) {
        if (index in layers.indices) activeIndex = index
    }

    fun addLayer() {
        val bmp = BitmapTools.blank(width, height, null)
        val index = (activeIndex + 1).coerceIn(1, layers.size)
        val layer = Layer(
            id = newId("l"),
            name = stringsFor(store.lang).layerN(layers.size),
            bitmap = bmp,
            visible = true,
            opacity = 1f,
            locked = false
        )
        layers.add(index, layer)
        activeIndex = index
        clearHistory()
        revision++
        scheduleSave()
    }

    fun duplicateLayer() {
        val source = activeLayer ?: return
        val copy = Layer(
            id = newId("l"),
            name = source.name + " " + stringsFor(store.lang).copySuffix,
            bitmap = BitmapTools.copyOf(source.bitmap),
            visible = source.visible,
            opacity = source.opacity,
            locked = false,
            blend = source.blend,
            clipToBelow = source.clipToBelow,
            alphaLock = source.alphaLock
        )
        val index = (activeIndex + 1).coerceIn(1, layers.size)
        layers.add(index, copy)
        activeIndex = index
        clearHistory()
        revision++
        scheduleSave()
    }

    fun deleteActiveLayer(): Boolean {
        val layer = activeLayer ?: return false
        val s = stringsFor(store.lang)
        if (layer.locked) {
            notify(s.deleteBaseBlocked)
            return false
        }
        if (layers.size <= 1) {
            notify(s.deleteBaseBlocked)
            return false
        }
        layers.removeAt(activeIndex)
        activeIndex = (activeIndex - 1).coerceIn(0, layers.lastIndex)
        clearHistory()
        revision++
        scheduleSave()
        return true
    }

    fun toggleVisibility(index: Int) {
        val layer = layers.getOrNull(index) ?: return
        layer.visible = !layer.visible
        revision++
        scheduleSave()
    }

    fun setLayerOpacity(index: Int, value: Float) {
        val layer = layers.getOrNull(index) ?: return
        layer.opacity = value.coerceIn(0f, 1f)
        revision++
        scheduleSave()
    }

    fun setLayerBlend(index: Int, blend: LayerBlend) {
        val layer = layers.getOrNull(index) ?: return
        layer.blend = blend
        revision++
        scheduleSave()
    }

    fun toggleClipToBelow(index: Int) {
        val layer = layers.getOrNull(index) ?: return
        if (index == 0) {
            notify(stringsFor(store.lang).firstLayerHint)
            return
        }
        layer.clipToBelow = !layer.clipToBelow
        revision++
        scheduleSave()
    }

    fun toggleAlphaLock(index: Int) {
        val layer = layers.getOrNull(index) ?: return
        layer.alphaLock = !layer.alphaLock
        revision++
        scheduleSave()
    }

    fun importLayer(uri: Uri) {
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                projectStore.importLayerBitmap(uri, context.contentResolver, width, height)
            }
            if (bitmap == null) {
                notify(stringsFor(store.lang).imagePickFailed)
                return@launch
            }
            val layer = Layer(
                id = newId("l"),
                name = stringsFor(store.lang).importLayer,
                bitmap = bitmap,
                visible = true,
                opacity = 1f,
                locked = false
            )
            val index = (activeIndex + 1).coerceIn(1, layers.size)
            layers.add(index, layer)
            activeIndex = index
            clearHistory()
            revision++
            scheduleSave()
        }
    }

    fun addTextLayer(text: String, textSize: Float) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val bitmap = BitmapTools.blank(width, height, null)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = this@EditorState.color.toArgb()
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val lines = trimmed.split('\n')
        val widest = lines.maxOf { paint.measureText(it) }.coerceAtLeast(1f)
        val limit = width * 0.9f
        if (widest > limit) {
            paint.textSize = textSize * limit / widest
        }
        val metrics = paint.fontMetrics
        val lineHeight = (metrics.descent - metrics.ascent) * 1.12f
        var baseline = height / 2f - lineHeight * lines.size / 2f - metrics.ascent
        lines.forEach { line ->
            canvas.drawText(line, width / 2f, baseline, paint)
            baseline += lineHeight
        }
        val layer = Layer(
            id = newId("l"),
            name = stringsFor(store.lang).layerTextName,
            bitmap = bitmap,
            visible = true,
            opacity = 1f,
            locked = false
        )
        val index = (activeIndex + 1).coerceIn(1, layers.size)
        layers.add(index, layer)
        activeIndex = index
        clearHistory()
        revision++
        scheduleSave()
    }

    /** Colour of the visible stack at an image-space point, or null for emptiness. */
    fun pickColorAt(x: Float, y: Float): Boolean {
        val px = x.toInt().coerceIn(0, width - 1)
        val py = y.toInt().coerceIn(0, height - 1)
        var alpha = 0f
        var red = 0f
        var green = 0f
        var blue = 0f
        layers.forEach { layer ->
            if (!layer.visible || layer.opacity <= 0f) return@forEach
            val pixel = layer.bitmap.getPixel(px, py)
            val sourceAlpha = ((pixel ushr 24) and 0xFF) / 255f * layer.opacity
            if (sourceAlpha <= 0f) return@forEach
            val sourceRed = ((pixel shr 16) and 0xFF) / 255f
            val sourceGreen = ((pixel shr 8) and 0xFF) / 255f
            val sourceBlue = (pixel and 0xFF) / 255f
            val outAlpha = sourceAlpha + alpha * (1f - sourceAlpha)
            if (outAlpha <= 0f) return@forEach
            red = (sourceRed * sourceAlpha + red * alpha * (1f - sourceAlpha)) / outAlpha
            green = (sourceGreen * sourceAlpha + green * alpha * (1f - sourceAlpha)) / outAlpha
            blue = (sourceBlue * sourceAlpha + blue * alpha * (1f - sourceAlpha)) / outAlpha
            alpha = outAlpha
        }
        if (alpha < 0.02f) return false
        val picked = Color(red, green, blue, alpha)
        changeColor(picked)
        addRecentColor(picked)
        notify(stringsFor(store.lang).colorPicked)
        return true
    }

    fun clearActiveLayer() {
        val layer = activeLayer ?: return
        val snapshot = BitmapTools.copyOf(layer.bitmap)
        layer.bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
        pushUndo(PixelUndo(layer.id, snapshot))
        revision++
        scheduleSave()
    }

    fun renameLayer(index: Int, newName: String) {
        val layer = layers.getOrNull(index) ?: return
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        layer.name = trimmed
        revision++
        scheduleSave()
    }

    fun resizeCanvas(newWidth: Int, newHeight: Int): Boolean {
        val s = stringsFor(store.lang)
        val nw = newWidth.coerceIn(64, MAX_CANVAS_SIDE)
        val nh = newHeight.coerceIn(64, MAX_CANVAS_SIDE)
        if (nw.toLong() * nh.toLong() > MAX_CANVAS_PIXELS) {
            notify(s.sizeRange)
            return false
        }
        if (nw == width && nh == height) return true
        clearHistory()
        for (layer in layers) {
            val fresh = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888)
            if (!layer.bitmap.isRecycled) {
                Canvas(fresh).drawBitmap(
                    layer.bitmap, 0f, 0f,
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                )
            }
            layer.bitmap = fresh
        }
        strokeBitmap?.recycle()
        strokeBitmap = null
        width = nw
        height = nh
        revision++
        scheduleSave()
        return true
    }

    fun floodFill(layer: Layer, px: Int, py: Int) {
        if (px !in 0 until width || py !in 0 until height) return
        addRecentColor(color)
        val snapshot = BitmapTools.copyOf(layer.bitmap)
        val w = width
        val h = height
        val pixels = IntArray(w * h)
        layer.bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val target = pixels[py * w + px]
        val fillColor = color.toArgb()
        if (target == fillColor) {
            snapshot.recycle()
            return
        }
        val tolerance = 24

        fun matches(c: Int): Boolean {
            if (c == target) return true
            val da = abs(((c ushr 24) and 0xFF) - ((target ushr 24) and 0xFF))
            val dr = abs(((c shr 16) and 0xFF) - ((target shr 16) and 0xFF))
            val dg = abs(((c shr 8) and 0xFF) - ((target shr 8) and 0xFF))
            val db = abs((c and 0xFF) - (target and 0xFF))
            return da + dr + dg + db <= tolerance
        }

        if (!matches(target)) {
            snapshot.recycle()
            return
        }

        val visited = BooleanArray(w * h)
        val stack = IntArray(w * h)
        var sp = 0
        val start = py * w + px
        visited[start] = true
        stack[sp++] = start
        while (sp > 0) {
            val index = stack[--sp]
            pixels[index] = fillColor
            val x = index % w
            val y = index / w
            if (x > 0 && !visited[index - 1] && matches(pixels[index - 1])) {
                visited[index - 1] = true
                stack[sp++] = index - 1
            }
            if (x < w - 1 && !visited[index + 1] && matches(pixels[index + 1])) {
                visited[index + 1] = true
                stack[sp++] = index + 1
            }
            if (y > 0 && !visited[index - w] && matches(pixels[index - w])) {
                visited[index - w] = true
                stack[sp++] = index - w
            }
            if (y < h - 1 && !visited[index + w] && matches(pixels[index + w])) {
                visited[index + w] = true
                stack[sp++] = index + w
            }
        }
        layer.bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        pushUndo(PixelUndo(layer.id, snapshot))
        revision++
        scheduleSave()
    }

    // ── Stickers ────────────────────────────────────────────────

    fun selectEmoji(emoji: String) {
        selectedEmoji = emoji
        selectedStickerFile = null
        selectedStickerImage?.recycle()
        selectedStickerImage = null
        tool = ToolType.STICKER
        activePresetId = null
    }

    fun selectStickerFile(file: File) {
        val bitmap = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return
        selectedStickerImage?.recycle()
        selectedStickerImage = bitmap
        selectedStickerFile = file
        selectedEmoji = null
        tool = ToolType.STICKER
        activePresetId = null
    }

    fun clearStickerSelection() {
        selectedEmoji = null
        selectedStickerFile = null
        selectedStickerImage?.recycle()
        selectedStickerImage = null
    }

    fun customStickers(): List<File> = stickerStore.list()

    fun importSticker(uri: Uri) {
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                stickerStore.import(uri, context.contentResolver)
            }
            if (file != null) {
                stickersVersion++
                selectStickerFile(file)
                notify(stringsFor(store.lang).stickerAdded)
            } else {
                notify(stringsFor(store.lang).imagePickFailed)
            }
        }
    }

    fun deleteCustomSticker(file: File) {
        stickerStore.delete(file)
        if (selectedStickerFile == file) clearStickerSelection()
        stickersVersion++
    }

    private fun stampSticker(layer: Layer, x: Float, y: Float) {
        val image = selectedStickerImage
        val emoji = selectedEmoji
        if (image == null && emoji == null) {
            notify(stringsFor(store.lang).noSticker)
            return
        }
        val snapshot = BitmapTools.copyOf(layer.bitmap)
        val canvas = Canvas(layer.bitmap)
        val size = stickerSize.coerceAtLeast(8f)
        if (image != null && !image.isRecycled) {
            val ratio = image.width.toFloat() / image.height.coerceAtLeast(1)
            val drawHeight = size
            val drawWidth = size * ratio
            canvas.drawBitmap(
                image, null,
                RectF(x - drawWidth / 2f, y - drawHeight / 2f, x + drawWidth / 2f, y + drawHeight / 2f),
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            )
        } else if (emoji != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                textAlign = Paint.Align.CENTER
                color = android.graphics.Color.WHITE
            }
            canvas.drawText(emoji, x, y + size * 0.35f, paint)
        }
        pushUndo(PixelUndo(layer.id, snapshot))
        revision++
        scheduleSave()
    }

    // ── Persistence ─────────────────────────────────────────────

    fun scheduleSave() {
        if (!store.settings.autosave) return
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(700)
            runSave(null)
        }
    }

    fun flush(onDone: (() -> Unit)? = null) {
        if (selection != null) commitSelection()
        saveJob?.cancel()
        scope.launch { runSave(onDone) }
    }

    private suspend fun runSave(onDone: (() -> Unit)?) {
        saving = true
        try {
            withContext(Dispatchers.IO + NonCancellable) {
                saveMutex.withLock { persistBlocking() }
            }
            savedAt = System.currentTimeMillis()
        } catch (_: Throwable) {
            // Keep the editor usable even if a write fails (e.g. no space).
        } finally {
            saving = false
            onDone?.invoke()
        }
    }

    private fun persistBlocking() {
        val meta = ProjectMeta(
            id = id,
            name = name.ifBlank { stringsFor(store.lang).untitled },
            width = width,
            height = height,
            created = createdAt,
            updated = System.currentTimeMillis(),
            layers = layers.map { LayerMeta(it.id, it.name, "", it.visible, it.opacity, it.locked) },
            activeIndex = activeIndex
        )
        val thumb = BitmapTools.thumbnail(layers, width, height)
        try {
            projectStore.save(meta, layers, thumb)
        } finally {
            thumb.recycle()
        }
    }
}
