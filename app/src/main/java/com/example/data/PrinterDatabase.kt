package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PrinterProfileEntity::class, PrintScanJobEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PrinterDatabase : RoomDatabase() {
    abstract fun printerDao(): PrinterDao

    companion object {
        @Volatile
        private var INSTANCE: PrinterDatabase? = null

        fun getDatabase(context: Context): PrinterDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PrinterDatabase::class.java,
                    "m2070_control_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
