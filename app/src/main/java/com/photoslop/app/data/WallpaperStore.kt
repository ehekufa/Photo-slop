package com.photoslop.app.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.photoslop.app.model.WallpaperScreen
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Keeps one wallpaper per screen inside the app's private storage.
 *
 * Picked images are copied and downscaled, so the gallery app can disown the
 * original URI without breaking the wallpaper.
 */
class WallpaperStore(context: Context) {

    private val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }

    fun file(screen: WallpaperScreen): File =
        File(dir, "bg-${screen.name.lowercase()}.jpg")

    fun has(screen: WallpaperScreen): Boolean = file(screen).exists()

    fun save(screen: WallpaperScreen, uri: Uri, resolver: ContentResolver): Boolean {
        return runCatching {
            val raw = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return false
            val scaled = downscale(raw)
            FileOutputStream(file(screen)).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, output)
            }
            if (scaled !== raw) scaled.recycle()
            raw.recycle()
            true
        }.getOrDefault(false)
    }

    fun saveBytes(screen: WallpaperScreen, bytes: ByteArray): Boolean {
        return runCatching {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
            FileOutputStream(file(screen)).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)
            }
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    fun clear(screen: WallpaperScreen) {
        val file = file(screen)
        if (file.exists()) file.delete()
    }

    private fun downscale(source: Bitmap): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= MAX_SIDE) return source
        val factor = MAX_SIDE.toFloat() / maxSide
        val width = (source.width * factor).toInt().coerceAtLeast(1)
        val height = (source.height * factor).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }

    private companion object {
        const val MAX_SIDE = 1800
    }
}
