package com.akabli.chargex

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class CustomAnimation(
    val id: String,
    val name: String,
    val fileName: String,
    val mimeType: String
) {
    val isVideo: Boolean get() = mimeType.startsWith("video/")
}

object CustomAnimationStore {
    private const val PREFS = "chargex"
    private const val KEY_ITEMS = "custom_animations"

    fun all(context: Context): List<CustomAnimation> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, "[]") ?: "[]"
        return try {
            val json = JSONArray(raw)
            (0 until json.length()).mapNotNull { index ->
                val item = json.optJSONObject(index) ?: return@mapNotNull null
                CustomAnimation(item.optString("id"), item.optString("name"),
                    item.optString("fileName"), item.optString("mimeType"))
                    .takeIf { it.id.isNotBlank() && file(context, it).exists() }
            }
        } catch (_: Exception) { emptyList() }
    }

    fun file(context: Context, item: CustomAnimation): File =
        File(File(context.filesDir, "animations"), item.fileName)

    fun addFromUri(context: Context, uri: Uri): CustomAnimation {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)?.lowercase() ?: "application/octet-stream"
        require(mime == "image/gif" || mime == "image/webp" || mime == "video/mp4") {
            "Choose a GIF, animated WebP, or MP4 video."
        }
        var originalName = "My animation"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0) originalName = cursor.getString(column) ?: originalName
            }
        }
        val extension = when (mime) {
            "image/gif" -> "gif"
            "image/webp" -> "webp"
            else -> "mp4"
        }
        val id = UUID.randomUUID().toString()
        val folder = File(context.filesDir, "animations").apply { mkdirs() }
        val target = File(folder, id + "." + extension)
        resolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Could not open the selected file." }.use { source ->
                target.outputStream().use { output -> source.copyTo(output) }
            }
        }
        val item = CustomAnimation(id, originalName.substringBeforeLast('.', originalName), target.name, mime)
        save(context, all(context) + item)
        return item
    }

    fun rename(context: Context, item: CustomAnimation, newName: String) {
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return
        save(context, all(context).map { if (it.id == item.id) it.copy(name = clean) else it })
    }

    fun delete(context: Context, item: CustomAnimation) {
        file(context, item).delete()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        save(context, all(context).filterNot { it.id == item.id })
        if (prefs.getString("favorite", "") == "custom:" + item.id) {
            prefs.edit().putString("favorite", "Dancing Potato").apply()
        }
    }

    fun save(context: Context, items: List<CustomAnimation>) {
        val json = JSONArray()
        items.forEach { item ->
            json.put(JSONObject().apply {
                put("id", item.id); put("name", item.name)
                put("fileName", item.fileName); put("mimeType", item.mimeType)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ITEMS, json.toString()).apply()
    }
}
