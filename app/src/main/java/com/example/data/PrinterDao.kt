package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrinterDao {
    @Query("SELECT * FROM printer_profiles ORDER BY isSelected DESC, id ASC")
    fun getAllProfiles(): Flow<List<PrinterProfileEntity>>

    @Query("SELECT * FROM printer_profiles WHERE isSelected = 1 LIMIT 1")
    fun getActiveProfile(): Flow<PrinterProfileEntity?>

    @Query("SELECT COUNT(*) FROM printer_profiles")
    suspend fun getProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: PrinterProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: PrinterProfileEntity)

    @Query("UPDATE printer_profiles SET isSelected = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
    suspend fun selectProfile(profileId: Int)

    @Query("DELETE FROM printer_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Int)

    @Query("SELECT * FROM print_scan_jobs ORDER BY timestamp DESC")
    fun getAllJobs(): Flow<List<PrintScanJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: PrintScanJobEntity): Long

    @Query("DELETE FROM print_scan_jobs WHERE id = :jobId")
    suspend fun deleteJob(jobId: Int)

    @Query("DELETE FROM print_scan_jobs")
    suspend fun clearAllJobs()
}
