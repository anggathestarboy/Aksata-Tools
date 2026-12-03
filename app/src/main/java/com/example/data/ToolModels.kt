package com.example.data

import android.net.Uri

enum class ToolCategory(val label: String) {
    DOCUMENT("Dokumen"),
    IMAGE("Gambar"),
    COMPRESS("Kompresi"),
    VIDEO("Video & Meta")
}

data class PickedFile(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val extension: String
)

data class ConversionOutput(
    val filePath: String,
    val fileName: String,
    val mimeType: String,
    val originalSizeBytes: Long,
    val outputSizeBytes: Long,
    val summary: String,
    val category: ToolCategory
)

enum class DocumentTargetFormat(val label: String, val ext: String, val mimeType: String) {
    PDF("PDF (.pdf)", "pdf", "application/pdf"),
    DOCX("Word (.docx)", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    TXT("Teks (.txt)", "txt", "text/plain"),
    PNG("Gambar PNG (.png / .zip)", "png", "image/png"),
    JPG("Gambar JPG (.jpg / .zip)", "jpg", "image/jpeg")
}

enum class ImageTargetFormat(val label: String, val ext: String, val mimeType: String) {
    JPG("JPG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WEBP", "webp", "image/webp"),
    PDF("PDF", "pdf", "application/pdf")
}

enum class ImageResizeOption(val label: String, val maxDimension: Int?) {
    ORIGINAL("Ukuran Asli", null),
    HD_1920("Maks 1920 px", 1920),
    HD_1280("Maks 1280 px", 1280),
    WEB_800("Maks 800 px", 800)
}

enum class CompressionStrength(val label: String, val zipLevel: Int, val quality: Int, val pdfScale: Float) {
    FAST("Cepat / Ringan", 1, 80, 1.5f),
    BALANCED("Seimbang", 6, 60, 1.15f),
    MAXIMUM("Maksimal", 9, 38, 0.85f)
}

enum class VideoResolutionPreset(val label: String, val targetHeight: Int?, val defaultBitrateBps: Int) {
    ORIGINAL("Resolusi Asli", null, 2_500_000),
    P1080("1080p Full HD", 1080, 4_000_000),
    P720("720p HD", 720, 2_000_000),
    P480("480p Ringkas", 480, 1_000_000),
    P360("360p Hemat", 360, 550_000)
}

enum class VideoCodecOption(val label: String, val mimeType: String) {
    H264("H.264 (Kompatibel)", "video/avc"),
    H265("H.265 / HEVC (Hemat)", "video/hevc")
}

data class VideoMetadataInfo(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val bitrateBps: Int,
    val rotationDegrees: Int,
    val mimeType: String,
    val title: String,
    val artist: String,
    val album: String,
    val year: String,
    val comment: String
)

data class EditableVideoMetadata(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val year: String = "",
    val comment: String = ""
)
