package com.sovit.pixsweep.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PhotoEntity::class], version = 1, exportSchema = false)
abstract class PixSweepDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        @Volatile private var instance: PixSweepDatabase? = null

        fun get(context: Context): PixSweepDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PixSweepDatabase::class.java,
                    "pixsweep.db"
                ).build().also { instance = it }
            }
    }
}
