package com.example.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.ConversionOutput
import com.example.data.EditableVideoMetadata
import com.example.data.ToolCategory
import com.example.data.VideoCodecOption
import com.example.data.VideoMetadataInfo
import com.example.data.VideoResolutionPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object VideoCompressorEngine {

    @OptIn(UnstableApi::class)
    suspend fun compressAndApplyMetadata(
        context: Context,
        videoInfo: VideoMetadataInfo,
        resolutionPreset: VideoResolutionPreset,
        bitrateBps: Int,
        codec: VideoCodecOption,
        removeAudio: Boolean,
        rotationDegrees: Int,
        trimStartMs: Long?,
        trimEndMs: Long?,
        metadata: EditableVideoMetadata,
        stripMetadata: Boolean,
        onProgress: (Int) -> Unit
    ): ConversionOutput = withContext(Dispatchers.Main) {
        val tempEncoded = File(context.cacheDir, "vid_comp_${System.currentTimeMillis()}.mp4")
        val finalOut = FileStorageHelper.createOutputFile(context, "${videoInfo.displayName}_kompres", "mp4")

        try {
            val mediaItemBuilder = MediaItem.Builder().setUri(videoInfo.uri)
            if (trimStartMs != null && trimEndMs != null && trimEndMs > trimStartMs) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(trimStartMs)
                        .setEndPositionMs(trimEndMs)
                        .build()
                )
            }
            val mediaItem = mediaItemBuilder.build()

            val videoEffects = mutableListOf<Effect>()
            resolutionPreset.targetHeight?.let { height ->
                if (videoInfo.height == 0 || height < maxOf(videoInfo.width, videoInfo.height)) {
                    videoEffects.add(Presentation.createForHeight(height))
                }
            }
            if (rotationDegrees % 360 != 0) {
                videoEffects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees(rotationDegrees.toFloat())
                        .build()
                )
            }

            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(removeAudio)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(bitrateBps)
                        .build()
                )
                .build()

            val handler = Handler(Looper.getMainLooper())
            val progressHolder = ProgressHolder()
            var progressRunnable: Runnable? = null

            suspendCancellableCoroutine<Unit> { cont ->
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(codec.mimeType)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            progressRunnable?.let { handler.removeCallbacks(it) }
                            onProgress(100)
                            if (cont.isActive) cont.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exception: ExportException
                        ) {
                            progressRunnable?.let { handler.removeCallbacks(it) }
                            if (cont.isActive) cont.resumeWithException(exception)
                        }
                    })
                    .build()

                transformer.start(editedMediaItem, tempEncoded.absolutePath)

                val runnable = object : Runnable {
                    override fun run() {
                        val state = transformer.getProgress(progressHolder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(progressHolder.progress.coerceIn(0, 99))
                        }
                        if (state != Transformer.PROGRESS_STATE_NOT_STARTED && cont.isActive) {
                            handler.postDelayed(this, 250L)
                        }
                    }
                }
                progressRunnable = runnable
                handler.post(runnable)

                cont.invokeOnCancellation {
                    handler.removeCallbacks(runnable)
                    transformer.cancel()
                }
            }

            withContext(Dispatchers.IO) {
                val hasMetaEdits = metadata.title.isNotBlank() ||
                    metadata.artist.isNotBlank() ||
                    metadata.album.isNotBlank() ||
                    metadata.year.isNotBlank() ||
                    metadata.comment.isNotBlank()

                if (stripMetadata || hasMetaEdits) {
                    Mp4MetadataEditor.applyMetadataToFile(
                        inputFile = tempEncoded,
                        outputFile = finalOut,
                        metadata = metadata,
                        stripAll = stripMetadata
                    )
                } else {
                    tempEncoded.copyTo(finalOut, overwrite = true)
                }
            }

            val metaLabel = when {
                stripMetadata -> "Metadata dihapus"
                metadata.title.isNotBlank() -> "Metadata diperbarui"
                else -> "Lokal"
            }

            ConversionOutput(
                filePath = finalOut.absolutePath,
                fileName = finalOut.name,
                mimeType = "video/mp4",
                originalSizeBytes = videoInfo.sizeBytes,
                outputSizeBytes = finalOut.length(),
                summary = "${resolutionPreset.label} • ${codec.label.substringBefore(" ")} • $metaLabel",
                category = ToolCategory.VIDEO
            )
        } finally {
            tempEncoded.delete()
        }
    }

    suspend fun saveMetadataOnly(
        context: Context,
        videoInfo: VideoMetadataInfo,
        metadata: EditableVideoMetadata,
        stripMetadata: Boolean
    ): ConversionOutput {
        val outFile = Mp4MetadataEditor.rewriteMetadataOnly(
            context = context,
            sourceUri = videoInfo.uri,
            sourceName = videoInfo.displayName,
            metadata = metadata,
            stripAll = stripMetadata
        )
        val summaryText = if (stripMetadata) {
            "Metadata video dibersihkan secara lokal"
        } else {
            "Metadata MP4 disimpan tanpa re-encode"
        }
        return ConversionOutput(
            filePath = outFile.absolutePath,
            fileName = outFile.name,
            mimeType = "video/mp4",
            originalSizeBytes = videoInfo.sizeBytes,
            outputSizeBytes = outFile.length(),
            summary = summaryText,
            category = ToolCategory.VIDEO
        )
    }
}
