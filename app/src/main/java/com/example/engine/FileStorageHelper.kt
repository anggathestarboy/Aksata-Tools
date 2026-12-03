package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.PickedFile
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.util.Locale

object FileStorageHelper {

    private const val OUTPUT_DIR_NAME = "aksata_outputs"

    fun getOutputDirectory(context: Context): File {
        val dir = File(context.filesDir, OUTPUT_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun createOutputFile(context: Context, baseName: String, extension: String): File {
        val sanitized = baseName
            .substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(48)
            .ifBlank { "aksata_file" }
        val ext = extension.trimStart('.').lowercase(Locale.ROOT)
        val dir = getOutputDirectory(context)
        var candidate = File(dir, "$sanitized.$ext")
        var index = 1
        while (candidate.exists()) {
            candidate = File(dir, "${sanitized}_$index.$ext")
            index++
        }
        return candidate
    }

    fun inspectUri(context: Context, uri: Uri): PickedFile {
        val resolver = context.contentResolver
        var name = "file_${System.currentTimeMillis()}"
        var size = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.let { if (it.isNotBlank()) name = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }

        if (size <= 0L) {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length > 0) size = afd.length
            }
        }

        val mime = resolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase(Locale.ROOT))
            ?: "application/octet-stream"

        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT).ifBlank {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase(Locale.ROOT) ?: ""
        }

        return PickedFile(
            uri = uri,
            displayName = name,
            sizeBytes = size,
            mimeType = mime,
            extension = ext
        )
    }

    fun copyUriToTempFile(context: Context, uri: Uri, extensionHint: String): File {
        val ext = extensionHint.trimStart('.').ifBlank { "tmp" }
        val tempFile = File(context.cacheDir, "in_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("Tidak dapat membaca file sumber")
        return tempFile
    }

    fun exportFileToUri(context: Context, sourcePath: String, destinationUri: Uri): Boolean {
        val src = File(sourcePath)
        if (!src.exists()) return false
        return try {
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                FileInputStream(src).use { input ->
                    input.copyTo(out)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getFileProviderUri(context: Context, file: File): Uri {
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, file)
    }

    fun buildShareIntent(context: Context, filePath: String, mimeType: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val uri = getFileProviderUri(context, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildOpenIntent(context: Context, filePath: String, mimeType: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val uri = getFileProviderUri(context, file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
            .coerceIn(0, units.lastIndex)
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return "${DecimalFormat("#,##0.#").format(value)} ${units[digitGroups]}"
    }

    fun formatPercentDelta(originalBytes: Long, outputBytes: Long): String {
        if (originalBytes <= 0L) return ""
        val diffPercent = ((originalBytes - outputBytes) * 100.0 / originalBytes).toInt()
        return when {
            diffPercent > 0 -> "-$diffPercent% lebih hemat"
            diffPercent < 0 -> "+${-diffPercent}% ukuran"
            else -> "Ukuran sama"
        }
    }
}
