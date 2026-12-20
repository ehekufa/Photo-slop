package com.photoslop.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.photoslop.app.model.Layer
import com.photoslop.app.model.LayerBlend
import kotlin.math.max
import kotlin.math.roundToInt

object BitmapTools {

    fun compose(
        layers: List<Layer>,
        width: Int,
        height: Int,
        scale: Float = 1f,
        background: Color? = null
    ): Bitmap {
        val w = max(1, (width * scale).roundToInt())
        val h = max(1, (height * scale).roundToInt())
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (background != null) {
            canvas.drawColor(background.toArgb())
        }
        val dst = Rect(0, 0, w, h)
        layers.forEachIndexed { index, layer ->
            if (!layer.visible || layer.opacity <= 0f) return@forEachIndexed
            val alpha = (layer.opacity * 255f).roundToInt().coerceIn(0, 255)
            val mode = blendMode(layer.blend)
            val plain = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

            if (layer.clipToBelow && index > 0) {
                val mask = layers[index - 1]
                if (!mask.visible || mask.opacity <= 0f) return@forEachIndexed
                val layerPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                    this.alpha = alpha
                    if (mode != null) xfermode = PorterDuffXfermode(mode)
                }
                val save = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), layerPaint)
                canvas.drawBitmap(layer.bitmap, null, dst, plain)
                val maskPaint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                }
                canvas.drawBitmap(mask.bitmap, null, dst, maskPaint)
                canvas.restoreToCount(save)
            } else {
                plain.alpha = alpha
                if (mode != null) plain.xfermode = PorterDuffXfermode(mode)
                canvas.drawBitmap(layer.bitmap, null, dst, plain)
            }
        }
        return out
    }

    fun thumbnail(layers: List<Layer>, width: Int, height: Int, maxSide: Int = 420): Bitmap {
        val scale = maxSide.toFloat() / max(width, height).toFloat()
        return compose(layers, width, height, scale.coerceAtMost(1f), null)
    }

    fun copyOf(src: Bitmap): Bitmap = src.copy(Bitmap.Config.ARGB_8888, false)

    /** Android counterparts of [LayerBlend]; null means plain source-over. */
    fun blendMode(blend: LayerBlend): PorterDuff.Mode? = when (blend) {
        LayerBlend.NORMAL -> null
        LayerBlend.MULTIPLY -> PorterDuff.Mode.MULTIPLY
        LayerBlend.SCREEN -> PorterDuff.Mode.SCREEN
        LayerBlend.ADD -> PorterDuff.Mode.ADD
        LayerBlend.OVERLAY -> PorterDuff.Mode.OVERLAY
    }

    fun blank(width: Int, height: Int, fill: Color?): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (fill != null) Canvas(bmp).drawColor(fill.toArgb())
        return bmp
    }
}
