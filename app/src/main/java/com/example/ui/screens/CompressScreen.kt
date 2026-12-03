package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CompressionStrength
import com.example.engine.FileStorageHelper
import com.example.ui.CompressMode
import com.example.ui.CompressUiState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FilePickerBox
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompressScreen(
    state: CompressUiState,
    onModeChange: (CompressMode) -> Unit,
    onFilesPicked: (List<android.net.Uri>) -> Unit,
    onUpdateSettings: (String, CompressionStrength) -> Unit,
    onRunCompression: () -> Unit,
    modifier: Modifier = Modifier
) {
    val multiFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onFilesPicked(uris)
    }

    val singleFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onFilesPicked(listOf(uri))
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
                    title = "Kompresi File Cepat",
                    subtitle = "Arsipkan banyak file ke ZIP, perkecil ukuran PDF/Gambar langsung, atau ekstrak ZIP offline."
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompressMode.entries.forEach { mode ->
                        FlatSelectPill(
                            label = mode.label,
                            selected = state.mode == mode,
                            onClick = { onModeChange(mode) },
                            testTag = "compress_mode_${mode.name.lowercase()}"
                        )
                    }
                }
            }

            item {
                when (state.mode) {
                    CompressMode.CREATE_ZIP -> FilePickerBox(
                        title = "Pilih Banyak File untuk Arsip ZIP",
                        subtitle = "Gabungkan dokumen, foto, dan berkas lainnya menjadi satu file .zip",
                        buttonLabel = "Pilih File",
                        onPickClick = { multiFilePicker.launch(arrayOf("*/*")) },
                        testTag = "compress_pick_multi"
                    )
                    CompressMode.SMART_SHRINK -> FilePickerBox(
                        title = "Pilih PDF atau Gambar untuk Diperkecil",
                        subtitle = "Mengurangi ukuran file secara lokal tanpa mengubah format utama",
                        buttonLabel = "Pilih PDF / Gambar",
                        onPickClick = {
                            singleFilePicker.launch(arrayOf("application/pdf", "image/*"))
                        },
                        testTag = "compress_pick_single"
                    )
                    CompressMode.EXTRACT_ZIP -> FilePickerBox(
                        title = "Pilih Arsip ZIP untuk Diekstrak",
                        subtitle = "Lihat daftar isi arsip lalu ekstrak seluruh file secara lokal",
                        buttonLabel = "Pilih File .zip",
                        onPickClick = {
                            singleFilePicker.launch(arrayOf("application/zip", "application/x-zip-compressed"))
                        },
                        testTag = "compress_pick_zip"
                    )
                }
            }

            if (state.selectedFiles.isNotEmpty()) {
                item {
                    FlatSectionCard(borderColor = AksataBorder) {
                        Text(
                            text = "Berkas Terpilih (${state.selectedFiles.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = AksataInk
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        state.selectedFiles.forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.InsertDriveFile,
                                    contentDescription = null,
                                    tint = AksataRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = file.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AksataInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = FileStorageHelper.formatBytes(file.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AksataInkMuted
                                )
                            }
                        }
                    }
                }

                if (state.mode == CompressMode.CREATE_ZIP) {
                    item {
                        FlatSectionCard(borderColor = AksataBorder) {
                            Text(
                                text = "Nama Arsip Output",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = state.archiveName,
                                onValueChange = { onUpdateSettings(it, state.strength) },
                                singleLine = true,
                                suffix = { Text(".zip", style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AksataRed,
                                    unfocusedBorderColor = AksataBorder,
                                    cursorColor = AksataRed,
                                    focusedTextColor = AksataInk,
                                    unfocusedTextColor = AksataInk
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("compress_archive_name")
                            )
                        }
                    }
                }

                if (state.mode != CompressMode.EXTRACT_ZIP) {
                    item {
                        FlatSectionCard(borderColor = AksataBorder) {
                            Text(
                                text = "Tingkat Kompresi",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataInk
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompressionStrength.entries.forEach { level ->
                                    FlatSelectPill(
                                        label = level.label,
                                        selected = state.strength == level,
                                        onClick = { onUpdateSettings(state.archiveName, level) },
                                        testTag = "compress_level_${level.name.lowercase()}"
                                    )
                                }
                            }
                        }
                    }
                } else if (state.zipPreviewEntries.isNotEmpty()) {
                    item {
                        FlatSectionCard(borderColor = AksataBorder) {
                            Text(
                                text = "Isi Arsip (${state.zipPreviewEntries.size} file)",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            state.zipPreviewEntries.take(15).forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AksataInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = FileStorageHelper.formatBytes(entry.uncompressedSize),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AksataInkMuted
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    if (state.isProcessing) {
                        FlatSectionCard(borderColor = AksataRed) {
                            Text(
                                text = "Memproses berkas secara lokal...",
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
                        val actionLabel = when (state.mode) {
                            CompressMode.CREATE_ZIP -> "Buat Arsip ZIP"
                            CompressMode.SMART_SHRINK -> "Kompres File Sekarang"
                            CompressMode.EXTRACT_ZIP -> "Ekstrak Semua File"
                        }
                        FlatPrimaryButton(
                            text = actionLabel,
                            icon = if (state.mode == CompressMode.EXTRACT_ZIP) Icons.Filled.FolderZip else Icons.Filled.Archive,
                            onClick = onRunCompression,
                            testTag = "compress_execute_button"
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

            if (state.extractedOutputs.isNotEmpty()) {
                item {
                    Text(
                        text = "Hasil Ekstraksi (${state.extractedOutputs.size} file)",
                        style = MaterialTheme.typography.titleMedium,
                        color = AksataInk
                    )
                }
                items(state.extractedOutputs, key = { it.filePath }) { extracted ->
                    ResultOutputCard(output = extracted)
                }
            }
        }
    }
}
