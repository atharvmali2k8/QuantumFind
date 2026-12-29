package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LostItemEntity::class, CampusAlertEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class QuantumFindDatabase : RoomDatabase() {
    abstract fun quantumFindDao(): QuantumFindDao

    companion object {
        @Volatile
        private var INSTANCE: QuantumFindDatabase? = null

        fun getInstance(context: Context): QuantumFindDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuantumFindDatabase::class.java,
                    "quantumfind_swvsm.db",
                )
                    // Drop legacy v1 tables so upgraded installs start completely clean.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
