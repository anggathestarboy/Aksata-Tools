package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.data.CompressionStrength
import com.example.data.PickedFile
import com.example.data.ConversionOutput
import com.example.data.ToolCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object FileCompressorEngine {

    data class ZipEntryPreview(
        val name: String,
        val compressedSize: Long,
        val uncompressedSize: Long
    )

    suspend fun createZipArchive(
        context: Context,
        files: List<PickedFile>,
        archiveName: String,
        strength: CompressionStrength
    ): ConversionOutput = withContext(Dispatchers.IO) {
        require(files.isNotEmpty()) { "Pilih minimal satu file untuk dikompres ke ZIP." }
        val totalOriginal = files.sumOf { it.sizeBytes.coerceAtLeast(1L) }
        val cleanName = archiveName.trim().ifBlank { "Aksata_Arsip" }
        val outFile = FileStorageHelper.createOutputFile(context, cleanName, "zip")
        val usedNames = mutableSetOf<String>()

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            zos.setLevel(strength.zipLevel)
            for (file in files) {
                var entryName = file.displayName.substringAfterLast('/').ifBlank { "file" }
                if (!usedNames.add(entryName)) {
                    val base = entryName.substringBeforeLast('.')
                    val ext = entryName.substringAfterLast('.', "")
                    var idx = 1
                    do {
                        entryName = if (ext.isNotEmpty()) "${base}_$idx.$ext" else "${base}_$idx"
                        idx++
                    } while (!usedNames.add(entryName))
                }
                zos.putNextEntry(ZipEntry(entryName))
                context.contentResolver.openInputStream(file.uri)?.use { input ->
                    input.copyTo(zos, bufferSize = 32 * 1024)
                }
                zos.closeEntry()
            }
        }

        val outSize = outFile.length()
        ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = "application/zip",
            originalSizeBytes = totalOriginal,
            outputSizeBytes = outSize,
            summary = "${files.size} file diarsipkan (${strength.label})",
            category = ToolCategory.COMPRESS
        )
    }

    suspend fun inspectZipEntries(context: Context, zipFile: PickedFile): List<ZipEntryPreview> =
        withContext(Dispatchers.IO) {
            val entries = mutableListOf<ZipEntryPreview>()
            context.contentResolver.openInputStream(zipFile.uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            entries.add(
                                ZipEntryPreview(
                                    name = entry.name,
                                    compressedSize = entry.compressedSize.coerceAtLeast(0L),
                                    uncompressedSize = entry.size.coerceAtLeast(0L)
                                )
                            )
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            entries
        }

    suspend fun extractZipToFolder(
        context: Context,
        zipFile: PickedFile
    ): List<ConversionOutput> = withContext(Dispatchers.IO) {
        val outputs = mutableListOf<ConversionOutput>()
        val outDir = FileStorageHelper.getOutputDirectory(context)
        context.contentResolver.openInputStream(zipFile.uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val safeName = File(entry.name).name.ifBlank { "extracted_${System.currentTimeMillis()}" }
                        val ext = safeName.substringAfterLast('.', "bin")
                        val target = FileStorageHelper.createOutputFile(context, safeName, ext)
                        // Zip-Slip path traversal guard
                        if (!target.canonicalPath.startsWith(outDir.canonicalPath)) {
                            error("Entri ZIP tidak aman: ${entry.name}")
                        }
                        FileOutputStream(target).use { fos ->
                            zis.copyTo(fos, bufferSize = 32 * 1024)
                        }
                        outputs.add(
                            ConversionOutput(
                                filePath = target.absolutePath,
                                fileName = target.name,
                                mimeType = guessMimeFromExtension(ext),
                                originalSizeBytes = zipFile.sizeBytes,
                                outputSizeBytes = target.length(),
                                summary = "Diekstrak dari ${zipFile.displayName}",
                                category = ToolCategory.COMPRESS
                            )
                        )
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        require(outputs.isNotEmpty()) { "Arsip ZIP kosong atau tidak berisi file." }
        outputs
    }

    suspend fun smartCompressSingleFile(
        context: Context,
        file: PickedFile,
        strength: CompressionStrength
    ): ConversionOutput = withContext(Dispatchers.IO) {
        val ext = file.extension.lowercase()
        when {
            ext == "pdf" -> compressPdf(context, file, strength)
            file.mimeType.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp") ->
                compressImageSameFormat(context, file, strength)
            else -> createZipArchive(context, listOf(file), "${file.displayName}_kompres", strength)
        }
    }

    private fun compressImageSameFormat(
        context: Context,
        file: PickedFile,
        strength: CompressionStrength
    ): ConversionOutput {
        val maxDim = when (strength) {
            CompressionStrength.FAST -> 1920
            CompressionStrength.BALANCED -> 1440
            CompressionStrength.MAXIMUM -> 1024
        }
        val bitmap = DocumentConverterEngine.decodeOrientedBitmap(context, file, maxDim)
        val ext = file.extension.lowercase()
        val targetExt = if (ext == "png" && strength == CompressionStrength.MAXIMUM) "jpg" else ext.ifBlank { "jpg" }
        val format = when (targetExt) {
            "png" -> Bitmap.CompressFormat.PNG
            "webp" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            else -> Bitmap.CompressFormat.JPEG
        }

        val outFile = FileStorageHelper.createOutputFile(context, "${file.displayName}_kompres", targetExt)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(format, strength.quality, fos)
        }
        bitmap.recycle()

        return ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = guessMimeFromExtension(targetExt),
            originalSizeBytes = file.sizeBytes,
            outputSizeBytes = outFile.length(),
            summary = "Gambar dikompres (${strength.label})",
            category = ToolCategory.COMPRESS
        )
    }

    private fun compressPdf(
        context: Context,
        file: PickedFile,
        strength: CompressionStrength
    ): ConversionOutput {
        val tempPdf = FileStorageHelper.copyUriToTempFile(context, file.uri, "pdf")
        try {
            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount
            require(pageCount > 0) { "PDF kosong." }

            val outFile = FileStorageHelper.createOutputFile(context, "${file.displayName}_kompres", "pdf")
            val pdfDoc = PdfDocument()

            for (i in 0 until pageCount) {
                renderer.openPage(i).use { page ->
                    val bitmap = DocumentConverterEngine.renderPdfPage(page, strength.pdfScale)
                    val jpgBytes = java.io.ByteArrayOutputStream().use { bos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, strength.quality, bos)
                        bos.toByteArray()
                    }
                    bitmap.recycle()
                    val redecoded = android.graphics.BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size)
                    val outPage = pdfDoc.startPage(PdfDocument.PageInfo.Builder(page.width, page.height, i + 1).create())
                    outPage.canvas.drawBitmap(
                        redecoded,
                        null,
                        Rect(0, 0, page.width, page.height),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                    pdfDoc.finishPage(outPage)
                    redecoded.recycle()
                }
            }

            FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
            pdfDoc.close()
            renderer.close()
            pfd.close()

            return ConversionOutput(
                filePath = outFile.absolutePath,
                fileName = outFile.name,
                mimeType = "application/pdf",
                originalSizeBytes = file.sizeBytes,
                outputSizeBytes = outFile.length(),
                summary = "$pageCount halaman PDF dikompres (${strength.label})",
                category = ToolCategory.COMPRESS
            )
        } finally {
            tempPdf.delete()
        }
    }

    fun guessMimeFromExtension(ext: String): String = when (ext.lowercase()) {
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "txt" -> "text/plain"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "zip" -> "application/zip"
        "mp4" -> "video/mp4"
        else -> "application/octet-stream"
    }
}
