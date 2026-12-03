package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Html
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Xml
import androidx.exifinterface.media.ExifInterface
import com.example.data.ConversionOutput
import com.example.data.DocumentTargetFormat
import com.example.data.PickedFile
import com.example.data.ToolCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object DocumentConverterEngine {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val MARGIN_X = 48
    private const val MARGIN_Y = 52

    data class DocParagraph(
        val text: String,
        val isHeading: Boolean = false,
        val isBold: Boolean = false
    )

    fun availableTargetsFor(files: List<PickedFile>): List<DocumentTargetFormat> {
        if (files.isEmpty()) return emptyList()
        if (files.size > 1) {
            // Multiple images or text files -> combine into PDF
            return listOf(DocumentTargetFormat.PDF)
        }
        val file = files.first()
        val ext = file.extension.lowercase()
        val isImage = file.mimeType.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "bmp")
        return when {
            isImage -> listOf(DocumentTargetFormat.PDF)
            ext == "pdf" -> listOf(DocumentTargetFormat.PNG, DocumentTargetFormat.JPG, DocumentTargetFormat.DOCX)
            ext == "docx" -> listOf(DocumentTargetFormat.PDF, DocumentTargetFormat.TXT)
            ext in setOf("txt", "md", "csv", "log") -> listOf(DocumentTargetFormat.PDF, DocumentTargetFormat.DOCX)
            ext in setOf("html", "htm") -> listOf(DocumentTargetFormat.PDF, DocumentTargetFormat.TXT, DocumentTargetFormat.DOCX)
            else -> listOf(DocumentTargetFormat.PDF, DocumentTargetFormat.TXT)
        }
    }

    suspend fun convert(
        context: Context,
        files: List<PickedFile>,
        target: DocumentTargetFormat
    ): ConversionOutput = withContext(Dispatchers.IO) {
        require(files.isNotEmpty()) { "Pilih minimal satu file terlebih dahulu." }
        val totalOriginalSize = files.sumOf { it.sizeBytes.coerceAtLeast(1L) }

        val first = files.first()
        val ext = first.extension.lowercase()
        val allImages = files.all { it.mimeType.startsWith("image/") || it.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp", "bmp") }

        if (allImages && target == DocumentTargetFormat.PDF) {
            return@withContext imagesToPdf(context, files, totalOriginalSize)
        }

        if (ext == "pdf") {
            return@withContext when (target) {
                DocumentTargetFormat.PNG -> pdfToImages(context, first, Bitmap.CompressFormat.PNG, "png", "image/png")
                DocumentTargetFormat.JPG -> pdfToImages(context, first, Bitmap.CompressFormat.JPEG, "jpg", "image/jpeg")
                DocumentTargetFormat.DOCX -> pdfToDocx(context, first)
                else -> error("Format target tidak didukung untuk PDF")
            }
        }

        val paragraphs = when (ext) {
            "docx" -> extractDocxParagraphs(context, first)
            "html", "htm" -> extractHtmlParagraphs(context, first)
            else -> extractPlainTextParagraphs(context, first)
        }

        when (target) {
            DocumentTargetFormat.PDF -> paragraphsToPdf(context, first.displayName, paragraphs, totalOriginalSize)
            DocumentTargetFormat.TXT -> paragraphsToTxt(context, first.displayName, paragraphs, totalOriginalSize)
            DocumentTargetFormat.DOCX -> paragraphsToDocx(context, first.displayName, paragraphs, totalOriginalSize)
            else -> error("Format target $target tidak didukung untuk file .$ext")
        }
    }

    internal fun parseDocumentXml(xmlContent: String): List<DocParagraph> {
        val result = mutableListOf<DocParagraph>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlContent))

        var inParagraph = false
        var inText = false
        var isHeading = false
        var hasBold = false
        val currentText = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name ?: ""
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when {
                        tag == "w:p" || tag == "p" -> {
                            inParagraph = true
                            isHeading = false
                            hasBold = false
                            currentText.clear()
                        }
                        inParagraph && (tag == "w:pStyle" || tag == "pStyle") -> {
                            val styleVal = parser.getAttributeValue(null, "w:val")
                                ?: parser.getAttributeValue(null, "val")
                                ?: ""
                            if (styleVal.contains("Heading", ignoreCase = true) ||
                                styleVal.contains("Title", ignoreCase = true)
                            ) {
                                isHeading = true
                            }
                        }
                        inParagraph && (tag == "w:b" || tag == "b") -> {
                            val valAttr = parser.getAttributeValue(null, "w:val")
                            if (valAttr == null || valAttr != "0" && valAttr != "false") {
                                hasBold = true
                            }
                        }
                        inParagraph && (tag == "w:t" || tag == "t") -> inText = true
                        inParagraph && (tag == "w:tab" || tag == "tab") -> currentText.append("    ")
                        inParagraph && (tag == "w:br" || tag == "br") -> currentText.append("\n")
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inParagraph && inText) {
                        currentText.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when {
                        tag == "w:t" || tag == "t" -> inText = false
                        tag == "w:p" || tag == "p" -> {
                            inParagraph = false
                            result.add(
                                DocParagraph(
                                    text = currentText.toString(),
                                    isHeading = isHeading,
                                    isBold = hasBold
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun extractDocxParagraphs(context: Context, file: PickedFile): List<DocParagraph> {
        var documentXml: String? = null
        context.contentResolver.openInputStream(file.uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        documentXml = zis.readBytes().toString(Charsets.UTF_8)
                        break
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        val xml = documentXml ?: error("File DOCX tidak memiliki word/document.xml yang valid.")
        val parsed = parseDocumentXml(xml)
        return parsed.ifEmpty { listOf(DocParagraph("(Dokumen kosong)")) }
    }

    private fun extractHtmlParagraphs(context: Context, file: PickedFile): List<DocParagraph> {
        val raw = context.contentResolver.openInputStream(file.uri)?.use {
            it.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Gagal membaca file HTML")
        val plain = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
        return plain.lines().map { DocParagraph(it) }
    }

    private fun extractPlainTextParagraphs(context: Context, file: PickedFile): List<DocParagraph> {
        val raw = context.contentResolver.openInputStream(file.uri)?.use {
            it.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Gagal membaca file teks")

        return raw.lines().map { line ->
            when {
                line.startsWith("# ") -> DocParagraph(line.removePrefix("# ").trim(), isHeading = true, isBold = true)
                line.startsWith("## ") -> DocParagraph(line.removePrefix("## ").trim(), isHeading = true, isBold = true)
                line.startsWith("### ") -> DocParagraph(line.removePrefix("### ").trim(), isBold = true)
                else -> DocParagraph(line)
            }
        }
    }

    private fun paragraphsToTxt(
        context: Context,
        sourceName: String,
        paragraphs: List<DocParagraph>,
        originalSize: Long
    ): ConversionOutput {
        val outFile = FileStorageHelper.createOutputFile(context, sourceName, "txt")
        outFile.writeText(paragraphs.joinToString("\n") { it.text }, Charsets.UTF_8)
        return ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = "text/plain",
            originalSizeBytes = originalSize,
            outputSizeBytes = outFile.length(),
            summary = "${paragraphs.size} paragraf diekstrak ke TXT",
            category = ToolCategory.DOCUMENT
        )
    }

    private fun paragraphsToPdf(
        context: Context,
        sourceName: String,
        paragraphs: List<DocParagraph>,
        originalSize: Long
    ): ConversionOutput {
        val outFile = FileStorageHelper.createOutputFile(context, sourceName, "pdf")
        val pdfDocument = PdfDocument()
        val contentWidth = A4_WIDTH - (MARGIN_X * 2)
        val maxY = A4_HEIGHT - MARGIN_Y

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = TextPaint(bodyPaint).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 20, 30)
            textSize = 15.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 120, 120)
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var cursorY = MARGIN_Y.toFloat()

        fun startNextPage() {
            canvas.drawText("Halaman $pageNumber", (A4_WIDTH - MARGIN_X).toFloat(), (A4_HEIGHT - 24).toFloat(), footerPaint)
            pdfDocument.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            cursorY = MARGIN_Y.toFloat()
        }

        val items = paragraphs.ifEmpty { listOf(DocParagraph("(Dokumen kosong)")) }
        for (para in items) {
            if (para.text.isBlank()) {
                cursorY += 10f
                if (cursorY > maxY) startNextPage()
                continue
            }
            val paint = when {
                para.isHeading -> headingPaint
                para.isBold -> boldPaint
                else -> bodyPaint
            }
            val layout = StaticLayout.Builder.obtain(para.text, 0, para.text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2.5f, 1.15f)
                .build()

            if (cursorY + layout.height > maxY && cursorY > MARGIN_Y + 20f) {
                startNextPage()
            }

            canvas.save()
            canvas.translate(MARGIN_X.toFloat(), cursorY)
            layout.draw(canvas)
            canvas.restore()

            cursorY += layout.height + if (para.isHeading) 10f else 6f
        }

        canvas.drawText("Halaman $pageNumber", (A4_WIDTH - MARGIN_X).toFloat(), (A4_HEIGHT - 24).toFloat(), footerPaint)
        pdfDocument.finishPage(page)

        FileOutputStream(outFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()

        return ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = "application/pdf",
            originalSizeBytes = originalSize,
            outputSizeBytes = outFile.length(),
            summary = "Berhasil dikonversi ke PDF ($pageNumber halaman)",
            category = ToolCategory.DOCUMENT
        )
    }

    private fun paragraphsToDocx(
        context: Context,
        sourceName: String,
        paragraphs: List<DocParagraph>,
        originalSize: Long
    ): ConversionOutput {
        val outFile = FileStorageHelper.createOutputFile(context, sourceName, "docx")
        val bodyXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
            for (para in paragraphs) {
                append("<w:p>")
                if (para.isHeading) {
                    append("""<w:pPr><w:pStyle w:val="Heading1"/></w:pPr>""")
                }
                append("<w:r>")
                if (para.isBold || para.isHeading) {
                    append("<w:rPr><w:b/></w:rPr>")
                }
                append("""<w:t xml:space="preserve">""")
                append(escapeXml(para.text))
                append("</w:t></w:r></w:p>")
            }
            append("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/></w:sectPr>""")
            append("</w:body></w:document>")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            writeZipTextEntry(
                zos,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                |<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                |<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                |<Default Extension="xml" ContentType="application/xml"/>
                |<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                |</Types>""".trimMargin()
            )
            writeZipTextEntry(
                zos,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                |<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                |<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                |</Relationships>""".trimMargin()
            )
            writeZipTextEntry(zos, "word/document.xml", bodyXml)
        }

        return ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = DocumentTargetFormat.DOCX.mimeType,
            originalSizeBytes = originalSize,
            outputSizeBytes = outFile.length(),
            summary = "Berhasil dikemas ke Word (.docx)",
            category = ToolCategory.DOCUMENT
        )
    }

    private fun pdfToImages(
        context: Context,
        file: PickedFile,
        format: Bitmap.CompressFormat,
        ext: String,
        mimeType: String
    ): ConversionOutput {
        val tempPdf = FileStorageHelper.copyUriToTempFile(context, file.uri, "pdf")
        try {
            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount
            require(pageCount > 0) { "PDF tidak memiliki halaman." }

            if (pageCount == 1) {
                val outFile = FileStorageHelper.createOutputFile(context, file.displayName, ext)
                renderer.openPage(0).use { page ->
                    val bitmap = renderPdfPage(page, scale = 2.0f)
                    FileOutputStream(outFile).use { fos ->
                        bitmap.compress(format, 92, fos)
                    }
                    bitmap.recycle()
                }
                renderer.close()
                pfd.close()
                return ConversionOutput(
                    filePath = outFile.absolutePath,
                    fileName = outFile.name,
                    mimeType = mimeType,
                    originalSizeBytes = file.sizeBytes,
                    outputSizeBytes = outFile.length(),
                    summary = "1 halaman PDF dikonversi ke ${ext.uppercase()}",
                    category = ToolCategory.DOCUMENT
                )
            }

            val zipOut = FileStorageHelper.createOutputFile(context, "${file.displayName}_pages", "zip")
            ZipOutputStream(FileOutputStream(zipOut)).use { zos ->
                for (i in 0 until pageCount) {
                    renderer.openPage(i).use { page ->
                        val bitmap = renderPdfPage(page, scale = 1.8f)
                        val entryName = "halaman_%02d.%s".format(i + 1, ext)
                        zos.putNextEntry(ZipEntry(entryName))
                        bitmap.compress(format, 90, zos)
                        zos.closeEntry()
                        bitmap.recycle()
                    }
                }
            }
            renderer.close()
            pfd.close()

            return ConversionOutput(
                filePath = zipOut.absolutePath,
                fileName = zipOut.name,
                mimeType = "application/zip",
                originalSizeBytes = file.sizeBytes,
                outputSizeBytes = zipOut.length(),
                summary = "$pageCount halaman PDF diekspor ke ZIP berisi ${ext.uppercase()}",
                category = ToolCategory.DOCUMENT
            )
        } finally {
            tempPdf.delete()
        }
    }

    private fun pdfToDocx(context: Context, file: PickedFile): ConversionOutput {
        val tempPdf = FileStorageHelper.copyUriToTempFile(context, file.uri, "pdf")
        try {
            val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount
            require(pageCount > 0) { "PDF tidak memiliki halaman." }

            val outFile = FileStorageHelper.createOutputFile(context, file.displayName, "docx")
            val relsBuilder = StringBuilder()
            val bodyBuilder = StringBuilder()

            relsBuilder.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            relsBuilder.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")

            bodyBuilder.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            bodyBuilder.append(
                """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
                    """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """ +
                    """xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """ +
                    """xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """ +
                    """xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:body>"""
            )

            ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                for (i in 0 until pageCount) {
                    renderer.openPage(i).use { page ->
                        val bitmap = renderPdfPage(page, scale = 1.6f)
                        val bytes = ByteArrayOutputStream().use { bos ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, bos)
                            bos.toByteArray()
                        }
                        val widthEmu = (bitmap.width.toLong() * 5486400L) / bitmap.width.coerceAtLeast(1)
                        val heightEmu = (bitmap.height.toLong() * widthEmu) / bitmap.width.coerceAtLeast(1)
                        bitmap.recycle()

                        val mediaName = "page_${i + 1}.jpg"
                        val rId = "rId${i + 1}"
                        zos.putNextEntry(ZipEntry("word/media/$mediaName"))
                        zos.write(bytes)
                        zos.closeEntry()

                        relsBuilder.append(
                            """<Relationship Id="$rId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/$mediaName"/>"""
                        )

                        bodyBuilder.append(
                            """<w:p><w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0">""" +
                                """<wp:extent cx="$widthEmu" cy="$heightEmu"/>""" +
                                """<wp:docPr id="${i + 1}" name="Page ${i + 1}"/>""" +
                                """<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""" +
                                """<pic:pic><pic:nvPicPr><pic:cNvPr id="${i + 1}" name="$mediaName"/><pic:cNvPicPr/></pic:nvPicPr>""" +
                                """<pic:blipFill><a:blip r:embed="$rId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""" +
                                """<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$widthEmu" cy="$heightEmu"/></a:xfrm>""" +
                                """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>""" +
                                """</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""
                        )
                    }
                }

                relsBuilder.append("</Relationships>")
                bodyBuilder.append("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr></w:body></w:document>""")

                writeZipTextEntry(
                    zos,
                    "[Content_Types].xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    |<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                    |<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                    |<Default Extension="xml" ContentType="application/xml"/>
                    |<Default Extension="jpg" ContentType="image/jpeg"/>
                    |<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                    |</Types>""".trimMargin()
                )
                writeZipTextEntry(
                    zos,
                    "_rels/.rels",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    |<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                    |<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                    |</Relationships>""".trimMargin()
                )
                writeZipTextEntry(zos, "word/_rels/document.xml.rels", relsBuilder.toString())
                writeZipTextEntry(zos, "word/document.xml", bodyBuilder.toString())
            }

            renderer.close()
            pfd.close()

            return ConversionOutput(
                filePath = outFile.absolutePath,
                fileName = outFile.name,
                mimeType = DocumentTargetFormat.DOCX.mimeType,
                originalSizeBytes = file.sizeBytes,
                outputSizeBytes = outFile.length(),
                summary = "$pageCount halaman PDF dikonversi ke Word (.docx)",
                category = ToolCategory.DOCUMENT
            )
        } finally {
            tempPdf.delete()
        }
    }

    private fun imagesToPdf(
        context: Context,
        files: List<PickedFile>,
        totalOriginalSize: Long
    ): ConversionOutput {
        val baseName = if (files.size == 1) files.first().displayName else "Gabungan_${files.size}_Gambar"
        val outFile = FileStorageHelper.createOutputFile(context, baseName, "pdf")
        val pdfDocument = PdfDocument()

        files.forEachIndexed { index, picked ->
            val bitmap = decodeOrientedBitmap(context, picked, maxDimension = 1920)
            val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, index + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val availW = A4_WIDTH - 48f
            val availH = A4_HEIGHT - 48f
            val scale = minOf(availW / bitmap.width, availH / bitmap.height)
            val drawW = (bitmap.width * scale).toInt()
            val drawH = (bitmap.height * scale).toInt()
            val left = (A4_WIDTH - drawW) / 2
            val top = (A4_HEIGHT - drawH) / 2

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
            originalSizeBytes = totalOriginalSize,
            outputSizeBytes = outFile.length(),
            summary = "${files.size} gambar digabungkan menjadi PDF",
            category = ToolCategory.DOCUMENT
        )
    }

    fun renderPdfPage(page: PdfRenderer.Page, scale: Float): Bitmap {
        val w = (page.width * scale).toInt().coerceAtLeast(1)
        val h = (page.height * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bitmap
    }

    fun decodeOrientedBitmap(context: Context, file: PickedFile, maxDimension: Int?): Bitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(file.uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val srcW = boundsOpts.outWidth.coerceAtLeast(1)
        val srcH = boundsOpts.outHeight.coerceAtLeast(1)
        var sampleSize = 1
        if (maxDimension != null) {
            while ((srcW / sampleSize) > maxDimension * 2 || (srcH / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(file.uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: error("Gagal mendekode gambar ${file.displayName}")

        val orientation = context.contentResolver.openInputStream(file.uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }

        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        if (maxDimension != null && (oriented.width > maxDimension || oriented.height > maxDimension)) {
            val ratio = minOf(maxDimension.toFloat() / oriented.width, maxDimension.toFloat() / oriented.height)
            val newW = (oriented.width * ratio).toInt().coerceAtLeast(1)
            val newH = (oriented.height * ratio).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(oriented, newW, newH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        }

        return oriented
    }

    private fun writeZipTextEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
