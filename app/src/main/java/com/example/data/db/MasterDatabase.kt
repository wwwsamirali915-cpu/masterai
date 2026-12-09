package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MemoryEntryEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MasterDatabase : RoomDatabase() {
    abstract fun masterDao(): MasterDao

    companion object {
        @Volatile
        private var INSTANCE: MasterDatabase? = null

        fun getInstance(context: Context): MasterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasterDatabase::class.java,
                    "master_ai_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
