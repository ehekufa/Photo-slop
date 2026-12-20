package com.photoslop.app.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.photoslop.app.model.Layer
import com.photoslop.app.model.LayerBlend
import com.photoslop.app.model.LayerMeta
import com.photoslop.app.model.ProjectMeta
import com.photoslop.app.model.newId
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

class ProjectStore(context: Context) {

    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "projects").apply { mkdirs() }

    fun dir(id: String): File = File(root, id)

    fun thumbFile(id: String): File = File(dir(id), "thumb.png")

    fun list(): List<ProjectMeta> =
        root.listFiles()
            ?.mapNotNull { readMeta(it) }
            ?.sortedByDescending { it.updated }
            ?: emptyList()

    fun readMeta(dir: File): ProjectMeta? {
        val f = File(dir, "meta.json")
        if (!f.exists()) return null
        return runCatching { parseMeta(JSONObject(f.readText())) }.getOrNull()
    }

    fun createProject(
        name: String,
        width: Int,
        height: Int,
        background: Color?,
        baseLayerName: String
    ): ProjectMeta {
        val id = newId("p")
        val d = dir(id).apply { mkdirs() }
        val base = BitmapTools.blank(width, height, background)
        FileOutputStream(File(d, "layer-0.png")).use { base.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val thumb = BitmapTools.thumbnail(
            listOf(Layer("tmp", baseLayerName, base, true, 1f, true)),
            width, height
        )
        FileOutputStream(File(d, "thumb.png")).use { thumb.compress(Bitmap.CompressFormat.PNG, 90, it) }
        thumb.recycle()
        base.recycle()

        val now = System.currentTimeMillis()
        val meta = ProjectMeta(
            id = id,
            name = name,
            width = width,
            height = height,
            created = now,
            updated = now,
            layers = listOf(
                LayerMeta(newId("l"), baseLayerName, "layer-0.png", true, 1f, true)
            ),
            activeIndex = 0
        )
        writeMeta(d, meta)
        return meta
    }

    fun loadLayers(meta: ProjectMeta): MutableList<Layer> {
        val d = dir(meta.id)
        val result = mutableListOf<Layer>()
        meta.layers.forEach { lm ->
            val file = File(d, lm.file)
            val bitmap = runCatching {
                decodeMutable(file)
            }.getOrNull() ?: BitmapTools.blank(meta.width, meta.height, null)
            result.add(
                Layer(
                    id = lm.id,
                    name = lm.name,
                    bitmap = bitmap,
                    visible = lm.visible,
                    opacity = lm.opacity,
                    locked = lm.locked,
                    blend = lm.blend,
                    clipToBelow = lm.clipToBelow,
                    alphaLock = lm.alphaLock
                )
            )
        }
        if (result.isEmpty()) {
            result.add(
                Layer(newId("l"), meta.layers.firstOrNull()?.name ?: "Background", BitmapTools.blank(meta.width, meta.height, null), true, 1f, true)
            )
        }
        return result
    }

    /**
     * BitmapFactory returns immutable bitmaps, and the paint engine draws directly
     * into layer bitmaps. Always hand the editor mutable ARGB_8888 pixels.
     */
    private fun decodeMutable(file: File): Bitmap? {
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        if (decoded.isMutable && decoded.config == Bitmap.Config.ARGB_8888) return decoded
        val mutable = decoded.copy(Bitmap.Config.ARGB_8888, true)
        if (mutable !== null && mutable !== decoded) decoded.recycle()
        return mutable
    }

    @Synchronized
    fun save(meta: ProjectMeta, layers: List<Layer>, thumb: Bitmap?) {
        val d = dir(meta.id).apply { mkdirs() }
        val layerMetas = ArrayList<LayerMeta>(layers.size)
        layers.forEachIndexed { index, layer ->
            val fileName = "layer-$index.png"
            FileOutputStream(File(d, fileName)).use { out ->
                layer.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            layerMetas.add(
                LayerMeta(
                    id = layer.id,
                    name = layer.name,
                    file = fileName,
                    visible = layer.visible,
                    opacity = layer.opacity,
                    locked = layer.locked,
                    blend = layer.blend,
                    clipToBelow = layer.clipToBelow,
                    alphaLock = layer.alphaLock
                )
            )
        }
        d.listFiles()?.forEach { f ->
            if (f.name.startsWith("layer-") && f.name.endsWith(".png")) {
                val idx = f.name.removePrefix("layer-").removeSuffix(".png").toIntOrNull()
                if (idx != null && idx >= layers.size) f.delete()
            }
        }
        if (thumb != null) {
            FileOutputStream(File(d, "thumb.png")).use {
                thumb.compress(Bitmap.CompressFormat.PNG, 90, it)
            }
        }
        writeMeta(
            d,
            meta.copy(
                layers = layerMetas,
                updated = System.currentTimeMillis()
            )
        )
    }

    fun rename(meta: ProjectMeta, name: String): ProjectMeta {
        val updated = meta.copy(name = name, updated = System.currentTimeMillis())
        writeMeta(dir(meta.id), updated)
        return updated
    }

    fun delete(id: String) {
        dir(id).deleteRecursively()
    }

    fun duplicate(meta: ProjectMeta, copyName: String): ProjectMeta? {
        val src = dir(meta.id)
        if (!src.exists()) return null
        val newId = newId("p")
        val dst = dir(newId).apply { mkdirs() }
        src.copyRecursively(dst, overwrite = true)
        val now = System.currentTimeMillis()
        val newMeta = meta.copy(
            id = newId,
            name = copyName,
            created = now,
            updated = now
        )
        writeMeta(dst, newMeta)
        return newMeta
    }

    /** Decodes a picture and fits it into the canvas, keeping transparency around it. */
    fun importLayerBitmap(
        uri: Uri,
        resolver: ContentResolver,
        width: Int,
        height: Int
    ): Bitmap? = runCatching {
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val scale = minOf(width.toFloat() / raw.width, height.toFloat() / raw.height)
        val drawWidth = raw.width * scale
        val drawHeight = raw.height * scale
        val destination = RectF(
            (width - drawWidth) / 2f,
            (height - drawHeight) / 2f,
            (width + drawWidth) / 2f,
            (height + drawHeight) / 2f
        )
        Canvas(out).drawBitmap(
            raw,
            null,
            destination,
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        )
        raw.recycle()
        out
    }.getOrNull()

    private fun writeMeta(dir: File, meta: ProjectMeta) {
        val layers = JSONArray()
        meta.layers.forEach { lm ->
            layers.put(
                JSONObject().apply {
                    put("id", lm.id)
                    put("name", lm.name)
                    put("file", lm.file)
                    put("visible", lm.visible)
                    put("opacity", lm.opacity.toDouble())
                    put("locked", lm.locked)
                    put("blend", lm.blend.name)
                    put("clipToBelow", lm.clipToBelow)
                    put("alphaLock", lm.alphaLock)
                }
            )
        }
        val json = JSONObject().apply {
            put("id", meta.id)
            put("name", meta.name)
            put("width", meta.width)
            put("height", meta.height)
            put("created", meta.created)
            put("updated", meta.updated)
            put("activeIndex", meta.activeIndex)
            put("layers", layers)
        }
        File(dir, "meta.json").writeText(json.toString())
    }

    private fun parseMeta(o: JSONObject): ProjectMeta {
        val arr = o.optJSONArray("layers") ?: JSONArray()
        val layers = ArrayList<LayerMeta>()
        for (i in 0 until arr.length()) {
            val l = arr.getJSONObject(i)
            layers.add(
                LayerMeta(
                    id = l.optString("id", newId("l")),
                    name = l.optString("name", "Layer"),
                    file = l.optString("file", "layer-$i.png"),
                    visible = l.optBoolean("visible", true),
                    opacity = l.optDouble("opacity", 1.0).toFloat(),
                    locked = l.optBoolean("locked", i == 0),
                    blend = runCatching {
                        LayerBlend.valueOf(l.optString("blend", "NORMAL"))
                    }.getOrDefault(LayerBlend.NORMAL),
                    clipToBelow = l.optBoolean("clipToBelow", false),
                    alphaLock = l.optBoolean("alphaLock", false)
                )
            )
        }
        return ProjectMeta(
            id = o.getString("id"),
            name = o.optString("name", ""),
            width = o.getInt("width"),
            height = o.getInt("height"),
            created = o.optLong("created", 0L),
            updated = o.optLong("updated", 0L),
            layers = layers,
            activeIndex = o.optInt("activeIndex", 0)
        )
    }
}

class StickerStore(context: Context) {

    private val dir = File(context.filesDir, "stickers").apply { mkdirs() }

    fun list(): List<File> =
        dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun import(uri: Uri, resolver: ContentResolver): File? {
        return runCatching {
            val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return null
            val maxSide = max(raw.width, raw.height)
            val scaled = if (maxSide > 1024) {
                val k = 1024f / maxSide
                Bitmap.createScaledBitmap(raw, (raw.width * k).toInt().coerceAtLeast(1), (raw.height * k).toInt().coerceAtLeast(1), true)
            } else raw
            val file = File(dir, "sticker-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (scaled !== raw) scaled.recycle()
            raw.recycle()
            file
        }.getOrNull()
    }

    fun delete(file: File) {
        file.delete()
    }
}

fun composeThumbOf(layers: List<Layer>, width: Int, height: Int): Bitmap {
    val thumb = Bitmap.createBitmap(
        (width * 0.4f).toInt().coerceAtLeast(1),
        (height * 0.4f).toInt().coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(thumb)
    layers.forEach {
        if (it.visible) canvas.drawBitmap(it.bitmap, null, android.graphics.Rect(0, 0, thumb.width, thumb.height), null)
    }
    return thumb
}
