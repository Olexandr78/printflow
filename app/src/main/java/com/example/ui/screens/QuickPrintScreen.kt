package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.M2070HardwareEngine
import com.example.data.PrintLayoutConfig
import com.example.data.PrinterProfileEntity
import com.example.ui.DEFAULT_PRINT_TEMPLATES
import com.example.ui.QuickPrintTemplate
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EcoEmerald
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.M2070Icons
import com.example.ui.theme.SamsungBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import kotlin.math.roundToInt

private data class PhotoSizePreset(
    val percent: Int,
    val label: String,
    val approxCm: String
)

private val PHOTO_SIZE_PRESETS = listOf(
    PhotoSizePreset(100, "Весь лист A4", "20×28.7 см"),
    PhotoSizePreset(85, "Крупно (85%)", "17×24.4 см"),
    PhotoSizePreset(70, "Фото 15×21 (A5)", "14×20.1 см"),
    PhotoSizePreset(50, "Фото 10×15 см", "10×14.4 см"),
    PhotoSizePreset(35, "Фото 9×13 см", "7×10.0 см"),
    PhotoSizePreset(22, "На документ", "4.4×6.3 см")
)

private val ALIGNMENT_LABELS = listOf(
    "Сверху • Слева",
    "Сверху • По центру",
    "Сверху • Справа",
    "Посередине • Слева",
    "Ровно по центру листа A4",
    "Посередине • Справа",
    "Снизу • Слева",
    "Снизу • По центру",
    "Снизу • Справа"
)

private val ALIGNMENT_SHORT_TAGS = listOf(
    "↖ Верх-Лев", "↑ Верх-Центр", "↗ Верх-Прав",
    "← Центр-Лев", "✚ ЦЕНТР A4", "→ Центр-Прав",
    "↙ Низ-Лев", "↓ Низ-Центр", "↘ Низ-Прав"
)

@Composable
fun QuickPrintScreen(
    profile: PrinterProfileEntity?,
    selectedTemplate: QuickPrintTemplate,
    printTitle: String,
    printBody: String,
    renderedPrintPages: List<Bitmap>,
    printLayoutConfig: PrintLayoutConfig,
    printPages: Int,
    printCopies: Int,
    printDpi: Int,
    manualDuplex: Boolean,
    isPrinting: Boolean,
    onSelectTemplate: (QuickPrintTemplate) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateBody: (String) -> Unit,
    onUpdatePages: (Int) -> Unit,
    onUpdateCopies: (Int) -> Unit,
    onUpdateDpi: (Int) -> Unit,
    onToggleDuplex: () -> Unit,
    onToggleEco: () -> Unit,
    onFilePicked: (Uri) -> Unit,
    onEnablePhotoLayoutDemo: () -> Unit,
    onSetOrientation: (Boolean) -> Unit,
    onRotateImage90: () -> Unit,
    onSelectSizePreset: (Int, String) -> Unit,
    onUpdateSizePercent: (Int) -> Unit,
    onSelectAlignment: (Int) -> Unit,
    onUpdateOffsetMm: (Int, Int) -> Unit,
    onSetFillCropMode: (Boolean) -> Unit,
    onToggleCutBorder: () -> Unit,
    onUpdateContrastBoost: (Int) -> Unit,
    onSelectSplDriverMode: (Int) -> Unit,
    onExecuteDirectPrint: () -> Unit,
    onTriggerAndroidSystemPrint: () -> Unit
) {
    if (profile == null) return
    var showPjlInspector by remember { mutableStateOf(false) }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onFilePicked(uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onFilePicked(uri)
    }

    // Physical millimeter dimensions on A4 sheet (printable area ~200x287 mm Portrait, ~287x200 mm Landscape)
    val availWidthMm = if (printLayoutConfig.isLandscape) 287 else 200
    val availHeightMm = if (printLayoutConfig.isLandscape) 200 else 287
    val estPhotoWidthMm = (availWidthMm * (printLayoutConfig.sizePercent / 100f)).roundToInt()
    val estPhotoHeightMm = (availHeightMm * (printLayoutConfig.sizePercent / 100f)).roundToInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quick_print_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Source File Picker Row (PDF / Doc / Photo from Smartphone)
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
                    Text(
                        text = "1. ВЫБЕРИТЕ ФОТО, PDF ИЛИ ШАБЛОН",
                        style = MaterialTheme.typography.labelLarge,
                        color = LaserCyan
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_photo_print_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LaserCyan,
                                contentColor = DeepNavy
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.Image,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Выбрать Фото",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { documentLauncher.launch("*/*") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_pdf_doc_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SamsungBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "PDF / Документ", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    // Built-in instant print templates
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DEFAULT_PRINT_TEMPLATES, key = { it.id }) { tpl ->
                            val selected = tpl.id == selectedTemplate.id && renderedPrintPages.isEmpty()
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectTemplate(tpl) },
                                label = {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = M2070Icons.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LaserCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = LaserCyan,
                                    selectedLeadingIconColor = LaserCyan
                                ),
                                modifier = Modifier.testTag("template_chip_${tpl.id}")
                            )
                        }
                    }
                }
            }
        }

        // 2. PHOTO & PAGE PLACEMENT STUDIO (Orientation, Rotation, Size, 3x3 Position Grid, X/Y Offsets)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, LaserCyan.copy(alpha = 0.7f), RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SlateCard)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "2. РАСПОЛОЖЕНИЕ И РАЗМЕР ФОТО НА ЛИСТЕ A4",
                                style = MaterialTheme.typography.labelLarge,
                                color = LaserCyan
                            )
                            Text(
                                text = "Вертикально/горизонтально, где разместить на листе и масштаб",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (renderedPrintPages.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onEnablePhotoLayoutDemo() }
                                    .testTag("enable_photo_layout_demo_btn"),
                                color = SamsungBlue,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Тест макета",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // A. Orientation selector (Portrait Vertical vs Landscape Horizontal) + 90° Photo Rotation
                    Text(
                        text = "Ориентация листа A4 и поворот самой фотографии:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isPortrait = !printLayoutConfig.isLandscape
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetOrientation(false) }
                                .testTag("orientation_portrait_btn"),
                            color = if (isPortrait) SamsungBlue else SlateElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = if (isPortrait) BorderStroke(1.5.dp, LaserCyan) else null
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "▯ Вертикально",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Книжная (210×297 мм)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isPortrait) LaserCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetOrientation(true) }
                                .testTag("orientation_landscape_btn"),
                            color = if (printLayoutConfig.isLandscape) SamsungBlue else SlateElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = if (printLayoutConfig.isLandscape) BorderStroke(1.5.dp, LaserCyan) else null
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "▭ Горизонтально",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Альбомная (297×210 мм)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (printLayoutConfig.isLandscape) LaserCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Rotate image 90° button & Fit vs Crop toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRotateImage90,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rotate_photo_90_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.RestartAlt,
                                contentDescription = null,
                                tint = LaserCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Поворот фото: ${printLayoutConfig.rotationDegrees}°",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }

                        OutlinedButton(
                            onClick = { onSetFillCropMode(!printLayoutConfig.fillCropMode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_fit_crop_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.CropFree,
                                contentDescription = null,
                                tint = EcoEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (printLayoutConfig.fillCropMode) "Режим: Заполнить" else "Режим: Целиком",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }

                    // B. Size Presets & Scale Slider (15%..100%)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Размер фото на листе A4:",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${printLayoutConfig.sizePercent}% (~${estPhotoWidthMm}×${estPhotoHeightMm} мм)",
                            style = MaterialTheme.typography.labelMedium,
                            color = LaserCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(PHOTO_SIZE_PRESETS, key = { it.percent }) { preset ->
                            val selected = printLayoutConfig.sizePercent == preset.percent
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSizePreset(preset.percent, preset.label) },
                                label = {
                                    Text(
                                        text = "${preset.label} (${preset.approxCm})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SamsungBlue,
                                    selectedLabelColor = LaserCyan
                                ),
                                modifier = Modifier.testTag("size_preset_${preset.percent}")
                            )
                        }
                    }

                    Slider(
                        value = printLayoutConfig.sizePercent.toFloat(),
                        onValueChange = { onUpdateSizePercent(it.roundToInt()) },
                        valueRange = 15f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = LaserCyan,
                            activeTrackColor = LaserCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_size_slider")
                    )

                    // C. 3x3 Alignment Grid ("Где расположить на листе A4")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Где расположить на листе (9 зон):",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = ALIGNMENT_LABELS.getOrElse(printLayoutConfig.alignmentIndex) { "По центру" },
                            style = MaterialTheme.typography.labelSmall,
                            color = EcoEmerald
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DeepNavy)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (row in 0..2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (col in 0..2) {
                                    val idx = row * 3 + col
                                    val isSelected = printLayoutConfig.alignmentIndex == idx
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectAlignment(idx) }
                                            .testTag("align_cell_$idx"),
                                        color = if (isSelected) LaserCyan else SlateElevated,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ALIGNMENT_SHORT_TAGS[idx],
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) DeepNavy else Color.White,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // D. Fine X / Y Offset Sliders in Millimeters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Точный сдвиг по листу: X = ${printLayoutConfig.offsetXMm} мм, Y = ${printLayoutConfig.offsetYMm} мм",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        if (printLayoutConfig.offsetXMm != 0 || printLayoutConfig.offsetYMm != 0) {
                            Text(
                                text = "Сбросить 0 мм",
                                style = MaterialTheme.typography.labelSmall,
                                color = LaserCyan,
                                modifier = Modifier
                                    .clickable { onUpdateOffsetMm(0, 0) }
                                    .padding(4.dp)
                                    .testTag("reset_offsets_btn")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Влево / Вправо (X мм)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = printLayoutConfig.offsetXMm.toFloat(),
                                onValueChange = {
                                    onUpdateOffsetMm(it.roundToInt(), printLayoutConfig.offsetYMm)
                                },
                                valueRange = -60f..60f,
                                colors = SliderDefaults.colors(
                                    thumbColor = LaserCyan,
                                    activeTrackColor = SamsungBlue
                                ),
                                modifier = Modifier.testTag("offset_x_slider")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Вверх / Вниз (Y мм)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = printLayoutConfig.offsetYMm.toFloat(),
                                onValueChange = {
                                    onUpdateOffsetMm(printLayoutConfig.offsetXMm, it.roundToInt())
                                },
                                valueRange = -80f..80f,
                                colors = SliderDefaults.colors(
                                    thumbColor = LaserCyan,
                                    activeTrackColor = SamsungBlue
                                ),
                                modifier = Modifier.testTag("offset_y_slider")
                            )
                        }
                    }

                    // E. Cut border & Monochrome Contrast for Photos
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Тонкая рамка вокруг фото (для обрезки)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Контур по краю фото на белом листе A4 • Контраст Ч/Б: ${if (printLayoutConfig.contrastBoost >= 0) "+${printLayoutConfig.contrastBoost}" else "${printLayoutConfig.contrastBoost}"}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = printLayoutConfig.drawCutBorder,
                            onCheckedChange = { onToggleCutBorder() },
                            modifier = Modifier.testTag("cut_border_switch")
                        )
                    }

                    Slider(
                        value = printLayoutConfig.contrastBoost.toFloat(),
                        onValueChange = { onUpdateContrastBoost(it.roundToInt()) },
                        valueRange = -30f..45f,
                        colors = SliderDefaults.colors(
                            thumbColor = EcoEmerald,
                            activeTrackColor = EcoEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_contrast_slider")
                    )
                }
            }
        }

        // 3. LIVE INTERACTIVE A4 SHEET PREVIEW & DOCUMENT EDITOR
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (printLayoutConfig.isLandscape) {
                                "3. ПРЕДПРОСМОТР ЛИСТА A4 (ГОРИЗОНТАЛЬНО 297×210 ММ)"
                            } else {
                                "3. ПРЕДПРОСМОТР ЛИСТА A4 (ВЕРТИКАЛЬНО 210×297 ММ)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = LaserCyan
                        )
                        Text(
                            text = if (showPjlInspector) "Скрыть PJL" else "PJL-пакет",
                            style = MaterialTheme.typography.labelMedium,
                            color = LaserCyan,
                            modifier = Modifier
                                .clickable { showPjlInspector = !showPjlInspector }
                                .padding(4.dp)
                                .testTag("toggle_pjl_inspector")
                        )
                    }

                    OutlinedTextField(
                        value = printTitle,
                        onValueChange = onUpdateTitle,
                        label = { Text("Имя задания в очереди M2070") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("print_title_input")
                    )

                    if (renderedPrintPages.isNotEmpty()) {
                        val sheetRatio = if (printLayoutConfig.isLandscape) 1.414f else 0.707f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Белый лист A4 • Масштаб ${printLayoutConfig.sizePercent}% • Поворот ${printLayoutConfig.rotationDegrees}°",
                                style = MaterialTheme.typography.labelMedium,
                                color = EcoEmerald
                            )
                            Surface(
                                color = SlateElevated,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "${renderedPrintPages.size} стр.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(sheetRatio)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepNavy)
                                .border(1.5.dp, LaserCyan, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = renderedPrintPages.first().asImageBitmap(),
                                contentDescription = "Предпросмотр расположения фото на листе A4",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(4.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = printBody,
                            onValueChange = onUpdateBody,
                            label = { Text("Текст страницы (или выберите Фото выше для настройки расположения)") },
                            minLines = 5,
                            maxLines = 9,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("print_body_input")
                        )
                    }

                    if (showPjlInspector) {
                        val pjlPreview = M2070HardwareEngine.buildPjlCommandStream(
                            profile = profile,
                            jobTitle = printTitle,
                            copies = printCopies,
                            dpi = printDpi,
                            duplexManual = manualDuplex,
                            pageRangeText = "1-$printPages"
                        )
                        Surface(
                            color = DeepNavy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = pjlPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = EcoEmerald,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Print Parameters Card (Copies, Pages, DPI, Eco, Manual Duplex)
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "4. ПАРАМЕТРЫ ЛАЗЕРА SAMSUNG ReCP И ДРАЙВЕР SPL 5.73",
                        style = MaterialTheme.typography.labelLarge,
                        color = LaserCyan
                    )

                    Text(
                        text = "Протокол USB-пакета для прошивки SPL 5.73.04 (Фикс 11-1113 + Фикс чистого листа 2480×3507):",
                        style = MaterialTheme.typography.labelMedium,
                        color = EcoEmerald
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "Режим 1 (По умолч.): A4 2480×3507 • Raw 0x00 (WB=304 • Фикс чистого листа)",
                            1 to "Режим 2: SPL 5.73 • 12-байт Band (plane=4 Чёрный тонер + CRC)",
                            2 to "Режим 3: SPL 5.73 • 600 DPI (plane=4 + Subheader 0x39abcdef)"
                        ).forEach { (modeIdx, modeTitle) ->
                            val selected = printLayoutConfig.splDriverMode == modeIdx
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectSplDriverMode(modeIdx) }
                                    .testTag("spl_driver_mode_$modeIdx"),
                                color = if (selected) SamsungBlue else SlateElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = if (selected) BorderStroke(1.5.dp, LaserCyan) else null
                            ) {
                                Text(
                                    text = modeTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CounterStepperBox(
                            modifier = Modifier.weight(1f),
                            label = "Копии (экз.)",
                            value = printCopies,
                            onDecrement = { onUpdateCopies(printCopies - 1) },
                            onIncrement = { onUpdateCopies(printCopies + 1) },
                            tagPrefix = "copies"
                        )
                        CounterStepperBox(
                            modifier = Modifier.weight(1f),
                            label = "Листов A4",
                            value = printPages,
                            onDecrement = { onUpdatePages(printPages - 1) },
                            onIncrement = { onUpdatePages(printPages + 1) },
                            tagPrefix = "pages"
                        )
                    }

                    // Resolution selector: 600 DPI vs 1200 DPI Effective ReCP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            600 to "600 DPI • Быстро (20 стр/мин)",
                            1200 to "1200 DPI • Чёткий ReCP"
                        ).forEach { (dpiVal, label) ->
                            val isSelected = printDpi == dpiVal
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateDpi(dpiVal) }
                                    .testTag("dpi_option_$dpiVal"),
                                color = if (isSelected) SamsungBlue else SlateElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = if (isSelected) BorderStroke(1.dp, LaserCyan) else null
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Eco Mode & Manual Duplex toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = M2070Icons.Eco,
                                contentDescription = null,
                                tint = EcoEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Режим Eco (MLT-D111S)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Экономия тонера до 20% без потери четкости",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.ecoMode,
                            onCheckedChange = { onToggleEco() },
                            modifier = Modifier.testTag("quick_print_eco_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Двусторонняя печать (Вручную)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Чётные / нечётные листы с подсказкой переворота",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = manualDuplex,
                            onCheckedChange = { onToggleDuplex() },
                            modifier = Modifier.testTag("quick_print_duplex_switch")
                        )
                    }
                }
            }
        }

        // 5. Primary Fast Print Action Buttons
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExecuteDirectPrint,
                    enabled = !isPrinting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("execute_direct_print_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LaserCyan,
                        contentColor = DeepNavy
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isPrinting) "ПЕРЕДАЧА ПО USB BULK В M2070..."
                        else "БЫСТРАЯ Ч/Б ПЕЧАТЬ (${profile.ipAddress})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onTriggerAndroidSystemPrint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("system_print_spooler_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = M2070Icons.Print,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Открыть системное окно печати Android (PDF)",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CounterStepperBox(
    modifier: Modifier = Modifier,
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String
) {
    Surface(
        modifier = modifier,
        color = SlateElevated,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SlateCard)
                        .testTag("${tagPrefix}_dec_button")
                ) {
                    Icon(
                        imageVector = M2070Icons.Remove,
                        contentDescription = "Уменьшить $label",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = LaserCyan
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SlateCard)
                        .testTag("${tagPrefix}_inc_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Увеличить $label",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
