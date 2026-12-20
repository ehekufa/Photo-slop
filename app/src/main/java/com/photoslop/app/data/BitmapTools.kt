package com.photoslop.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.photoslop.app.model.Layer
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
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val dst = Rect(0, 0, w, h)
        for (layer in layers) {
            if (!layer.visible || layer.opacity <= 0f) continue
            paint.alpha = (layer.opacity * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawBitmap(layer.bitmap, null, dst, paint)
        }
        return out
    }

    fun thumbnail(layers: List<Layer>, width: Int, height: Int, maxSide: Int = 420): Bitmap {
        val scale = maxSide.toFloat() / max(width, height).toFloat()
        return compose(layers, width, height, scale.coerceAtMost(1f), null)
    }

    fun copyOf(src: Bitmap): Bitmap = src.copy(Bitmap.Config.ARGB_8888, false)

    fun blank(width: Int, height: Int, fill: Color?): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (fill != null) Canvas(bmp).drawColor(fill.toArgb())
        return bmp
    }
}
