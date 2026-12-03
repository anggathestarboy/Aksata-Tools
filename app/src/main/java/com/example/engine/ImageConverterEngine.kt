package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.os.Build
import com.example.data.ConversionOutput
import com.example.data.ImageResizeOption
import com.example.data.ImageTargetFormat
import com.example.data.PickedFile
import com.example.data.ToolCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ImageConverterEngine {

    suspend fun convert(
        context: Context,
        files: List<PickedFile>,
        targetFormat: ImageTargetFormat,
        quality: Int,
        resizeOption: ImageResizeOption,
        whiteBackgroundForJpg: Boolean
    ): ConversionOutput = withContext(Dispatchers.IO) {
        require(files.isNotEmpty()) { "Pilih minimal satu gambar terlebih dahulu." }
        val totalOriginal = files.sumOf { it.sizeBytes.coerceAtLeast(1L) }
        val clampedQuality = quality.coerceIn(10, 100)

        if (targetFormat == ImageTargetFormat.PDF) {
            return@withContext convertImagesToPdf(context, files, resizeOption, totalOriginal)
        }

        val compressFormat = when (targetFormat) {
            ImageTargetFormat.JPG -> Bitmap.CompressFormat.JPEG
            ImageTargetFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageTargetFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
            ImageTargetFormat.PDF -> Bitmap.CompressFormat.JPEG
        }

        if (files.size == 1) {
            val file = files.first()
            val outFile = FileStorageHelper.createOutputFile(context, file.displayName, targetFormat.ext)
            val bitmap = prepareBitmap(context, file, resizeOption.maxDimension, targetFormat == ImageTargetFormat.JPG, whiteBackgroundForJpg)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(compressFormat, clampedQuality, fos)
            }
            val dims = "${bitmap.width}×${bitmap.height}"
            bitmap.recycle()

            return@withContext ConversionOutput(
                filePath = outFile.absolutePath,
                fileName = outFile.name,
                mimeType = targetFormat.mimeType,
                originalSizeBytes = totalOriginal,
                outputSizeBytes = outFile.length(),
                summary = "Konversi ke ${targetFormat.label} ($dims • Kualitas $clampedQuality%)",
                category = ToolCategory.IMAGE
            )
        }

        val zipOut = FileStorageHelper.createOutputFile(context, "Aksata_Gambar_${files.size}", "zip")
        val usedNames = mutableSetOf<String>()
        ZipOutputStream(FileOutputStream(zipOut)).use { zos ->
            for (file in files) {
                val bitmap = prepareBitmap(context, file, resizeOption.maxDimension, targetFormat == ImageTargetFormat.JPG, whiteBackgroundForJpg)
                val base = file.displayName.substringBeforeLast('.').ifBlank { "gambar" }
                var entryName = "$base.${targetFormat.ext}"
                var idx = 1
                while (!usedNames.add(entryName)) {
                    entryName = "${base}_$idx.${targetFormat.ext}"
                    idx++
                }
                zos.putNextEntry(ZipEntry(entryName))
                bitmap.compress(compressFormat, clampedQuality, zos)
                zos.closeEntry()
                bitmap.recycle()
            }
        }

        ConversionOutput(
            filePath = zipOut.absolutePath,
            fileName = zipOut.name,
            mimeType = "application/zip",
            originalSizeBytes = totalOriginal,
            outputSizeBytes = zipOut.length(),
            summary = "${files.size} gambar dikonversi ke ${targetFormat.label} dalam ZIP",
            category = ToolCategory.IMAGE
        )
    }

    private fun convertImagesToPdf(
        context: Context,
        files: List<PickedFile>,
        resizeOption: ImageResizeOption,
        totalOriginal: Long
    ): ConversionOutput {
        val name = if (files.size == 1) files.first().displayName else "Gambar_${files.size}_Halaman"
        val outFile = FileStorageHelper.createOutputFile(context, name, "pdf")
        val pdfDocument = PdfDocument()
        val maxDim = resizeOption.maxDimension ?: 1920

        files.forEachIndexed { index, file ->
            val bitmap = DocumentConverterEngine.decodeOrientedBitmap(context, file, maxDim)
            val pageW = 595
            val pageH = 842
            val page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val availW = pageW - 40f
            val availH = pageH - 40f
            val scale = minOf(availW / bitmap.width, availH / bitmap.height)
            val drawW = (bitmap.width * scale).toInt()
            val drawH = (bitmap.height * scale).toInt()
            val left = (pageW - drawW) / 2
            val top = (pageH - drawH) / 2
            canvas.drawBitmap(bitmap, null, Rect(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
            pdfDocument.finishPage(page)
            bitmap.recycle()
        }

        FileOutputStream(outFile).use { pdfDocument.writeTo(it) }
        pdfDocument.close()

        return ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = "application/pdf",
            originalSizeBytes = totalOriginal,
            outputSizeBytes = outFile.length(),
            summary = "${files.size} gambar dikemas ke PDF",
            category = ToolCategory.IMAGE
        )
    }

    private fun prepareBitmap(
        context: Context,
        file: PickedFile,
        maxDimension: Int?,
        flattenAlpha: Boolean,
        whiteBackground: Boolean
    ): Bitmap {
        val raw = DocumentConverterEngine.decodeOrientedBitmap(context, file, maxDimension)
        if (!flattenAlpha || !raw.hasAlpha()) return raw

        val flattened = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flattened)
        canvas.drawColor(if (whiteBackground) Color.WHITE else Color.BLACK)
        canvas.drawBitmap(raw, 0f, 0f, null)
        raw.recycle()
        return flattened
    }
}
