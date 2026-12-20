package com.photoslop.app.paint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.photoslop.app.model.BrushParams
import com.photoslop.app.model.ToolType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Draws one continuous stroke. Dabs are painted through a soft alpha mask so
 * hardness, grain, jitter and glow all share the same cheap primitive.
 */
class BrushStroke(
    private val params: BrushParams,
    brushColor: Int
) {
    private val random = Random(System.nanoTime())
    private val mask: Bitmap = createMask(params.hardness)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        isAntiAlias = true
        isFilterBitmap = true
        isDither = true
        if (params.tool == ToolType.ERASER) {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        } else {
            colorFilter = PorterDuffColorFilter(brushColor, PorterDuff.Mode.SRC_IN)
        }
    }

    fun dab(canvas: Canvas, x: Float, y: Float, pressure: Float) {
        val p = params
        val pressureFactor = 0.65f + 0.35f * pressure.coerceIn(0.2f, 1f)
        val baseR = (p.size / 2f) * pressureFactor
        if (baseR < 0.15f) return

        val cx = x + (random.nextFloat() - 0.5f) * p.jitter * p.size
        val cy = y + (random.nextFloat() - 0.5f) * p.jitter * p.size

        when (p.tool) {
            ToolType.PENCIL -> {
                if (random.nextFloat() > p.grain * 0.5f) {
                    paint.alpha = 210
                    stamp(canvas, cx, cy, baseR)
                }
                paint.alpha = 85
                stamp(
                    canvas,
                    cx + (random.nextFloat() - 0.5f) * baseR * 0.9f,
                    cy + (random.nextFloat() - 0.5f) * baseR * 0.9f,
                    baseR * (0.55f + random.nextFloat() * 0.4f)
                )
            }

            ToolType.SPRAY -> {
                val puffs = 6
                repeat(puffs) {
                    val angle = random.nextFloat() * (PI * 2).toFloat()
                    val distance = sqrt(random.nextFloat()) * baseR
                    paint.alpha = (16 + random.nextFloat() * 14f).toInt()
                    stamp(
                        canvas,
                        cx + cos(angle) * distance,
                        cy + sin(angle) * distance,
                        baseR * (0.07f + random.nextFloat() * 0.2f)
                    )
                }
            }

            ToolType.GLOW -> {
                paint.alpha = 40
                stamp(canvas, cx, cy, baseR * (1.7f + p.glow))
                paint.alpha = 95
                stamp(canvas, cx, cy, baseR * 1.15f)
                paint.alpha = 230
                stamp(canvas, cx, cy, baseR * 0.5f)
            }

            ToolType.MARKER -> {
                paint.alpha = 255
                stamp(canvas, cx, cy, baseR, sx = 1.15f, sy = 0.78f, rotation = -32f)
            }

            ToolType.ERASER -> {
                paint.alpha = 255
                stamp(canvas, cx, cy, baseR)
            }

            else -> {
                if (p.grain > 0.01f) {
                    val grainAlpha = (255 * (0.55f + 0.45f * random.nextFloat())).toInt()
                    paint.alpha = grainAlpha
                } else {
                    paint.alpha = 255
                }
                stamp(canvas, cx, cy, baseR)
                if (p.glow > 0.01f) {
                    paint.alpha = (90 * p.glow).toInt().coerceIn(0, 255)
                    stamp(canvas, cx, cy, baseR * (1.3f + p.glow * 1.4f))
                }
            }
        }
    }

    private fun stamp(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        sx: Float = 1f,
        sy: Float = 1f,
        rotation: Float = 0f
    ) {
        if (r <= 0.2f) return
        canvas.save()
        canvas.translate(cx, cy)
        if (rotation != 0f) canvas.rotate(rotation)
        val rect = RectF(-r * sx, -r * sy, r * sx, r * sy)
        canvas.drawBitmap(mask, null, rect, paint)
        canvas.restore()
    }

    private fun createMask(hardness: Float): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val h = hardness.coerceIn(0.02f, 0.98f)
        val center = size / 2f
        val shader = RadialGradient(
            center, center, center,
            intArrayOf(
                0xFFFFFFFF.toInt(),
                0xFFFFFFFF.toInt(),
                0x00FFFFFF
            ),
            floatArrayOf(0f, h, 1f),
            Shader.TileMode.CLAMP
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawCircle(center, center, center, paint)
        return bmp
    }

    @Suppress("unused")
    private val eraserOverlayColor = Color.TRANSPARENT
}
