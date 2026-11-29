package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "printer_profiles")
data class PrinterProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val modelVariant: String, // "Samsung Xpress M2070"
    val ipAddress: String,    // "USB://04E8:3469/EP01" or print-server IP
    val rawPort: Int = 9100,
    val ippPort: Int = 631,
    val connectionType: String, // "USB OTG (Прямой кабель)", "USB Принт-сервер (CUPS / Raw 9100)"
    val macAddress: String,     // USB VID:PID descriptor e.g. "VID:04E8 PID:3469 (USB 2.0)"
    val serialNumber: String,
    val firmwareVersion: String,
    val cartridgeModel: String, // "MLT-D111S (Ч/Б • 1000 стр.)" or "MLT-D111L (Ч/Б • 1800 стр.)"
    val cartridgeCapacityPages: Int = 1000,
    val tonerPercent: Int,
    val drumHealthPercent: Int,
    val paperTrayPercent: Int,
    val totalPrintedPages: Int,
    val totalScannedPages: Int,
    val ecoMode: Boolean,
    val tonerSaveMode: Boolean,
    val darknessLevel: Int, // 1 = Светлый, 2 = Нормальный, 3 = Тёмный (Ч/Б плотность)
    val defaultDpi: Int,    // 600 or 1200
    val autoSleepMinutes: Int = 15,
    val fuserTempCelsius: Int = 185,
    val isSelected: Boolean = false
)

@Entity(tableName = "print_scan_jobs")
data class PrintScanJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val jobType: String,      // "PRINT", "SCAN", "COPY", "MAINTENANCE"
    val title: String,
    val subtitle: String,
    val pages: Int,
    val copies: Int = 1,
    val dpi: Int,
    val colorMode: String,    // "Ч/Б Текст (1-бит)", "Ч/Б Полутона (Halftone)", "Оттенки серого (8-бит)"
    val format: String,       // "PDF", "JPEG", "SPL/PJL (USB)"
    val fileSizeKb: Int,
    val durationMs: Int,
    val status: String,       // "Выполнено (USB Bulk)", "Спулер Android"
    val pjlCommandPreview: String,
    val documentPreviewText: String,
    val timestamp: Long = System.currentTimeMillis()
)
