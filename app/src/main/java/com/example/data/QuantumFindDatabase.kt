package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE lost_items ADD COLUMN exactSubLocation TEXT")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE lost_items ADD COLUMN remoteId TEXT")
        db.execSQL("ALTER TABLE lost_items ADD COLUMN ownerId TEXT")
        db.execSQL("ALTER TABLE lost_items ADD COLUMN photoPath TEXT")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_profiles (
                id TEXT NOT NULL PRIMARY KEY,
                fullName TEXT NOT NULL,
                dobIso TEXT,
                email TEXT NOT NULL,
                phone TEXT NOT NULL,
                institution TEXT NOT NULL,
                role TEXT NOT NULL,
                avatarUrl TEXT,
                localAvatarPath TEXT,
                avatarSizeKb INTEGER,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS resolved_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                remoteId TEXT,
                originalItemId TEXT,
                itemName TEXT NOT NULL,
                category TEXT NOT NULL,
                campusZone TEXT,
                ownerId TEXT,
                ownerName TEXT,
                finderId TEXT,
                finderName TEXT,
                resolvedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        LostItemEntity::class,
        CampusAlertEntity::class,
        UserProfileEntity::class,
        ResolvedLogEntity::class,
    ],
    version = 4,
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
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
