package com.photoslop.app.data

import android.content.ContentResolver
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.photoslop.app.model.AppSettings
import com.photoslop.app.model.BackgroundPattern
import com.photoslop.app.model.WallpaperScreen
import com.photoslop.app.model.newId
import com.photoslop.app.ui.ThemeSpec
import org.json.JSONObject
import java.io.File

/**
 * Exports the active theme (colours + dim/blur/pattern + wallpapers) into a
 * single JSON file and reads it back, so themes can be shared between phones.
 */
object ThemeShare {

    data class Payload(
        val theme: ThemeSpec,
        val dim: Float,
        val blur: Float,
        val pattern: BackgroundPattern,
        val wallpapers: Map<WallpaperScreen, ByteArray>
    )

    fun write(
        resolver: ContentResolver,
        uri: Uri,
        theme: ThemeSpec,
        settings: AppSettings,
        wallpapers: Map<WallpaperScreen, File>
    ): Boolean {
        val bytes = runCatching { toJson(theme, settings, wallpapers).toByteArray() }
            .getOrNull() ?: return false
        if (bytes.isEmpty()) return false
        val written = runCatching {
            val opened = try {
                resolver.openOutputStream(uri, "wt") ?: resolver.openOutputStream(uri)
            } catch (_: Throwable) {
                resolver.openOutputStream(uri)
            }
            val stream = opened ?: return false
            stream.use { output ->
                output.write(bytes)
                output.flush()
            }
            true
        }.getOrDefault(false)
        if (!written) return false
        // Some providers report success but leave an empty document behind.
        val size = runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
        }.getOrDefault(-1L)
        return size != 0L
    }

    fun documentSize(resolver: ContentResolver, uri: Uri): Long = runCatching {
        resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
    }.getOrDefault(-1L)

    /** Theme JSON as text. Wallpapers are optional so the result stays shareable. */
    fun toJson(
        theme: ThemeSpec,
        settings: AppSettings,
        wallpapers: Map<WallpaperScreen, File> = emptyMap(),
        includeWallpapers: Boolean = true
    ): String = jsonFor(
        theme = theme,
        settings = settings,
        wallpapers = if (includeWallpapers) wallpapers else emptyMap()
    ).toString()

    private fun jsonFor(
        theme: ThemeSpec,
        settings: AppSettings,
        wallpapers: Map<WallpaperScreen, File>
    ): JSONObject {
        val colors = JSONObject().apply {
            put("bg", theme.bg.toLongArgb())
            put("surface", theme.surface.toLongArgb())
            put("surfaceAlt", theme.surfaceAlt.toLongArgb())
            put("text", theme.text.toLongArgb())
            put("muted", theme.muted.toLongArgb())
            put("accent", theme.accent.toLongArgb())
            put("accent2", theme.accent2.toLongArgb())
        }
        val images = JSONObject()
        wallpapers.forEach { (screen, file) ->
            if (file.exists()) {
                images.put(
                    screen.name,
                    Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                )
            }
        }
        return JSONObject().apply {
            put("app", "photoslop")
            put("version", 1)
            put("nameRu", theme.nameRu)
            put("nameEn", theme.nameEn)
            put("dark", theme.dark)
            put("colors", colors)
            put("dim", settings.wallpaperDim.toDouble())
            put("blur", settings.wallpaperBlur.toDouble())
            put("pattern", settings.wallpaperPattern.name)
            put("wallpapers", images)
        }
    }

    fun read(resolver: ContentResolver, uri: Uri): Payload? {
        val text = runCatching {
            resolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
        }.getOrNull() ?: return null
        return parse(text)
    }

    fun parse(raw: String): Payload? = runCatching {
        if (raw.isBlank()) return null
        val json = JSONObject(raw.trim())
        val colors = json.optJSONObject("colors") ?: return null
        val theme = ThemeSpec(
            id = newId("theme"),
            nameRu = json.optString("nameRu", "Тема"),
            nameEn = json.optString("nameEn", "Theme"),
            dark = json.optBoolean("dark", true),
            bg = colorFrom(colors.optLong("bg")),
            surface = colorFrom(colors.optLong("surface")),
            surfaceAlt = colorFrom(colors.optLong("surfaceAlt")),
            text = colorFrom(colors.optLong("text")),
            muted = colorFrom(colors.optLong("muted")),
            accent = colorFrom(colors.optLong("accent")),
            accent2 = colorFrom(colors.optLong("accent2"))
        )
        val wallpapers = mutableMapOf<WallpaperScreen, ByteArray>()
        val images = json.optJSONObject("wallpapers")
        if (images != null) {
            WallpaperScreen.entries.forEach { screen ->
                val encoded = images.optString(screen.name, "")
                if (encoded.isNotEmpty()) {
                    runCatching {
                        Base64.decode(encoded, Base64.DEFAULT)
                    }.getOrNull()?.let { wallpapers[screen] = it }
                }
            }
        }
        Payload(
            theme = theme,
            dim = json.optDouble("dim", 0.35).toFloat().coerceIn(0f, 0.85f),
            blur = json.optDouble("blur", 0.0).toFloat().coerceIn(0f, 24f),
            pattern = runCatching {
                BackgroundPattern.valueOf(json.optString("pattern", "NONE"))
            }.getOrDefault(BackgroundPattern.NONE),
            wallpapers = wallpapers
        )
    }.getOrNull()

    private fun Color.toLongArgb(): Long = toArgb().toLong() and 0xFFFFFFFFL

    private fun colorFrom(value: Long): Color = Color(value.toInt())
}
