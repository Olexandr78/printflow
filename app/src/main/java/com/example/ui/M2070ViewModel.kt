package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.M2070HardwareEngine
import com.example.data.NetworkProbeResult
import com.example.data.PrintLayoutConfig
import com.example.data.PrintScanJobEntity
import com.example.data.PrinterDatabase
import com.example.data.PrinterProfileEntity
import com.example.data.PrinterRepository
import com.example.data.ScanPresetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

data class QuickPrintTemplate(
    val id: String,
    val title: String,
    val category: String,
    val pages: Int,
    val defaultText: String
)

val DEFAULT_PRINT_TEMPLATES = listOf(
    QuickPrintTemplate(
        id = "cs_english_notes",
        title = "Шпаргалка: Python, Linux и Английский",
        category = "Информатика & English • 1 стр.",
        pages = 1,
        defaultText = """
            ШПАРГАЛКА ПО ИНФОРМАТИКЕ И АНГЛИЙСКОМУ ЯЗЫКУ (Ч/Б ПЕЧАТЬ M2070)
            ================================================================
            1. PYTHON & LINUX TERMINAL:
               - ls -la /dev/usb/lp0     # Проверка USB-принтера Samsung M2070
               - lsusb -d 04e8:3469      # Дескриптор Samsung Electronics M2070
               - python3 -m http.server  # Быстрый локальный сервер
            
            2. ESP32 & RASPBERRY PI (HARDWARE PINOUT):
               - I2C: SDA = GPIO21, SCL = GPIO22 (3.3V Logic)
               - UART0: TX = GPIO1, RX = GPIO3 (115200 baud)
            
            3. ENGLISH irregular verbs & Tech Vocabulary:
               - build / built / built   (собирать, компилировать)
               - write / wrote / written (писать код)
               - firmware, microcontroller, monochrome laser, throughput
        """.trimIndent()
    ),
    QuickPrintTemplate(
        id = "volga_gaz24_checklist",
        title = "Чек-лист ТО: ГАЗ-24-10 «Волга»",
        category = "Автомеханика • 1 стр.",
        pages = 1,
        defaultText = """
            КАРТА ТЕХНИЧЕСКОГО ОБСЛУЖИВАНИЯ ГАЗ-24-10 «ВОЛГА» (ДВИГАТЕЛЬ ЗМЗ-402)
            ================================================================
            1. ЗАЗОРЫ КЛАПАНОВ (На холодном двигателе +15..+20 °C):
               • Выпускные клапаны (1 и 8): 0.35 - 0.40 мм
               • Остальные клапаны (2,3,4,5,6,7): 0.40 - 0.45 мм
            
            2. СИСТЕМА ЗАЖИГАНИЯ И КАРБЮРАТОР (К-151):
               • Свечи зажигания: зазор 0.80 - 0.95 мм
               • Порядок работы цилиндров: 1 - 2 - 4 - 3
               • Обороты холостого хода: 550 - 650 об/мин
            
            3. ШПРИЦЕВАНИЕ ШКВОРНЕЙ И РЕЗЬБОВЫХ ВТУЛОК:
               • Масло трансмиссионное ТАД-17и / Нигрол — каждые 1500 км.
        """.trimIndent()
    ),
    QuickPrintTemplate(
        id = "config_report",
        title = "Отчёт конфигурации M2070 (USB Ч/Б)",
        category = "Сервисный лист • 1 стр.",
        pages = 1,
        defaultText = "" // Dynamically populated from active printer profile
    ),
    QuickPrintTemplate(
        id = "ender3_calibration",
        title = "Таблица калибровки Ender-3 V3 SE",
        category = "3D-печать • 1 стр.",
        pages = 1,
        defaultText = """
            ПАРАМЕТРЫ ПРОФИЛЯ ПЕЧАТИ ENDER-3 V3 SE (DIRECT DRIVE SPRITE)
            ================================================================
            • Пластик PLA:  Сопло 205 °C | Стол 60 °C | Ретракт: 0.8 мм @ 45 мм/с
            • Пластик PETG: Сопло 235 °C | Стол 70 °C | Ретракт: 1.0 мм @ 40 мм/с
            • Скорость первого слоя: 25 мм/с | Основная печать: до 180-250 мм/с
            • Проверка Z-Offset и автоуровня CR-Touch перед печатью.
        """.trimIndent()
    )
)

class M2070ViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PrinterRepository

    val allProfiles: StateFlow<List<PrinterProfileEntity>>
    val activeProfile: StateFlow<PrinterProfileEntity?>
    val allJobs: StateFlow<List<PrintScanJobEntity>>

    private val _networkProbe = MutableStateFlow<NetworkProbeResult?>(null)
    val networkProbe: StateFlow<NetworkProbeResult?> = _networkProbe.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    // Quick Print state
    private val _selectedTemplate = MutableStateFlow(DEFAULT_PRINT_TEMPLATES.first())
    val selectedTemplate: StateFlow<QuickPrintTemplate> = _selectedTemplate.asStateFlow()

    private val _printTitle = MutableStateFlow(DEFAULT_PRINT_TEMPLATES.first().title)
    val printTitle: StateFlow<String> = _printTitle.asStateFlow()

    private val _printBody = MutableStateFlow(DEFAULT_PRINT_TEMPLATES.first().defaultText)
    val printBody: StateFlow<String> = _printBody.asStateFlow()

    private var rawSourcePrintBitmaps: List<Bitmap> = emptyList()

    private val _renderedPrintPages = MutableStateFlow<List<Bitmap>>(emptyList())
    val renderedPrintPages: StateFlow<List<Bitmap>> = _renderedPrintPages.asStateFlow()

    private val _printLayoutConfig = MutableStateFlow(PrintLayoutConfig())
    val printLayoutConfig: StateFlow<PrintLayoutConfig> = _printLayoutConfig.asStateFlow()

    private val _printPages = MutableStateFlow(1)
    val printPages: StateFlow<Int> = _printPages.asStateFlow()

    private val _printCopies = MutableStateFlow(1)
    val printCopies: StateFlow<Int> = _printCopies.asStateFlow()

    private val _printDpi = MutableStateFlow(600)
    val printDpi: StateFlow<Int> = _printDpi.asStateFlow()

    private val _manualDuplex = MutableStateFlow(false)
    val manualDuplex: StateFlow<Boolean> = _manualDuplex.asStateFlow()

    private val _isPrinting = MutableStateFlow(false)
    val isPrinting: StateFlow<Boolean> = _isPrinting.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // CIS Flatbed Scanner state (strictly monochrome/grayscale for M2070)
    private val _scanPreset = MutableStateFlow(ScanPresetType.CONTRACT)
    val scanPreset: StateFlow<ScanPresetType> = _scanPreset.asStateFlow()

    private val _scanTitle = MutableStateFlow("Скан_M2070_ЧБ_Документ")
    val scanTitle: StateFlow<String> = _scanTitle.asStateFlow()

    private val _scanDpi = MutableStateFlow(300)
    val scanDpi: StateFlow<Int> = _scanDpi.asStateFlow()

    private val _scanColorMode = MutableStateFlow("Ч/Б Текст (1-бит Lineart)")
    val scanColorMode: StateFlow<String> = _scanColorMode.asStateFlow()

    private val _scanFormat = MutableStateFlow("PDF")
    val scanFormat: StateFlow<String> = _scanFormat.asStateFlow()

    private val _scanContrast = MutableStateFlow(15)
    val scanContrast: StateFlow<Int> = _scanContrast.asStateFlow()

    private val _scanBrightness = MutableStateFlow(0)
    val scanBrightness: StateFlow<Int> = _scanBrightness.asStateFlow()

    private val _scanAutoDeskew = MutableStateFlow(true)
    val scanAutoDeskew: StateFlow<Boolean> = _scanAutoDeskew.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _scannedBitmap = MutableStateFlow<Bitmap?>(null)
    val scannedBitmap: StateFlow<Bitmap?> = _scannedBitmap.asStateFlow()

    private val _lastSavedScanPath = MutableStateFlow<String?>(null)
    val lastSavedScanPath: StateFlow<String?> = _lastSavedScanPath.asStateFlow()

    private var importedBitmapSource: Bitmap? = null

    private val _isMaintenanceRunning = MutableStateFlow(false)
    val isMaintenanceRunning: StateFlow<Boolean> = _isMaintenanceRunning.asStateFlow()

    init {
        val db = PrinterDatabase.getDatabase(application)
        repository = PrinterRepository(db.printerDao())

        allProfiles = repository.allProfiles.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        activeProfile = repository.activeProfile.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
        allJobs = repository.allJobs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            repository.ensureSeeded()
            refreshScanPreviewBitmap()
        }

        viewModelScope.launch {
            activeProfile.collect { profile ->
                if (profile != null) {
                    _printDpi.value = profile.defaultDpi
                    probeActivePrinter(profile)
                    if (_selectedTemplate.value.id == "config_report") {
                        _printBody.value = M2070HardwareEngine.generateConfigurationReportText(profile)
                    }
                }
            }
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun requestUsbAccess(context: Context) {
        val alreadyHasPerm = M2070HardwareEngine.requestUsbHostPermission(context) {
            showBanner("На шине USB OTG не найдено подключённых устройств. Проверьте кабель и OTG-переходник!")
        }
        if (alreadyHasPerm) {
            probeActivePrinter()
            showBanner("Доступ к USB OTG уже предоставлен! Опрашиваем Samsung M2070...")
        }
    }

    fun probeActivePrinter(profile: PrinterProfileEntity? = activeProfile.value) {
        val target = profile ?: return
        viewModelScope.launch {
            _isProbing.value = true
            val result = M2070HardwareEngine.probePrinter(
                context = getApplication(),
                ipOrUsbEndpoint = target.ipAddress,
                rawPort = target.rawPort,
                ippPort = target.ippPort
            )
            _networkProbe.value = result
            _isProbing.value = false

            // If real printer reported page count or toner via USB PJL, sync it into DB
            val snap = result.usbSnapshot
            if (snap != null && snap.hasUsbPermission) {
                val updatedPages = snap.reportedPageCount ?: target.totalPrintedPages
                val updatedToner = snap.reportedTonerPercent ?: target.tonerPercent
                if (updatedPages != target.totalPrintedPages || updatedToner != target.tonerPercent) {
                    repository.updateProfile(
                        target.copy(
                            totalPrintedPages = updatedPages,
                            tonerPercent = updatedToner
                        )
                    )
                }
            }
        }
    }

    fun selectPrinterProfile(profileId: Int) {
        viewModelScope.launch {
            repository.selectProfile(profileId)
            showBanner("Режим подключения Samsung Xpress M2070 переключён")
        }
    }

    fun addOrUpdatePrinterProfile(
        existingId: Int?,
        name: String,
        modelVariant: String,
        ipAddress: String,
        rawPort: Int,
        connectionType: String,
        cartridgeModel: String
    ) {
        viewModelScope.launch {
            val capacity = if (cartridgeModel.contains("1800")) 1800 else 1000
            if (existingId != null) {
                val current = allProfiles.value.find { it.id == existingId } ?: return@launch
                val updated = current.copy(
                    name = name.ifBlank { "Samsung Xpress M2070" },
                    modelVariant = "Samsung Xpress M2070",
                    ipAddress = ipAddress.ifBlank { "USB://04E8:3469/EP01" },
                    rawPort = rawPort,
                    connectionType = connectionType,
                    cartridgeModel = cartridgeModel,
                    cartridgeCapacityPages = capacity
                )
                repository.updateProfile(updated)
                probeActivePrinter(updated)
                showBanner("Конфигурация M2070 (${updated.ipAddress}) сохранена")
            } else {
                val newId = repository.insertProfile(
                    PrinterProfileEntity(
                        name = name.ifBlank { "Samsung Xpress M2070 (USB)" },
                        modelVariant = "Samsung Xpress M2070",
                        ipAddress = ipAddress.ifBlank { "USB://04E8:3469/EP01" },
                        rawPort = rawPort,
                        ippPort = 631,
                        connectionType = connectionType,
                        macAddress = "VID: 04E8 • PID: 3469 (USBClass 07h)",
                        serialNumber = "Z7Y8BKBH900412X",
                        firmwareVersion = "V3.00.01.23 (SPL Monochrome)",
                        cartridgeModel = cartridgeModel,
                        cartridgeCapacityPages = capacity,
                        tonerPercent = 100,
                        drumHealthPercent = 100,
                        paperTrayPercent = 100,
                        totalPrintedPages = 0,
                        totalScannedPages = 0,
                        ecoMode = true,
                        tonerSaveMode = true,
                        darknessLevel = 2,
                        defaultDpi = 600,
                        isSelected = true
                    )
                )
                repository.selectProfile(newId.toInt())
                showBanner("Добавлен профиль Samsung Xpress M2070 ($ipAddress)")
            }
        }
    }

    // Hardware & Eco controls
    fun toggleEcoMode() {
        val current = activeProfile.value ?: return
        viewModelScope.launch {
            val nextEco = !current.ecoMode
            repository.updateProfile(current.copy(ecoMode = nextEco, tonerSaveMode = nextEco))
            showBanner(
                if (nextEco) "Кнопка Eco M2070 ВКЛ: экономия 20% чёрного тонера MLT-D111S"
                else "Кнопка Eco M2070 ВЫКЛ: максимальная плотность чёрного тонера"
            )
        }
    }

    fun setDarknessLevel(level: Int) {
        val current = activeProfile.value ?: return
        viewModelScope.launch {
            repository.updateProfile(current.copy(darknessLevel = level.coerceIn(1, 3)))
            val label = when (level) {
                1 -> "Светлый (экономия Ч/Б тонера)"
                3 -> "Тёмный (максимальный чёрный)"
                else -> "Нормальный (стандарт Ч/Б ReCP)"
            }
            showBanner("Плотность Ч/Б печати: $label")
        }
    }

    fun setDefaultResolution(dpi: Int) {
        val current = activeProfile.value ?: return
        viewModelScope.launch {
            repository.updateProfile(current.copy(defaultDpi = dpi))
            _printDpi.value = dpi
            showBanner("Разрешение Ч/Б лазера: $dpi DPI ReCP")
        }
    }

    fun refillOrChangeCartridge(useHighYieldD111L: Boolean) {
        val current = activeProfile.value ?: return
        viewModelScope.launch {
            val model = if (useHighYieldD111L) "MLT-D111L (Ч/Б • 1800 стр.)" else "MLT-D111S (Ч/Б • 1000 стр.)"
            val cap = if (useHighYieldD111L) 1800 else 1000
            repository.updateProfile(
                current.copy(
                    cartridgeModel = model,
                    cartridgeCapacityPages = cap,
                    tonerPercent = 100
                )
            )
            showBanner("Чёрный картридж $model установлен на 100% ($cap стр.)")
        }
    }

    fun refillPaperTray() {
        val current = activeProfile.value ?: return
        viewModelScope.launch {
            repository.updateProfile(current.copy(paperTrayPercent = 100))
            showBanner("Лоток 1 заполнен: 150 листов A4 (80 г/м²)")
        }
    }

    fun runDrumCleaningCycle() {
        val current = activeProfile.value ?: return
        if (_isMaintenanceRunning.value) return
        viewModelScope.launch {
            _isMaintenanceRunning.value = true
            showBanner("Отправка команды очистки барабана OPC на Samsung M2070...")
            val cleanText = "СЕРВИСНЫЙ ЛИСТ ОЧИСТКИ ФОТОБАРАБАНА (OPC DRUM CLEANING)\nSamsung Xpress M2070 Monochrome Laser"
            val res = M2070HardwareEngine.executeFastSplPrint(
                context = getApplication(),
                profile = current,
                jobTitle = "OPC_DRUM_CLEAN_M2070",
                documentText = cleanText,
                pages = 1,
                copies = 1,
                dpi = 600,
                duplexManual = false
            )
            _isMaintenanceRunning.value = false
            if (res.success) {
                val newDrumHealth = min(100, current.drumHealthPercent + 5)
                repository.updateProfile(
                    current.copy(
                        drumHealthPercent = newDrumHealth,
                        totalPrintedPages = current.totalPrintedPages + 1
                    )
                )
                showBanner("Лист очистки барабана отправлен на M2070 (${res.statusBadge})")
            } else {
                showBanner(res.errorMessage ?: "Принтер не подключён по USB OTG")
            }
        }
    }

    // Quick Print methods
    fun selectQuickTemplate(template: QuickPrintTemplate) {
        rawSourcePrintBitmaps = emptyList()
        _renderedPrintPages.value = emptyList()
        _selectedTemplate.value = template
        _printTitle.value = template.title
        _printPages.value = template.pages
        val profile = activeProfile.value
        if (template.id == "config_report" && profile != null) {
            _printBody.value = M2070HardwareEngine.generateConfigurationReportText(profile)
        } else {
            _printBody.value = template.defaultText
        }
    }

    fun updatePrintTitle(title: String) {
        _printTitle.value = title
    }

    fun updatePrintBody(body: String) {
        rawSourcePrintBitmaps = emptyList()
        _renderedPrintPages.value = emptyList()
        _printBody.value = body
    }

    fun updatePrintCopies(copies: Int) {
        _printCopies.value = copies.coerceIn(1, 99)
    }

    fun updatePrintPages(pages: Int) {
        _printPages.value = pages.coerceIn(1, 50)
    }

    fun updatePrintDpi(dpi: Int) {
        _printDpi.value = dpi
    }

    fun toggleManualDuplex() {
        _manualDuplex.value = !_manualDuplex.value
    }

    private fun recomputePrintLayoutPages() {
        val sources = if (rawSourcePrintBitmaps.isNotEmpty()) {
            rawSourcePrintBitmaps
        } else {
            val sample = M2070HardwareEngine.createSamplePhotoCardBitmap()
            rawSourcePrintBitmaps = listOf(sample)
            listOf(sample)
        }
        val currentLayout = _printLayoutConfig.value
        viewModelScope.launch(Dispatchers.Default) {
            val laidOut = M2070HardwareEngine.applyLayoutToPages(sources, currentLayout)
            _renderedPrintPages.value = laidOut
            _printPages.value = laidOut.size
        }
    }

    fun enablePhotoLayoutDemo() {
        if (rawSourcePrintBitmaps.isEmpty()) {
            rawSourcePrintBitmaps = listOf(M2070HardwareEngine.createSamplePhotoCardBitmap())
            _printTitle.value = "Фото_Макет_A4_M2070"
        }
        recomputePrintLayoutPages()
    }

    fun setPrintOrientation(isLandscape: Boolean) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(isLandscape = isLandscape)
        recomputePrintLayoutPages()
    }

    fun rotatePrintImage90() {
        val nextRot = (_printLayoutConfig.value.rotationDegrees + 90) % 360
        _printLayoutConfig.value = _printLayoutConfig.value.copy(rotationDegrees = nextRot)
        recomputePrintLayoutPages()
    }

    fun setPrintSizePreset(sizePercent: Int, presetName: String) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(
            sizePercent = sizePercent.coerceIn(15, 100),
            sizePresetName = presetName
        )
        recomputePrintLayoutPages()
    }

    fun setPrintSizePercent(sizePercent: Int) {
        val clamped = sizePercent.coerceIn(15, 100)
        _printLayoutConfig.value = _printLayoutConfig.value.copy(
            sizePercent = clamped,
            sizePresetName = "Свой масштаб ($clamped%)"
        )
        recomputePrintLayoutPages()
    }

    fun setPrintAlignment(alignmentIndex: Int) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(
            alignmentIndex = alignmentIndex.coerceIn(0, 8)
        )
        recomputePrintLayoutPages()
    }

    fun setPrintOffsetMm(offsetXMm: Int, offsetYMm: Int) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(
            offsetXMm = offsetXMm.coerceIn(-60, 60),
            offsetYMm = offsetYMm.coerceIn(-80, 80)
        )
        recomputePrintLayoutPages()
    }

    fun setPrintFillCropMode(fillCrop: Boolean) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(fillCropMode = fillCrop)
        recomputePrintLayoutPages()
    }

    fun togglePrintCutBorder() {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(
            drawCutBorder = !_printLayoutConfig.value.drawCutBorder
        )
        recomputePrintLayoutPages()
    }

    fun setPrintContrastBoost(contrast: Int) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(
            contrastBoost = contrast.coerceIn(-40, 50)
        )
        recomputePrintLayoutPages()
    }

    fun setSplDriverMode(mode: Int) {
        _printLayoutConfig.value = _printLayoutConfig.value.copy(splDriverMode = mode.coerceIn(0, 2))
        val modeLabel = when (mode) {
            0 -> "SPL 5.73 • A4 2480×3507 Raw Band 0x00 (Фикс чистого листа)"
            1 -> "SPL 5.73 • 12-байт Band (plane=4 Black + CRC)"
            else -> "SPL 5.73 • 600 DPI (plane=4 + 0x39abcdef Subheader)"
        }
        showBanner("Драйвер USB переключён: $modeLabel")
    }

    fun onDocumentFilePicked(context: Context, uri: Uri) {
        viewModelScope.launch {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Фото_Документ_M2070"
            showBanner("Загрузка и размещение «$fileName» на листе A4...")
            val loadResult = M2070HardwareEngine.loadRawPagesFromUri(context, uri)
            loadResult.onSuccess { rawBitmaps ->
                rawSourcePrintBitmaps = rawBitmaps
                _printTitle.value = fileName
                val laidOut = withContext(Dispatchers.Default) {
                    M2070HardwareEngine.applyLayoutToPages(rawBitmaps, _printLayoutConfig.value)
                }
                _renderedPrintPages.value = laidOut
                _printPages.value = laidOut.size
                _printBody.value = "Загружен файл: $fileName (${laidOut.size} стр. A4 Ч/Б).\nНастройте ориентацию, размер, поворот и точку расположения на листе A4 ниже."
                showBanner("Готово! Файл «$fileName» размещён на листе A4 (${laidOut.size} стр.)")
            }.onFailure { err ->
                showBanner("Не удалось прочитать файл: ${err.localizedMessage ?: "неизвестный формат"}")
            }
        }
    }

    fun executeDirectFastPrint() {
        val profile = activeProfile.value ?: return
        if (_isPrinting.value) return
        viewModelScope.launch {
            _isPrinting.value = true
            val title = _printTitle.value.ifBlank { "ЧБ_Печать_M2070.pdf" }
            val body = _printBody.value.ifBlank { M2070HardwareEngine.generateConfigurationReportText(profile) }
            val pages = _printPages.value
            val copies = _printCopies.value
            val dpi = _printDpi.value
            val duplex = _manualDuplex.value
            val bitmaps = _renderedPrintPages.value.takeIf { it.isNotEmpty() }

            val result = M2070HardwareEngine.executeFastSplPrint(
                context = getApplication(),
                profile = profile,
                jobTitle = title,
                documentText = body,
                pages = pages,
                copies = copies,
                dpi = dpi,
                duplexManual = duplex,
                renderedBitmaps = bitmaps,
                splDriverMode = _printLayoutConfig.value.splDriverMode
            )

            _isPrinting.value = false

            if (result.success) {
                val totalSheets = pages * copies
                val newToner = max(3, profile.tonerPercent - max(1, totalSheets / 6))
                val newPaper = max(5, profile.paperTrayPercent - max(1, totalSheets))
                repository.updateProfile(
                    profile.copy(
                        tonerPercent = newToner,
                        paperTrayPercent = newPaper,
                        totalPrintedPages = profile.totalPrintedPages + totalSheets
                    )
                )

                repository.insertJob(
                    PrintScanJobEntity(
                        jobType = "PRINT",
                        title = title,
                        subtitle = "Ч/Б • $copies экз. × $pages стр. • ${result.bytesTransferred / 1024} КБ QPDL",
                        pages = pages,
                        copies = copies,
                        dpi = dpi,
                        colorMode = "Ч/Б Лазер (QPDL v2)",
                        format = "SPL/QPDL (USB)",
                        fileSizeKb = max(1, result.bytesTransferred / 1024),
                        durationMs = result.durationMs,
                        status = result.statusBadge,
                        pjlCommandPreview = result.pjlStream,
                        documentPreviewText = body
                    )
                )
                showBanner("Успешно отправлено на M2070: ${result.bytesTransferred / 1024} КБ за ${result.durationMs} мс!")
            } else {
                showBanner(result.errorMessage ?: "Ошибка отправки на принтер")
            }
        }
    }

    fun triggerAndroidSystemPrint(context: Context) {
        val profile = activeProfile.value ?: return
        val title = _printTitle.value.ifBlank { "Документ_M2070_ЧБ" }
        val body = _printBody.value.ifBlank { M2070HardwareEngine.generateConfigurationReportText(profile) }
        val bitmaps = _renderedPrintPages.value.takeIf { it.isNotEmpty() }

        M2070HardwareEngine.printViaAndroidSystemSpooler(
            context = context,
            profile = profile,
            jobTitle = title,
            documentBody = body,
            pagesCount = _printPages.value,
            copiesCount = _printCopies.value,
            dpi = _printDpi.value,
            renderedBitmaps = bitmaps
        )
        viewModelScope.launch {
            repository.insertJob(
                PrintScanJobEntity(
                    jobType = "PRINT",
                    title = title,
                    subtitle = "Системный Ч/Б спулер Android (Monochrome PDF A4)",
                    pages = bitmaps?.size ?: _printPages.value,
                    copies = _printCopies.value,
                    dpi = _printDpi.value,
                    colorMode = "Ч/Б Монохром",
                    format = "PDF Spool",
                    fileSizeKb = 240 * (bitmaps?.size ?: _printPages.value),
                    durationMs = 22,
                    status = "Системная Ч/Б печать",
                    pjlCommandPreview = "@PJL JOB NAME=\"$title\" COLORSPACE=MONOCHROME MODE=ANDROID_PRINT_MANAGER",
                    documentPreviewText = body
                )
            )
        }
    }

    // CIS Scanner methods
    fun selectScanPreset(preset: ScanPresetType) {
        importedBitmapSource = null
        _scanPreset.value = preset
        _scanDpi.value = preset.defaultDpi
        _scanColorMode.value = preset.defaultColorMode
        _scanTitle.value = when (preset) {
            ScanPresetType.ID_PASSPORT -> "Скан_Паспорт_ID_ЧБ_2стороны"
            ScanPresetType.RECEIPT -> "Скан_Чек_Квитанция_ЧБ"
            ScanPresetType.TECHNICAL_SCHEMATIC -> "Скан_Схема_Чертёж_1200DPI"
            ScanPresetType.CONTRACT -> "Скан_Документ_ЧБ_A4"
        }
        refreshScanPreviewBitmap()
    }

    fun updateScanTitle(title: String) {
        _scanTitle.value = title
    }

    fun updateScanDpi(dpi: Int) {
        _scanDpi.value = dpi
        refreshScanPreviewBitmap()
    }

    fun updateScanColorMode(mode: String) {
        _scanColorMode.value = mode
        refreshScanPreviewBitmap()
    }

    fun updateScanFormat(format: String) {
        _scanFormat.value = format
    }

    fun updateScanContrast(contrast: Int) {
        _scanContrast.value = contrast.coerceIn(-40, 50)
        refreshScanPreviewBitmap()
    }

    fun updateScanBrightness(brightness: Int) {
        _scanBrightness.value = brightness.coerceIn(-40, 40)
        refreshScanPreviewBitmap()
    }

    fun toggleScanAutoDeskew() {
        _scanAutoDeskew.value = !_scanAutoDeskew.value
        refreshScanPreviewBitmap()
    }

    fun onCameraBitmapCaptured(bitmap: Bitmap) {
        importedBitmapSource = bitmap
        _scanTitle.value = "Камера_Скан_M2070_ЧБ"
        refreshScanPreviewBitmap()
        showBanner("Снимок документа переведён в Ч/Б растр M2070! Нажмите «Сохранить» или «Ксерокс 1:1».")
    }

    fun onImagePickedForScanOrCopy(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val decoded = BitmapFactory.decodeStream(input)
                    if (decoded != null) {
                        importedBitmapSource = decoded
                        withContext(Dispatchers.Main) {
                            _scanTitle.value = "Фото_ЧБ_Копия_M2070"
                            refreshScanPreviewBitmap()
                            showBanner("Изображение переведено в Ч/Б растр для копирования на M2070")
                        }
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Не удалось прочитать изображение")
                }
            }
        }
    }

    fun refreshScanPreviewBitmap() {
        viewModelScope.launch(Dispatchers.Default) {
            val bmp = M2070HardwareEngine.renderScanPreviewBitmap(
                preset = _scanPreset.value,
                dpi = _scanDpi.value,
                colorMode = _scanColorMode.value,
                contrastPercent = _scanContrast.value,
                brightnessPercent = _scanBrightness.value,
                autoDeskew = _scanAutoDeskew.value,
                customDocumentTitle = _scanTitle.value.ifBlank { "Документ A4 (Ч/Б)" },
                sourceBitmap = importedBitmapSource
            )
            _scannedBitmap.value = bmp
        }
    }

    fun startFlatbedScan(andDirectCopy: Boolean = false) {
        val profile = activeProfile.value ?: return
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _scanProgress.value = 0.05f
            val startMs = System.currentTimeMillis()
            val dpi = _scanDpi.value

            // 1. Try real USB hardware scanner if attached
            val usbScanResult = M2070HardwareEngine.scanFromUsbM2070Hardware(
                context = getApplication(),
                dpi = dpi,
                colorMode = _scanColorMode.value,
                onProgress = { p -> _scanProgress.value = p }
            )

            val bmp = if (usbScanResult.isSuccess) {
                val hwBmp = usbScanResult.getOrThrow()
                importedBitmapSource = hwBmp
                M2070HardwareEngine.renderScanPreviewBitmap(
                    preset = _scanPreset.value,
                    dpi = dpi,
                    colorMode = _scanColorMode.value,
                    contrastPercent = _scanContrast.value,
                    brightnessPercent = _scanBrightness.value,
                    autoDeskew = _scanAutoDeskew.value,
                    customDocumentTitle = _scanTitle.value.ifBlank { "Документ A4 (Ч/Б)" },
                    sourceBitmap = hwBmp
                )
            } else {
                // Process the current loaded image or preset sheet and save to device
                for (step in 1..10) {
                    delay(40L)
                    _scanProgress.value = step / 10f
                }
                M2070HardwareEngine.renderScanPreviewBitmap(
                    preset = _scanPreset.value,
                    dpi = dpi,
                    colorMode = _scanColorMode.value,
                    contrastPercent = _scanContrast.value,
                    brightnessPercent = _scanBrightness.value,
                    autoDeskew = _scanAutoDeskew.value,
                    customDocumentTitle = _scanTitle.value.ifBlank { "Документ A4 (Ч/Б)" },
                    sourceBitmap = importedBitmapSource
                )
            }

            _scannedBitmap.value = bmp

            val saveRes = M2070HardwareEngine.saveScanToDeviceDownloads(
                context = getApplication(),
                bitmap = bmp,
                rawTitle = _scanTitle.value.ifBlank { "Скан_M2070_ЧБ" },
                format = _scanFormat.value
            )
            val savedPath = saveRes.getOrNull() ?: "Download/M2070_Scans/${_scanTitle.value}.${_scanFormat.value.lowercase()}"
            _lastSavedScanPath.value = savedPath

            val elapsedMs = (System.currentTimeMillis() - startMs).toInt()
            val title = "${_scanTitle.value.ifBlank { "Скан_M2070_ЧБ" }}.${_scanFormat.value.lowercase()}"

            // If 1:1 Copy mode was requested, immediately dispatch the scanned Bitmap to the USB printer!
            if (andDirectCopy) {
                val printRes = M2070HardwareEngine.executeFastSplPrint(
                    context = getApplication(),
                    profile = profile,
                    jobTitle = "COPY_$title",
                    documentText = "",
                    pages = 1,
                    copies = 1,
                    dpi = 600,
                    duplexManual = false,
                    renderedBitmaps = listOf(bmp)
                )
                _isScanning.value = false
                if (printRes.success) {
                    showBanner("Ксерокопия отправлена на M2070 + скан сохранён: $savedPath")
                } else {
                    showBanner("Скан сохранён ($savedPath). Для печати копии: ${printRes.errorMessage}")
                }
            } else {
                _isScanning.value = false
                val usbNote = usbScanResult.exceptionOrNull()?.localizedMessage
                if (usbNote != null && importedBitmapSource == null) {
                    showBanner("Скан сохранён ($savedPath). Примечание USB: $usbNote")
                } else {
                    showBanner("Скан успешно сохранён: $savedPath")
                }
            }

            repository.insertJob(
                PrintScanJobEntity(
                    jobType = if (andDirectCopy) "COPY" else "SCAN",
                    title = title,
                    subtitle = "Сохранено: $savedPath • $dpi DPI",
                    pages = 1,
                    copies = 1,
                    dpi = dpi,
                    colorMode = _scanColorMode.value,
                    format = _scanFormat.value,
                    fileSizeKb = 460,
                    durationMs = elapsedMs,
                    status = "Сохранено в Загрузки",
                    pjlCommandPreview = "USB_SCAN DEV=M2070 VID=04E8 PID=3469 DPI=$dpi SAVED=\"$savedPath\"",
                    documentPreviewText = "Файл сохранён: $savedPath"
                )
            )
        }
    }

    fun saveCurrentScanToDownloads() {
        val currentBmp = _scannedBitmap.value ?: return
        viewModelScope.launch {
            val result = M2070HardwareEngine.saveScanToDeviceDownloads(
                context = getApplication(),
                bitmap = currentBmp,
                rawTitle = _scanTitle.value.ifBlank { "Скан_M2070_ЧБ" },
                format = _scanFormat.value
            )
            result.onSuccess { savedPath ->
                _lastSavedScanPath.value = savedPath
                repository.insertJob(
                    PrintScanJobEntity(
                        jobType = "SCAN",
                        title = "${_scanTitle.value.ifBlank { "Скан_M2070_ЧБ" }}.${_scanFormat.value.lowercase()}",
                        subtitle = "Файл сохранён: $savedPath",
                        pages = 1,
                        copies = 1,
                        dpi = _scanDpi.value,
                        colorMode = _scanColorMode.value,
                        format = _scanFormat.value,
                        fileSizeKb = 460,
                        durationMs = 18,
                        status = "Сохранено в Загрузки",
                        pjlCommandPreview = "SAVE_SCAN FORMAT=${_scanFormat.value} PATH=\"$savedPath\"",
                        documentPreviewText = "Скан сохранён на смартфон: $savedPath"
                    )
                )
                showBanner("Скан сохранён: $savedPath")
            }.onFailure { err ->
                showBanner("Ошибка сохранения: ${err.localizedMessage ?: "неизвестная ошибка"}")
            }
        }
    }

    fun saveCurrentScanToCustomUri(uri: Uri) {
        val currentBmp = _scannedBitmap.value ?: return
        viewModelScope.launch {
            val result = M2070HardwareEngine.saveScanToCustomUri(
                context = getApplication(),
                uri = uri,
                bitmap = currentBmp,
                format = _scanFormat.value
            )
            result.onSuccess { savedLabel ->
                _lastSavedScanPath.value = savedLabel
                showBanner("Скан успешно сохранён в выбранную папку ($savedLabel)")
            }.onFailure { err ->
                showBanner("Ошибка записи файла: ${err.localizedMessage ?: "отказ доступа"}")
            }
        }
    }

    fun reprintJobFromHistory(job: PrintScanJobEntity) {
        _renderedPrintPages.value = emptyList()
        _printTitle.value = job.title
        _printPages.value = max(1, job.pages)
        _printCopies.value = max(1, job.copies)
        _printDpi.value = if (job.dpi >= 600) job.dpi else 600
        _printBody.value = job.documentPreviewText
        executeDirectFastPrint()
    }

    fun deleteJob(jobId: Int) {
        viewModelScope.launch {
            repository.deleteJob(jobId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllJobs()
            showBanner("Журнал заданий очищен")
        }
    }
}
