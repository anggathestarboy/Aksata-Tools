package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CompressionStrength
import com.example.data.ConversionOutput
import com.example.data.DocumentTargetFormat
import com.example.data.EditableVideoMetadata
import com.example.data.ImageResizeOption
import com.example.data.ImageTargetFormat
import com.example.data.PickedFile
import com.example.data.ToolCategory
import com.example.data.VideoCodecOption
import com.example.data.VideoMetadataInfo
import com.example.data.VideoResolutionPreset
import com.example.data.history.AksataDatabase
import com.example.data.history.HistoryEntity
import com.example.engine.DocumentConverterEngine
import com.example.engine.FileCompressorEngine
import com.example.engine.FileStorageHelper
import com.example.engine.ImageConverterEngine
import com.example.engine.Mp4MetadataEditor
import com.example.engine.VideoCompressorEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class CompressMode(val label: String) {
    CREATE_ZIP("Buat ZIP"),
    SMART_SHRINK("Kompres File"),
    EXTRACT_ZIP("Ekstrak ZIP")
}

data class DocumentUiState(
    val selectedFiles: List<PickedFile> = emptyList(),
    val availableTargets: List<DocumentTargetFormat> = emptyList(),
    val selectedTarget: DocumentTargetFormat? = null,
    val isProcessing: Boolean = false,
    val result: ConversionOutput? = null,
    val errorMessage: String? = null
)

data class ImageUiState(
    val selectedFiles: List<PickedFile> = emptyList(),
    val targetFormat: ImageTargetFormat = ImageTargetFormat.JPG,
    val quality: Int = 85,
    val resizeOption: ImageResizeOption = ImageResizeOption.ORIGINAL,
    val whiteBackgroundForJpg: Boolean = true,
    val isProcessing: Boolean = false,
    val result: ConversionOutput? = null,
    val errorMessage: String? = null
)

data class CompressUiState(
    val mode: CompressMode = CompressMode.CREATE_ZIP,
    val selectedFiles: List<PickedFile> = emptyList(),
    val archiveName: String = "Aksata_Arsip",
    val strength: CompressionStrength = CompressionStrength.BALANCED,
    val zipPreviewEntries: List<FileCompressorEngine.ZipEntryPreview> = emptyList(),
    val isProcessing: Boolean = false,
    val result: ConversionOutput? = null,
    val extractedOutputs: List<ConversionOutput> = emptyList(),
    val errorMessage: String? = null
)

data class VideoUiState(
    val videoInfo: VideoMetadataInfo? = null,
    val metadataOnlyMode: Boolean = false,
    val resolutionPreset: VideoResolutionPreset = VideoResolutionPreset.P720,
    val bitrateMbps: Float = 2.0f,
    val codec: VideoCodecOption = VideoCodecOption.H264,
    val removeAudio: Boolean = false,
    val rotationDegrees: Int = 0,
    val trimEnabled: Boolean = false,
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f,
    val editableMetadata: EditableVideoMetadata = EditableVideoMetadata(),
    val stripAllMetadata: Boolean = false,
    val isProcessing: Boolean = false,
    val progressPercent: Int = 0,
    val result: ConversionOutput? = null,
    val errorMessage: String? = null
)

class AksataViewModel(application: Application) : AndroidViewModel(application) {

    private val context get() = getApplication<Application>()
    private val historyDao = AksataDatabase.getInstance(application).historyDao()

    val historyItems: StateFlow<List<HistoryEntity>> = historyDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _docState = MutableStateFlow(DocumentUiState())
    val docState: StateFlow<DocumentUiState> = _docState.asStateFlow()

    private val _imageState = MutableStateFlow(ImageUiState())
    val imageState: StateFlow<ImageUiState> = _imageState.asStateFlow()

    private val _compressState = MutableStateFlow(CompressUiState())
    val compressState: StateFlow<CompressUiState> = _compressState.asStateFlow()

    private val _videoState = MutableStateFlow(VideoUiState())
    val videoState: StateFlow<VideoUiState> = _videoState.asStateFlow()

    private var activeVideoJob: Job? = null

    // --- Document Tool ---
    fun setDocumentFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = withContext(Dispatchers.IO) {
                uris.map { FileStorageHelper.inspectUri(context, it) }
            }
            val targets = DocumentConverterEngine.availableTargetsFor(inspected)
            _docState.update {
                it.copy(
                    selectedFiles = inspected,
                    availableTargets = targets,
                    selectedTarget = targets.firstOrNull(),
                    result = null,
                    errorMessage = null
                )
            }
        }
    }

    fun selectDocumentTarget(target: DocumentTargetFormat) {
        _docState.update { it.copy(selectedTarget = target, errorMessage = null) }
    }

    fun clearDocumentSelection() {
        _docState.value = DocumentUiState()
    }

    fun convertDocument() {
        val state = _docState.value
        val target = state.selectedTarget ?: return
        if (state.selectedFiles.isEmpty() || state.isProcessing) return

        viewModelScope.launch {
            _docState.update { it.copy(isProcessing = true, errorMessage = null, result = null) }
            runCatching {
                DocumentConverterEngine.convert(context, state.selectedFiles, target)
            }.onSuccess { output ->
                recordHistory(output)
                _docState.update { it.copy(isProcessing = false, result = output) }
            }.onFailure { err ->
                _docState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = err.message ?: "Gagal mengonversi dokumen."
                    )
                }
            }
        }
    }

    // --- Image Tool ---
    fun setImageFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = withContext(Dispatchers.IO) {
                uris.map { FileStorageHelper.inspectUri(context, it) }
            }
            _imageState.update {
                it.copy(selectedFiles = inspected, result = null, errorMessage = null)
            }
        }
    }

    fun updateImageConfig(
        format: ImageTargetFormat = _imageState.value.targetFormat,
        quality: Int = _imageState.value.quality,
        resizeOption: ImageResizeOption = _imageState.value.resizeOption,
        whiteBg: Boolean = _imageState.value.whiteBackgroundForJpg
    ) {
        _imageState.update {
            it.copy(
                targetFormat = format,
                quality = quality,
                resizeOption = resizeOption,
                whiteBackgroundForJpg = whiteBg,
                errorMessage = null
            )
        }
    }

    fun clearImageSelection() {
        _imageState.value = ImageUiState()
    }

    fun convertImages() {
        val state = _imageState.value
        if (state.selectedFiles.isEmpty() || state.isProcessing) return

        viewModelScope.launch {
            _imageState.update { it.copy(isProcessing = true, errorMessage = null, result = null) }
            runCatching {
                ImageConverterEngine.convert(
                    context = context,
                    files = state.selectedFiles,
                    targetFormat = state.targetFormat,
                    quality = state.quality,
                    resizeOption = state.resizeOption,
                    whiteBackgroundForJpg = state.whiteBackgroundForJpg
                )
            }.onSuccess { output ->
                recordHistory(output)
                _imageState.update { it.copy(isProcessing = false, result = output) }
            }.onFailure { err ->
                _imageState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = err.message ?: "Gagal mengonversi gambar."
                    )
                }
            }
        }
    }

    // --- Compress Tool ---
    fun setCompressMode(mode: CompressMode) {
        _compressState.update {
            CompressUiState(mode = mode, strength = it.strength)
        }
    }

    fun setCompressFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = withContext(Dispatchers.IO) {
                uris.map { FileStorageHelper.inspectUri(context, it) }
            }
            val currentMode = _compressState.value.mode
            val zipEntries = if (currentMode == CompressMode.EXTRACT_ZIP && inspected.isNotEmpty()) {
                runCatching {
                    FileCompressorEngine.inspectZipEntries(context, inspected.first())
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val suggestedName = if (inspected.size == 1) {
                "${inspected.first().displayName.substringBeforeLast('.')}_arsip"
            } else {
                "Aksata_${inspected.size}_File"
            }
            _compressState.update {
                it.copy(
                    selectedFiles = inspected,
                    archiveName = suggestedName,
                    zipPreviewEntries = zipEntries,
                    result = null,
                    extractedOutputs = emptyList(),
                    errorMessage = null
                )
            }
        }
    }

    fun updateCompressSettings(
        archiveName: String = _compressState.value.archiveName,
        strength: CompressionStrength = _compressState.value.strength
    ) {
        _compressState.update {
            it.copy(archiveName = archiveName, strength = strength, errorMessage = null)
        }
    }

    fun runCompression() {
        val state = _compressState.value
        if (state.selectedFiles.isEmpty() || state.isProcessing) return

        viewModelScope.launch {
            _compressState.update {
                it.copy(isProcessing = true, errorMessage = null, result = null, extractedOutputs = emptyList())
            }
            when (state.mode) {
                CompressMode.CREATE_ZIP -> {
                    runCatching {
                        FileCompressorEngine.createZipArchive(
                            context = context,
                            files = state.selectedFiles,
                            archiveName = state.archiveName,
                            strength = state.strength
                        )
                    }.onSuccess { out ->
                        recordHistory(out)
                        _compressState.update { it.copy(isProcessing = false, result = out) }
                    }.onFailure { err ->
                        _compressState.update {
                            it.copy(isProcessing = false, errorMessage = err.message ?: "Gagal membuat arsip ZIP.")
                        }
                    }
                }
                CompressMode.SMART_SHRINK -> {
                    runCatching {
                        FileCompressorEngine.smartCompressSingleFile(
                            context = context,
                            file = state.selectedFiles.first(),
                            strength = state.strength
                        )
                    }.onSuccess { out ->
                        recordHistory(out)
                        _compressState.update { it.copy(isProcessing = false, result = out) }
                    }.onFailure { err ->
                        _compressState.update {
                            it.copy(isProcessing = false, errorMessage = err.message ?: "Gagal mengompres file.")
                        }
                    }
                }
                CompressMode.EXTRACT_ZIP -> {
                    runCatching {
                        FileCompressorEngine.extractZipToFolder(context, state.selectedFiles.first())
                    }.onSuccess { items ->
                        items.forEach { recordHistory(it) }
                        _compressState.update {
                            it.copy(isProcessing = false, extractedOutputs = items)
                        }
                    }.onFailure { err ->
                        _compressState.update {
                            it.copy(isProcessing = false, errorMessage = err.message ?: "Gagal mengekstrak ZIP.")
                        }
                    }
                }
            }
        }
    }

    // --- Video & Metadata Tool ---
    fun setVideoFile(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val picked = FileStorageHelper.inspectUri(context, uri)
                    Mp4MetadataEditor.inspectVideo(context, picked)
                }
            }.onSuccess { info ->
                _videoState.update {
                    it.copy(
                        videoInfo = info,
                        editableMetadata = EditableVideoMetadata(
                            title = info.title,
                            artist = info.artist,
                            album = info.album,
                            year = info.year,
                            comment = info.comment
                        ),
                        trimStartFraction = 0f,
                        trimEndFraction = 1f,
                        progressPercent = 0,
                        result = null,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _videoState.update {
                    it.copy(errorMessage = err.message ?: "Tidak dapat membaca metadata video.")
                }
            }
        }
    }

    fun updateVideoOptions(
        metadataOnlyMode: Boolean = _videoState.value.metadataOnlyMode,
        resolutionPreset: VideoResolutionPreset = _videoState.value.resolutionPreset,
        bitrateMbps: Float = _videoState.value.bitrateMbps,
        codec: VideoCodecOption = _videoState.value.codec,
        removeAudio: Boolean = _videoState.value.removeAudio,
        rotationDegrees: Int = _videoState.value.rotationDegrees,
        trimEnabled: Boolean = _videoState.value.trimEnabled,
        trimStartFraction: Float = _videoState.value.trimStartFraction,
        trimEndFraction: Float = _videoState.value.trimEndFraction,
        stripAllMetadata: Boolean = _videoState.value.stripAllMetadata
    ) {
        val syncedBitrate = if (resolutionPreset != _videoState.value.resolutionPreset) {
            resolutionPreset.defaultBitrateBps / 1_000_000f
        } else {
            bitrateMbps
        }
        _videoState.update {
            it.copy(
                metadataOnlyMode = metadataOnlyMode,
                resolutionPreset = resolutionPreset,
                bitrateMbps = syncedBitrate.coerceIn(0.4f, 8.0f),
                codec = codec,
                removeAudio = removeAudio,
                rotationDegrees = rotationDegrees,
                trimEnabled = trimEnabled,
                trimStartFraction = trimStartFraction,
                trimEndFraction = trimEndFraction,
                stripAllMetadata = stripAllMetadata,
                errorMessage = null
            )
        }
    }

    fun updateEditableVideoMetadata(meta: EditableVideoMetadata) {
        _videoState.update { it.copy(editableMetadata = meta, errorMessage = null) }
    }

    fun processVideo() {
        val state = _videoState.value
        val info = state.videoInfo ?: return
        if (state.isProcessing) return

        activeVideoJob?.cancel()
        activeVideoJob = viewModelScope.launch {
            _videoState.update {
                it.copy(isProcessing = true, progressPercent = 0, errorMessage = null, result = null)
            }
            runCatching {
                if (state.metadataOnlyMode) {
                    VideoCompressorEngine.saveMetadataOnly(
                        context = context,
                        videoInfo = info,
                        metadata = state.editableMetadata,
                        stripMetadata = state.stripAllMetadata
                    )
                } else {
                    val trimStart = if (state.trimEnabled && info.durationMs > 1000L) {
                        (info.durationMs * state.trimStartFraction).toLong()
                    } else null
                    val trimEnd = if (state.trimEnabled && info.durationMs > 1000L) {
                        (info.durationMs * state.trimEndFraction).toLong()
                    } else null

                    VideoCompressorEngine.compressAndApplyMetadata(
                        context = context,
                        videoInfo = info,
                        resolutionPreset = state.resolutionPreset,
                        bitrateBps = (state.bitrateMbps * 1_000_000f).toInt(),
                        codec = state.codec,
                        removeAudio = state.removeAudio,
                        rotationDegrees = state.rotationDegrees,
                        trimStartMs = trimStart,
                        trimEndMs = trimEnd,
                        metadata = state.editableMetadata,
                        stripMetadata = state.stripAllMetadata,
                        onProgress = { pct ->
                            _videoState.update { it.copy(progressPercent = pct) }
                        }
                    )
                }
            }.onSuccess { output ->
                recordHistory(output)
                _videoState.update { it.copy(isProcessing = false, progressPercent = 100, result = output) }
            }.onFailure { err ->
                if (err is CancellationException) {
                    _videoState.update {
                        it.copy(isProcessing = false, progressPercent = 0, errorMessage = "Proses dibatalkan.")
                    }
                } else {
                    _videoState.update {
                        it.copy(
                            isProcessing = false,
                            progressPercent = 0,
                            errorMessage = err.message ?: "Gagal memproses video."
                        )
                    }
                }
            }
        }
    }

    fun cancelVideoProcessing() {
        activeVideoJob?.cancel()
        activeVideoJob = null
    }

    // --- History ---
    fun deleteHistoryItem(item: HistoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(item.filePath).delete() }
            historyDao.deleteById(item.id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            FileStorageHelper.getOutputDirectory(context).listFiles()?.forEach { it.delete() }
            historyDao.clearAll()
        }
    }

    private suspend fun recordHistory(output: ConversionOutput) {
        withContext(Dispatchers.IO) {
            historyDao.insert(
                HistoryEntity(
                    fileName = output.fileName,
                    filePath = output.filePath,
                    mimeType = output.mimeType,
                    categoryName = output.category.label,
                    originalSizeBytes = output.originalSizeBytes,
                    outputSizeBytes = output.outputSizeBytes,
                    summary = output.summary
                )
            )
        }
    }
}
