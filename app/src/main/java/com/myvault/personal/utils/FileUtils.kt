package com.myvault.personal.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ActivityResultContract for saving a document or photo to a user-selected destination
 * using Android's Storage Access Framework (Intent.ACTION_CREATE_DOCUMENT).
 * Input: Pair(suggestedFileName, mimeType)
 * Output: Destination Uri?
 */
class CreateDocumentContract : ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent {
        val (title, mimeType) = input
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (mimeType.isNotBlank()) mimeType else "*/*"
            putExtra(Intent.EXTRA_TITLE, title)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (intent == null || resultCode != Activity.RESULT_OK) null else intent.data
    }
}

/**
 * ActivityResultContract for capturing photos with full URI permissions via ClipData.
 * Ensures external camera apps receive explicit read/write access across all Android versions.
 */
class TakePictureWithUriContract : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent {
        return super.createIntent(context, input).apply {
            clipData = android.content.ClipData.newRawUri("", input)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

object FileUtils {

    private const val TAG = "MyVault_FileUtils"

    fun sanitizeFileName(fileName: String): String {
        return fileName.replace("[/\\\\:*?\"<>|]".toRegex(), "_")
            .replace("\\.\\.+".toRegex(), ".")
            .trim()
            .ifEmpty { "document_${System.currentTimeMillis()}" }
    }

    fun getFileName(context: Context, uri: Uri): String {
        var name: String? = null
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                            name = cursor.getString(nameIndex)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error querying file display name from content resolver: ${e.message}")
            }
        }
        if (name.isNullOrBlank()) {
            name = uri.lastPathSegment?.let { segment ->
                val cut = segment.lastIndexOf('/')
                if (cut != -1) segment.substring(cut + 1) else segment
            }
        }
        val resolvedName = if (!name.isNullOrBlank()) name!! else "document_${System.currentTimeMillis()}"
        return sanitizeFileName(resolvedName)
    }

    fun getFileSize(context: Context, uri: Uri): Long {
        var size: Long = -1L
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                            size = cursor.getLong(sizeIndex)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error querying file size from content resolver: ${e.message}")
            }
        }
        return size
    }

    fun getMimeType(context: Context, uri: Uri, fallbackFileName: String = ""): String {
        var mime: String? = null
        try {
            mime = context.contentResolver.getType(uri)
        } catch (e: Exception) {
            Log.w(TAG, "Error querying MIME type: ${e.message}")
        }

        if (mime.isNullOrBlank() || mime == "application/octet-stream") {
            val extension = if (fallbackFileName.isNotBlank()) {
                fallbackFileName.substringAfterLast('.', "")
            } else {
                MimeTypeMap.getFileExtensionFromUrl(uri.toString())
            }

            if (extension.isNotBlank()) {
                mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase(Locale.ROOT))
            }
        }

        return if (!mime.isNullOrBlank()) mime!! else "application/octet-stream"
    }

    fun getMimeTypeFromFileName(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "")
        return if (extension.isNotEmpty()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase(Locale.ROOT))
                ?: "application/octet-stream"
        } else {
            "application/octet-stream"
        }
    }

    fun copyUriToTempFile(context: Context, uri: Uri, destinationFile: File): Long {
        destinationFile.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { inStream ->
            java.io.BufferedInputStream(inStream, 64 * 1024).use { bufferedIn ->
                java.io.BufferedOutputStream(FileOutputStream(destinationFile), 64 * 1024).use { bufferedOut ->
                    return bufferedIn.copyTo(bufferedOut)
                }
            }
        } ?: throw IOException("Unable to open input stream for URI: $uri")
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return "%.1f %s".format(value, units[digitGroups.coerceIn(0, units.size - 1)])
    }

    fun cleanDirectory(dir: File) {
        if (dir.exists() && dir.isDirectory) {
            dir.listFiles()?.forEach { file ->
                if (file.isDirectory) cleanDirectory(file)
                file.delete()
            }
        }
    }

    /**
     * Resolves the suggested export filename for "Save to device",
     * ensuring the proper original extension is appended if missing.
     */
    fun getExportFileName(document: Document): String {
        val rawName = document.name.trim().ifEmpty { document.fileName.trim() }
        val originalExt = document.fileName.substringAfterLast('.', "").trim()
        val typeExt = document.documentType.extension.ifEmpty {
            DocumentType.detect(document.fileName, document.mimeType).extension
        }
        val bestExt = if (originalExt.isNotEmpty()) originalExt else typeExt

        if (bestExt.isEmpty()) {
            return rawName
        }

        return if (rawName.endsWith(".$bestExt", ignoreCase = true)) {
            rawName
        } else {
            val existingExt = rawName.substringAfterLast('.', "")
            if (existingExt.isNotEmpty() && existingExt.length in 2..5 && !rawName.startsWith('.')) {
                rawName
            } else {
                "$rawName.$bestExt"
            }
        }
    }

    /**
     * Resolves the exact standard MIME type for "Save to device" preserving the true format.
     */
    fun getExportMimeType(document: Document): String {
        val exportFileName = getExportFileName(document)
        val ext = exportFileName.substringAfterLast('.', "").lowercase(Locale.ROOT)

        return when (ext) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "txt" -> "text/plain"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp3" -> "audio/mpeg"
            "mp4" -> "video/mp4"
            "zip" -> "application/zip"
            else -> {
                if (document.mimeType.isNotBlank() &&
                    document.mimeType != "application/octet-stream" &&
                    document.mimeType != "*/*") {
                    document.mimeType
                } else {
                    getMimeTypeFromFileName(exportFileName)
                }
            }
        }
    }
}
