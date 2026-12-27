package com.dhikr.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SessionEntity::class, ActiveSessionEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DhikrDatabase : RoomDatabase() {

    abstract fun dhikrDao(): DhikrDao

    companion object {
        /**
         * Adds the optional adhkar link to the live counter; existing rows keep their data.
         * Room keeps field names as column names, so the column is `dhikrId` (camelCase), exactly
         * like the other columns of this table (`linkedSessionId`, `lastActivityAt`, ...).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE active_session ADD COLUMN dhikrId TEXT")
            }
        }

        @Volatile
        private var instance: DhikrDatabase? = null

        fun getInstance(context: Context): DhikrDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DhikrDatabase::class.java,
                    "dhikr.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
