package com.sovit.pixsweep.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [PhotoEntity::class], version = 2, exportSchema = false)
abstract class PixSweepDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        /** v1 -> v2: quality_score column (sharpness + resolution + exposure). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE photo_analysis ADD COLUMN quality_score REAL NOT NULL DEFAULT -1")
            }
        }

        @Volatile private var instance: PixSweepDatabase? = null

        fun get(context: Context): PixSweepDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PixSweepDatabase::class.java,
                    "pixsweep.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
