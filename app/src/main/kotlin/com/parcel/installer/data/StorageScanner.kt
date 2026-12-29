package com.parcel.installer.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class ScannedPackageFile(
    val id: String,
    val name: String,
    val uri: Uri,
    val format: PackageFormat,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val locationLabel: String
)

enum class ScanSort(val label: String) {
    NEWEST("Newest"),
    LARGEST("Largest"),
    NAME("Name")
}

object StorageScanner {

    private val SUPPORTED_EXTENSIONS = mapOf(
        ".apk" to PackageFormat.APK,
        ".apks" to PackageFormat.APKS,
        ".xapk" to PackageFormat.XAPK,
        ".apkm" to PackageFormat.APKM
    )

    fun detectSupportedFormat(fileName: String): PackageFormat? {
        val lower = fileName.lowercase(Locale.ROOT)
        return SUPPORTED_EXTENSIONS.entries.firstOrNull { lower.endsWith(it.key) }?.value
    }

    fun hasFullStorageAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    suspend fun scanDeviceStorage(
        context: Context,
        onFoundCount: (Int) -> Unit = {}
    ): List<ScannedPackageFile> = withContext(Dispatchers.IO) {
        val results = linkedMapOf<String, ScannedPackageFile>()

        // 1. Query MediaStore.Files for fast indexed discovery
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.DATA
        )
        val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? OR " +
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? OR " +
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? OR " +
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%.apk", "%.apks", "%.xapk", "%.apkm")
        val contentUri = MediaStore.Files.getContentUri("external")

        runCatching {
            context.contentResolver.query(
                contentUri,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val nameIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val modIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val dataIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: continue
                    val format = detectSupportedFormat(name) ?: continue
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0) cursor.getLong(modIdx) * 1000L else 0L
                    val path = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                    val key = path?.lowercase(Locale.ROOT) ?: "ms_$id"
                    val uri = Uri.withAppendedPath(contentUri, id.toString())
                    val location = path?.substringBeforeLast('/')
                        ?.removePrefix(Environment.getExternalStorageDirectory().absolutePath)
                        ?.trimStart('/')
                        ?.ifBlank { "Internal storage" }
                        ?: "Shared storage"

                    results[key] = ScannedPackageFile(
                        id = key,
                        name = name,
                        uri = uri,
                        format = format,
                        sizeBytes = size,
                        lastModifiedMillis = modified,
                        locationLabel = location
                    )
                    if (results.size % 5 == 0) onFoundCount(results.size)
                }
            }
        }

        // 2. Direct filesystem walk when full access is available (catches .apks/.xapk/.apkm skipped by MediaStore)
        if (hasFullStorageAccess()) {
            val root = Environment.getExternalStorageDirectory()
            val rootPrefix = root.absolutePath
            val ignoredDirs = setOf("Android/data", "Android/obb", ".thumbnails")

            walkDirectorySafely(root, rootPrefix, ignoredDirs, maxDepth = 6) { file ->
                val format = detectSupportedFormat(file.name) ?: return@walkDirectorySafely
                val key = file.absolutePath.lowercase(Locale.ROOT)
                if (!results.containsKey(key)) {
                    val relDir = file.parentFile?.absolutePath
                        ?.removePrefix(rootPrefix)
                        ?.trimStart('/')
                        ?.ifBlank { "Internal storage" }
                        ?: "Internal storage"
                    results[key] = ScannedPackageFile(
                        id = key,
                        name = file.name,
                        uri = Uri.fromFile(file),
                        format = format,
                        sizeBytes = file.length(),
                        lastModifiedMillis = file.lastModified(),
                        locationLabel = relDir
                    )
                    if (results.size % 5 == 0) onFoundCount(results.size)
                }
            }
        }

        onFoundCount(results.size)
        results.values.sortedByDescending { it.lastModifiedMillis }
    }

    suspend fun scanFolderTree(
        context: Context,
        treeUri: Uri,
        onFoundCount: (Int) -> Unit = {}
    ): List<ScannedPackageFile> = withContext(Dispatchers.IO) {
        val found = mutableListOf<ScannedPackageFile>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val queue = ArrayDeque<Pair<String, String>>()
        queue.add(rootDocId to "Selected folder")

        var visitedDirs = 0
        while (queue.isNotEmpty() && visitedDirs < 200) {
            val (docId, folderLabel) = queue.removeFirst()
            visitedDirs++

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: continue
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            queue.add(childId to "$folderLabel/$name")
                        } else {
                            val format = detectSupportedFormat(name) ?: continue
                            val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                            val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            found.add(
                                ScannedPackageFile(
                                    id = childId,
                                    name = name,
                                    uri = docUri,
                                    format = format,
                                    sizeBytes = size,
                                    lastModifiedMillis = modified,
                                    locationLabel = folderLabel
                                )
                            )
                            if (found.size % 5 == 0) onFoundCount(found.size)
                        }
                    }
                }
            }
        }
        onFoundCount(found.size)
        found.sortedByDescending { it.lastModifiedMillis }
    }

    private fun walkDirectorySafely(
        dir: File,
        rootPrefix: String,
        ignoredRelativePaths: Set<String>,
        maxDepth: Int,
        depth: Int = 0,
        onFile: (File) -> Unit
    ) {
        if (depth > maxDepth || !dir.isDirectory || !dir.canRead()) return
        val rel = dir.absolutePath.removePrefix(rootPrefix).trimStart('/')
        if (ignoredRelativePaths.any { rel.equals(it, ignoreCase = true) || rel.startsWith("$it/", ignoreCase = true) }) {
            return
        }
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                walkDirectorySafely(child, rootPrefix, ignoredRelativePaths, maxDepth, depth + 1, onFile)
            } else if (child.isFile) {
                onFile(child)
            }
        }
    }
}
