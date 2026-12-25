package com.example.voltmonitoring.data

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HistoryDayEntity::class,
        HistoryMinuteEntity::class,
        OutageEventEntity::class,
        EventNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `event_notes` (" +
                        "`epoch` INTEGER NOT NULL, " +
                        "`startMs` INTEGER NOT NULL, " +
                        "`text` TEXT NOT NULL, " +
                        "PRIMARY KEY(`epoch`, `startMs`))"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "voltmonitoring.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
