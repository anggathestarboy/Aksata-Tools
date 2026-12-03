package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.FileStorageHelper
import com.example.ui.DocumentUiState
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentScreen(
    state: DocumentUiState,
    onFilesPicked: (List<android.net.Uri>) -> Unit,
    onSelectTarget: (com.example.data.DocumentTargetFormat) -> Unit,
    onClearFiles: () -> Unit,
    onConvert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onFilesPicked(uris)
    }

    val photoToPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) onFilesPicked(uris)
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
                    title = "Konversi Dokumen Offline",
                    subtitle = "Mendukung Word (.docx), PDF, TXT, Markdown, HTML, serta gabung gambar menjadi PDF."
                )
            }

            item {
                FilePickerBox(
                    title = "Pilih Dokumen dari Perangkat",
                    subtitle = "DOCX, PDF, TXT, MD, HTML (atau banyak gambar untuk digabung)",
                    buttonLabel = "Pilih File Dokumen",
                    onPickClick = {
                        docPicker.launch(
                            arrayOf(
                                "application/pdf",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "text/plain",
                                "text/markdown",
                                "text/html",
                                "image/*"
                            )
                        )
                    },
                    testTag = "doc_pick_button"
                )
            }

            item {
                FlatOutlinedButton(
                    text = "Atau Pilih Foto dari Galeri -> Gabung ke PDF",
                    icon = Icons.Filled.Image,
                    onClick = {
                        photoToPdfPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "doc_pick_photos_button"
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
                            Text(
                                text = "File Terpilih (${state.selectedFiles.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = AksataInk
                            )
                            IconButton(
                                onClick = onClearFiles,
                                modifier = Modifier.testTag("doc_clear_files")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Hapus pilihan file",
                                    tint = AksataRed
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        state.selectedFiles.forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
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

                item {
                    FlatSectionCard(borderColor = AksataBorder) {
                        Text(
                            text = "Format Output Target",
                            style = MaterialTheme.typography.titleSmall,
                            color = AksataInk
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.availableTargets.forEach { target ->
                                FlatSelectPill(
                                    label = target.label,
                                    selected = state.selectedTarget == target,
                                    onClick = { onSelectTarget(target) },
                                    testTag = "doc_target_${target.ext}"
                                )
                            }
                        }
                    }
                }

                item {
                    if (state.isProcessing) {
                        FlatSectionCard(borderColor = AksataRed) {
                            Text(
                                text = "Memproses konversi secara lokal...",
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
                            text = "Konversi Sekarang",
                            icon = Icons.Filled.Sync,
                            enabled = state.selectedTarget != null,
                            onClick = onConvert,
                            testTag = "doc_convert_button"
                        )
                    }
                }
            }

            state.errorMessage?.let { error ->
                item {
                    ErrorBanner(message = error)
                }
            }

            state.result?.let { output ->
                item {
                    ResultOutputCard(output = output)
                }
            }
        }
    }
}
