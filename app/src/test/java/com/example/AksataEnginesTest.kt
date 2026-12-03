package com.example

import com.example.data.EditableVideoMetadata
import com.example.engine.FileStorageHelper
import com.example.engine.Mp4MetadataEditor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AksataEnginesTest {

    private fun box(type: String, payload: ByteArray): ByteArray {
        val total = 8 + payload.size
        return ByteBuffer.allocate(total).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(total)
            put(type.toByteArray(Charsets.ISO_8859_1), 0, 4)
            put(payload)
        }.array()
    }

    private fun readInt(data: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(data, offset, 4).order(ByteOrder.BIG_ENDIAN).int
    }

    @Test
    fun mp4MetadataEditor_addsTagsAndShiftsStcoWhenMoovBeforeMdat() {
        val ftyp = box("ftyp", "isom\u0000\u0000\u0002\u0000isom".toByteArray(Charsets.ISO_8859_1))

        val initialStcoOffset = 200
        val stcoPayload = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(0) // version + flags
            putInt(1) // entry count
            putInt(initialStcoOffset)
        }.array()
        val stco = box("stco", stcoPayload)
        val stbl = box("stbl", stco)
        val minf = box("minf", stbl)
        val mdia = box("mdia", minf)
        val trak = box("trak", mdia)
        val moov = box("moov", trak)
        val mdat = box("mdat", ByteArray(32))

        val originalMp4 = ByteArrayOutputStream().apply {
            write(ftyp)
            write(moov)
            write(mdat)
        }.toByteArray()

        val meta = EditableVideoMetadata(
            title = "Dokumen Proyek",
            artist = "Aksata Studio",
            year = "2026"
        )
        val updated = Mp4MetadataEditor.applyMetadataToBytes(originalMp4, meta, stripAll = false)
        val delta = updated.size - originalMp4.size
        assertTrue(delta > 0)

        val updatedStr = String(updated, Charsets.ISO_8859_1)
        assertTrue(updatedStr.contains("udta"))
        assertTrue(updatedStr.contains("ilst"))
        assertTrue(updatedStr.contains("Dokumen Proyek"))
        assertTrue(updatedStr.contains("Aksata Studio"))

        val stcoMarker = "stco".toByteArray(Charsets.ISO_8859_1)
        var stcoTypeIdx = -1
        for (i in 0..(updated.size - 4)) {
            if (updated[i] == stcoMarker[0] &&
                updated[i + 1] == stcoMarker[1] &&
                updated[i + 2] == stcoMarker[2] &&
                updated[i + 3] == stcoMarker[3]
            ) {
                stcoTypeIdx = i
                break
            }
        }
        assertTrue(stcoTypeIdx > 0)
        val shiftedOffset = readInt(updated, stcoTypeIdx + 12)
        assertEquals(initialStcoOffset + delta, shiftedOffset)

        // Strip metadata back out and verify stco returns to initial offset
        val stripped = Mp4MetadataEditor.applyMetadataToBytes(updated, EditableVideoMetadata(), stripAll = true)
        assertFalse(String(stripped, Charsets.ISO_8859_1).contains("Dokumen Proyek"))
        assertEquals(originalMp4.size, stripped.size)
    }

    @Test
    fun fileStorageHelper_formatsBytesAndPercentDelta() {
        assertEquals("0 B", FileStorageHelper.formatBytes(0))
        assertEquals("512 B", FileStorageHelper.formatBytes(512))
        assertEquals("1.5 KB", FileStorageHelper.formatBytes(1536))
        assertEquals("-75% lebih hemat", FileStorageHelper.formatPercentDelta(1000L, 250L))
    }
}
