package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import com.example.ui.theme.M2070Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PrintScanJobEntity
import com.example.data.PrinterProfileEntity
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EcoEmerald
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.SamsungBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TonerAmber

@Composable
fun TonerAndServiceScreen(
    profile: PrinterProfileEntity?,
    allJobs: List<PrintScanJobEntity>,
    isMaintenanceRunning: Boolean,
    onToggleEcoMode: () -> Unit,
    onSetDarkness: (Int) -> Unit,
    onSetDefaultDpi: (Int) -> Unit,
    onRefillCartridge: (Boolean) -> Unit,
    onRefillPaperTray: () -> Unit,
    onRunDrumCleaning: () -> Unit,
    onPrintConfigReport: () -> Unit,
    onReprintJob: (PrintScanJobEntity) -> Unit,
    onClearHistory: () -> Unit
) {
    if (profile == null) return

    val normalPagesLeft = (profile.cartridgeCapacityPages * (profile.tonerPercent / 100f)).toInt()
    val ecoPagesLeft = (normalPagesLeft * 1.2f).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("toner_service_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Detailed Cartridge Telemetry Card (MLT-D111S / MLT-D111L)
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "КАРТРИДЖ SAMSUNG MLT-D111",
                                style = MaterialTheme.typography.labelLarge,
                                color = LaserCyan
                            )
                            Text(
                                text = profile.cartridgeModel,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                        }
                        Surface(
                            color = if (profile.tonerPercent > 25) EcoEmerald.copy(alpha = 0.18f) else AlertCoral.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${profile.tonerPercent}% ОСТАТОК",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (profile.tonerPercent > 25) EcoEmerald else AlertCoral,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Horizontal precision toner bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(SlateElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((profile.tonerPercent / 100f).coerceIn(0.04f, 1f))
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        profile.tonerPercent <= 15 -> AlertCoral
                                        profile.tonerPercent <= 30 -> TonerAmber
                                        else -> LaserCyan
                                    }
                                )
                        )
                    }

                    // Normal vs Eco Yield Comparison
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = SlateElevated,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Стандарт (ISO 5%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "~$normalPagesLeft стр.",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = SlateElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EcoEmerald.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "В режиме Eco (-20%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EcoEmerald
                                )
                                Text(
                                    text = "~$ecoPagesLeft стр.",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EcoEmerald
                                )
                            }
                        }
                    }

                    // Cartridge Reset / Replacement buttons (MLT-D111S 1000p vs MLT-D111L 1800p)
                    Text(
                        text = "Смена / сброс счётчика тонер-картриджа после заправки:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onRefillCartridge(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_d111s_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.RestartAlt,
                                contentDescription = null,
                                tint = LaserCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MLT-D111S (1000)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { onRefillCartridge(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_d111l_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.Memory,
                                contentDescription = null,
                                tint = EcoEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MLT-D111L (1800)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        // 2. Print Density, Eco Mode & Hardware Maintenance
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "НАСТРОЙКА ПЛОТНОСТИ ТОНЕРА И ТРАКТА ПЕЧАТИ",
                        style = MaterialTheme.typography.labelLarge,
                        color = LaserCyan
                    )

                    // Darkness Level (1 = Светлый, 2 = Нормальный, 3 = Тёмный)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            1 to "1 • Светлый",
                            2 to "2 • Норма",
                            3 to "3 • Тёмный"
                        ).forEach { (lvl, label) ->
                            val selected = profile.darknessLevel == lvl
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSetDarkness(lvl) }
                                    .testTag("darkness_level_$lvl"),
                                color = if (selected) SamsungBlue else SlateElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, LaserCyan) else null
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Hardware Eco switch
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
                                    text = "Аппаратный режим Eco M2070",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Снижает расход тонера и энергопотребление печки",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.ecoMode,
                            onCheckedChange = { onToggleEcoMode() }
                        )
                    }

                    // Maintenance buttons: OPC Drum Cleaning, Paper Tray Refill, Configuration Report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRunDrumCleaning,
                            enabled = !isMaintenanceRunning,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drum_cleaning_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SamsungBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMaintenanceRunning) "Очистка..." else "Очистка барабана",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        OutlinedButton(
                            onClick = onRefillPaperTray,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("refill_paper_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = M2070Icons.Layers,
                                contentDescription = null,
                                tint = EcoEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Лоток A4 100%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }

                    Button(
                        onClick = onPrintConfigReport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("print_config_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LaserCyan,
                            contentColor = DeepNavy
                        )
                    ) {
                        Icon(
                            imageVector = M2070Icons.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "РАСПЕЧАТАТЬ ОТЧЁТ КОНФИГУРАЦИИ M2070",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Full Spooler & Scan Job History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ЖУРНАЛ СПУЛЕРА И СКАНЕРА (${allJobs.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = LaserCyan
                )
                if (allJobs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onClearHistory() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("clear_history_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Очистить журнал",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Очистить",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(allJobs, key = { it.id }) { job ->
            JobHistoryCompactCard(
                job = job,
                onReprint = { onReprintJob(job) }
            )
        }
    }
}
