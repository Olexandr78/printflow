package com.example.data

import kotlinx.coroutines.flow.Flow

class PrinterRepository(private val dao: PrinterDao) {
    val allProfiles: Flow<List<PrinterProfileEntity>> = dao.getAllProfiles()
    val activeProfile: Flow<PrinterProfileEntity?> = dao.getActiveProfile()
    val allJobs: Flow<List<PrintScanJobEntity>> = dao.getAllJobs()

    suspend fun ensureSeeded() {
        if (dao.getProfileCount() == 0) {
            // Start with an unverified profile; never invent telemetry or historical jobs.
            dao.insertProfile(
                PrinterProfileEntity(
                    name = "Samsung Xpress M2070",
                    modelVariant = "Samsung Xpress M2070",
                    ipAddress = "USB://04E8:3469",
                    rawPort = 9100,
                    ippPort = 631,
                    connectionType = "USB OTG",
                    macAddress = "VID:04E8 PID:3469 (ожидает обнаружения)",
                    serialNumber = "Не считан",
                    firmwareVersion = "Не считана",
                    cartridgeModel = "MLT-D111S (не подтверждён)",
                    cartridgeCapacityPages = 1000,
                    tonerPercent = 0,
                    drumHealthPercent = 0,
                    paperTrayPercent = 0,
                    totalPrintedPages = 0,
                    totalScannedPages = 0,
                    ecoMode = false,
                    tonerSaveMode = false,
                    darknessLevel = 2,
                    defaultDpi = 600,
                    autoSleepMinutes = 15,
                    fuserTempCelsius = 0,
                    isSelected = true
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
