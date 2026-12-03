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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ImageResizeOption
import com.example.data.ImageTargetFormat
import com.example.engine.FileStorageHelper
import com.example.ui.ImageUiState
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
import com.example.ui.theme.AksataWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageScreen(
    state: ImageUiState,
    onImagesPicked: (List<android.net.Uri>) -> Unit,
    onUpdateConfig: (ImageTargetFormat, Int, ImageResizeOption, Boolean) -> Unit,
    onClearFiles: () -> Unit,
    onConvert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) onImagesPicked(uris)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImagesPicked(uris)
    }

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
                    title = "Konversi Gambar Offline",
                    subtitle = "Ubah format ke JPG, PNG, WEBP, atau PDF sekaligus bersihkan metadata EXIF kamera."
                )
            }

            item {
                FilePickerBox(
                    title = "Pilih Gambar dari Galeri",
                    subtitle = "Mendukung pilihan banyak gambar sekaligus (JPG, PNG, WEBP)",
                    buttonLabel = "Buka Galeri Foto",
                    onPickClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    testTag = "img_pick_gallery"
                )
            }

            item {
                FlatOutlinedButton(
                    text = "Pilih Gambar dari Manajer File (BMP/Lainnya)",
                    icon = Icons.Filled.FolderOpen,
                    onClick = { filePicker.launch(arrayOf("image/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "img_pick_files"
                )
            }

            if (state.selectedFiles.isNotEmpty()) {
                item {
                    FlatSectionCard(borderColor = AksataBorder) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val totalSize = state.selectedFiles.sumOf { it.sizeBytes }
                            Text(
                                text = "${state.selectedFiles.size} Gambar (${FileStorageHelper.formatBytes(totalSize)})",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataInk
                            )
                            IconButton(
                                onClick = onClearFiles,
                                modifier = Modifier.testTag("img_clear_files")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Hapus pilihan gambar",
                                    tint = AksataRed
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.selectedFiles, key = { it.uri.toString() }) { picked ->
                                AsyncImage(
                                    model = picked.uri,
                                    contentDescription = picked.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, AksataBorder, RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }

                item {
                    FlatSectionCard(borderColor = AksataBorder) {
                        Text(
                            text = "Format Output",
                            style = MaterialTheme.typography.titleSmall,
                            color = AksataInk
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageTargetFormat.entries.forEach { fmt ->
                                FlatSelectPill(
                                    label = fmt.label,
                                    selected = state.targetFormat == fmt,
                                    onClick = {
                                        onUpdateConfig(fmt, state.quality, state.resizeOption, state.whiteBackgroundForJpg)
                                    },
                                    testTag = "img_format_${fmt.ext}"
                                )
                            }
                        }

                        if (state.targetFormat == ImageTargetFormat.JPG || state.targetFormat == ImageTargetFormat.WEBP) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kualitas Kompresi",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AksataInk
                                )
                                Text(
                                    text = "${state.quality}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AksataRed
                                )
                            }
                            Slider(
                                value = state.quality.toFloat(),
                                onValueChange = { v ->
                                    onUpdateConfig(
                                        state.targetFormat,
                                        v.roundToInt(),
                                        state.resizeOption,
                                        state.whiteBackgroundForJpg
                                    )
                                },
                                valueRange = 15f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AksataRed,
                                    activeTrackColor = AksataRed,
                                    inactiveTrackColor = AksataRoseSoft
                                ),
                                modifier = Modifier.testTag("img_quality_slider")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Batas Resolusi",
                            style = MaterialTheme.typography.titleSmall,
                            color = AksataInk
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageResizeOption.entries.forEach { opt ->
                                FlatSelectPill(
                                    label = opt.label,
                                    selected = state.resizeOption == opt,
                                    onClick = {
                                        onUpdateConfig(state.targetFormat, state.quality, opt, state.whiteBackgroundForJpg)
                                    },
                                    testTag = "img_resize_${opt.name.lowercase()}"
                                )
                            }
                        }

                        if (state.targetFormat == ImageTargetFormat.JPG) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Isi Latar Putih (PNG Transparan)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AksataInk
                                    )
                                    Text(
                                        text = "Nonaktifkan untuk latar hitam saat konversi ke JPG",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AksataInkMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = state.whiteBackgroundForJpg,
                                    onCheckedChange = { checked ->
                                        onUpdateConfig(state.targetFormat, state.quality, state.resizeOption, checked)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = AksataWhite,
                                        checkedTrackColor = AksataRed,
                                        uncheckedThumbColor = AksataRed,
                                        uncheckedTrackColor = AksataWhite
                                    )
                                )
                            }
                        }
                    }
                }

                item {
                    if (state.isProcessing) {
                        FlatSectionCard(borderColor = AksataRed) {
                            Text(
                                text = "Mengonversi gambar secara lokal...",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataRed
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = AksataRed,
                                trackColor = AksataRoseSoft
                            )
                        }
                    } else {
                        FlatPrimaryButton(
                            text = "Konversi ke ${state.targetFormat.label}",
                            icon = Icons.Filled.Transform,
                            onClick = onConvert,
                            testTag = "img_convert_button"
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
