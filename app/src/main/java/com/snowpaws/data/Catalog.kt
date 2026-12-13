package com.snowpaws.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.File

data class Picture(
    val id: String,
    val name: String,
    val category: String,
    val level: Int,
    /** Asset path: an .svg, or a .png/.jpg of black outlines on white. */
    val file: String,
    val isNew: Boolean,
)

object Catalog {
    fun load(context: Context): List<Picture> {
        val json = context.assets.open("pictures/catalog.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(json).getJSONArray("pictures")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Picture(
                id = o.getString("id"),
                name = o.getString("name"),
                category = o.getString("category"),
                level = o.optInt("level", 1),
                file = o.getString("file"),
                isNew = o.optBoolean("isNew", false),
            )
        }
    }
}

/** Saves each picture's paint layer and a small preview in app storage. Nothing leaves the device. */
class ArtworkStore(context: Context) {
    private val dir = File(context.filesDir, "art").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("artwork", Context.MODE_PRIVATE)

    fun loadLayer(id: String): Bitmap? {
        val f = File(dir, "$id.png")
        return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }

    fun loadPreview(id: String): Bitmap? {
        val f = File(dir, "${id}_preview.png")
        return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }

    fun save(id: String, layer: Bitmap, preview: Bitmap) {
        File(dir, "$id.png").outputStream().use { layer.compress(Bitmap.CompressFormat.PNG, 100, it) }
        File(dir, "${id}_preview.png").outputStream().use { preview.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    fun delete(id: String) {
        File(dir, "$id.png").delete()
        File(dir, "${id}_preview.png").delete()
        prefs.edit().remove("done_$id").apply()
    }

    fun isDone(id: String) = prefs.getBoolean("done_$id", false)
    fun markDone(id: String) = prefs.edit().putBoolean("done_$id", true).apply()
}

/**
 * Pictures added from the tablet's own photos (for example coloring pages saved from the web).
 * Each is stored as a PNG in app storage and listed in mine/list.json; nothing leaves the device.
 */
class MyPictures(private val context: Context) {
    private val dir = File(context.filesDir, "mine").apply { mkdirs() }
    private val listFile = File(dir, "list.json")

    fun list(): List<Picture> {
        if (!listFile.exists()) return emptyList()
        val arr = runCatching { JSONObject(listFile.readText()).getJSONArray("pictures") }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Picture(o.getString("id"), o.getString("name"), CATEGORY, 2, File(dir, o.getString("file")).path, false)
        }.filter { File(it.file).exists() }
    }

    /** Copies the picture at [uri] into the app, scaled to fit [maxSize] on a white page. */
    fun add(uri: android.net.Uri, maxSize: Int = 1600): Picture? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // With inJustDecodeBounds the decoder returns null and only fills in the size.
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSize) sample *= 2
        val src = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val scale = minOf(1f, maxSize.toFloat() / maxOf(src.width, src.height))
        val w = (src.width * scale).toInt().coerceAtLeast(1)
        val h = (src.height * scale).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(out).apply {
            drawColor(android.graphics.Color.WHITE) // transparent PNGs become black lines on white
            drawBitmap(src, null, android.graphics.Rect(0, 0, w, h), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        }
        src.recycle()

        val existing = list()
        val id = "mine-" + System.currentTimeMillis()
        val file = "$id.png"
        File(dir, file).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        out.recycle()
        val number = (existing.mapNotNull { it.name.removePrefix("My picture ").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val pic = Picture(id, "My picture $number", CATEGORY, 2, File(dir, file).path, false)
        write(existing + pic)
        return pic
    }

    fun delete(pic: Picture) {
        File(pic.file).delete()
        write(list().filter { it.id != pic.id })
    }

    private fun write(pictures: List<Picture>) {
        val arr = org.json.JSONArray()
        pictures.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("file", File(it.file).name))
        }
        listFile.writeText(JSONObject().put("pictures", arr).toString())
    }

    companion object {
        const val CATEGORY = "mine"
        fun isMine(pic: Picture) = pic.category == CATEGORY
    }
}
