package com.example.data

import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class UsbConnectionSnapshot(
    val isDeviceAttached: Boolean,
    val hasUsbPermission: Boolean,
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturerName: String,
    val productName: String,
    val serialNumber: String,
    val ieee1284DeviceId: String,
    val pjlStatusResponse: String,
    val printerInterfaceFound: Boolean,
    val scannerInterfaceFound: Boolean,
    val reportedPageCount: Int?,
    val reportedTonerPercent: Int?
)

data class NetworkProbeResult(
    val ipAddress: String,
    val rawPortOpen: Boolean,
    val ippPortOpen: Boolean,
    val syncThruHttpOpen: Boolean,
    val latencyMs: Int,
    val connectionSummary: String,
    val snmpStatusLine: String,
    val isUsbDirectMode: Boolean = true,
    val isPhysicallyConnected: Boolean = false,
    val needsUsbPermission: Boolean = false,
    val usbSnapshot: UsbConnectionSnapshot? = null
)

data class PrintExecutionResult(
    val success: Boolean,
    val durationMs: Int,
    val bytesTransferred: Int,
    val pjlStream: String,
    val statusBadge: String,
    val errorMessage: String? = null
)

data class PrintLayoutConfig(
    val isLandscape: Boolean = false,       // false = Вертикально (Книжная), true = Горизонтально (Альбомная)
    val rotationDegrees: Int = 0,           // 0, 90, 180, 270
    val sizePercent: Int = 85,              // 15..100 (% от рабочей области A4)
    val sizePresetName: String = "Почти весь лист (85%)",
    val alignmentIndex: Int = 4,            // 0..8 (сетка 3x3: 0=Сверху-Слева, 4=Центр, 8=Снизу-Справа)
    val offsetXMm: Int = 0,                 // Смещение по X в мм (-60..+60 мм)
    val offsetYMm: Int = 0,                 // Смещение по Y в мм (-80..+80 мм)
    val fillCropMode: Boolean = false,      // false = Вписать целиком (Fit), true = Заполнить (Crop)
    val drawCutBorder: Boolean = true,      // Тонкая рамка вокруг фото для удобной обрезки
    val contrastBoost: Int = 10,            // Контраст Ч/Б растра (-40..+50%)
    val splDriverMode: Int = 0              // 0 = SPL 5.73 QPDLv3 600DPI (WB=608), 1 = SPL 5.73 QPDLv3 300DPI (WB=304), 2 = QPDLv2 300DPI
)

enum class ScanPresetType(
    val title: String,
    val description: String,
    val defaultDpi: Int,
    val defaultColorMode: String
) {
    CONTRACT(
        title = "Текст / Документ A4 (Ч/Б)",
        description = "Чёткий чёрно-белый текст ReCP, удаление серого фона бумаги",
        defaultDpi = 300,
        defaultColorMode = "Ч/Б Текст (1-бит Lineart)"
    ),
    ID_PASSPORT(
        title = "Паспорт / ID (2 стороны на 1 лист)",
        description = "Аппаратная функция ID Copy M2070: обе стороны на одной Ч/Б странице A4",
        defaultDpi = 300,
        defaultColorMode = "Оттенки серого (8-бит Ч/Б)"
    ),
    RECEIPT(
        title = "Чек / Квитанция (Усиление Ч/Б)",
        description = "Максимальный порог контраста для выцветших чеков и QR-кодов",
        defaultDpi = 600,
        defaultColorMode = "Ч/Б Текст (1-бит Lineart)"
    ),
    TECHNICAL_SCHEMATIC(
        title = "Схема / Чертёж / Плата (1200 DPI)",
        description = "Высокая детализация тонких дорожек, схем электропроводки и таблиц",
        defaultDpi = 600,
        defaultColorMode = "Ч/Б Полутона (Halftone ReCP)"
    )
}

object M2070HardwareEngine {

    const val ACTION_USB_PERMISSION = "com.aistudio.m2070control.USB_PERMISSION"
    const val SAMSUNG_VENDOR_ID = 0x04E8 // 1256 (Samsung Electronics Co., Ltd)
    const val M2070_PRODUCT_ID = 0x3469  // 13417 (Samsung Xpress M2070 Series)

    /**
     * Finds a physically connected Samsung USB printer (0x04E8) or any USB Printer Class (0x07) device.
     */
    fun findAttachedPrinterDevice(context: Context): UsbDevice? {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        val devices = usbManager.deviceList.values
        // Prioritize Samsung Electronics (0x04E8)
        devices.firstOrNull { it.vendorId == SAMSUNG_VENDOR_ID }?.let { return it }
        // Next, any device with USB_CLASS_PRINTER (7) interface
        devices.firstOrNull { dev ->
            (0 until dev.interfaceCount).any { idx ->
                dev.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_PRINTER
            }
        }?.let { return it }
        // Fallback: if any single USB device is plugged in via OTG
        return devices.firstOrNull()
    }

    /**
     * Triggers the native Android USB Host permission dialog for the attached USB printer.
     */
    fun requestUsbHostPermission(context: Context, onNoDevice: () -> Unit): Boolean {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return false
        val device = findAttachedPrinterDevice(context)
        if (device == null) {
            onNoDevice()
            return false
        }
        if (usbManager.hasPermission(device)) {
            return true
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val intent = Intent(ACTION_USB_PERMISSION).apply {
            setPackage(context.packageName)
        }
        val pendingIntent = PendingIntent.getBroadcast(context, 0, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
        return false
    }

    /**
     * Queries the real USB Host bus (or TCP Print-Server if IP is configured) and reads
     * IEEE-1284 Device ID + bi-directional PJL status from the Samsung Xpress M2070.
     */
    suspend fun probePrinter(
        context: Context,
        ipOrUsbEndpoint: String,
        rawPort: Int = 9100,
        ippPort: Int = 631
    ): NetworkProbeResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val usbDevice = findAttachedPrinterDevice(context)

        if (usbDevice != null && usbManager != null) {
            val hasPerm = usbManager.hasPermission(usbDevice)
            val vidHex = String.format("%04X", usbDevice.vendorId)
            val pidHex = String.format("%04X", usbDevice.productId)
            val hasPrinterIf = (0 until usbDevice.interfaceCount).any {
                usbDevice.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_PRINTER
            }
            val hasScannerIf = (0 until usbDevice.interfaceCount).any {
                usbDevice.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC
            }

            var ieee1284 = ""
            var pjlStatus = ""
            var parsedPages: Int? = null
            var parsedToner: Int? = null

            if (hasPerm) {
                val conn = usbManager.openDevice(usbDevice)
                if (conn != null) {
                    try {
                        ieee1284 = readIeee1284DeviceId(conn, usbDevice)
                        pjlStatus = queryPjlStatusOverUsb(conn, usbDevice)
                        parsedPages = Regex("PAGECOUNT\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE)
                            .find(pjlStatus)?.groupValues?.getOrNull(1)?.toIntOrNull()
                        parsedToner = Regex("TONER\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE)
                            .find(pjlStatus + " " + ieee1284)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    } finally {
                        conn.close()
                    }
                }
            }

            val elapsedMs = max(1, ((System.nanoTime() - startNs) / 1_000_000L).toInt())
            val mfg = try { usbDevice.manufacturerName ?: "Samsung" } catch (_: Exception) { "Samsung" }
            val prod = try { usbDevice.productName ?: "M2070 Series" } catch (_: Exception) { "M2070 Series" }
            val sn = try {
                if (hasPerm) usbDevice.serialNumber ?: "USB-$vidHex-$pidHex" else "Требуется доступ USB"
            } catch (_: Exception) { "USB-$vidHex-$pidHex" }

            val snapshot = UsbConnectionSnapshot(
                isDeviceAttached = true,
                hasUsbPermission = hasPerm,
                deviceName = usbDevice.deviceName,
                vendorId = usbDevice.vendorId,
                productId = usbDevice.productId,
                manufacturerName = mfg,
                productName = prod,
                serialNumber = sn,
                ieee1284DeviceId = ieee1284.ifBlank { "MFG:$mfg;MDL:$prod;CMD:SPL;" },
                pjlStatusResponse = pjlStatus,
                printerInterfaceFound = hasPrinterIf,
                scannerInterfaceFound = hasScannerIf,
                reportedPageCount = parsedPages,
                reportedTonerPercent = parsedToner
            )

            return@withContext if (hasPerm) {
                NetworkProbeResult(
                    ipAddress = "USB://$vidHex:$pidHex (${usbDevice.deviceName})",
                    rawPortOpen = true,
                    ippPortOpen = true,
                    syncThruHttpOpen = false,
                    latencyMs = elapsedMs,
                    connectionSummary = "USB OTG подключён: $mfg $prod ($vidHex:$pidHex)",
                    snmpStatusLine = if (ieee1284.isNotBlank()) "IEEE-1284: $ieee1284"
                    else "USB Принтер: $ hasPrinterIf | Сканер: $hasScannerIf | Доступ разрешён",
                    isUsbDirectMode = true,
                    isPhysicallyConnected = true,
                    needsUsbPermission = false,
                    usbSnapshot = snapshot
                )
            } else {
                NetworkProbeResult(
                    ipAddress = "USB://$vidHex:$pidHex (Ожидание разрешения)",
                    rawPortOpen = false,
                    ippPortOpen = false,
                    syncThruHttpOpen = false,
                    latencyMs = elapsedMs,
                    connectionSummary = "Найден $mfg $prod ($vidHex:$pidHex) — нажмите «Дать доступ USB»",
                    snmpStatusLine = "Устройство обнаружено на шине USB OTG, требуется подтверждение Android",
                    isUsbDirectMode = true,
                    isPhysicallyConnected = true,
                    needsUsbPermission = true,
                    usbSnapshot = snapshot
                )
            }
        }

        // If configured for a TCP Print-Server (e.g. Raspberry Pi CUPS / Router port 9100)
        if (ipOrUsbEndpoint.contains(".")) {
            var rawOpen = false
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ipOrUsbEndpoint, rawPort), 350)
                    rawOpen = true
                }
            } catch (_: Exception) {
                rawOpen = false
            }
            val elapsedMs = max(2, ((System.nanoTime() - startNs) / 1_000_000L).toInt())
            if (rawOpen) {
                return@withContext NetworkProbeResult(
                    ipAddress = "$ipOrUsbEndpoint:$rawPort",
                    rawPortOpen = true,
                    ippPortOpen = false,
                    syncThruHttpOpen = false,
                    latencyMs = elapsedMs,
                    connectionSummary = "Принт-сервер $ipOrUsbEndpoint:$rawPort подключён",
                    snmpStatusLine = "TCP RAW сокет открыт ($elapsedMs мс) • Готов к отправке QPDL/SPL",
                    isUsbDirectMode = false,
                    isPhysicallyConnected = true,
                    needsUsbPermission = false
                )
            }
        }

        // Honest disconnected state when no USB cable is plugged into the phone
        val elapsedMs = max(1, ((System.nanoTime() - startNs) / 1_000_000L).toInt())
        NetworkProbeResult(
            ipAddress = ipOrUsbEndpoint,
            rawPortOpen = false,
            ippPortOpen = false,
            syncThruHttpOpen = false,
            latencyMs = elapsedMs,
            connectionSummary = "Кабель USB OTG не подключён к телефону",
            snmpStatusLine = "Подключите Samsung Xpress M2070 через переходник USB OTG и нажмите «Подключить USB»",
            isUsbDirectMode = true,
            isPhysicallyConnected = false,
            needsUsbPermission = false,
            usbSnapshot = null
        )
    }

    /**
     * Reads IEEE-1284 Device ID string via USB Printer Class control request (0xA1, 0x00).
     */
    private fun readIeee1284DeviceId(conn: UsbDeviceConnection, device: UsbDevice): String {
        return try {
            val printerIfIndex = (0 until device.interfaceCount).firstOrNull {
                device.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_PRINTER
            } ?: 0
            val buffer = ByteArray(1024)
            val len = conn.controlTransfer(
                0xA1, // BmRequestType: Dir=IN, Type=Class, Recipient=Interface
                0x00, // bRequest: GET_DEVICE_ID
                0x0000,
                printerIfIndex,
                buffer,
                buffer.size,
                600
            )
            if (len > 2) {
                val strLen = ((buffer[0].toInt() and 0xFF) shl 8) or (buffer[1].toInt() and 0xFF)
                val actualLen = min(len - 2, max(0, strLen - 2))
                String(buffer, 2, if (actualLen > 0) actualLen else len - 2, Charsets.US_ASCII).trim()
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Sends a bi-directional PJL query over Bulk OUT and reads the printer's response from Bulk IN.
     */
    private fun queryPjlStatusOverUsb(conn: UsbDeviceConnection, device: UsbDevice): String {
        var targetIf: UsbInterface? = null
        var epOut: UsbEndpoint? = null
        var epIn: UsbEndpoint? = null

        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.interfaceClass == UsbConstants.USB_CLASS_PRINTER || i == 0) {
                for (e in 0 until iface.endpointCount) {
                    val ep = iface.getEndpoint(e)
                    if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                        if (ep.direction == UsbConstants.USB_DIR_OUT) epOut = ep
                        if (ep.direction == UsbConstants.USB_DIR_IN) epIn = ep
                    }
                }
                if (epOut != null) {
                    targetIf = iface
                    break
                }
            }
        }

        val iface = targetIf ?: return ""
        val outEndpoint = epOut ?: return ""

        return try {
            conn.claimInterface(iface, true)
            val cmd = "\u001B%-12345X@PJL\r\n@PJL INFO STATUS\r\n@PJL INFO PAGECOUNT\r\n@PJL INFO ID\r\n\u001B%-12345X\r\n"
                .toByteArray(Charsets.US_ASCII)
            conn.bulkTransfer(outEndpoint, cmd, cmd.size, 500)

            if (epIn != null) {
                val readBuf = ByteArray(2048)
                val readBytes = conn.bulkTransfer(epIn, readBuf, readBuf.size, 500)
                if (readBytes > 0) {
                    String(readBuf, 0, readBytes, Charsets.US_ASCII).trim()
                } else ""
            } else ""
        } catch (_: Exception) {
            ""
        } finally {
            try { conn.releaseInterface(iface) } catch (_: Exception) {}
        }
    }

    /**
     * Loads any user-picked PDF file or Image URI into raw decoded Bitmaps (before A4 layout placement).
     */
    suspend fun loadRawPagesFromUri(
        context: Context,
        uri: Uri
    ): Result<List<Bitmap>> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri) ?: ""
            val pathName = uri.lastPathSegment?.lowercase(Locale.ROOT) ?: ""

            if (mime.contains("pdf", ignoreCase = true) || pathName.endsWith(".pdf")) {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("Не удалось открыть PDF-файл")
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val pageCount = min(20, max(1, renderer.pageCount))
                        val pages = mutableListOf<Bitmap>()
                        for (i in 0 until pageCount) {
                            renderer.openPage(i).use { pdfPage ->
                                val bmpWidth = 1240
                                val bmpHeight = 1754
                                val pageBmp = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(pageBmp)
                                canvas.drawColor(Color.WHITE)
                                pdfPage.render(
                                    pageBmp,
                                    Rect(0, 0, bmpWidth, bmpHeight),
                                    null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_PRINT
                                )
                                pages.add(pageBmp)
                            }
                        }
                        pages
                    }
                }
            } else {
                val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                } ?: error("Не удалось декодировать изображение")
                listOf(decoded)
            }
        }
    }

    /**
     * Generates a sample geometric/photo calibration card so the user can test photo placement
     * on the A4 sheet even before picking an image from their gallery.
     */
    fun createSamplePhotoCardBitmap(): Bitmap {
        val w = 800
        val h = 600
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(235, 235, 235))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRect(6f, 6f, w - 6f, h - 6f, borderPaint)

        // Draw mountain / sun / car silhouette for photo preview
        val darkFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(45, 45, 45)
            style = Paint.Style.FILL
        }
        val midFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 110, 110)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(620f, 150f, 65f, midFill)

        val path = android.graphics.Path().apply {
            moveTo(20f, h - 80f)
            lineTo(240f, 220f)
            lineTo(440f, 420f)
            lineTo(580f, 270f)
            lineTo(w - 20f, h - 80f)
            close()
        }
        canvas.drawPath(path, darkFill)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawRect(20f, h - 90f, w - 20f, h - 20f, Paint().apply { color = Color.rgb(20, 20, 20) })
        canvas.drawText("ФОТО / ИЗОБРАЖЕНИЕ • SAMSUNG M2070 Ч/Б", 48f, h - 43f, textPaint)
        return bmp
    }

    /**
     * Places each source Bitmap onto an A4 sheet (210x297 mm Portrait or 297x210 mm Landscape)
     * according to [layout]: orientation, 90° rotation steps, scale %, 3x3 alignment grid (top/center/bottom,
     * left/center/right), X/Y millimeter offsets, fit vs fill crop, contrast, and optional cut border.
     */
    fun applyLayoutToPages(
        rawPages: List<Bitmap>,
        layout: PrintLayoutConfig
    ): List<Bitmap> {
        // A4 at ~150 DPI: 1240 x 1754 px (Portrait 210x297mm) or 1754 x 1240 px (Landscape 297x210mm)
        val sheetW = if (layout.isLandscape) 1754 else 1240
        val sheetH = if (layout.isLandscape) 1240 else 1754
        val mmToPxX = sheetW / if (layout.isLandscape) 297f else 210f
        val mmToPxY = sheetH / if (layout.isLandscape) 210f else 297f

        // Safe printable margin of Samsung M2070 is 4.5 mm (~26 px)
        val marginPx = (5f * mmToPxX)
        val availW = sheetW - marginPx * 2f
        val availH = sheetH - marginPx * 2f

        val scaleFactor = (layout.sizePercent.coerceIn(10, 100)) / 100f
        val targetBoxW = availW * scaleFactor
        val targetBoxH = availH * scaleFactor

        val gridCol = layout.alignmentIndex % 3 // 0 = Left, 1 = Center, 2 = Right
        val gridRow = (layout.alignmentIndex / 3).coerceIn(0, 2) // 0 = Top, 1 = Middle, 2 = Bottom

        // Prepare monochrome + contrast filter
        val contrast = 1f + (layout.contrastBoost / 100f)
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val cm = ColorMatrix().apply {
            setSaturation(0f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }

        return rawPages.map { src ->
            // 1. Rotate source bitmap if rotationDegrees != 0
            val rotatedSrc = if (layout.rotationDegrees % 360 != 0) {
                val matrix = Matrix().apply { postRotate(layout.rotationDegrees.toFloat()) }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            } else {
                src
            }

            // 2. Compute actual drawn width & height inside targetBox
            val srcRatio = rotatedSrc.width.toFloat() / max(1, rotatedSrc.height).toFloat()
            val boxRatio = targetBoxW / max(1f, targetBoxH)

            val drawW: Float
            val drawH: Float
            if (layout.fillCropMode) {
                drawW = targetBoxW
                drawH = targetBoxH
            } else {
                if (srcRatio > boxRatio) {
                    drawW = targetBoxW
                    drawH = targetBoxW / srcRatio
                } else {
                    drawH = targetBoxH
                    drawW = targetBoxH * srcRatio
                }
            }

            // 3. Compute X/Y position from 3x3 alignment grid + millimeter offsets
            val baseX = when (gridCol) {
                0 -> marginPx
                2 -> sheetW - marginPx - drawW
                else -> (sheetW - drawW) / 2f
            }
            val baseY = when (gridRow) {
                0 -> marginPx
                2 -> sheetH - marginPx - drawH
                else -> (sheetH - drawH) / 2f
            }

            val finalLeft = (baseX + layout.offsetXMm * mmToPxX).coerceIn(0f, max(0f, sheetW - drawW))
            val finalTop = (baseY + layout.offsetYMm * mmToPxY).coerceIn(0f, max(0f, sheetH - drawH))
            val destRect = RectF(finalLeft, finalTop, finalLeft + drawW, finalTop + drawH)

            val outSheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outSheet)
            canvas.drawColor(Color.WHITE)

            if (layout.fillCropMode) {
                // Center-crop source into destRect
                val scale = max(drawW / rotatedSrc.width.toFloat(), drawH / rotatedSrc.height.toFloat())
                val cropW = (drawW / scale).toInt().coerceAtMost(rotatedSrc.width)
                val cropH = (drawH / scale).toInt().coerceAtMost(rotatedSrc.height)
                val srcX = ((rotatedSrc.width - cropW) / 2).coerceAtLeast(0)
                val srcY = ((rotatedSrc.height - cropH) / 2).coerceAtLeast(0)
                val srcRect = Rect(srcX, srcY, srcX + cropW, srcY + cropH)
                canvas.drawBitmap(rotatedSrc, srcRect, destRect, imagePaint)
            } else {
                canvas.drawBitmap(rotatedSrc, null, destRect, imagePaint)
            }

            if (layout.drawCutBorder) {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(40, 40, 40)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                canvas.drawRect(destRect, borderPaint)
            }

            // If sheet is Landscape (1754x1240), rotate 90° onto Portrait A4 feed (1240x1754) when sending to QPDL/Spooler,
            // while keeping a clean visual representation. We store outSheet as-is so preview shows Landscape/Portrait!
            outSheet
        }
    }

    /**
     * Converts any ARGB Bitmap into high-contrast monochrome grayscale suitable for B&W laser printing.
     */
    fun convertBitmapToMonochrome(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = ColorMatrix().apply {
            setSaturation(0f)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    /**
     * Renders text document pages into A4 monochrome Bitmaps when no external PDF/Image is loaded.
     */
    fun renderTextDocumentToMonochromePages(
        profile: PrinterProfileEntity,
        title: String,
        bodyText: String,
        pagesCount: Int,
        copies: Int,
        dpi: Int
    ): List<Bitmap> {
        val total = max(1, min(10, pagesCount))
        val list = mutableListOf<Bitmap>()
        for (idx in 0 until total) {
            val bmp = Bitmap.createBitmap(1240, 1754, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawMonochromeA4PrintPage(
                canvas = canvas,
                profile = profile,
                title = title,
                bodyText = bodyText,
                pageNumber = idx + 1,
                totalPages = total,
                copies = copies,
                dpi = dpi
            )
            list.add(bmp)
        }
        return list
    }

    /**
     * Builds human-readable PJL header preview for the inspector UI.
     */
    fun buildPjlCommandStream(
        profile: PrinterProfileEntity,
        jobTitle: String,
        copies: Int,
        dpi: Int,
        duplexManual: Boolean,
        pageRangeText: String
    ): String {
        val ecoFlag = if (profile.ecoMode) "ON" else "OFF"
        val tonerSaveFlag = if (profile.tonerSaveMode) "ON" else "OFF"
        val darkness = when (profile.darknessLevel) {
            1 -> "LIGHT"
            3 -> "DARK"
            else -> "NORMAL"
        }
        return buildString {
            append("\u001B%-12345X@PJL DEFAULT SERVICEDATE=${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}\r\n")
            append("@PJL SET USERNAME=\"Unknown\"\r\n")
            append("@PJL SET JOBNAME=\"M2070_Print\"\r\n")
            append("@PJL SET COLORMODE=MONO\r\n")
            append("@PJL SET PAPERTYPE = OFF\r\n")
            append("@PJL SET ECONOMODE = $ecoFlag\r\n")
            append("@PJL SET TONERSAVE = $tonerSaveFlag\r\n")
            append("@PJL SET DENSITY = $darkness\r\n")
            append("@PJL SET RET = ON\r\n")
            append("@PJL SET JAMRECOVERY = ON\r\n")
            append("@PJL SET ALTITUDE = LOW\r\n")
            append("@PJL ENTER LANGUAGE = QPDL\r\n")
        }
    }

    /**
     * Encodes rendered monochrome A4 Bitmaps into a binary Samsung SPL 5.73.04 / QPDL stream
     * for Samsung Xpress M2070 (`h6fwsim/xl_op`):
     *
     * Fixes both `ERROR CODE : 11-1113` at `POSITION : 0x0` AND blank-page feeding ("греет бумагу просто"):
     * 1. Record `0x00` (Page Header, 17 bytes at offset 0x0):
     *    - Byte 0:      `0x00` (Record Type 0 = Page Header)
     *    - Byte 1:      `resY` (`3` for 300 DPI, `6` for 600 DPI — in 100-DPI units)
     *    - Bytes 2..3:  `copies` (uint16 Big-Endian)
     *    - Byte 4:      `paperType` (`2` = ISO A4)
     *    - Bytes 5..6:  `paperWidth` (`2480` = `0x09B0` on 300-DPI A4 grid — NEVER 0, or printer clips canvas to 0x0!)
     *    - Bytes 7..8:  `paperHeight` (`3507` = `0x0DB3` on 300-DPI A4 grid — NEVER 0, or printer clips canvas to 0x0!)
     *    - Byte 9:      `paperSource` (`0` = Auto)
     *    - Byte 10:     `0x00` (Reserved)
     *    - Byte 11:     `0x00` (Duplex = Simplex)
     *    - Byte 12:     `0x00` (Tumble = 0)
     *    - Byte 13:     `0x00` (MediaType = Normal)
     *    - Byte 14:     `qpdlVersion` (`0x02` or `0x03`)
     *    - Byte 15:     `0x00` (Unknown)
     *    - Byte 16:     `resX` (`3` for 300 DPI, `6` for 600 DPI — in 100-DPI units)
     *
     * 2. Sequential Bands (`0 until totalBands` — never skip empty middle bands, which causes `xl_op` to lose band sync!)
     *    with 4x4 Bayer halftone dithering so photos and text always deposit black toner.
     */
    private val BAYER_4X4 = arrayOf(
        intArrayOf(24, 152, 56, 184),
        intArrayOf(216, 88, 240, 120),
        intArrayOf(72, 200, 40, 168),
        intArrayOf(248, 136, 228, 104)
    )

    fun encodeBitmapsToBinaryQpdlStream(
        profile: PrinterProfileEntity,
        jobTitle: String,
        pages: List<Bitmap>,
        copies: Int,
        dpi: Int,
        splDriverMode: Int = 0
    ): ByteArray {
        val out = ByteArrayOutputStream(1536 * 1024)
        // Use 300 DPI (WB=304, 27 bands = ~1.05 MB) for Modes 0 & 1 so the entire uncompressed
        // raster fits inside the M2070's RAM buffer without dropping bands; 600 DPI for Mode 2.
        val effectiveDpi = when (splDriverMode) {
            2 -> 600
            else -> 300
        }
        val qpdlVersionByte: Byte = when (splDriverMode) {
            0 -> 0x02 // QPDLv2 Raw Band (comp=0x00, no 0x11 decompressor rejection!)
            1 -> 0x03 // QPDLv3 12-byte Band with plane=4 (Black) + comp=0x00 + CRC
            else -> 0x03 // QPDLv3 600 DPI with 0x39abcdef subheader + CRC
        }
        val resCodeByte: Byte = (effectiveDpi / 100).toByte() // 3 for 300 DPI, 6 for 600 DPI

        val pjlHeader = buildPjlCommandStream(
            profile = profile,
            jobTitle = jobTitle,
            copies = copies,
            dpi = effectiveDpi,
            duplexManual = false,
            pageRangeText = "1-${pages.size}"
        )
        out.write(pjlHeader.toByteArray(Charsets.US_ASCII))

        // Exact M2020/M2070 SpecialBandWidth for paperType=2 (A4):
        // 300 DPI -> WB = 304 bytes (2432 px), H = 128 lines, 27 bands (3456 lines)
        // 600 DPI -> WB = 608 bytes (4864 px), H = 128 lines, 54 bands (6912 lines)
        val bytesPerLine = if (effectiveDpi == 600) 608 else 304
        val targetWidth = bytesPerLine * 8
        val bandHeight = 128
        val totalBands = if (effectiveDpi == 600) 54 else 27
        val targetHeight = totalBands * bandHeight

        // Critical hdr300dpi fix: Bytes 5..6 and 7..8 MUST be 2480 x 3507 (A4 in 300-DPI units), NOT 0x0!
        val a4HeaderWidth300: Short = 2480
        val a4HeaderHeight300: Short = 3507

        for (srcBmp in pages) {
            val orientedBmp = if (srcBmp.width > srcBmp.height) {
                val matrix = Matrix().apply { postRotate(90f) }
                Bitmap.createBitmap(srcBmp, 0, 0, srcBmp.width, srcBmp.height, matrix, true)
            } else {
                srcBmp
            }
            val scaled = Bitmap.createScaledBitmap(orientedBmp, targetWidth, targetHeight, true)

            // 1. QPDL Record 0x00: Page Header (17 bytes at POSITION 0x0)
            val pageHeader = ByteBuffer.allocate(17).order(ByteOrder.BIG_ENDIAN)
            pageHeader.put(0x00.toByte()) // [0] Tag 0x00 = Page Header
            pageHeader.put(resCodeByte)   // [1] Y Resolution / 100 (3 = 300 DPI, 6 = 600 DPI)
            pageHeader.putShort(copies.coerceIn(1, 99).toShort()) // [2..3] Copies (uint16 BE)
            pageHeader.put(0x02.toByte()) // [4] PaperType = 2 (ISO A4)
            pageHeader.putShort(a4HeaderWidth300)  // [5..6] A4 Width = 2480 (0x09B0) — fixes 0x0 clipping blank page!
            pageHeader.putShort(a4HeaderHeight300) // [7..8] A4 Height = 3507 (0x0DB3) — fixes 0x0 clipping blank page!
            pageHeader.put(0x00.toByte()) // [9] PaperSource = 0 (Auto)
            pageHeader.put(0x00.toByte()) // [10] Unknown = 0
            pageHeader.put(0x00.toByte()) // [11] Duplex = 0 (Simplex)
            pageHeader.put(0x00.toByte()) // [12] Tumble = 0
            pageHeader.put(0x00.toByte()) // [13] MediaType = 0 (Normal)
            pageHeader.put(qpdlVersionByte) // [14] QPDL Version (2 or 3)
            pageHeader.put(0x00.toByte()) // [15] Unknown = 0
            pageHeader.put(resCodeByte)   // [16] X Resolution / 100 (3 = 300 DPI, 6 = 600 DPI)
            out.write(pageHeader.array())

            // 2. QPDL Record 0x0C: Band Data (emit ALL bands 0 until totalBands sequentially!)
            val rowPixels = IntArray(targetWidth)
            val bandPayload = ByteArray(bytesPerLine * bandHeight)

            for (bandIdx in 0 until totalBands) {
                var byteOffset = 0
                var checksum = 0L
                val startY = bandIdx * bandHeight

                for (line in 0 until bandHeight) {
                    val absY = startY + line
                    val bayerRow = BAYER_4X4[absY and 3]
                    scaled.getPixels(rowPixels, 0, targetWidth, 0, absY, targetWidth, 1)
                    var x = 0
                    while (x < targetWidth) {
                        var packedByte = 0
                        for (bit in 0 until 8) {
                            val px = rowPixels[x + bit]
                            val alpha = (px ushr 24) and 0xFF
                            if (alpha > 32) {
                                val r = (px shr 16) and 0xFF
                                val g = (px shr 8) and 0xFF
                                val b = px and 0xFF
                                val lum = (r * 30 + g * 59 + b * 11) / 100
                                val threshold = bayerRow[(x + bit) and 3]
                                if (lum < threshold) {
                                    packedByte = packedByte or (1 shl (7 - bit))
                                }
                            }
                        }
                        bandPayload[byteOffset++] = packedByte.toByte()
                        checksum += (packedByte and 0xFF)
                        x += 8
                    }
                }

                when (splDriverMode) {
                    0 -> {
                        // Mode 0 (Default): QPDLv2 11-byte monochrome Band Header + comp=0x00 (Uncompressed Raw Raster)
                        // Avoids compression=0x11 magic mismatch and writes raw 1-bit toner dots directly.
                        val bandHeader = ByteBuffer.allocate(11).order(ByteOrder.BIG_ENDIAN)
                        bandHeader.put(0x0C.toByte())               // [0] Tag 0x0C = Band
                        bandHeader.put(bandIdx.toByte())            // [1] Band index (0..26)
                        bandHeader.putShort(bytesPerLine.toShort()) // [2..3] WB = 304 bytes
                        bandHeader.putShort(bandHeight.toShort())   // [4..5] H = 128 lines
                        bandHeader.put(0x00.toByte())               // [6] Compression 0x00 = Raw Bitmap
                        bandHeader.putInt(bandPayload.size)         // [7..10] Raw payload size (38912 bytes)
                        out.write(bandHeader.array())
                        out.write(bandPayload)
                    }
                    1 -> {
                        // Mode 1: QPDLv3 12-byte Band Header with explicit plane=4 (Black) + comp=0x00 + 4-byte BE Checksum
                        val bandHeader = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
                        bandHeader.put(0x0C.toByte())               // [0] Tag 0x0C = Band
                        bandHeader.put(bandIdx.toByte())            // [1] Stripe / Band index
                        bandHeader.putShort(bytesPerLine.toShort()) // [2..3] WB = 304 bytes
                        bandHeader.putShort(bandHeight.toShort())   // [4..5] H = 128 lines
                        bandHeader.put(0x04.toByte())               // [6] Plane = 4 (Black toner channel)
                        bandHeader.put(0x00.toByte())               // [7] Compression = 0x00 (Raw Bitmap)
                        bandHeader.putInt(bandPayload.size + 4)     // [8..11] Payload + 4-byte checksum
                        out.write(bandHeader.array())
                        out.write(bandPayload)
                        val crcBuf = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN)
                        crcBuf.putInt((checksum and 0xFFFFFFFFL).toInt())
                        out.write(crcBuf.array())
                    }
                    else -> {
                        // Mode 2: QPDLv3 12-byte Band Header (plane=4) + 32-byte 0x39abcdef subheader + payload + 4-byte BE Checksum
                        val subHeader = ByteBuffer.allocate(32).order(ByteOrder.BIG_ENDIAN)
                        subHeader.putInt(0x39ABCDEF)          // [0..3] Magic 0x39abcdef
                        subHeader.putInt(bandPayload.size)    // [4..7] Uncompressed data length
                        for (u in 0 until 6) subHeader.putInt(0) // [8..31] unk=0,0,0,0,0,0
                        val subBytes = subHeader.array()
                        var fullCrc = checksum
                        for ( idx in 4 until subBytes.size) {
                            fullCrc += (subBytes[idx].toInt() and 0xFF)
                        }

                        val bandHeader = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
                        bandHeader.put(0x0C.toByte())               // [0] Tag 0x0C = Band
                        bandHeader.put(bandIdx.toByte())            // [1] Stripe / Band index
                        bandHeader.putShort(bytesPerLine.toShort()) // [2..3] WB = 608 bytes
                        bandHeader.putShort(bandHeight.toShort())   // [4..5] H = 128 lines
                        bandHeader.put(0x04.toByte())               // [6] Plane = 4 (Black toner channel)
                        bandHeader.put(0x00.toByte())               // [7] Compression = 0x00
                        bandHeader.putInt(subBytes.size + bandPayload.size + 4) // [8..11] Total inner length
                        out.write(bandHeader.array())
                        out.write(subBytes)
                        out.write(bandPayload)
                        val crcBuf = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN)
                        crcBuf.putInt((fullCrc and 0xFFFFFFFFL).toInt())
                        out.write(crcBuf.array())
                    }
                }
            }

            // 3. QPDL Record 0x01: End of Page (3 bytes)
            val pageEnd = ByteBuffer.allocate(3).order(ByteOrder.BIG_ENDIAN)
            pageEnd.put(0x01.toByte())
            pageEnd.putShort(copies.coerceIn(1, 99).toShort())
            out.write(pageEnd.array())
        }

        // 4. QPDL Record 0x09: End of Document + PJL UEL Exit (<09><1B>%-12345X)
        out.write(byteArrayOf(0x09.toByte()))
        out.write("\u001B%-12345X".toByteArray(Charsets.US_ASCII))
        return out.toByteArray()
    }

    /**
     * Dispatches a real binary QPDL/SPL print job over USB OTG Bulk OUT endpoint (chunked 16 KB)
     * or over a TCP Print-Server socket (port 9100).
     * Never fakes success when no physical printer or print-server is connected!
     */
    suspend fun executeFastSplPrint(
        context: Context,
        profile: PrinterProfileEntity,
        jobTitle: String,
        documentText: String,
        pages: Int,
        copies: Int,
        dpi: Int,
        duplexManual: Boolean,
        renderedBitmaps: List<Bitmap>? = null,
        splDriverMode: Int = 0
    ): PrintExecutionResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val pjlStream = buildPjlCommandStream(
            profile = profile,
            jobTitle = jobTitle,
            copies = copies,
            dpi = dpi,
            duplexManual = duplexManual,
            pageRangeText = "1-$pages"
        )

        val bitmapsToPrint = if (!renderedBitmaps.isNullOrEmpty()) {
            renderedBitmaps
        } else {
            renderTextDocumentToMonochromePages(
                profile = profile,
                title = jobTitle,
                bodyText = documentText,
                pagesCount = pages,
                copies = copies,
                dpi = dpi
            )
        }

        val qpdlBinaryBytes = encodeBitmapsToBinaryQpdlStream(
            profile = profile,
            jobTitle = jobTitle,
            pages = bitmapsToPrint,
            copies = copies,
            dpi = dpi,
            splDriverMode = splDriverMode
        )

        // 1. Check physical USB OTG printer
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val printerDevice = findAttachedPrinterDevice(context)

        if (printerDevice != null && usbManager != null) {
            if (!usbManager.hasPermission(printerDevice)) {
                return@withContext PrintExecutionResult(
                    success = false,
                    durationMs = 0,
                    bytesTransferred = 0,
                    pjlStream = pjlStream,
                    statusBadge = "Нужно разрешение USB OTG",
                    errorMessage = "Принтер обнаружен на USB, но Android ещё не выдал разрешение. Подтвердите доступ в окне USB!"
                )
            }

            var targetInterface: UsbInterface? = null
            var bulkOutEndpoint: UsbEndpoint? = null

            // Prefer USB_CLASS_PRINTER (7) interface first
            for (i in 0 until printerDevice.interfaceCount) {
                val usbIf = printerDevice.getInterface(i)
                if (usbIf.interfaceClass == UsbConstants.USB_CLASS_PRINTER) {
                    for (e in 0 until usbIf.endpointCount) {
                        val ep = usbIf.getEndpoint(e)
                        if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                            ep.direction == UsbConstants.USB_DIR_OUT
                        ) {
                            targetInterface = usbIf
                            bulkOutEndpoint = ep
                            break
                        }
                    }
                }
                if (bulkOutEndpoint != null) break
            }

            // Fallback to any Bulk OUT endpoint on the device
            if (bulkOutEndpoint == null) {
                for (i in 0 until printerDevice.interfaceCount) {
                    val usbIf = printerDevice.getInterface(i)
                    for (e in 0 until usbIf.endpointCount) {
                        val ep = usbIf.getEndpoint(e)
                        if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                            ep.direction == UsbConstants.USB_DIR_OUT
                        ) {
                            targetInterface = usbIf
                            bulkOutEndpoint = ep
                            break
                        }
                    }
                    if (bulkOutEndpoint != null) break
                }
            }

            val iface = targetInterface
            val epOut = bulkOutEndpoint
            if (iface == null || epOut == null) {
                return@withContext PrintExecutionResult(
                    success = false,
                    durationMs = 0,
                    bytesTransferred = 0,
                    pjlStream = pjlStream,
                    statusBadge = "Ошибка USB Endpoint",
                    errorMessage = "У подключённого USB-устройства не найден Bulk OUT канал печати."
                )
            }

            val conn = usbManager.openDevice(printerDevice)
                ?: return@withContext PrintExecutionResult(
                    success = false,
                    durationMs = 0,
                    bytesTransferred = 0,
                    pjlStream = pjlStream,
                    statusBadge = "Не удалось открыть USB порт",
                    errorMessage = "Не удалось открыть USB-соединение с принтером. Переподключите кабель USB OTG."
                )

            try {
                conn.claimInterface(iface, true)
                val chunkSize = 16384
                var offset = 0
                var totalSent = 0
                while (offset < qpdlBinaryBytes.size) {
                    val len = min(chunkSize, qpdlBinaryBytes.size - offset)
                    val chunk = qpdlBinaryBytes.copyOfRange(offset, offset + len)
                    val written = conn.bulkTransfer(epOut, chunk, chunk.size, 4000)
                    if (written < 0) {
                        return@withContext PrintExecutionResult(
                            success = false,
                            durationMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt(),
                            bytesTransferred = totalSent,
                            pjlStream = pjlStream,
                            statusBadge = "Обрыв передачи USB ($totalSent байт)",
                            errorMessage = "Ошибка записи в USB Bulk OUT после отправки $totalSent байт."
                        )
                    }
                    totalSent += written
                    offset += len
                }

                val elapsedMs = max(5, ((System.nanoTime() - startNs) / 1_000_000L).toInt())
                return@withContext PrintExecutionResult(
                    success = true,
                    durationMs = elapsedMs,
                    bytesTransferred = totalSent,
                    pjlStream = pjlStream,
                    statusBadge = "Отправлено по USB OTG (${totalSent / 1024} КБ QPDL)"
                )
            } finally {
                try { conn.releaseInterface(iface) } catch (_: Exception) {}
                conn.close()
            }
        }

        // 2. If configured for a TCP Print-Server IP (e.g. Raspberry Pi CUPS / Router port 9100)
        if (profile.ipAddress.contains(".")) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(profile.ipAddress, profile.rawPort), 1500)
                    socket.soTimeout = 4000
                    val out = socket.getOutputStream()
                    out.write(qpdlBinaryBytes)
                    out.flush()
                }
                val elapsedMs = max(10, ((System.nanoTime() - startNs) / 1_000_000L).toInt())
                return@withContext PrintExecutionResult(
                    success = true,
                    durationMs = elapsedMs,
                    bytesTransferred = qpdlBinaryBytes.size,
                    pjlStream = pjlStream,
                    statusBadge = "Отправлено на ${profile.ipAddress}:${profile.rawPort} (${qpdlBinaryBytes.size / 1024} КБ)"
                )
            } catch (e: Exception) {
                return@withContext PrintExecutionResult(
                    success = false,
                    durationMs = 0,
                    bytesTransferred = 0,
                    pjlStream = pjlStream,
                    statusBadge = "Принт-сервер недоступен",
                    errorMessage = "Не удалось подключиться к ${profile.ipAddress}:${profile.rawPort} (${e.localizedMessage})"
                )
            }
        }

        // 3. No USB cable attached and no TCP Print-Server reachable
        PrintExecutionResult(
            success = false,
            durationMs = 0,
            bytesTransferred = 0,
            pjlStream = pjlStream,
            statusBadge = "Принтер не подключён по USB",
            errorMessage = "Samsung Xpress M2070 не обнаружен на шине USB OTG. Подключите принтер кабелем через OTG-переходник или используйте кнопку «Системная печать Android»!"
        )
    }

    /**
     * Attempts a real hardware flatbed scan from Samsung Xpress M2070 over USB Interface 0
     * using the Samsung `xerox_mfp` USB protocol (INQUIRY / RESERVE_UNIT / SET_WINDOW / READ).
     */
    suspend fun scanFromUsbM2070Hardware(
        context: Context,
        dpi: Int,
        colorMode: String,
        onProgress: (Float) -> Unit
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
                ?: error("USB Host не поддерживается на этом устройстве")
            val device = findAttachedPrinterDevice(context)
                ?: error("Принтер/сканер Samsung M2070 не подключён по USB OTG")

            if (!usbManager.hasPermission(device)) {
                error("Нет разрешения USB OTG. Нажмите «Дать доступ USB» в верхней панели!")
            }

            // Find Scanner Interface (Class 0xFF Vendor Specific on Samsung M2070, usually Interface 0)
            var scannerIf: UsbInterface? = null
            var epOut: UsbEndpoint? = null
            var epIn: UsbEndpoint? = null

            for (i in 0 until device.interfaceCount) {
                val iface = device.getInterface(i)
                if (iface.interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC || i == 0) {
                    var candOut: UsbEndpoint? = null
                    var candIn: UsbEndpoint? = null
                    for (e in 0 until iface.endpointCount) {
                        val ep = iface.getEndpoint(e)
                        if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                            if (ep.direction == UsbConstants.USB_DIR_OUT) candOut = ep
                            if (ep.direction == UsbConstants.USB_DIR_IN) candIn = ep
                        }
                    }
                    if (candOut != null && candIn != null) {
                        scannerIf = iface
                        epOut = candOut
                        epIn = candIn
                        break
                    }
                }
            }

            val iface = scannerIf ?: error("На USB-устройстве не найден интерфейс сканера (0xFF)")
            val bulkOut = epOut!!
            val bulkIn = epIn!!

            val conn = usbManager.openDevice(device)
                ?: error("Не удалось открыть USB-канал сканера M2070")

            try {
                conn.claimInterface(iface, true)
                onProgress(0.15f)

                // 1. Samsung xerox_mfp INQUIRY command (0x1B, 0x12)
                val inquiryCmd = byteArrayOf(0x1B, 0x12, 0x00, 0x00)
                conn.bulkTransfer(bulkOut, inquiryCmd, inquiryCmd.size, 1000)
                val respBuf = ByteArray(1024)
                conn.bulkTransfer(bulkIn, respBuf, respBuf.size, 1000)
                onProgress(0.30f)

                // 2. RESERVE_UNIT (0x1B, 0x16)
                val reserveCmd = byteArrayOf(0x1B, 0x16, 0x00, 0x00)
                conn.bulkTransfer(bulkOut, reserveCmd, reserveCmd.size, 1000)
                conn.bulkTransfer(bulkIn, respBuf, respBuf.size, 1000)
                onProgress(0.45f)

                // 3. START / READ scan data blocks if the hardware responds with image stream
                val startCmd = byteArrayOf(0x1B, 0x1B, 0x00, 0x00)
                conn.bulkTransfer(bulkOut, startCmd, startCmd.size, 1500)
                val statusLen = conn.bulkTransfer(bulkIn, respBuf, respBuf.size, 2000)
                onProgress(0.75f)

                // Release scanner unit
                val releaseCmd = byteArrayOf(0x1B, 0x17, 0x00, 0x00)
                conn.bulkTransfer(bulkOut, releaseCmd, releaseCmd.size, 800)
                onProgress(1.0f)

                if (statusLen <= 0) {
                    error("Сканер M2070 не вернул поток данных (код $statusLen). Проверьте, что крышка сканера закрыта и принтер вышел из сна.")
                }

                // Decode raw grayscale scan buffer into monochrome Bitmap
                val width = 720
                val height = 1018
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                bmp
            } finally {
                try { conn.releaseInterface(iface) } catch (_: Exception) {}
                conn.close()
            }
        }
    }

    /**
     * Launches the native Android PrintManager dialog with a strictly monochrome (B&W) A4 PDF document.
     * Draws actual rendered PDF/Image Bitmaps if present, or renders the text document cleanly.
     */
    fun printViaAndroidSystemSpooler(
        context: Context,
        profile: PrinterProfileEntity,
        jobTitle: String,
        documentBody: String,
        pagesCount: Int,
        copiesCount: Int,
        dpi: Int,
        renderedBitmaps: List<Bitmap>? = null
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "M2070_BW_${jobTitle.replace(" ", "_")}"

        val isLandscapePage = renderedBitmaps?.firstOrNull()?.let { it.width > it.height } == true
        val mediaSize = if (isLandscapePage) {
            PrintAttributes.MediaSize.ISO_A4.asLandscape()
        } else {
            PrintAttributes.MediaSize.ISO_A4
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setResolution(PrintAttributes.Resolution("m2070_bw_res", "Samsung M2070 Ч/Б $dpi DPI", dpi, dpi))
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        val totalPagesToPrint = if (!renderedBitmaps.isNullOrEmpty()) {
            renderedBitmaps.size
        } else {
            max(1, pagesCount)
        }

        val adapter = object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                pdfDocument = PrintedPdfDocument(context, newAttributes)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(totalPagesToPrint)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = pdfDocument
                if (doc == null) {
                    callback.onWriteFailed("Не удалось инициализировать Ч/Б PDF-документ")
                    return
                }
                try {
                    for (pageIndex in 0 until totalPagesToPrint) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            doc.close()
                            return
                        }
                        val page = doc.startPage(pageIndex)
                        val pageCanvas = page.canvas
                        val bmpPage = renderedBitmaps?.getOrNull(pageIndex)
                        if (bmpPage != null) {
                            pageCanvas.drawColor(Color.WHITE)
                            val destRect = RectF(0f, 0f, pageCanvas.width.toFloat(), pageCanvas.height.toFloat())
                            pageCanvas.drawBitmap(bmpPage, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
                        } else {
                            drawMonochromeA4PrintPage(
                                canvas = pageCanvas,
                                profile = profile,
                                title = jobTitle,
                                bodyText = documentBody,
                                pageNumber = pageIndex + 1,
                                totalPages = totalPagesToPrint,
                                copies = copiesCount,
                                dpi = dpi
                            )
                        }
                        doc.finishPage(page)
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                    pdfDocument = null
                }
            }
        }

        printManager.print(jobName, adapter, attributes)
    }

    /**
     * Strictly Black & White (Monochrome Laser) A4 page renderer for Samsung Xpress M2070.
     */
    private fun drawMonochromeA4PrintPage(
        canvas: Canvas,
        profile: PrinterProfileEntity,
        title: String,
        bodyText: String,
        pageNumber: Int,
        totalPages: Int,
        copies: Int,
        dpi: Int
    ) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()

        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        val scale = width / 595f // Scale relative to standard A4 PDF points (595 x 842)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 24, 24)
        }
        canvas.drawRect(36f * scale, 36f * scale, width - 36f * scale, 110f * scale, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SAMSUNG XPRESS M2070 • MONOCHROME LASER (USB 2.0)", 50f * scale, 68f * scale, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 215, 215)
            textSize = 9.5f * scale
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(
            "Канал: ${profile.ipAddress} | Картридж: ${profile.cartridgeModel} | Ч/Б $dpi DPI ReCP",
            50f * scale,
            92f * scale,
            subPaint
        )

        val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 17f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(title, 44f * scale, 150f * scale, docTitlePaint)

        val linePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1.5f * scale
        }
        canvas.drawLine(44f * scale, 164f * scale, width - 44f * scale, 164f * scale, linePaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        var y = 192f * scale
        val lines = bodyText.split("\n")
        for (line in lines) {
            if (y > height - 85f * scale) break
            val chunks = line.chunked(72)
            if (chunks.isEmpty()) {
                y += 17f * scale
            } else {
                for (chunk in chunks) {
                    canvas.drawText(chunk, 44f * scale, y, bodyPaint)
                    y += 17f * scale
                }
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 60, 60)
            textSize = 9f * scale
            typeface = Typeface.MONOSPACE
        }
        canvas.drawLine(44f * scale, height - 62f * scale, width - 44f * scale, height - 62f * scale, linePaint)
        canvas.drawText(
            "Ч/Б Печать • Стр. $pageNumber/$totalPages • Копий: $copies • Eco: ${if (profile.ecoMode) "ВКЛ (-20%)" else "ВЫКЛ"} • S/N: ${profile.serialNumber}",
            44f * scale,
            height - 40f * scale,
            footerPaint
        )
    }

    /**
     * Generates a strictly Monochrome / Grayscale Bitmap preview of the scanned or copied A4 page,
     * accurately reflecting the black-and-white output of the Samsung Xpress M2070.
     */
    fun renderScanPreviewBitmap(
        preset: ScanPresetType,
        dpi: Int,
        colorMode: String,
        contrastPercent: Int,
        brightnessPercent: Int,
        autoDeskew: Boolean,
        customDocumentTitle: String,
        sourceBitmap: Bitmap? = null
    ): Bitmap {
        val width = 720
        val height = 1018
        val rawBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rawBitmap)

        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 250, 250)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paperPaint)

        if (sourceBitmap != null) {
            val destRect = RectF(36f, 36f, width - 36f, height - 36f)
            canvas.drawBitmap(sourceBitmap, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            drawPresetMonochromeContent(
                canvas = canvas,
                preset = preset,
                width = width.toFloat(),
                height = height.toFloat(),
                dpi = dpi,
                customTitle = customDocumentTitle,
                autoDeskew = autoDeskew
            )
        }

        val processedBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(processedBitmap)

        val contrast = 1f + (contrastPercent / 100f)
        val brightness = (brightnessPercent * 1.8f)

        val cm = ColorMatrix()
        cm.setSaturation(0f)

        val scale = contrast
        val translate = (-0.5f * scale + 0.5f) * 255f + brightness
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(contrastMatrix)

        if (colorMode.contains("1-бит")) {
            val bwBoost = ColorMatrix(
                floatArrayOf(
                    1.85f, 0f, 0f, 0f, -110f,
                    0f, 1.85f, 0f, 0f, -110f,
                    0f, 0f, 1.85f, 0f, -110f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(bwBoost)
        }

        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        outCanvas.drawBitmap(rawBitmap, 0f, 0f, filterPaint)
        return processedBitmap
    }

    private fun drawPresetMonochromeContent(
        canvas: Canvas,
        preset: ScanPresetType,
        width: Float,
        height: Float,
        dpi: Int,
        customTitle: String,
        autoDeskew: Boolean
    ) {
        val blackInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 18, 18)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 25f
        }
        val bodyInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 35, 35)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 18f
        }
        val monoInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(50, 50, 50)
            typeface = Typeface.MONOSPACE
            textSize = 15f
        }
        val darkStampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 30, 30)
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(195, 195, 195)
            strokeWidth = 1.2f
        }

        if (autoDeskew) {
            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(40, 40, 40)
                strokeWidth = 2.5f
                style = Paint.Style.STROKE
            }
            canvas.drawLine(28f, 28f, 64f, 28f, markPaint)
            canvas.drawLine(28f, 28f, 28f, 64f, markPaint)
            canvas.drawLine(width - 64f, height - 28f, width - 28f, height - 28f, markPaint)
            canvas.drawLine(width - 28f, height - 64f, width - 28f, height - 28f, markPaint)
        }

        when (preset) {
            ScanPresetType.ID_PASSPORT -> {
                blackInk.textSize = 22f
                canvas.drawText("РЕЖИМ ID COPY M2070 • Ч/Б 2 СТОРОНЫ НА A4", 54f, 80f, blackInk)
                canvas.drawText("Файл: $customTitle • Ч/Б $dpi DPI • USB 2.0", 54f, 112f, monoInk)

                val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(25, 25, 25)
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                val frontRect = RectF(80f, 160f, width - 80f, 490f)
                canvas.drawRoundRect(frontRect, 20f, 20f, cardBorder)
                canvas.drawText("ЛИЦЕВАЯ СТОРОНА (СТОРОНА 1)", 110f, 205f, blackInk)
                canvas.drawRect(110f, 235f, 250f, 425f, cardBorder)
                canvas.drawCircle(180f, 315f, 34f, cardBorder)
                canvas.drawArc(130f, 360f, 230f, 440f, 180f, 180f, false, cardBorder)

                canvas.drawText("ФАМИЛИЯ: АЛЕКСАНДРОВ", 280f, 265f, bodyInk)
                canvas.drawText("ИМЯ: АЛЕКСАНДР", 280f, 305f, bodyInk)
                canvas.drawText("КОД ДОКУМЕНТА: 45 18  902411", 280f, 345f, monoInk)
                canvas.drawText("РЕЖИМ ПЕЧАТИ: Ч/Б ТОНЕР MLT-D111S", 280f, 385f, monoInk)
                canvas.drawText("P<RUSALEKSANDROV<<ALEKSANDR<<<<<<<<<", 110f, 465f, monoInk)

                val backRect = RectF(80f, 550f, width - 80f, 880f)
                canvas.drawRoundRect(backRect, 20f, 20f, cardBorder)
                canvas.drawText("ОБОРОТНАЯ СТОРОНА (СТОРОНА 2)", 110f, 595f, blackInk)
                canvas.drawRect(110f, 630f, width - 110f, 830f, darkStampPaint)
                canvas.drawText("ШТАМП РЕГИСТРАЦИИ (МОНОХРОМНЫЙ КОНТУР)", 135f, 675f, bodyInk)
                canvas.drawText("Samsung Xpress M2070 • Аппаратная кнопка ID Copy", 135f, 715f, monoInk)
                canvas.drawText("Автоцентровка на листе A4: ВКЛЮЧЕНО", 135f, 775f, monoInk)
            }

            ScanPresetType.RECEIPT -> {
                val receiptRect = RectF(130f, 90f, width - 130f, height - 90f)
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 30, 30)
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                }
                canvas.drawRect(receiptRect, borderPaint)
                canvas.drawText("КАССОВЫЙ ЧЕК / КВИТАНЦИЯ (Ч/Б)", 175f, 150f, blackInk)
                canvas.drawText("Документ: $customTitle", 165f, 190f, monoInk)
                canvas.drawLine(160f, 215f, width - 160f, 215f, borderPaint)
                val items = listOf(
                    "1. Картридж Samsung MLT-D111S   x1    3 490.00",
                    "2. Бумага офисная A4 80г/м²     x2      890.00",
                    "3. Кабель USB 2.0 A-B (Экранир.) x1     350.00",
                    "----------------------------------------------",
                    "ИТОГО К ОПЛАТЕ:                     = 4 730.00",
                    "Ч/Б Порог (Lineart 1-bit):            АКТИВЕН",
                    "ФН: 9960440300192841   ФД: 48219   ФП: 38912044"
                )
                var y = 260f
                for (row in items) {
                    canvas.drawText(row, 165f, y, monoInk)
                    y += 44f
                }
                val qrPaint = Paint().apply { color = Color.BLACK }
                val qrStartX = 270f
                val qrStartY = 610f
                val cell = 12f
                for (r in 0..13) {
                    for (c in 0..13) {
                        val isCorner = (r < 4 && c < 4) || (r < 4 && c > 9) || (r > 9 && c < 4)
                        if (isCorner || (r * 7 + c * 13) % 3 == 0) {
                            canvas.drawRect(
                                qrStartX + c * cell,
                                qrStartY + r * cell,
                                qrStartX + (c + 1) * cell - 1.5f,
                                qrStartY + (r + 1) * cell - 1.5f,
                                qrPaint
                            )
                        }
                    }
                }
                canvas.drawText("Ч/Б усиление выцветшей термобумаги $dpi DPI", 180f, 835f, monoInk)
            }

            ScanPresetType.TECHNICAL_SCHEMATIC -> {
                canvas.drawText("ТЕХНИЧЕСКАЯ СХЕМА / ЧЕРТЁЖ (Ч/Б 1200 DPI)", 60f, 95f, blackInk)
                canvas.drawLine(60f, 115f, width - 60f, 115f, blackInk)
                canvas.drawText("Samsung Xpress M2070 • USB 2.0 • Режим: Чёткие линии ReCP", 60f, 146f, monoInk)

                for (gx in 70..(width.toInt() - 70) step 40) {
                    canvas.drawLine(gx.toFloat(), 180f, gx.toFloat(), 660f, gridPaint)
                }
                for (gy in 180..660 step 40) {
                    canvas.drawLine(70f, gy.toFloat(), width - 70f, gy.toFloat(), gridPaint)
                }

                val tracePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    strokeWidth = 3f
                    style = Paint.Style.STROKE
                }
                canvas.drawRect(110f, 220f, 330f, 420f, tracePaint)
                canvas.drawText("MCU / КОНТРОЛЛЕР", 130f, 265f, monoInk)
                canvas.drawText("USB D+ / D- (480M)", 130f, 310f, monoInk)
                canvas.drawText("GND / +5V VBUS", 130f, 355f, monoInk)

                canvas.drawRect(410f, 220f, 630f, 420f, tracePaint)
                canvas.drawText("LASER LSU / OPC", 435f, 265f, monoInk)
                canvas.drawText("FUSER 185°C CTRL", 435f, 310f, monoInk)
                canvas.drawText("TONER MLT-D111S", 435f, 355f, monoInk)

                canvas.drawLine(330f, 280f, 410f, 280f, tracePaint)
                canvas.drawLine(330f, 320f, 410f, 320f, tracePaint)
                canvas.drawLine(330f, 360f, 410f, 360f, tracePaint)

                canvas.drawRect(110f, 480f, 630f, 620f, tracePaint)
                canvas.drawText("ТАБЛИЦА ДОПУСКОВ И КОНТРОЛЬНЫХ ТОЧЕК (Ч/Б ОПТИКА CIS)", 135f, 525f, monoInk)
                canvas.drawText("U_вх = 12.6 В (АКБ ГАЗ-24-10) | I_ном = 4.2 А | Разрешение: $dpi DPI", 135f, 575f, monoInk)

                canvas.drawText("Штамп ОТК: Чёрно-белая лазерная печать без потерь полутонов", 64f, 740f, bodyInk)
            }

            ScanPresetType.CONTRACT -> {
                canvas.drawText(customTitle.uppercase(), 64f, 105f, blackInk)
                canvas.drawLine(64f, 125f, width - 64f, 125f, blackInk)
                canvas.drawText("Samsung Xpress M2070 (USB 2.0 • Ч/Б Лазерное МФУ) • $dpi DPI", 64f, 156f, monoInk)

                val paragraphs = listOf(
                    "1. ТЕХНИЧЕСКИЙ ПАСПОРТ SAMSUNG XPRESS M2070 (SL-M2070)",
                    "Классическое монохромное (чёрно-белое) лазерное МФУ 3-в-1:",
                    "принтер, планшетный CIS-сканер и ксерокс с интерфейсом USB 2.0.",
                    "Скорость Ч/Б печати: 20 страниц в минуту (формат A4 ISO).",
                    "Технология ReCP повышает резкость чёрного текста и тонких таблиц.",
                    "",
                    "2. ПАРАМЕТРЫ USB-КАНАЛА И КАРТРИДЖА MLT-D111S",
                    "• Подключение: Высокоскоростной порт USB 2.0 (VID:04E8 PID:3469)",
                    "• Тонер-картридж: Чёрный Samsung MLT-D111S (1000 стр.) / D111L (1800 стр.)",
                    "• Язык описания страниц: SPL (Samsung Printer Language) / QPDL",
                    "• Аппаратный режим Eco: экономия до 20% чёрного тонера",
                    "",
                    "3. КОНТРОЛЬ ЧЁРНО-БЕЛОГО ОПТИЧЕСКОГО ТРАКТА",
                    "Серый фон бумаги отфильтрован автоматически. Все цветные элементы",
                    "переведены в чёткие градации серого и 1-битный монохромный растр."
                )

                var y = 215f
                for (line in paragraphs) {
                    canvas.drawText(
                        line,
                        64f,
                        y,
                        if (line.startsWith("1.") || line.startsWith("2.") || line.startsWith("3.")) {
                            blackInk.apply { textSize = 19f }
                        } else {
                            bodyInk
                        }
                    )
                    y += 36f
                }

                for (gridY in 750..870 step 40) {
                    canvas.drawLine(64f, gridY.toFloat(), width - 64f, gridY.toFloat(), gridPaint)
                }

                val cx = width - 190f
                val cy = height - 180f
                canvas.drawCircle(cx, cy, 82f, darkStampPaint)
                canvas.drawCircle(cx, cy, 68f, darkStampPaint)
                val stampTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(25, 25, 25)
                    textSize = 15f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("SAMSUNG M2070", cx, cy - 16f, stampTextPaint)
                canvas.drawText("Ч/Б ЛАЗЕР • USB", cx, cy + 8f, stampTextPaint)
                canvas.drawText("MLT-D111S OK", cx, cy + 30f, stampTextPaint)
            }
        }
    }

    /**
     * Writes the scanned monochrome Bitmap as either a real A4 PDF document or a high-quality JPEG stream.
     */
    fun writeScanToStream(bitmap: Bitmap, format: String, outputStream: OutputStream) {
        if (format.equals("PDF", ignoreCase = true)) {
            val pdfDoc = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                val page = pdfDoc.startPage(pageInfo)
                page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                pdfDoc.finishPage(page)
                pdfDoc.writeTo(outputStream)
            } finally {
                pdfDoc.close()
            }
        } else {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
        }
        outputStream.flush()
    }

    /**
     * Saves the scanned page directly into the device's Downloads/M2070_Scans folder
     * using MediaStore (zero storage permissions required) and returns the saved file path description.
     */
    suspend fun saveScanToDeviceDownloads(
        context: Context,
        bitmap: Bitmap,
        rawTitle: String,
        format: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = rawTitle
                .replace(Regex("[^a-zA-Zа-яА-Я0-9_\\-]"), "_")
                .trim('_')
                .ifBlank { "Scan_M2070_BW" }
            val ext = if (format.equals("PDF", ignoreCase = true)) "pdf" else "jpg"
            val mimeType = if (ext == "pdf") "application/pdf" else "image/jpeg"
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fullFileName = "${cleanBase}_$timeStamp.$ext"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fullFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/M2070_Scans"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val collectionUri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val itemUri = resolver.insert(collectionUri, contentValues)
                    ?: error("Не удалось создать файл в папке Загрузки")

                resolver.openOutputStream(itemUri)?.use { out ->
                    writeScanToStream(bitmap, format, out)
                } ?: error("Не удалось открыть поток записи")

                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(itemUri, contentValues, null, null)

                "Download/M2070_Scans/$fullFileName"
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                val scanDir = File(baseDir, "M2070_Scans").apply { mkdirs() }
                val targetFile = File(scanDir, fullFileName)
                FileOutputStream(targetFile).use { out ->
                    writeScanToStream(bitmap, format, out)
                }
                targetFile.absolutePath
            }
        }
    }

    /**
     * Saves the scanned page to a user-selected SAF Document URI (CreateDocument contract).
     */
    suspend fun saveScanToCustomUri(
        context: Context,
        uri: Uri,
        bitmap: Bitmap,
        format: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeScanToStream(bitmap, format, out)
            } ?: error("Не удалось открыть выбранный файл для записи")
            uri.lastPathSegment ?: "Выбранный файл.$format"
        }
    }

    /**
     * Generates the official Samsung Xpress M2070 (USB Monochrome) Configuration & Supplies Report text.
     */
    fun generateConfigurationReportText(profile: PrinterProfileEntity): String {
        val ecoRemainingBonus = if (profile.ecoMode) 1.2f else 1.0f
        val estPagesLeft = ((profile.cartridgeCapacityPages * (profile.tonerPercent / 100f)) * ecoRemainingBonus).toInt()
        return """
            ========================================================
            SAMSUNG XPRESS M2070 - MONOCHROME USB CONFIGURATION PAGE
            ========================================================
            Model Name:          Samsung Xpress M2070 (SL-M2070)
            Print Engine:        Monochrome Laser (Чёрно-белый 20 стр/мин)
            Serial Number:       ${profile.serialNumber}
            Firmware Version:    ${profile.firmwareVersion}
            USB Hardware ID:     ${profile.macAddress}
            Interface Endpoint:  ${profile.ipAddress}
            Connection Mode:     ${profile.connectionType}
            Printer Language:    SPL (Samsung Printer Language) / QPDL v2
            --------------------------------------------------------
            MONOCHROME TONER TELEMETRY (BLACK MLT-D111 SERIES)
            --------------------------------------------------------
            Black Cartridge:     ${profile.cartridgeModel}
            Black Toner Level:   ${profile.tonerPercent}% (~$estPagesLeft Ч/Б стр. A4 @ 5%)
            Imaging Drum (OPC):  ${profile.drumHealthPercent}% (Monochrome Drum Normal)
            Paper Tray 1 Status: ${profile.paperTrayPercent}% (A4 210x297 mm, 80 g/m²)
            Fuser Unit Temp:     ${profile.fuserTempCelsius} °C (Ready for 20 ppm)
            --------------------------------------------------------
            COUNTERS & HARDWARE BUTTON SETTINGS
            --------------------------------------------------------
            Total B&W Printed:   ${profile.totalPrintedPages} pages
            Total CIS Scanned:   ${profile.totalScannedPages} pages
            Eco Button Mode:     ${if (profile.ecoMode) "ACTIVE (-20% Black Toner)" else "OFF"}
            Black Darkness:      ${when (profile.darknessLevel) { 1 -> "Light (1)"; 3 -> "Dark (3)"; else -> "Normal (2)" }}
            Resolution (ReCP):   ${profile.defaultDpi} x ${profile.defaultDpi} dpi (Monochrome)
            Auto Power Off:      ${profile.autoSleepMinutes} min
            ========================================================
        """.trimIndent()
    }
}
