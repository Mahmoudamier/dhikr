package com.dhikr.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class, ActiveSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DhikrDatabase : RoomDatabase() {

    abstract fun dhikrDao(): DhikrDao

    companion object {
        @Volatile
        private var instance: DhikrDatabase? = null

        fun getInstance(context: Context): DhikrDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DhikrDatabase::class.java,
                    "dhikr.db"
                ).build().also { instance = it }
            }
    }
}
