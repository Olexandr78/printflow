package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.theme.M2070Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NetworkProbeResult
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: PrinterProfileEntity?,
    allProfiles: List<PrinterProfileEntity>,
    networkProbe: NetworkProbeResult?,
    isProbing: Boolean,
    recentJobs: List<PrintScanJobEntity>,
    onNavigateToPrint: () -> Unit,
    onNavigateToScan: () -> Unit,
    onNavigateToToner: () -> Unit,
    onQuickCopyOneTap: () -> Unit,
    onToggleEcoMode: () -> Unit,
    onRefreshProbe: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onOpenProfileDialog: (PrinterProfileEntity?) -> Unit,
    onSelectProfile: (Int) -> Unit,
    onReprintJob: (PrintScanJobEntity) -> Unit
) {
    if (profile == null) return

    val ecoBonus = if (profile.ecoMode) 1.2f else 1.0f
    val estimatedPagesRemaining = ((profile.cartridgeCapacityPages * (profile.tonerPercent / 100f)) * ecoBonus).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Hardware Card with M2070 Illustration & Live Socket Telemetry
        item {
            M2070HeroStatusCard(
                profile = profile,
                allProfiles = allProfiles,
                networkProbe = networkProbe,
                isProbing = isProbing,
                onRefreshProbe = onRefreshProbe,
                onRequestUsbPermission = onRequestUsbPermission,
                onEditProfile = { onOpenProfileDialog(profile) },
                onAddProfile = { onOpenProfileDialog(null) },
                onSelectProfile = onSelectProfile
            )
        }

        // 2. Dual Precision Gauges: Toner MLT-D111S & Drum/Paper Tray
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TonerGaugeCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToToner() }
                        .testTag("dashboard_toner_card"),
                    tonerPercent = profile.tonerPercent,
                    cartridgeModel = profile.cartridgeModel,
                    estimatedPagesLeft = estimatedPagesRemaining,
                    ecoMode = profile.ecoMode
                )
                HardwareMechanicsCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToToner() }
                        .testTag("dashboard_mechanics_card"),
                    drumPercent = profile.drumHealthPercent,
                    paperPercent = profile.paperTrayPercent,
                    fuserTemp = profile.fuserTempCelsius,
                    totalPrinted = profile.totalPrintedPages
                )
            }
        }

        // 3. Express 1-Tap Control Matrix
        item {
            ExpressActionsGrid(
                ecoMode = profile.ecoMode,
                onNavigateToPrint = onNavigateToPrint,
                onNavigateToScan = onNavigateToScan,
                onQuickCopyOneTap = onQuickCopyOneTap,
                onToggleEcoMode = onToggleEcoMode
            )
        }

        // 4. Recent Jobs Log with 1-Tap Reprint
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ПОСЛЕДНИЕ ОПЕРАЦИИ M2070",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Всего: ${profile.totalPrintedPages} стр.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(recentJobs.take(5), key = { it.id }) { job ->
            JobHistoryCompactCard(
                job = job,
                onReprint = { onReprintJob(job) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun M2070HeroStatusCard(
    profile: PrinterProfileEntity,
    allProfiles: List<PrinterProfileEntity>,
    networkProbe: NetworkProbeResult?,
    isProbing: Boolean,
    onRefreshProbe: () -> Unit,
    onRequestUsbPermission: () -> Unit,
    onEditProfile: () -> Unit,
    onAddProfile: () -> Unit,
    onSelectProfile: (Int) -> Unit
) {
    val isConnected = networkProbe?.isPhysicallyConnected == true && networkProbe.needsUsbPermission == false
    val needsPerm = networkProbe?.needsUsbPermission == true
    val statusColor = when {
        isConnected -> EcoEmerald
        needsPerm -> TonerAmber
        else -> AlertCoral
    }
    val statusBadgeText = when {
        isConnected -> "USB OTG ПОДКЛЮЧЁН • ГОТОВ"
        needsPerm -> "USB НАЙДЕН • ДАЙТЕ ДОСТУП"
        else -> "КАБЕЛЬ USB НЕ ПОДКЛЮЧЁН"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            .testTag("hero_printer_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_m2070_printer_hero_1791312648904),
                    contentDescription = "Иллюстрация МФУ Samsung Xpress M2070",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Gradient overlay for crisp readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DeepNavy.copy(alpha = 0.25f),
                                    DeepNavy.copy(alpha = 0.72f),
                                    SlateCard
                                )
                            )
                        )
                )

                // Top status pill & IP edit actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = DeepNavy.copy(alpha = 0.86f),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onRefreshProbe,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepNavy.copy(alpha = 0.8f))
                                .testTag("refresh_probe_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Опросить шину USB / принтер",
                                tint = LaserCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepNavy.copy(alpha = 0.8f))
                                .testTag("edit_printer_ip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Настроить USB / принт-сервер",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onAddProfile,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DeepNavy.copy(alpha = 0.8f))
                                .testTag("add_printer_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Добавить профиль M2070",
                                tint = LaserCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom title inside hero
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Samsung Xpress M2070",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = networkProbe?.connectionSummary ?: "${profile.name} • Чёрно-белое USB МФУ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // USB 2.0 / Print-Server Telemetry Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = M2070Icons.Usb,
                            contentDescription = null,
                            tint = LaserCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = networkProbe?.ipAddress ?: profile.ipAddress,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                    Surface(
                        color = SlateElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isProbing) "Шина USB..."
                            else if (isConnected) "USB Активен (${networkProbe?.latencyMs ?: 2} мс)"
                            else "Нет сигнала USB",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isConnected) EcoEmerald else TonerAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = networkProbe?.snmpStatusLine
                        ?: "Подключите Samsung Xpress M2070 через переходник USB OTG и нажмите «Подключить USB»",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!isConnected) {
                    Button(
                        onClick = onRequestUsbPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_usb_otg_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (needsPerm) TonerAmber else LaserCyan,
                            contentColor = DeepNavy
                        )
                    ) {
                        Icon(
                            imageVector = M2070Icons.Usb,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (needsPerm) "ДАТЬ РАЗРЕШЕНИЕ USB OTG В ANDROID"
                            else "ПОДКЛЮЧИТЬ / ЗАПРОСИТЬ ДОСТУП USB OTG",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Profile switcher chips if more than 1 profile exists
                if (allProfiles.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allProfiles.forEach { item ->
                            val selected = item.id == profile.id
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectProfile(item.id) }
                                    .testTag("profile_chip_${item.id}"),
                                color = if (selected) SamsungBlue else SlateElevated.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp),
                                border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, LaserCyan) else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.ipAddress} • Тонер ${item.tonerPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) LaserCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TonerGaugeCard(
    modifier: Modifier = Modifier,
    tonerPercent: Int,
    cartridgeModel: String,
    estimatedPagesLeft: Int,
    ecoMode: Boolean
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (tonerPercent.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "toner_ring"
    )
    val gaugeColor = when {
        tonerPercent <= 15 -> AlertCoral
        tonerPercent <= 30 -> TonerAmber
        else -> LaserCyan
    }

    Card(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ТОНЕР D111",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (ecoMode) {
                    Surface(
                        color = EcoEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "ECO -20%",
                            style = MaterialTheme.typography.labelSmall,
                            color = EcoEmerald,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    drawArc(
                        color = SlateElevated,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = gaugeColor,
                        startAngle = 135f,
                        sweepAngle = 270f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$tonerPercent%",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "~$estimatedPagesLeft стр.",
                        style = MaterialTheme.typography.labelSmall,
                        color = gaugeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = cartridgeModel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Нажмите для сервиса →",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HardwareMechanicsCard(
    modifier: Modifier = Modifier,
    drumPercent: Int,
    paperPercent: Int,
    fuserTemp: Int,
    totalPrinted: Int
) {
    val sheetsCount = ((paperPercent / 100f) * 150).toInt()
    Card(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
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
                Text(
                    text = "ТРАКТ M2070",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$fuserTemp °C",
                    style = MaterialTheme.typography.labelSmall,
                    color = EcoEmerald
                )
            }

            MetricProgressBar(
                label = "Фотобарабан OPC",
                valueText = "$drumPercent%",
                progress = drumPercent / 100f,
                color = LaserCyan
            )

            MetricProgressBar(
                label = "Лоток 1 (A4)",
                valueText = "~$sheetsCount л.",
                progress = paperPercent / 100f,
                color = EcoEmerald
            )

            Surface(
                color = SlateElevated.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Пробег:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$totalPrinted стр.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricProgressBar(
    label: String,
    valueText: String,
    progress: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(SlateElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ExpressActionsGrid(
    ecoMode: Boolean,
    onNavigateToPrint: () -> Unit,
    onNavigateToScan: () -> Unit,
    onQuickCopyOneTap: () -> Unit,
    onToggleEcoMode: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "МГНОВЕННОЕ УПРАВЛЕНИЕ",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_quick_print"),
                title = "Быстрая печать",
                subtitle = "PDF, Фото, Документы",
                icon = M2070Icons.Print,
                accentColor = LaserCyan,
                onClick = onNavigateToPrint
            )
            ExpressActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_quick_scan"),
                title = "Сканер CIS",
                subtitle = "До 1200 DPI в PDF/JPG",
                icon = M2070Icons.Scanner,
                accentColor = EcoEmerald,
                onClick = onNavigateToScan
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_express_copy"),
                title = "Ксерокопия 1:1",
                subtitle = "Скан + Печать в 1 клик",
                icon = M2070Icons.ContentCopy,
                accentColor = TonerAmber,
                onClick = onQuickCopyOneTap
            )
            ExpressActionTile(
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_toggle_eco"),
                title = if (ecoMode) "Eco: ВКЛЮЧЕН" else "Eco: ВЫКЛЮЧЕН",
                subtitle = if (ecoMode) "Экономия 20% тонера" else "Полная плотность",
                icon = M2070Icons.Eco,
                accentColor = if (ecoMode) EcoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onToggleEcoMode
            )
        }
    }
}

@Composable
private fun ExpressActionTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        color = SlateCard,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun JobHistoryCompactCard(
    job: PrintScanJobEntity,
    onReprint: () -> Unit
) {
    val badgeColor = when (job.jobType) {
        "SCAN" -> EcoEmerald
        "COPY" -> TonerAmber
        "MAINTENANCE" -> MaterialTheme.colorScheme.secondary
        else -> LaserCyan
    }
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(job.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateCard.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (job.jobType) {
                        "SCAN" -> M2070Icons.Scanner
                        "COPY" -> M2070Icons.ContentCopy
                        "MAINTENANCE" -> Icons.Default.Build
                        else -> M2070Icons.Description
                    },
                    contentDescription = job.jobType,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${job.subtitle} • $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onReprint,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("reprint_job_${job.id}")
            ) {
                Icon(
                    imageVector = M2070Icons.Print,
                    contentDescription = "Повторить печать",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Печать", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
