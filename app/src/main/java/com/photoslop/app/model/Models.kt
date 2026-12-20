package com.photoslop.app.model

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

enum class Lang { RU, EN }

enum class ToolType {
    PEN, PENCIL, MARKER, ERASER, SPRAY, GLOW, FILL, STICKER, EYEDROPPER, LASSO, CUSTOM
}

/** How a layer is composited onto the layers below. */
enum class LayerBlend { NORMAL, MULTIPLY, SCREEN, ADD, OVERLAY }

/** On-canvas guides that constrain a stroke to their outline. */
enum class GuideType { RULER, CIRCLE, TRIANGLE, SQUARE }

/** Screens that can have their own wallpaper. */
enum class WallpaperScreen { MENU, GALLERY, EDITOR }

/** Built-in background patterns drawn over the wallpaper. */
enum class BackgroundPattern { NONE, HEARTS, STARS, GRID }

data class BrushParams(
    val tool: ToolType = ToolType.PEN,
    val size: Float = 10f,
    val opacity: Float = 1f,
    val hardness: Float = 0.9f,
    val spacing: Float = 0.15f,
    val jitter: Float = 0f,
    val grain: Float = 0f,
    val glow: Float = 0f
)

data class BrushPreset(
    val id: String = newId("brush"),
    val name: String,
    val base: ToolType,
    val params: BrushParams
)

data class LayerMeta(
    val id: String,
    val name: String,
    val file: String,
    val visible: Boolean,
    val opacity: Float,
    val locked: Boolean,
    val blend: LayerBlend = LayerBlend.NORMAL,
    val clipToBelow: Boolean = false,
    val alphaLock: Boolean = false
)

data class ProjectMeta(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val created: Long,
    val updated: Long,
    val layers: List<LayerMeta>,
    val activeIndex: Int
)

data class AppSettings(
    val smoothing: Float = 0.35f,
    val autosave: Boolean = true,
    val checker: Boolean = true,
    val tips: Boolean = true,
    val sounds: Boolean = true,
    val wallpaperDim: Float = 0.35f,
    val wallpaperBlur: Float = 0f,
    val wallpaperPattern: BackgroundPattern = BackgroundPattern.NONE
)

class Layer(
    val id: String,
    var name: String,
    var bitmap: Bitmap,
    visible: Boolean = true,
    opacity: Float = 1f,
    val locked: Boolean = false,
    blend: LayerBlend = LayerBlend.NORMAL,
    clipToBelow: Boolean = false,
    alphaLock: Boolean = false
) {
    var visible by mutableStateOf(visible)
    var opacity by mutableStateOf(opacity)
    var blend by mutableStateOf(blend)
    var clipToBelow by mutableStateOf(clipToBelow)
    var alphaLock by mutableStateOf(alphaLock)
}

fun newId(prefix: String): String = prefix + "-" + UUID.randomUUID().toString().take(8)

fun defaultBrush(tool: ToolType): BrushParams = when (tool) {
    ToolType.PEN -> BrushParams(ToolType.PEN, size = 10f, opacity = 1f, hardness = 0.95f, spacing = 0.12f)
    ToolType.PENCIL -> BrushParams(
        ToolType.PENCIL, size = 6f, opacity = 0.9f, hardness = 0.55f,
        spacing = 0.22f, jitter = 0.12f, grain = 0.65f
    )
    ToolType.MARKER -> BrushParams(ToolType.MARKER, size = 34f, opacity = 0.55f, hardness = 0.95f, spacing = 0.08f)
    ToolType.ERASER -> BrushParams(ToolType.ERASER, size = 44f, opacity = 1f, hardness = 0.75f, spacing = 0.1f)
    ToolType.SPRAY -> BrushParams(
        ToolType.SPRAY, size = 90f, opacity = 0.35f, hardness = 0.25f,
        spacing = 0.05f, jitter = 0.25f, grain = 0.3f
    )
    ToolType.GLOW -> BrushParams(
        ToolType.GLOW, size = 60f, opacity = 0.9f, hardness = 0.35f,
        spacing = 0.08f, glow = 0.8f
    )
    else -> BrushParams(ToolType.PEN, size = 12f, opacity = 1f, hardness = 0.85f, spacing = 0.15f)
}

fun toolNameKey(tool: ToolType): String = when (tool) {
    ToolType.EYEDROPPER -> "eyedropper"
    ToolType.LASSO -> "lasso"
    ToolType.PEN -> "pen"
    ToolType.PENCIL -> "pencil"
    ToolType.MARKER -> "marker"
    ToolType.ERASER -> "eraser"
    ToolType.SPRAY -> "spray"
    ToolType.GLOW -> "glow"
    ToolType.FILL -> "fill"
    ToolType.STICKER -> "sticker"
    ToolType.CUSTOM -> "custom"
}

const val MAX_CANVAS_SIDE = 3000
const val MAX_CANVAS_PIXELS = 6_000_000L
