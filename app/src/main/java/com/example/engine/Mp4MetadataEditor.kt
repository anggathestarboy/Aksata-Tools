package com.example.engine

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.EditableVideoMetadata
import com.example.data.PickedFile
import com.example.data.VideoMetadataInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

object Mp4MetadataEditor {

    private val ATOM_TITLE = byteArrayOf(0xA9.toByte(), 'n'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte())
    private val ATOM_ARTIST = byteArrayOf(0xA9.toByte(), 'A'.code.toByte(), 'R'.code.toByte(), 'T'.code.toByte())
    private val ATOM_ALBUM = byteArrayOf(0xA9.toByte(), 'a'.code.toByte(), 'l'.code.toByte(), 'b'.code.toByte())
    private val ATOM_YEAR = byteArrayOf(0xA9.toByte(), 'd'.code.toByte(), 'a'.code.toByte(), 'y'.code.toByte())
    private val ATOM_COMMENT = byteArrayOf(0xA9.toByte(), 'c'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte())

    fun inspectVideo(context: Context, file: PickedFile): VideoMetadataInfo {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, file.uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: file.mimeType
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
                ?: ""
            val comment = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_WRITER)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)
                ?: ""

            VideoMetadataInfo(
                uri = file.uri,
                displayName = file.displayName,
                sizeBytes = file.sizeBytes,
                durationMs = durationMs,
                width = width,
                height = height,
                bitrateBps = bitrate,
                rotationDegrees = rotation,
                mimeType = mime,
                title = title,
                artist = artist,
                album = album,
                year = year,
                comment = comment
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun rewriteMetadataOnly(
        context: Context,
        sourceUri: Uri,
        sourceName: String,
        metadata: EditableVideoMetadata,
        stripAll: Boolean
    ): File = withContext(Dispatchers.IO) {
        val tempIn = FileStorageHelper.copyUriToTempFile(context, sourceUri, "mp4")
        val outFile = FileStorageHelper.createOutputFile(context, "${sourceName}_meta", "mp4")
        try {
            applyMetadataToFile(tempIn, outFile, metadata, stripAll)
            outFile
        } finally {
            tempIn.delete()
        }
    }

    fun applyMetadataToFile(
        inputFile: File,
        outputFile: File,
        metadata: EditableVideoMetadata,
        stripAll: Boolean
    ) {
        val raw = FileInputStream(inputFile).use { it.readBytes() }
        val updated = applyMetadataToBytes(raw, metadata, stripAll)
        FileOutputStream(outputFile).use { it.write(updated) }
    }

    internal fun applyMetadataToBytes(
        raw: ByteArray,
        metadata: EditableVideoMetadata,
        stripAll: Boolean
    ): ByteArray {
        val boxes = parseBoxes(raw, 0, raw.size)
        val moovIndex = boxes.indexOfFirst { it.type == "moov" }
        val mdatIndex = boxes.indexOfFirst { it.type == "mdat" }
        require(moovIndex >= 0) { "Struktur atom MP4 'moov' tidak ditemukan." }

        val moovBox = boxes[moovIndex]
        val oldMoovBytes = raw.copyOfRange(moovBox.start, moovBox.end)
        val oldMoovPayload = oldMoovBytes.copyOfRange(moovBox.headerSize, oldMoovBytes.size)
        val moovChildren = parseBoxes(oldMoovPayload, 0, oldMoovPayload.size)

        val filteredChildren = moovChildren.filter { it.type != "udta" }
        val newUdtaBytes = if (stripAll) byteArrayOf() else buildUdtaBox(metadata)

        val rebuiltPayload = ByteArrayOutputStream().apply {
            for (child in filteredChildren) {
                write(oldMoovPayload, child.start, child.end - child.start)
            }
            if (newUdtaBytes.isNotEmpty()) {
                write(newUdtaBytes)
            }
        }.toByteArray()

        var newMoovBytes = wrapBox("moov", rebuiltPayload)
        val delta = newMoovBytes.size - oldMoovBytes.size

        // If moov precedes mdat, shift chunk offsets (stco / co64) by delta so playback remains valid
        if (mdatIndex >= 0 && moovIndex < mdatIndex && delta != 0) {
            newMoovBytes = shiftChunkOffsetsInMoov(newMoovBytes, delta.toLong())
        }

        val finalOut = ByteArrayOutputStream(raw.size + delta.coerceAtLeast(0))
        boxes.forEachIndexed { idx, box ->
            when {
                idx == moovIndex -> finalOut.write(newMoovBytes)
                stripAll && (box.type == "udta" || box.type == "meta") -> Unit
                else -> finalOut.write(raw, box.start, box.end - box.start)
            }
        }
        return finalOut.toByteArray()
    }

    private data class Mp4Box(
        val type: String,
        val start: Int,
        val end: Int,
        val headerSize: Int
    )

    private fun parseBoxes(data: ByteArray, offset: Int, limit: Int): List<Mp4Box> {
        val result = mutableListOf<Mp4Box>()
        var cursor = offset
        while (cursor + 8 <= limit) {
            val size32 = readInt32(data, cursor)
            val type = String(data, cursor + 4, 4, Charsets.ISO_8859_1)
            val headerSize: Int
            val totalSize: Long
            if (size32 == 1L && cursor + 16 <= limit) {
                headerSize = 16
                totalSize = readInt64(data, cursor + 8)
            } else if (size32 == 0L) {
                headerSize = 8
                totalSize = (limit - cursor).toLong()
            } else {
                headerSize = 8
                totalSize = size32
            }
            if (totalSize < headerSize || cursor + totalSize > limit) break
            val end = (cursor + totalSize).toInt()
            result.add(Mp4Box(type, cursor, end, headerSize))
            cursor = end
        }
        return result
    }

    private fun buildUdtaBox(meta: EditableVideoMetadata): ByteArray {
        val ilstItems = ByteArrayOutputStream()
        if (meta.title.isNotBlank()) ilstItems.write(buildIlstTextItem(ATOM_TITLE, meta.title.trim()))
        if (meta.artist.isNotBlank()) ilstItems.write(buildIlstTextItem(ATOM_ARTIST, meta.artist.trim()))
        if (meta.album.isNotBlank()) ilstItems.write(buildIlstTextItem(ATOM_ALBUM, meta.album.trim()))
        if (meta.year.isNotBlank()) ilstItems.write(buildIlstTextItem(ATOM_YEAR, meta.year.trim()))
        if (meta.comment.isNotBlank()) ilstItems.write(buildIlstTextItem(ATOM_COMMENT, meta.comment.trim()))

        if (ilstItems.size() == 0) return byteArrayOf()

        val ilstBox = wrapBox("ilst", ilstItems.toByteArray())
        val hdlrBox = buildMdirHdlrBox()
        val metaPayload = ByteArrayOutputStream().apply {
            write(byteArrayOf(0, 0, 0, 0)) // FullBox version + flags
            write(hdlrBox)
            write(ilstBox)
        }.toByteArray()
        val metaBox = wrapBox("meta", metaPayload)
        return wrapBox("udta", metaBox)
    }

    private fun buildMdirHdlrBox(): ByteArray {
        val payload = ByteArrayOutputStream().apply {
            write(byteArrayOf(0, 0, 0, 0)) // version + flags
            write(byteArrayOf(0, 0, 0, 0)) // pre_defined
            write("mdir".toByteArray(Charsets.ISO_8859_1))
            write("appl".toByteArray(Charsets.ISO_8859_1))
            write(ByteArray(8)) // reserved
            write(0) // null-terminated empty name
        }.toByteArray()
        return wrapBox("hdlr", payload)
    }

    private fun buildIlstTextItem(atomType: ByteArray, value: String): ByteArray {
        val textBytes = value.toByteArray(Charsets.UTF_8)
        val dataPayload = ByteArrayOutputStream().apply {
            write(byteArrayOf(0, 0, 0, 1)) // type = 1 (UTF-8)
            write(byteArrayOf(0, 0, 0, 0)) // locale = 0
            write(textBytes)
        }.toByteArray()
        val dataBox = wrapBox("data", dataPayload)
        return wrapBox(atomType, dataBox)
    }

    private fun wrapBox(type: String, payload: ByteArray): ByteArray {
        return wrapBox(type.toByteArray(Charsets.ISO_8859_1), payload)
    }

    private fun wrapBox(typeBytes: ByteArray, payload: ByteArray): ByteArray {
        val totalSize = 8 + payload.size
        val buffer = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)
        buffer.putInt(totalSize)
        buffer.put(typeBytes, 0, 4)
        buffer.put(payload)
        return buffer.array()
    }

    private fun shiftChunkOffsetsInMoov(moovBytes: ByteArray, delta: Long): ByteArray {
        val copy = moovBytes.copyOf()
        shiftContainerChildren(copy, 8, copy.size, delta)
        return copy
    }

    private fun shiftContainerChildren(data: ByteArray, start: Int, end: Int, delta: Long) {
        val containers = setOf("trak", "mdia", "minf", "stbl", "edts", "dinf")
        val children = parseBoxes(data, start, end)
        for (box in children) {
            when (box.type) {
                in containers -> shiftContainerChildren(data, box.start + box.headerSize, box.end, delta)
                "stco" -> {
                    val bodyStart = box.start + box.headerSize
                    if (bodyStart + 8 <= box.end) {
                        val count = readInt32(data, bodyStart + 4).toInt()
                        var entryPos = bodyStart + 8
                        for (i in 0 until count) {
                            if (entryPos + 4 > box.end) break
                            val oldVal = readInt32(data, entryPos)
                            writeInt32(data, entryPos, (oldVal + delta).coerceAtLeast(0L))
                            entryPos += 4
                        }
                    }
                }
                "co64" -> {
                    val bodyStart = box.start + box.headerSize
                    if (bodyStart + 8 <= box.end) {
                        val count = readInt32(data, bodyStart + 4).toInt()
                        var entryPos = bodyStart + 8
                        for (i in 0 until count) {
                            if (entryPos + 8 > box.end) break
                            val oldVal = readInt64(data, entryPos)
                            writeInt64(data, entryPos, (oldVal + delta).coerceAtLeast(0L))
                            entryPos += 8
                        }
                    }
                }
            }
        }
    }

    private fun readInt32(data: ByteArray, offset: Int): Long {
        return ((data[offset].toLong() and 0xFF) shl 24) or
            ((data[offset + 1].toLong() and 0xFF) shl 16) or
            ((data[offset + 2].toLong() and 0xFF) shl 8) or
            (data[offset + 3].toLong() and 0xFF)
    }

    private fun readInt64(data: ByteArray, offset: Int): Long {
        var value = 0L
        for (i in 0 until 8) {
            value = (value shl 8) or (data[offset + i].toLong() and 0xFF)
        }
        return value
    }

    private fun writeInt32(data: ByteArray, offset: Int, value: Long) {
        data[offset] = ((value ushr 24) and 0xFF).toByte()
        data[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        data[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        data[offset + 3] = (value and 0xFF).toByte()
    }

    private fun writeInt64(data: ByteArray, offset: Int, value: Long) {
        for (i in 0 until 8) {
            data[offset + i] = ((value ushr ((7 - i) * 8)) and 0xFF).toByte()
        }
    }
}
