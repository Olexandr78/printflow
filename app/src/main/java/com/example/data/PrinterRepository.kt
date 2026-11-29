package com.example.data

import kotlinx.coroutines.flow.Flow

class PrinterRepository(private val dao: PrinterDao) {
    val allProfiles: Flow<List<PrinterProfileEntity>> = dao.getAllProfiles()
    val activeProfile: Flow<PrinterProfileEntity?> = dao.getActiveProfile()
    val allJobs: Flow<List<PrintScanJobEntity>> = dao.getAllJobs()

    suspend fun ensureSeeded() {
        if (dao.getProfileCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertProfile(
                PrinterProfileEntity(
                    name = "Мой Samsung Xpress M2070 (USB)",
                    modelVariant = "Samsung Xpress M2070",
                    ipAddress = "USB://04E8:3469/EP01",
                    rawPort = 9100,
                    ippPort = 631,
                    connectionType = "USB OTG (Прямой кабель USB 2.0)",
                    macAddress = "VID: 04E8 • PID: 3469 (USBClass 07h)",
                    serialNumber = "Z7Y8BKBH900412X",
                    firmwareVersion = "V3.00.01.23 (SPL Monochrome)",
                    cartridgeModel = "MLT-D111S (Ч/Б • 1000 стр.)",
                    cartridgeCapacityPages = 1000,
                    tonerPercent = 78,
                    drumHealthPercent = 92,
                    paperTrayPercent = 85,
                    totalPrintedPages = 1428,
                    totalScannedPages = 319,
                    ecoMode = true,
                    tonerSaveMode = true,
                    darknessLevel = 2,
                    defaultDpi = 600,
                    autoSleepMinutes = 15,
                    fuserTempCelsius = 185,
                    isSelected = true
                )
            )
            dao.insertProfile(
                PrinterProfileEntity(
                    name = "M2070 через принт-сервер (Linux / RPi)",
                    modelVariant = "Samsung Xpress M2070",
                    ipAddress = "192.168.1.207",
                    rawPort = 9100,
                    ippPort = 631,
                    connectionType = "USB Принт-сервер (CUPS / Raw 9100)",
                    macAddress = "VID: 04E8 • PID: 3469 → TCP:9100",
                    serialNumber = "Z7Y8BKBH900412X",
                    firmwareVersion = "V3.00.01.23 (SPL Monochrome)",
                    cartridgeModel = "MLT-D111L (Ч/Б • 1800 стр.)",
                    cartridgeCapacityPages = 1800,
                    tonerPercent = 78,
                    drumHealthPercent = 92,
                    paperTrayPercent = 85,
                    totalPrintedPages = 1428,
                    totalScannedPages = 319,
                    ecoMode = true,
                    tonerSaveMode = true,
                    darknessLevel = 3,
                    defaultDpi = 1200,
                    autoSleepMinutes = 15,
                    fuserTempCelsius = 185,
                    isSelected = false
                )
            )

            // Seed initial realistic monochrome USB print & scan logs
            dao.insertJob(
                PrintScanJobEntity(
                    jobType = "PRINT",
                    title = "Конспект_Английский_и_Информатика.pdf",
                    subtitle = "Ч/Б Лазер 20 стр./мин • USB 2.0 Bulk • Eco (-20% тонера)",
                    pages = 3,
                    copies = 1,
                    dpi = 600,
                    colorMode = "Ч/Б Текст (1-бит ReCP)",
                    format = "SPL/QPDL (USB)",
                    fileSizeKb = 384,
                    durationMs = 12,
                    status = "Выполнено • USB 04E8:3469",
                    pjlCommandPreview = "@PJL JOB NAME=\"Конспект_Английский_и_Информатика.pdf\"\n@PJL SET COLORSPACE=MONOCHROME\n@PJL SET ECONOMODE=ON\n@PJL SET DENSITY=NORMAL\n@PJL SET RESOLUTION=600\n@PJL ENTER LANGUAGE=QPDL",
                    documentPreviewText = "КОНСПЕКТ ПО ИНФОРМАТИКЕ И АНГЛИЙСКОМУ\n1. Python & Linux CLI Automation\n2. ESP32 / Raspberry Pi GPIO Pinout Reference\nСтатус печати: 3 стр. A4 (80 г/м²), Ч/Б лазер Samsung Xpress M2070.",
                    timestamp = now - 1000L * 60 * 14
                )
            )
            dao.insertJob(
                PrintScanJobEntity(
                    jobType = "SCAN",
                    title = "Скан_Схема_ГАЗ_24_10_Электрооборудование.pdf",
                    subtitle = "CIS Сканер • Ч/Б Линии 600 DPI • По USB 2.0",
                    pages = 1,
                    copies = 1,
                    dpi = 600,
                    colorMode = "Оттенки серого (8-бит Ч/Б)",
                    format = "PDF",
                    fileSizeKb = 710,
                    durationMs = 2400,
                    status = "Сохранено • Ч/Б 600 DPI",
                    pjlCommandPreview = "USB_SCAN DEV=M2070 VID=04E8 PID=3469 CIS_MODE=MONO_GRAY8 DPI=600 AREA=A4",
                    documentPreviewText = "СКАНИРОВАННЫЙ ЧЕРТЕЖ / СХЕМА (Samsung Xpress M2070)\nРазрешение: 600x600 DPI | Режим: Ч/Б Оттенки серого (8-бит)\nЧеткость тонких линий и мелких подписей усилена фильтром ReCP.",
                    timestamp = now - 1000L * 60 * 48
                )
            )
            dao.insertJob(
                PrintScanJobEntity(
                    jobType = "COPY",
                    title = "Ксерокопия 1:1 (Ч/Б Документ A4)",
                    subtitle = "Прямое Ч/Б копирование CIS → Лазер 600 DPI",
                    pages = 1,
                    copies = 2,
                    dpi = 600,
                    colorMode = "Ч/Б Текст (1-бит)",
                    format = "SPL/QPDL (USB)",
                    fileSizeKb = 210,
                    durationMs = 1850,
                    status = "Выполнено (2 Ч/Б копии)",
                    pjlCommandPreview = "@PJL JOB NAME=\"DIRECT_MONO_COPY_M2070\"\n@PJL SET COLORSPACE=MONOCHROME\n@PJL SET COPIES=2\n@PJL SET ECONOMODE=ON",
                    documentPreviewText = "КСЕРОКОПИЯ ДОКУМЕНТА A4\nАппаратный Ч/Б тракт Samsung Xpress M2070.\nОтпечатано 2 экз. черным тонером MLT-D111S.",
                    timestamp = now - 1000L * 60 * 120
                )
            )
        }
    }

    suspend fun insertProfile(profile: PrinterProfileEntity): Long = dao.insertProfile(profile)
    suspend fun updateProfile(profile: PrinterProfileEntity) = dao.updateProfile(profile)
    suspend fun selectProfile(profileId: Int) = dao.selectProfile(profileId)
    suspend fun deleteProfile(profileId: Int) = dao.deleteProfile(profileId)

    suspend fun insertJob(job: PrintScanJobEntity): Long = dao.insertJob(job)
    suspend fun deleteJob(jobId: Int) = dao.deleteJob(jobId)
    suspend fun clearAllJobs() = dao.clearAllJobs()
}
