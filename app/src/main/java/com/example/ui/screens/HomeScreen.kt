package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.history.HistoryEntity
import com.example.engine.FileStorageHelper
import com.example.ui.components.FlatSectionCard
import com.example.ui.theme.AksataBorder
import com.example.ui.theme.AksataInk
import com.example.ui.theme.AksataInkMuted
import com.example.ui.theme.AksataRed
import com.example.ui.theme.AksataRedBorder
import com.example.ui.theme.AksataRoseSoft
import com.example.ui.theme.AksataSurfaceSubtle
import com.example.ui.theme.AksataWhite

@Composable
fun HomeScreen(
    recentHistory: List<HistoryEntity>,
    onOpenDocument: () -> Unit,
    onOpenImage: () -> Unit,
    onOpenCompress: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                BrandHeroHeader()
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Utilitas Offline",
                        style = MaterialTheme.typography.titleLarge,
                        color = AksataInk
                    )
                    Text(
                        text = "4 Modul Lokal",
                        style = MaterialTheme.typography.labelMedium,
                        color = AksataRed
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolGridCard(
                            title = "Konversi Dokumen",
                            description = "Word (.docx), PDF, TXT, HTML & Gambar",
                            badge = "DOCX • PDF",
                            icon = Icons.Filled.Description,
                            onClick = onOpenDocument,
                            testTag = "home_card_document",
                            modifier = Modifier.weight(1f)
                        )
                        ToolGridCard(
                            title = "Konversi Gambar",
                            description = "PNG, JPG, WEBP, PDF, atur kualitas & ukuran",
                            badge = "PNG • JPG",
                            icon = Icons.Filled.Image,
                            onClick = onOpenImage,
                            testTag = "home_card_image",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolGridCard(
                            title = "Kompresi File",
                            description = "Buat/ekstrak ZIP cepat & perkecil PDF/foto",
                            badge = "ZIP • PDF",
                            icon = Icons.Filled.FolderZip,
                            onClick = onOpenCompress,
                            testTag = "home_card_compress",
                            modifier = Modifier.weight(1f)
                        )
                        ToolGridCard(
                            title = "Video & Metadata",
                            description = "Kompres resolusi video & edit tag MP4 lokal",
                            badge = "MP4 • META",
                            icon = Icons.Filled.VideoSettings,
                            onClick = onOpenVideo,
                            testTag = "home_card_video",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Riwayat Lokal Terbaru",
                        style = MaterialTheme.typography.titleLarge,
                        color = AksataInk
                    )
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("home_view_all_history")
                    ) {
                        Text(
                            text = "Lihat Semua",
                            style = MaterialTheme.typography.labelLarge,
                            color = AksataRed
                        )
                    }
                }
            }

            if (recentHistory.isEmpty()) {
                item {
                    FlatSectionCard(
                        borderColor = AksataBorder,
                        backgroundColor = AksataSurfaceSubtle
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = AksataInkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Belum ada file diproses",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AksataInk
                                )
                                Text(
                                    text = "Pilih salah satu alat di atas untuk mengonversi atau mengompres file secara offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AksataInkMuted
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentHistory.take(4), key = { it.id }) { item ->
                    FlatSectionCard(
                        borderColor = AksataBorder,
                        backgroundColor = AksataWhite,
                        onClick = onOpenHistory
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = FileStorageHelper.formatBytes(item.outputSizeBytes),
                                style = MaterialTheme.typography.labelMedium,
                                color = AksataRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHeroHeader() {
    FlatSectionCard(
        borderColor = AksataRedBorder,
        backgroundColor = AksataWhite
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.aksata_gear_logo_1796290242573),
                contentDescription = "Ikon Gear Aksata Tools",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aksata Tools",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AksataInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Konversi & kompresi file cepat langsung di perangkat",
                    style = MaterialTheme.typography.bodySmall,
                    color = AksataInkMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = AksataBorder)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AksataRoseSoft,
                border = BorderStroke(1.dp, AksataRedBorder),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.OfflineBolt,
                        contentDescription = null,
                        tint = AksataRed,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "100% OFFLINE • PRIVASI LOKAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = AksataRed
                    )
                }
            }
            Text(
                text = "v1.0",
                style = MaterialTheme.typography.labelSmall,
                color = AksataInkMuted
            )
        }
    }
}

@Composable
private fun ToolGridCard(
    title: String,
    description: String,
    badge: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    FlatSectionCard(
        modifier = modifier.testTag(testTag),
        borderColor = AksataBorder,
        backgroundColor = AksataWhite,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(AksataRoseSoft, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = AksataRed,
                    modifier = Modifier.size(22.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = AksataRed,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = AksataInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = AksataInkMuted,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = AksataSurfaceSubtle,
            border = BorderStroke(1.dp, AksataBorder),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = AksataRed,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
