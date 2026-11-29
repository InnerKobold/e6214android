package com.evanlands.e621browser.data.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface SaveResult {
    data class Saved(val locationDescription: String, val uri: Uri?) : SaveResult
    data class SkippedExists(val locationDescription: String, val uri: Uri?) : SaveResult
}

class MediaStorageManager(private val context: Context) {

    suspend fun saveBytesToTarget(
        bytes: ByteArray,
        filename: String,
        treeUriString: String?,
        subfolderName: String? = null,
        skipIfExists: Boolean = false
    ): SaveResult = withContext(Dispatchers.IO) {
        val mime = guessMimeType(filename)
        if (!treeUriString.isNullOrBlank()) {
            val treeUri = Uri.parse(treeUriString)
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            if (rootDoc != null && rootDoc.canWrite()) {
                val targetDir = if (!subfolderName.isNullOrBlank()) {
                    rootDoc.findFile(subfolderName)?.takeIf { it.isDirectory }
                        ?: rootDoc.createDirectory(subfolderName)
                        ?: rootDoc
                } else {
                    rootDoc
                }

                val existing = targetDir.findFile(filename)
                if (skipIfExists && existing != null && existing.exists()) {
                    return@withContext SaveResult.SkippedExists(
                        locationDescription = targetDir.name ?: filename,
                        uri = existing.uri
                    )
                }
                existing?.delete()

                val created = targetDir.createFile(mime, filename)
                    ?: error("Could not create file $filename in ${targetDir.name ?: "selected folder"}")
                context.contentResolver.openOutputStream(created.uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("Unable to open output stream for $filename")

                return@withContext SaveResult.Saved(
                    locationDescription = targetDir.name ?: "Selected Folder",
                    uri = created.uri
                )
            }
        }

        // Default fallback: Public Downloads/E621Browser[/subfolder] via MediaStore
        val cleanSub = subfolderName?.trim()?.takeIf { it.isNotEmpty() }
        val relativePath = if (cleanSub != null) {
            "${Environment.DIRECTORY_DOWNLOADS}/E621Browser/$cleanSub"
        } else {
            "${Environment.DIRECTORY_DOWNLOADS}/E621Browser"
        }

        if (skipIfExists) {
            val existingUri = findMediaStoreDownload(relativePath, filename)
            if (existingUri != null) {
                return@withContext SaveResult.SkippedExists(
                    locationDescription = relativePath,
                    uri = existingUri
                )
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, filename)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore entry for $filename")

        try {
            resolver.openOutputStream(itemUri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Unable to write to Downloads/$filename")

            val doneValues = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(itemUri, doneValues, null, null)
        } catch (t: Throwable) {
            resolver.delete(itemUri, null, null)
            throw t
        }

        SaveResult.Saved(
            locationDescription = relativePath,
            uri = itemUri
        )
    }

    suspend fun saveBytesToDocumentUri(bytes: ByteArray, destinationUri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Unable to open destination file")
    }

    private fun findMediaStoreDownload(relativePath: String, filename: String): Uri? {
        val projection = arrayOf(MediaStore.Downloads._ID)
        val selection = "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(filename, "$relativePath%")
        return context.contentResolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(0)
                Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString())
            } else null
        }
    }

    private fun guessMimeType(filename: String): String {
        val ext = filename.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "webm" -> "video/webm"
            "mp4" -> "video/mp4"
            "swf" -> "application/x-shockwave-flash"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }
}
