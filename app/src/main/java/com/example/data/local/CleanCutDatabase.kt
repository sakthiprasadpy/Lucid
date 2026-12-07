package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TrackEntity::class, ClipEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CleanCutDatabase : RoomDatabase() {
    abstract fun dao(): CleanCutDao

    companion object {
        @Volatile
        private var INSTANCE: CleanCutDatabase? = null

        fun getInstance(context: Context): CleanCutDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CleanCutDatabase::class.java,
                    "clean_cut_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
