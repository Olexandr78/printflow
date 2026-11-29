package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import com.example.ui.theme.M2070Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.M2070HardwareEngine
import com.example.data.PrinterProfileEntity
import com.example.ui.DEFAULT_PRINT_TEMPLATES
import com.example.ui.M2070ViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PrinterProfileDialog
import com.example.ui.screens.QuickPrintScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.TonerAndServiceScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EcoEmerald
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SamsungBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TonerAmber

enum class M2070Destination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Пульт M2070", M2070Icons.Dashboard, M2070Icons.Dashboard),
    QUICK_PRINT("quick_print", "Печать", M2070Icons.Print, M2070Icons.Print),
    SCANNER("scanner", "Сканер CIS", M2070Icons.Scanner, M2070Icons.Scanner),
    TONER_SERVICE("toner_service", "Тонер D111", M2070Icons.Memory, M2070Icons.Memory)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = true) {
                M2070ControlApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun M2070ControlApp(viewModel: M2070ViewModel = viewModel()) {
    val context = LocalContext.current

    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val allProfiles by viewModel.allProfiles.collectAsStateWithLifecycle()
    val allJobs by viewModel.allJobs.collectAsStateWithLifecycle()
    val networkProbe by viewModel.networkProbe.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbing.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    // Quick Print state
    val selectedTemplate by viewModel.selectedTemplate.collectAsStateWithLifecycle()
    val printTitle by viewModel.printTitle.collectAsStateWithLifecycle()
    val printBody by viewModel.printBody.collectAsStateWithLifecycle()
    val renderedPrintPages by viewModel.renderedPrintPages.collectAsStateWithLifecycle()
    val printLayoutConfig by viewModel.printLayoutConfig.collectAsStateWithLifecycle()
    val printPages by viewModel.printPages.collectAsStateWithLifecycle()
    val printCopies by viewModel.printCopies.collectAsStateWithLifecycle()
    val printDpi by viewModel.printDpi.collectAsStateWithLifecycle()
    val manualDuplex by viewModel.manualDuplex.collectAsStateWithLifecycle()
    val isPrinting by viewModel.isPrinting.collectAsStateWithLifecycle()

    // Scanner state
    val scanPreset by viewModel.scanPreset.collectAsStateWithLifecycle()
    val scanTitle by viewModel.scanTitle.collectAsStateWithLifecycle()
    val scanDpi by viewModel.scanDpi.collectAsStateWithLifecycle()
    val scanColorMode by viewModel.scanColorMode.collectAsStateWithLifecycle()
    val scanFormat by viewModel.scanFormat.collectAsStateWithLifecycle()
    val scanContrast by viewModel.scanContrast.collectAsStateWithLifecycle()
    val scanBrightness by viewModel.scanBrightness.collectAsStateWithLifecycle()
    val scanAutoDeskew by viewModel.scanAutoDeskew.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val scannedBitmap by viewModel.scannedBitmap.collectAsStateWithLifecycle()
    val lastSavedScanPath by viewModel.lastSavedScanPath.collectAsStateWithLifecycle()
    val isMaintenanceRunning by viewModel.isMaintenanceRunning.collectAsStateWithLifecycle()

    // Listen to real USB OTG attach / detach / permission grant events
    DisposableEffect(context) {
        val usbReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    M2070HardwareEngine.ACTION_USB_PERMISSION -> {
                        val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                        viewModel.probeActivePrinter()
                        if (granted) {
                            viewModel.showBanner("Доступ к USB OTG разрешён! Принтер Samsung M2070 готов к печати.")
                        } else {
                            viewModel.showBanner("Доступ к USB OTG был отклонён пользователем.")
                        }
                    }
                    UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                        viewModel.probeActivePrinter()
                        viewModel.requestUsbAccess(context)
                    }
                    UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                        viewModel.probeActivePrinter()
                        viewModel.showBanner("Кабель USB OTG отключён от смартфона.")
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(M2070HardwareEngine.ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(
            context,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(usbReceiver)
            } catch (_: Exception) {
            }
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(M2070Destination.DASHBOARD) }
    var editingProfile by remember { mutableStateOf<PrinterProfileEntity?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    // Mandatory BackHandler for secondary tabs to return to Dashboard
    if (currentTab != M2070Destination.DASHBOARD) {
        BackHandler {
            currentTab = M2070Destination.DASHBOARD
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = DeepNavy,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                text = "SAMSUNG XPRESS M2070 (USB • Ч/Б)",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = activeProfile?.let { "${it.ipAddress} • Ч/Б Тонер ${it.tonerPercent}%" }
                                    ?: "Инициализация USB-контроллера...",
                                style = MaterialTheme.typography.labelSmall,
                                color = LaserCyan
                            )
                        }
                    }
                },
                actions = {
                    val profile = activeProfile
                    if (profile != null) {
                        // Hardware Eco Mode Quick Button in TopBar (mimics physical Eco button on M2070)
                        Surface(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.toggleEcoMode() }
                                .testTag("topbar_eco_button"),
                            color = if (profile.ecoMode) EcoEmerald.copy(alpha = 0.18f) else SlateCard,
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (profile.ecoMode) EcoEmerald else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = M2070Icons.Eco,
                                    contentDescription = "Кнопка Eco M2070",
                                    tint = if (profile.ecoMode) EcoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (profile.ecoMode) "ECO ON" else "ECO OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.ecoMode) EcoEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Quick Toner Pill in TopBar
                        val tonerColor = when {
                            profile.tonerPercent <= 15 -> MaterialTheme.colorScheme.error
                            profile.tonerPercent <= 30 -> TonerAmber
                            else -> LaserCyan
                        }
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(CircleShape)
                                .clickable { currentTab = M2070Destination.TONER_SERVICE }
                                .testTag("topbar_toner_pill"),
                            color = SlateCard,
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, tonerColor.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "D111: ${profile.tonerPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = tonerColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SlateSurface,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SlateSurface,
                tonalElevation = 8.dp
            ) {
                M2070Destination.entries.forEach { dest ->
                    val selected = currentTab == dest
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = dest },
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label
                            )
                        },
                        label = {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DeepNavy,
                            selectedTextColor = LaserCyan,
                            indicatorColor = LaserCyan,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_${dest.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Instant Feedback Banner
            AnimatedVisibility(
                visible = statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                statusBanner?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .border(1.dp, LaserCyan, RoundedCornerShape(14.dp))
                            .testTag("status_feedback_banner"),
                        color = SamsungBlue,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.dismissBanner() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Закрыть уведомление",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    M2070Destination.DASHBOARD -> {
                        DashboardScreen(
                            profile = activeProfile,
                            allProfiles = allProfiles,
                            networkProbe = networkProbe,
                            isProbing = isProbing,
                            recentJobs = allJobs,
                            onNavigateToPrint = { currentTab = M2070Destination.QUICK_PRINT },
                            onNavigateToScan = { currentTab = M2070Destination.SCANNER },
                            onNavigateToToner = { currentTab = M2070Destination.TONER_SERVICE },
                            onQuickCopyOneTap = {
                                currentTab = M2070Destination.SCANNER
                                viewModel.startFlatbedScan(andDirectCopy = true)
                            },
                            onToggleEcoMode = { viewModel.toggleEcoMode() },
                            onRefreshProbe = { viewModel.probeActivePrinter() },
                            onRequestUsbPermission = { viewModel.requestUsbAccess(context) },
                            onOpenProfileDialog = { prof ->
                                editingProfile = prof
                                showProfileDialog = true
                            },
                            onSelectProfile = { id -> viewModel.selectPrinterProfile(id) },
                            onReprintJob = { job -> viewModel.reprintJobFromHistory(job) }
                        )
                    }

                    M2070Destination.QUICK_PRINT -> {
                        QuickPrintScreen(
                            profile = activeProfile,
                            selectedTemplate = selectedTemplate,
                            printTitle = printTitle,
                            printBody = printBody,
                            renderedPrintPages = renderedPrintPages,
                            printLayoutConfig = printLayoutConfig,
                            printPages = printPages,
                            printCopies = printCopies,
                            printDpi = printDpi,
                            manualDuplex = manualDuplex,
                            isPrinting = isPrinting,
                            onSelectTemplate = { viewModel.selectQuickTemplate(it) },
                            onUpdateTitle = { viewModel.updatePrintTitle(it) },
                            onUpdateBody = { viewModel.updatePrintBody(it) },
                            onUpdatePages = { viewModel.updatePrintPages(it) },
                            onUpdateCopies = { viewModel.updatePrintCopies(it) },
                            onUpdateDpi = { viewModel.updatePrintDpi(it) },
                            onToggleDuplex = { viewModel.toggleManualDuplex() },
                            onToggleEco = { viewModel.toggleEcoMode() },
                            onFilePicked = { uri -> viewModel.onDocumentFilePicked(context, uri) },
                            onEnablePhotoLayoutDemo = { viewModel.enablePhotoLayoutDemo() },
                            onSetOrientation = { isLandscape -> viewModel.setPrintOrientation(isLandscape) },
                            onRotateImage90 = { viewModel.rotatePrintImage90() },
                            onSelectSizePreset = { pct, label -> viewModel.setPrintSizePreset(pct, label) },
                            onUpdateSizePercent = { pct -> viewModel.setPrintSizePercent(pct) },
                            onSelectAlignment = { idx -> viewModel.setPrintAlignment(idx) },
                            onUpdateOffsetMm = { xMm, yMm -> viewModel.setPrintOffsetMm(xMm, yMm) },
                            onSetFillCropMode = { crop -> viewModel.setPrintFillCropMode(crop) },
                            onToggleCutBorder = { viewModel.togglePrintCutBorder() },
                            onUpdateContrastBoost = { contrast -> viewModel.setPrintContrastBoost(contrast) },
                            onSelectSplDriverMode = { mode -> viewModel.setSplDriverMode(mode) },
                            onExecuteDirectPrint = { viewModel.executeDirectFastPrint() },
                            onTriggerAndroidSystemPrint = { viewModel.triggerAndroidSystemPrint(context) }
                        )
                    }

                    M2070Destination.SCANNER -> {
                        ScannerScreen(
                            profile = activeProfile,
                            scanPreset = scanPreset,
                            scanTitle = scanTitle,
                            scanDpi = scanDpi,
                            scanColorMode = scanColorMode,
                            scanFormat = scanFormat,
                            scanContrast = scanContrast,
                            scanBrightness = scanBrightness,
                            scanAutoDeskew = scanAutoDeskew,
                            isScanning = isScanning,
                            scanProgress = scanProgress,
                            scannedBitmap = scannedBitmap,
                            lastSavedScanPath = lastSavedScanPath,
                            onSelectPreset = { viewModel.selectScanPreset(it) },
                            onUpdateTitle = { viewModel.updateScanTitle(it) },
                            onUpdateDpi = { viewModel.updateScanDpi(it) },
                            onUpdateColorMode = { viewModel.updateScanColorMode(it) },
                            onUpdateFormat = { viewModel.updateScanFormat(it) },
                            onUpdateContrast = { viewModel.updateScanContrast(it) },
                            onUpdateBrightness = { viewModel.updateScanBrightness(it) },
                            onToggleAutoDeskew = { viewModel.toggleScanAutoDeskew() },
                            onImportImageForCopy = { uri -> viewModel.onImagePickedForScanOrCopy(context, uri) },
                            onCameraCaptured = { bmp -> viewModel.onCameraBitmapCaptured(bmp) },
                            onStartScan = { copyMode -> viewModel.startFlatbedScan(andDirectCopy = copyMode) },
                            onSaveScanToDownloads = { viewModel.saveCurrentScanToDownloads() },
                            onSaveScanToCustomUri = { uri -> viewModel.saveCurrentScanToCustomUri(uri) }
                        )
                    }

                    M2070Destination.TONER_SERVICE -> {
                        TonerAndServiceScreen(
                            profile = activeProfile,
                            allJobs = allJobs,
                            isMaintenanceRunning = isMaintenanceRunning,
                            onToggleEcoMode = { viewModel.toggleEcoMode() },
                            onSetDarkness = { viewModel.setDarknessLevel(it) },
                            onSetDefaultDpi = { viewModel.setDefaultResolution(it) },
                            onRefillCartridge = { useD111L -> viewModel.refillOrChangeCartridge(useD111L) },
                            onRefillPaperTray = { viewModel.refillPaperTray() },
                            onRunDrumCleaning = { viewModel.runDrumCleaningCycle() },
                            onPrintConfigReport = {
                                val configTpl = DEFAULT_PRINT_TEMPLATES.find { it.id == "config_report" }
                                if (configTpl != null) {
                                    viewModel.selectQuickTemplate(configTpl)
                                }
                                viewModel.executeDirectFastPrint()
                            },
                            onReprintJob = { job -> viewModel.reprintJobFromHistory(job) },
                            onClearHistory = { viewModel.clearAllHistory() }
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        PrinterProfileDialog(
            initialProfile = editingProfile,
            onDismiss = { showProfileDialog = false },
            onSave = { existingId, name, modelVariant, ip, port, connType, cartModel ->
                viewModel.addOrUpdatePrinterProfile(
                    existingId = existingId,
                    name = name,
                    modelVariant = modelVariant,
                    ipAddress = ip,
                    rawPort = port,
                    connectionType = connType,
                    cartridgeModel = cartModel
                )
                showProfileDialog = false
            }
        )
    }
}
