package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.EditableVideoMetadata
import com.example.data.VideoCodecOption
import com.example.data.VideoResolutionPreset
import com.example.engine.FileStorageHelper
import com.example.ui.VideoUiState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FilePickerBox
import com.example.ui.components.FlatOutlinedButton
import com.example.ui.components.FlatPrimaryButton
import com.example.ui.components.FlatSectionCard
import com.example.ui.components.FlatSectionTitle
import com.example.ui.components.FlatSelectPill
import com.example.ui.components.ResultOutputCard
import com.example.ui.theme.AksataBorder
import com.example.ui.theme.AksataInk
import com.example.ui.theme.AksataInkMuted
import com.example.ui.theme.AksataRed
import com.example.ui.theme.AksataRoseSoft
import com.example.ui.theme.AksataSurfaceSubtle
import com.example.ui.theme.AksataWhite
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoScreen(
    state: VideoUiState,
    onVideoPicked: (android.net.Uri?) -> Unit,
    onUpdateOptions: (
        metadataOnlyMode: Boolean,
        resolutionPreset: VideoResolutionPreset,
        bitrateMbps: Float,
        codec: VideoCodecOption,
        removeAudio: Boolean,
        rotationDegrees: Int,
        trimEnabled: Boolean,
        trimStart: Float,
        trimEnd: Float,
        stripAllMetadata: Boolean
    ) -> Unit,
    onUpdateMetadata: (EditableVideoMetadata) -> Unit,
    onProcessVideo: () -> Unit,
    onCancelProcessing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> onVideoPicked(uri) }

    val videoDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> onVideoPicked(uri) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AksataWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FlatSectionTitle(
                    title = "Kompresi Video & Metadata Lokal",
                    subtitle = "Perkecil resolusi/bitrate MP4 atau sunting metadata (Judul, Artis, Album, Tahun) langsung di perangkat."
                )
            }

            item {
                FilePickerBox(
                    title = "Pilih Video dari Galeri",
                    subtitle = "Pemrosesan video 100% lokal dengan Media3 Transformer",
                    buttonLabel = "Pilih Video Galeri",
                    onPickClick = {
                        videoGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    testTag = "video_pick_gallery"
                )
            }

            item {
                FlatOutlinedButton(
                    text = "Pilih File Video dari Penyimpanan",
                    icon = Icons.Filled.FolderOpen,
                    onClick = { videoDocPicker.launch(arrayOf("video/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "video_pick_file"
                )
            }

            state.videoInfo?.let { info ->
                item {
                    FlatSectionCard(borderColor = AksataBorder) {
                        Text(
                            text = info.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = AksataInk
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AksataSurfaceSubtle, RoundedCornerShape(8.dp))
                                .border(1.dp, AksataBorder, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SpecMetric("Ukuran", FileStorageHelper.formatBytes(info.sizeBytes))
                            SpecMetric("Resolusi", if (info.width > 0) "${info.width}×${info.height}" else "-")
                            SpecMetric("Durasi", formatDurationMs(info.durationMs))
                            SpecMetric(
                                "Bitrate",
                                if (info.bitrateBps > 0) String.format(Locale.US, "%.1f Mbps", info.bitrateBps / 1_000_000f) else "-"
                            )
                        }
                    }
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlatSelectPill(
                            label = "Kompresi + Metadata",
                            selected = !state.metadataOnlyMode,
                            onClick = {
                                onUpdateOptions(
                                    false,
                                    state.resolutionPreset,
                                    state.bitrateMbps,
                                    state.codec,
                                    state.removeAudio,
                                    state.rotationDegrees,
                                    state.trimEnabled,
                                    state.trimStartFraction,
                                    state.trimEndFraction,
                                    state.stripAllMetadata
                                )
                            },
                            testTag = "video_mode_compress"
                        )
                        FlatSelectPill(
                            label = "Edit Metadata Saja (Instan)",
                            selected = state.metadataOnlyMode,
                            onClick = {
                                onUpdateOptions(
                                    true,
                                    state.resolutionPreset,
                                    state.bitrateMbps,
                                    state.codec,
                                    state.removeAudio,
                                    state.rotationDegrees,
                                    state.trimEnabled,
                                    state.trimStartFraction,
                                    state.trimEndFraction,
                                    state.stripAllMetadata
                                )
                            },
                            testTag = "video_mode_metadata_only"
                        )
                    }
                }

                if (!state.metadataOnlyMode) {
                    item {
                        FlatSectionCard(borderColor = AksataBorder) {
                            Text(
                                text = "Pengaturan Kompresi Video",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataInk
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Resolusi Target",
                                style = MaterialTheme.typography.bodySmall,
                                color = AksataInkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VideoResolutionPreset.entries.forEach { preset ->
                                    FlatSelectPill(
                                        label = preset.label,
                                        selected = state.resolutionPreset == preset,
                                        onClick = {
                                            onUpdateOptions(
                                                state.metadataOnlyMode,
                                                preset,
                                                state.bitrateMbps,
                                                state.codec,
                                                state.removeAudio,
                                                state.rotationDegrees,
                                                state.trimEnabled,
                                                state.trimStartFraction,
                                                state.trimEndFraction,
                                                state.stripAllMetadata
                                            )
                                        },
                                        testTag = "video_res_${preset.name.lowercase()}"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Target Bitrate",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AksataInk
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f Mbps", state.bitrateMbps),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AksataRed
                                )
                            }
                            Slider(
                                value = state.bitrateMbps,
                                onValueChange = { mbps ->
                                    onUpdateOptions(
                                        state.metadataOnlyMode,
                                        state.resolutionPreset,
                                        mbps,
                                        state.codec,
                                        state.removeAudio,
                                        state.rotationDegrees,
                                        state.trimEnabled,
                                        state.trimStartFraction,
                                        state.trimEndFraction,
                                        state.stripAllMetadata
                                    )
                                },
                                valueRange = 0.4f..6.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AksataRed,
                                    activeTrackColor = AksataRed,
                                    inactiveTrackColor = AksataRoseSoft
                                ),
                                modifier = Modifier.testTag("video_bitrate_slider")
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Codec Video",
                                style = MaterialTheme.typography.bodySmall,
                                color = AksataInkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VideoCodecOption.entries.forEach { codec ->
                                    FlatSelectPill(
                                        label = codec.label,
                                        selected = state.codec == codec,
                                        onClick = {
                                            onUpdateOptions(
                                                state.metadataOnlyMode,
                                                state.resolutionPreset,
                                                state.bitrateMbps,
                                                codec,
                                                state.removeAudio,
                                                state.rotationDegrees,
                                                state.trimEnabled,
                                                state.trimStartFraction,
                                                state.trimEndFraction,
                                                state.stripAllMetadata
                                            )
                                        },
                                        testTag = "video_codec_${codec.name.lowercase()}"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Rotasi Video",
                                style = MaterialTheme.typography.bodySmall,
                                color = AksataInkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 90, 180, 270).forEach { deg ->
                                    FlatSelectPill(
                                        label = "${deg}°",
                                        selected = state.rotationDegrees == deg,
                                        onClick = {
                                            onUpdateOptions(
                                                state.metadataOnlyMode,
                                                state.resolutionPreset,
                                                state.bitrateMbps,
                                                state.codec,
                                                state.removeAudio,
                                                deg,
                                                state.trimEnabled,
                                                state.trimStartFraction,
                                                state.trimEndFraction,
                                                state.stripAllMetadata
                                            )
                                        },
                                        testTag = "video_rotate_$deg"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Hapus Trek Audio (Mute)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AksataInk
                                    )
                                    Text(
                                        text = "Menghemat ukuran lebih lanjut jika audio tidak dibutuhkan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AksataInkMuted
                                    )
                                }
                                Switch(
                                    checked = state.removeAudio,
                                    onCheckedChange = { checked ->
                                        onUpdateOptions(
                                            state.metadataOnlyMode,
                                            state.resolutionPreset,
                                            state.bitrateMbps,
                                            state.codec,
                                            checked,
                                            state.rotationDegrees,
                                            state.trimEnabled,
                                            state.trimStartFraction,
                                            state.trimEndFraction,
                                            state.stripAllMetadata
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = AksataWhite,
                                        checkedTrackColor = AksataRed,
                                        uncheckedThumbColor = AksataRed,
                                        uncheckedTrackColor = AksataWhite
                                    )
                                )
                            }

                            if (info.durationMs > 2000L) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Potong Durasi (Trim)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AksataInk
                                    )
                                    Switch(
                                        checked = state.trimEnabled,
                                        onCheckedChange = { checked ->
                                            onUpdateOptions(
                                                state.metadataOnlyMode,
                                                state.resolutionPreset,
                                                state.bitrateMbps,
                                                state.codec,
                                                state.removeAudio,
                                                state.rotationDegrees,
                                                checked,
                                                state.trimStartFraction,
                                                state.trimEndFraction,
                                                state.stripAllMetadata
                                            )
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AksataWhite,
                                            checkedTrackColor = AksataRed,
                                            uncheckedThumbColor = AksataRed,
                                            uncheckedTrackColor = AksataWhite
                                        )
                                    )
                                }

                                if (state.trimEnabled) {
                                    val startMs = (info.durationMs * state.trimStartFraction).toLong()
                                    val endMs = (info.durationMs * state.trimEndFraction).toLong()
                                    Text(
                                        text = "${formatDurationMs(startMs)}  —  ${formatDurationMs(endMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AksataRed
                                    )
                                    RangeSlider(
                                        value = state.trimStartFraction..state.trimEndFraction,
                                        onValueChange = { range ->
                                            val start = range.start.coerceAtMost(range.endInclusive - 0.05f).coerceAtLeast(0f)
                                            val end = range.endInclusive.coerceAtLeast(start + 0.05f).coerceAtMost(1f)
                                            onUpdateOptions(
                                                state.metadataOnlyMode,
                                                state.resolutionPreset,
                                                state.bitrateMbps,
                                                state.codec,
                                                state.removeAudio,
                                                state.rotationDegrees,
                                                state.trimEnabled,
                                                start,
                                                end,
                                                state.stripAllMetadata
                                            )
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = AksataRed,
                                            activeTrackColor = AksataRed,
                                            inactiveTrackColor = AksataRoseSoft
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    FlatSectionCard(borderColor = AksataBorder) {
                        Text(
                            text = "Pengeditan Metadata MP4 Lokal",
                            style = MaterialTheme.typography.titleSmall,
                            color = AksataInk
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hapus Semua Metadata (Privasi)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AksataInk
                                )
                                Text(
                                    text = "Menghapus atom tag udta/meta dari file MP4",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AksataInkMuted
                                )
                            }
                            Switch(
                                checked = state.stripAllMetadata,
                                onCheckedChange = { checked ->
                                    onUpdateOptions(
                                        state.metadataOnlyMode,
                                        state.resolutionPreset,
                                        state.bitrateMbps,
                                        state.codec,
                                        state.removeAudio,
                                        state.rotationDegrees,
                                        state.trimEnabled,
                                        state.trimStartFraction,
                                        state.trimEndFraction,
                                        checked
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AksataWhite,
                                    checkedTrackColor = AksataRed,
                                    uncheckedThumbColor = AksataRed,
                                    uncheckedTrackColor = AksataWhite
                                ),
                                modifier = Modifier.testTag("video_strip_metadata_switch")
                            )
                        }

                        if (!state.stripAllMetadata) {
                            Spacer(modifier = Modifier.height(10.dp))
                            MetadataInputField(
                                label = "Judul Video (Title)",
                                value = state.editableMetadata.title,
                                onValueChange = { onUpdateMetadata(state.editableMetadata.copy(title = it)) },
                                testTag = "meta_input_title"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            MetadataInputField(
                                label = "Pembuat / Artis (Artist)",
                                value = state.editableMetadata.artist,
                                onValueChange = { onUpdateMetadata(state.editableMetadata.copy(artist = it)) },
                                testTag = "meta_input_artist"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetadataInputField(
                                    label = "Album / Proyek",
                                    value = state.editableMetadata.album,
                                    onValueChange = { onUpdateMetadata(state.editableMetadata.copy(album = it)) },
                                    modifier = Modifier.weight(1.4f),
                                    testTag = "meta_input_album"
                                )
                                MetadataInputField(
                                    label = "Tahun",
                                    value = state.editableMetadata.year,
                                    onValueChange = { onUpdateMetadata(state.editableMetadata.copy(year = it)) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "meta_input_year"
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MetadataInputField(
                                label = "Catatan / Deskripsi",
                                value = state.editableMetadata.comment,
                                onValueChange = { onUpdateMetadata(state.editableMetadata.copy(comment = it)) },
                                testTag = "meta_input_comment"
                            )
                        }
                    }
                }

                item {
                    if (state.isProcessing) {
                        FlatSectionCard(borderColor = AksataRed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (state.metadataOnlyMode) "Menulis metadata MP4..." else "Mengompres video secara lokal...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AksataRed
                                )
                                if (!state.metadataOnlyMode) {
                                    Text(
                                        text = "${state.progressPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AksataRed
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (state.metadataOnlyMode) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = AksataRed,
                                    trackColor = AksataRoseSoft
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = AksataRed,
                                    trackColor = AksataRoseSoft
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            FlatOutlinedButton(
                                text = "Batalkan Proses",
                                onClick = onCancelProcessing,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "video_cancel_button"
                            )
                        }
                    } else {
                        FlatPrimaryButton(
                            text = if (state.metadataOnlyMode) "Simpan Metadata MP4" else "Kompres & Simpan Video",
                            icon = if (state.metadataOnlyMode) Icons.Filled.Save else Icons.Filled.VideoSettings,
                            onClick = onProcessVideo,
                            testTag = "video_process_button"
                        )
                    }
                }
            }

            state.errorMessage?.let { error ->
                item { ErrorBanner(message = error) }
            }

            state.result?.let { output ->
                item { ResultOutputCard(output = output) }
            }
        }
    }
}

@Composable
private fun SpecMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AksataInkMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = AksataInk
        )
    }
}

@Composable
private fun MetadataInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AksataRed,
            unfocusedBorderColor = AksataBorder,
            focusedLabelColor = AksataRed,
            unfocusedLabelColor = AksataInkMuted,
            cursorColor = AksataRed,
            focusedTextColor = AksataInk,
            unfocusedTextColor = AksataInk
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    )
}

private fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
