package com.parcel.installer.data

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class HistoryStore(context: Context) {
    private val file = File(context.filesDir, "install_history.json")
    private val iconsDir = File(context.filesDir, "history_icons").apply { mkdirs() }

    fun load(): List<InstallHistoryItem> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(file.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val rawIcon = obj.optString("iconPath").takeIf { it.isNotBlank() }
                    add(
                        InstallHistoryItem(
                            id = obj.getString("id"),
                            appName = obj.getString("appName"),
                            packageName = obj.getString("packageName"),
                            versionName = obj.getString("versionName"),
                            versionCode = obj.getLong("versionCode"),
                            format = runCatching { PackageFormat.valueOf(obj.getString("format")) }
                                .getOrDefault(PackageFormat.APK),
                            splitCount = obj.optInt("splitCount", 1),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                            success = obj.optBoolean("success", true),
                            statusMessage = obj.optString("statusMessage", ""),
                            iconPath = rawIcon?.takeIf { File(it).exists() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveIcon(itemId: String, icon: ImageBitmap?): String? {
        if (icon == null) return null
        return runCatching {
            if (!iconsDir.exists()) iconsDir.mkdirs()
            val outFile = File(iconsDir, "$itemId.png")
            val src = icon.asAndroidBitmap()
            val scaled = if (src.width > 128 || src.height > 128) {
                Bitmap.createScaledBitmap(src, 128, 128, true)
            } else {
                src
            }
            FileOutputStream(outFile).use { stream ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, stream)
            }
            if (scaled !== src) scaled.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun deleteIcon(iconPath: String?) {
        if (iconPath.isNullOrBlank()) return
        runCatching { File(iconPath).delete() }
    }

    fun save(items: List<InstallHistoryItem>) {
        val array = JSONArray()
        items.take(100).forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("appName", item.appName)
                .put("packageName", item.packageName)
                .put("versionName", item.versionName)
                .put("versionCode", item.versionCode)
                .put("format", item.format.name)
                .put("splitCount", item.splitCount)
                .put("sizeBytes", item.sizeBytes)
                .put("timestampMillis", item.timestampMillis)
                .put("success", item.success)
                .put("statusMessage", item.statusMessage)
                .put("iconPath", item.iconPath ?: "")
            array.put(obj)
        }
        runCatching { file.writeText(array.toString()) }
    }

    fun clear() {
        runCatching { if (file.exists()) file.delete() }
        runCatching { iconsDir.deleteRecursively() }
    }
}
