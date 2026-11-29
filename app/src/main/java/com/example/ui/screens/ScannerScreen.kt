package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import com.example.ui.theme.M2070Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PrinterProfileEntity
import com.example.data.ScanPresetType
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EcoEmerald
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.SamsungBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TonerAmber

@Composable
fun ScannerScreen(
    profile: PrinterProfileEntity?,
    scanPreset: ScanPresetType,
    scanTitle: String,
    scanDpi: Int,
    scanColorMode: String,
    scanFormat: String,
    scanContrast: Int,
    scanBrightness: Int,
    scanAutoDeskew: Boolean,
    isScanning: Boolean,
    scanProgress: Float,
    scannedBitmap: Bitmap?,
    lastSavedScanPath: String?,
    onSelectPreset: (ScanPresetType) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateDpi: (Int) -> Unit,
    onUpdateColorMode: (String) -> Unit,
    onUpdateFormat: (String) -> Unit,
    onUpdateContrast: (Int) -> Unit,
    onUpdateBrightness: (Int) -> Unit,
    onToggleAutoDeskew: () -> Unit,
    onImportImageForCopy: (Uri) -> Unit,
    onCameraCaptured: (Bitmap) -> Unit,
    onStartScan: (Boolean) -> Unit,
    onSaveScanToDownloads: () -> Unit,
    onSaveScanToCustomUri: (Uri) -> Unit
) {
    if (profile == null) return

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onImportImageForCopy(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) onCameraCaptured(bmp)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            if (scanFormat.equals("PDF", ignoreCase = true)) "application/pdf" else "image/jpeg"
        )
    ) { uri: Uri? ->
        if (uri != null) onSaveScanToCustomUri(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("scanner_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Flatbed CIS Glass Preview with Laser Scan Head
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SlateCard)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ПЛАНШЕТНЫЙ СКАНЕР CIS • A4 (210×297 мм)",
                                style = MaterialTheme.typography.labelLarge,
                                color = LaserCyan
                            )
                            Text(
                                text = "${scanPreset.title} • $scanDpi DPI • $scanColorMode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { cameraLauncher.launch(null) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("camera_scan_button")
                            ) {
                                Icon(
                                    imageVector = M2070Icons.CameraAlt,
                                    contentDescription = null,
                                    tint = EcoEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Камера", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("import_photo_to_scanner_button")
                            ) {
                                Text(text = "Галерея", style = MaterialTheme.typography.labelMedium, color = LaserCyan)
                            }
                        }
                    }

                    // Flatbed glass viewport
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DeepNavy)
                            .border(2.dp, SlateElevated, RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (scannedBitmap != null) {
                            Image(
                                bitmap = scannedBitmap.asImageBitmap(),
                                contentDescription = "Предпросмотр сканируемого листа A4",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        // Animated CIS Laser Scan Bar overlay during active scan
                        if (isScanning) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val scanY = size.height * scanProgress.coerceIn(0f, 1f)
                                drawRect(
                                    color = LaserCyan.copy(alpha = 0.18f),
                                    topLeft = Offset(0f, 0f),
                                    size = androidx.compose.ui.geometry.Size(size.width, scanY)
                                )
                                drawLine(
                                    color = LaserCyan,
                                    start = Offset(0f, scanY),
                                    end = Offset(size.width, scanY),
                                    strokeWidth = 6.dp.toPx()
                                )
                            }
                        }
                    }

                    if (isScanning) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Проход оптической каретки CIS ($scanDpi DPI)...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LaserCyan
                                )
                                Text(
                                    text = "${(scanProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                            LinearProgressIndicator(
                                progress = { scanProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = LaserCyan,
                                trackColor = SlateElevated
                            )
                        }
                    }

                    // Primary Scan & 1-Tap Copy Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onStartScan(false) },
                            enabled = !isScanning,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("start_flatbed_scan_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EcoEmerald,
                                contentColor = DeepNavy
                            )
                        ) {
                            Icon(
                                imageVector = M2070Icons.Scanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "СКАНИРОВАТЬ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { onStartScan(true) },
                            enabled = !isScanning,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("scan_and_copy_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TonerAmber,
                                contentColor = DeepNavy
                            )
                        ) {
                            Icon(
                                imageVector = M2070Icons.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "КСЕРОКС 1:1",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Dedicated Save Scan Controls (Save to Downloads + Pick Folder SAF)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSaveScanToDownloads,
                            enabled = !isScanning && scannedBitmap != null,
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("save_scan_downloads_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LaserCyan,
                                contentColor = DeepNavy
                            )
                        ) {
                            Icon(
                                imageVector = M2070Icons.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "СОХРАНИТЬ ($scanFormat)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val ext = if (scanFormat.equals("PDF", ignoreCase = true)) "pdf" else "jpg"
                                val cleanTitle = scanTitle.ifBlank { "Скан_M2070_ЧБ" }
                                createDocumentLauncher.launch("$cleanTitle.$ext")
                            },
                            enabled = !isScanning && scannedBitmap != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_scan_custom_folder_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.FolderOpen,
                                contentDescription = null,
                                tint = LaserCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "В папку...",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }

                    if (lastSavedScanPath != null) {
                        Surface(
                            color = DeepNavy,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EcoEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_scan_path_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = EcoEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Сохранено: $lastSavedScanPath",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EcoEmerald
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. M2070 Document Mode Presets (including ID Copy 2-sided on 1 sheet)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SlateCard)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "РЕЖИМ СКАНИРОВАНИЯ / КОПИРОВАНИЯ M2070",
                        style = MaterialTheme.typography.labelLarge,
                        color = LaserCyan
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ScanPresetType.entries) { preset ->
                            val selected = preset == scanPreset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(preset) },
                                label = { Text(preset.title, style = MaterialTheme.typography.bodySmall) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = M2070Icons.CropFree,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LaserCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = LaserCyan,
                                    selectedLeadingIconColor = LaserCyan
                                ),
                                modifier = Modifier.testTag("scan_preset_${preset.name}")
                            )
                        }
                    }

                    Text(
                        text = scanPreset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Resolution, Color Mode, Contrast & Auto-Deskew Controls
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SlateCard)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = M2070Icons.Tune,
                            contentDescription = null,
                            tint = LaserCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ОПТИЧЕСКИЕ ПАРАМЕТРЫ CIS",
                            style = MaterialTheme.typography.labelLarge,
                            color = LaserCyan
                        )
                    }

                    OutlinedTextField(
                        value = scanTitle,
                        onValueChange = onUpdateTitle,
                        label = { Text("Имя выходного файла") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_title_input")
                    )

                    // DPI selector: 150, 300, 600, 1200
                    Text(
                        text = "Разрешение сканера (DPI):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(150, 300, 600, 1200).forEach { dpi ->
                            val selected = scanDpi == dpi
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateDpi(dpi) }
                                    .testTag("scan_dpi_$dpi"),
                                color = if (selected) SamsungBlue else SlateElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, LaserCyan) else null
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dpi",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Monochrome / Grayscale mode selector for B&W M2070
                    Text(
                        text = "Режим Ч/Б растра и формат файла:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Ч/Б Текст (1-бит Lineart)" to "Ч/Б 1-бит",
                            "Ч/Б Полутона (Halftone ReCP)" to "Ч/Б Полутон",
                            "Оттенки серого (8-бит Ч/Б)" to "Серый 8-бит"
                        ).forEach { (fullMode, shortLabel) ->
                            val selected = scanColorMode == fullMode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateColorMode(fullMode) },
                                color = if (selected) SamsungBlue else SlateElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, LaserCyan) else null
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("PDF", "JPEG").forEach { fmt ->
                            val selected = scanFormat == fmt
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateFormat(fmt) }
                                    .testTag("scan_format_$fmt"),
                                color = if (selected) EcoEmerald.copy(alpha = 0.2f) else SlateElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, EcoEmerald) else null
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Формат $fmt",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) EcoEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Contrast & Brightness sliders
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Контрастность текста", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("${if (scanContrast >= 0) "+" else ""}$scanContrast%", style = MaterialTheme.typography.labelMedium, color = LaserCyan)
                        }
                        Slider(
                            value = scanContrast.toFloat(),
                            onValueChange = { onUpdateContrast(it.toInt()) },
                            valueRange = -40f..50f
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Яркость / удаление серого фона", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("${if (scanBrightness >= 0) "+" else ""}$scanBrightness%", style = MaterialTheme.typography.labelMedium, color = LaserCyan)
                        }
                        Slider(
                            value = scanBrightness.toFloat(),
                            onValueChange = { onUpdateBrightness(it.toInt()) },
                            valueRange = -40f..40f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Автовыравнивание полей A4 (Auto-Deskew)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Коррекция перекоса листа на стекле сканера",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = scanAutoDeskew,
                            onCheckedChange = { onToggleAutoDeskew() }
                        )
                    }
                }
            }
        }
    }
}
