package com.photoslop.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.photoslop.app.model.AppSettings
import com.photoslop.app.model.BackgroundPattern
import com.photoslop.app.model.BrushParams
import com.photoslop.app.model.BrushPreset
import com.photoslop.app.model.Lang
import com.photoslop.app.model.ToolType
import com.photoslop.app.model.newId
import com.photoslop.app.ui.BuiltInThemes
import com.photoslop.app.ui.ThemeSpec
import org.json.JSONArray
import org.json.JSONObject

class Store(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("photoslop", Context.MODE_PRIVATE)

    var lang: Lang
        get() = runCatching { Lang.valueOf(prefs.getString("lang", "RU") ?: "RU") }.getOrDefault(Lang.RU)
        set(value) = prefs.edit().putString("lang", value.name).apply()

    var themeId: String
        get() = prefs.getString("themeId", "slop") ?: "slop"
        set(value) = prefs.edit().putString("themeId", value).apply()

    var settings: AppSettings
        get() = AppSettings(
            smoothing = prefs.getFloat("smoothing", 0.35f),
            autosave = prefs.getBoolean("autosave", true),
            checker = prefs.getBoolean("checker", true),
            tips = prefs.getBoolean("tips", true),
            sounds = prefs.getBoolean("sounds", true),
            wallpaperDim = prefs.getFloat("wallpaperDim", 0.35f),
            wallpaperBlur = prefs.getFloat("wallpaperBlur", 0f),
            wallpaperPattern = runCatching {
                BackgroundPattern.valueOf(prefs.getString("wallpaperPattern", "NONE") ?: "NONE")
            }.getOrDefault(BackgroundPattern.NONE)
        )
        set(value) {
            prefs.edit()
                .putFloat("smoothing", value.smoothing)
                .putBoolean("autosave", value.autosave)
                .putBoolean("checker", value.checker)
                .putBoolean("tips", value.tips)
                .putBoolean("sounds", value.sounds)
                .putFloat("wallpaperDim", value.wallpaperDim)
                .putFloat("wallpaperBlur", value.wallpaperBlur)
                .putString("wallpaperPattern", value.wallpaperPattern.name)
                .apply()
        }

    var customThemes: List<ThemeSpec>
        get() {
            val raw = prefs.getString("customThemes", null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) add(themeFromJson(arr.getJSONObject(i)))
                }
            }.getOrDefault(emptyList())
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { arr.put(themeToJson(it)) }
            prefs.edit().putString("customThemes", arr.toString()).apply()
        }

    var brushes: List<BrushPreset>
        get() {
            val raw = prefs.getString("brushes", null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) add(brushFromJson(arr.getJSONObject(i)))
                }
            }.getOrDefault(emptyList())
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { arr.put(brushToJson(it)) }
            prefs.edit().putString("brushes", arr.toString()).apply()
        }

    fun resolveTheme(): ThemeSpec {
        val all = BuiltInThemes + customThemes
        return all.firstOrNull { it.id == themeId } ?: BuiltInThemes[0]
    }

    fun saveTheme(spec: ThemeSpec) {
        val list = customThemes.toMutableList()
        val index = list.indexOfFirst { it.id == spec.id }
        if (index >= 0) list[index] = spec else list.add(spec)
        customThemes = list
        themeId = spec.id
    }

    fun deleteTheme(id: String) {
        customThemes = customThemes.filterNot { it.id == id }
        if (themeId == id) themeId = BuiltInThemes[0].id
    }

    fun saveBrush(preset: BrushPreset) {
        val list = brushes.toMutableList()
        val index = list.indexOfFirst { it.id == preset.id }
        if (index >= 0) list[index] = preset else list.add(preset)
        brushes = list
    }

    fun deleteBrush(id: String) {
        brushes = brushes.filterNot { it.id == id }
    }

    private fun themeToJson(t: ThemeSpec): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("nameRu", t.nameRu)
        put("nameEn", t.nameEn)
        put("dark", t.dark)
        put("bg", t.bg.toArgb())
        put("surface", t.surface.toArgb())
        put("surfaceAlt", t.surfaceAlt.toArgb())
        put("text", t.text.toArgb())
        put("muted", t.muted.toArgb())
        put("accent", t.accent.toArgb())
        put("accent2", t.accent2.toArgb())
    }

    private fun themeFromJson(o: JSONObject): ThemeSpec = ThemeSpec(
        id = o.optString("id", newId("theme")),
        nameRu = o.optString("nameRu", "Custom"),
        nameEn = o.optString("nameEn", "Custom"),
        dark = o.optBoolean("dark", true),
        bg = Color(o.optInt("bg", 0xFF0E0B16.toInt())),
        surface = Color(o.optInt("surface", 0xFF181327.toInt())),
        surfaceAlt = Color(o.optInt("surfaceAlt", 0xFF211A34.toInt())),
        text = Color(o.optInt("text", 0xFFF5F2FF.toInt())),
        muted = Color(o.optInt("muted", 0xFF9B93B8.toInt())),
        accent = Color(o.optInt("accent", 0xFFB8FF3D.toInt())),
        accent2 = Color(o.optInt("accent2", 0xFFA06BFF.toInt()))
    )

    private fun brushToJson(b: BrushPreset): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("name", b.name)
        put("base", b.base.name)
        put("size", b.params.size.toDouble())
        put("opacity", b.params.opacity.toDouble())
        put("hardness", b.params.hardness.toDouble())
        put("spacing", b.params.spacing.toDouble())
        put("jitter", b.params.jitter.toDouble())
        put("grain", b.params.grain.toDouble())
        put("glow", b.params.glow.toDouble())
    }

    private fun brushFromJson(o: JSONObject): BrushPreset {
        val base = runCatching { ToolType.valueOf(o.optString("base", "PEN")) }.getOrDefault(ToolType.PEN)
        return BrushPreset(
            id = o.optString("id", newId("brush")),
            name = o.optString("name", "Effect"),
            base = base,
            params = BrushParams(
                tool = base,
                size = o.optDouble("size", 12.0).toFloat(),
                opacity = o.optDouble("opacity", 0.9).toFloat(),
                hardness = o.optDouble("hardness", 0.8).toFloat(),
                spacing = o.optDouble("spacing", 0.15).toFloat(),
                jitter = o.optDouble("jitter", 0.0).toFloat(),
                grain = o.optDouble("grain", 0.0).toFloat(),
                glow = o.optDouble("glow", 0.0).toFloat()
            )
        )
    }
}
