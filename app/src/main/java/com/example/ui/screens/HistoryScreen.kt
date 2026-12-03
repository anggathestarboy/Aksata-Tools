package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.history.HistoryEntity
import com.example.engine.FileStorageHelper
import com.example.ui.components.FlatOutlinedButton
import com.example.ui.components.FlatSectionCard
import com.example.ui.components.FlatSectionTitle
import com.example.ui.components.openLocalFile
import com.example.ui.components.shareLocalFile
import com.example.ui.theme.AksataBorder
import com.example.ui.theme.AksataInk
import com.example.ui.theme.AksataInkMuted
import com.example.ui.theme.AksataRed
import com.example.ui.theme.AksataSurfaceSubtle
import com.example.ui.theme.AksataWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    items: List<HistoryEntity>,
    onDeleteItem: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingSaveItem by remember { mutableStateOf<HistoryEntity?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val item = pendingSaveItem
        if (destUri != null && item != null) {
            val ok = FileStorageHelper.exportFileToUri(context, item.filePath, destUri)
            Toast.makeText(
                context,
                if (ok) "File disimpan ke perangkat." else "Gagal menyimpan file.",
                Toast.LENGTH_SHORT
            ).show()
        }
        pendingSaveItem = null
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlatSectionTitle(
                        title = "Riwayat Hasil Lokal",
                        subtitle = "${items.size} berkas tersimpan offline di perangkat",
                        modifier = Modifier.weight(1f)
                    )
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("history_clear_all")
                        ) {
                            Text(
                                text = "Hapus Semua",
                                style = MaterialTheme.typography.labelLarge,
                                color = AksataRed
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    FlatSectionCard(
                        borderColor = AksataBorder,
                        backgroundColor = AksataSurfaceSubtle
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = AksataInkMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Riwayat Lokal Kosong",
                                style = MaterialTheme.typography.titleMedium,
                                color = AksataInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Semua file hasil konversi dan kompresi akan muncul di sini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AksataInkMuted
                            )
                        }
                    }
                }
            } else {
                items(items, key = { it.id }) { item ->
                    HistoryItemCard(
                        item = item,
                        onSave = {
                            pendingSaveItem = item
                            saveLauncher.launch(item.fileName)
                        },
                        onOpen = { openLocalFile(context, item.filePath, item.mimeType) },
                        onShare = { shareLocalFile(context, item.filePath, item.mimeType) },
                        onDelete = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: HistoryEntity,
    onSave: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    FlatSectionCard(borderColor = AksataBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = AksataInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.categoryName} • ${item.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AksataInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("history_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Hapus riwayat",
                    tint = AksataRed
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${FileStorageHelper.formatBytes(item.originalSizeBytes)} -> ${FileStorageHelper.formatBytes(item.outputSizeBytes)}",
                style = MaterialTheme.typography.labelMedium,
                color = AksataRed
            )
            Text(
                text = formatter.format(Date(item.createdAtMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = AksataInkMuted
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlatOutlinedButton(
                text = "Simpan",
                icon = Icons.Filled.Download,
                onClick = onSave,
                modifier = Modifier.weight(1f)
            )
            FlatOutlinedButton(
                text = "Buka",
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = onOpen,
                modifier = Modifier.weight(1f)
            )
            FlatOutlinedButton(
                text = "Bagikan",
                icon = Icons.Filled.Share,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
