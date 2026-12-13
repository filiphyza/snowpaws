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
