package com.photoslop.app.ui

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.photoslop.app.AppState
import com.photoslop.app.model.BackgroundPattern
import com.photoslop.app.model.WallpaperScreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Per-screen wallpaper with a dim layer, an optional blur (Android 12+) and a
 * built-in pattern. Drawn behind the screen content; touches pass through.
 */
@Composable
fun WallpaperBackdrop(
    app: AppState,
    screen: WallpaperScreen,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val settings = app.settings
    val version = app.wallpaperVersion

    val wallpaper = remember(screen, version) {
        val file = app.wallpaperStore.file(screen)
        if (!file.exists()) {
            null
        } else {
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        }
    }
    if (wallpaper == null && settings.wallpaperPattern == BackgroundPattern.NONE) return

    Box(modifier) {
        if (wallpaper != null) {
            val blurRadius = settings.wallpaperBlur
            val blurModifier = if (blurRadius > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(blurRadius.dp)
            } else {
                Modifier
            }
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().then(blurModifier),
                contentScale = ContentScale.Crop
            )
            if (settings.wallpaperDim > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = settings.wallpaperDim))
                )
            }
        }
        if (settings.wallpaperPattern != BackgroundPattern.NONE) {
            PatternLayer(
                pattern = settings.wallpaperPattern,
                color = theme.accent,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun PatternLayer(pattern: BackgroundPattern, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val tint = color.copy(alpha = 0.16f)
        val step = 64.dp.toPx()
        when (pattern) {
            BackgroundPattern.GRID -> {
                val thin = 1.dp.toPx()
                var x = step / 2f
                while (x < size.width) {
                    drawLine(tint, Offset(x, 0f), Offset(x, size.height), thin)
                    x += step
                }
                var y = step / 2f
                while (y < size.height) {
                    drawLine(tint, Offset(0f, y), Offset(size.width, y), thin)
                    y += step
                }
            }
            BackgroundPattern.HEARTS -> {
                var row = 0
                var y = step / 2f
                while (y < size.height + step) {
                    var x = if (row % 2 == 0) step / 2f else step
                    while (x < size.width + step) {
                        drawHeart(Offset(x, y), step * 0.24f, tint)
                        x += step
                    }
                    y += step
                    row++
                }
            }
            BackgroundPattern.STARS -> {
                var row = 0
                var y = step / 2f
                while (y < size.height + step) {
                    var x = if (row % 2 == 0) step / 2f else step
                    while (x < size.width + step) {
                        drawStar(Offset(x, y), step * 0.26f, tint)
                        x += step
                    }
                    y += step
                    row++
                }
            }
            BackgroundPattern.NONE -> Unit
        }
    }
}

private fun DrawScope.drawHeart(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.42f)
        cubicTo(
            center.x - size * 1.1f, center.y - size * 0.15f,
            center.x - size * 0.5f, center.y - size * 0.85f,
            center.x, center.y - size * 0.28f
        )
        cubicTo(
            center.x + size * 0.5f, center.y - size * 0.85f,
            center.x + size * 1.1f, center.y - size * 0.15f,
            center.x, center.y + size * 0.42f
        )
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (index in 0 until 10) {
        val r = if (index % 2 == 0) radius else radius * 0.44f
        val angle = -PI / 2.0 + index * PI / 5.0
        val point = Offset(
            center.x + (cos(angle) * r).toFloat(),
            center.y + (sin(angle) * r).toFloat()
        )
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    drawPath(path, color)
}
