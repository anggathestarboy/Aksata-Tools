package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ConversionOutput
import com.example.engine.FileStorageHelper
import com.example.ui.theme.AksataBorder
import com.example.ui.theme.AksataInk
import com.example.ui.theme.AksataInkMuted
import com.example.ui.theme.AksataRed
import com.example.ui.theme.AksataRedBorder
import com.example.ui.theme.AksataRoseSoft
import com.example.ui.theme.AksataSurfaceSubtle
import com.example.ui.theme.AksataWhite

@Composable
fun FlatSectionCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AksataBorder,
    backgroundColor: Color = AksataWhite,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun FlatSectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AksataInk
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AksataInkMuted
            )
        }
    }
}

@Composable
fun FlatPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AksataRed,
            contentColor = AksataWhite,
            disabledContainerColor = AksataBorder,
            disabledContentColor = AksataInkMuted
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun FlatOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = ""
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (enabled) AksataRed else AksataBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AksataWhite,
            contentColor = AksataRed,
            disabledContentColor = AksataInkMuted
        ),
        elevation = null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FlatSelectPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = shape,
        color = if (selected) AksataRed else AksataWhite,
        border = BorderStroke(1.dp, if (selected) AksataRed else AksataBorder),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) AksataWhite else AksataInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FilePickerBox(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onPickClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "file_picker_box"
) {
    FlatSectionCard(
        modifier = modifier.testTag(testTag),
        borderColor = AksataRedBorder,
        backgroundColor = AksataRoseSoft,
        onClick = onPickClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AksataRed, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = buttonLabel,
                    tint = AksataWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AksataInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AksataInkMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = AksataWhite,
            border = BorderStroke(1.dp, AksataRed),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelLarge,
                color = AksataRed,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    FlatSectionCard(
        modifier = modifier,
        borderColor = AksataRed,
        backgroundColor = AksataRoseSoft
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Kesalahan",
                tint = AksataRed,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AksataRed
            )
        }
    }
}

@Composable
fun ResultOutputCard(
    output: ConversionOutput,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(output.mimeType)
    ) { destUri ->
        if (destUri != null) {
            val saved = FileStorageHelper.exportFileToUri(context, output.filePath, destUri)
            Toast.makeText(
                context,
                if (saved) "File berhasil disimpan ke perangkat." else "Gagal menyimpan file.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    FlatSectionCard(
        modifier = modifier.testTag("result_output_card"),
        borderColor = AksataRed,
        backgroundColor = AksataWhite
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Selesai",
                tint = AksataRed,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Selesai Diproses (Lokal)",
                style = MaterialTheme.typography.titleMedium,
                color = AksataRed
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = output.fileName,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = AksataInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = output.summary,
            style = MaterialTheme.typography.bodySmall,
            color = AksataInkMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AksataSurfaceSubtle, RoundedCornerShape(8.dp))
                .border(1.dp, AksataBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${FileStorageHelper.formatBytes(output.originalSizeBytes)}  ->  ${FileStorageHelper.formatBytes(output.outputSizeBytes)}",
                style = MaterialTheme.typography.labelMedium,
                color = AksataInk
            )
            val delta = FileStorageHelper.formatPercentDelta(output.originalSizeBytes, output.outputSizeBytes)
            if (delta.isNotEmpty()) {
                Text(
                    text = delta,
                    style = MaterialTheme.typography.labelSmall,
                    color = AksataRed
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlatOutlinedButton(
                text = "Simpan",
                icon = Icons.Filled.Download,
                onClick = { exportLauncher.launch(output.fileName) },
                modifier = Modifier.weight(1f),
                testTag = "save_output_button"
            )
            FlatOutlinedButton(
                text = "Buka",
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = { openLocalFile(context, output.filePath, output.mimeType) },
                modifier = Modifier.weight(1f),
                testTag = "open_output_button"
            )
            FlatOutlinedButton(
                text = "Bagikan",
                icon = Icons.Filled.Share,
                onClick = { shareLocalFile(context, output.filePath, output.mimeType) },
                modifier = Modifier.weight(1f),
                testTag = "share_output_button"
            )
        }
    }
}

fun openLocalFile(context: Context, filePath: String, mimeType: String) {
    val intent = FileStorageHelper.buildOpenIntent(context, filePath, mimeType)
    if (intent == null) {
        Toast.makeText(context, "File tidak ditemukan.", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Buka file dengan"))
    }.onFailure {
        Toast.makeText(context, "Tidak ada aplikasi untuk membuka format ini.", Toast.LENGTH_SHORT).show()
    }
}

fun shareLocalFile(context: Context, filePath: String, mimeType: String) {
    val intent = FileStorageHelper.buildShareIntent(context, filePath, mimeType)
    if (intent == null) {
        Toast.makeText(context, "File tidak ditemukan.", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Bagikan file"))
    }.onFailure {
        Toast.makeText(context, "Gagal membuka menu bagikan.", Toast.LENGTH_SHORT).show()
    }
}
