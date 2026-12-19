package com.fitpulse.bento.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        SetEntryEntity::class,
        DailyActivityEntity::class,
        BodyMetricEntity::class,
        RoutineTemplateEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class FitPulseDatabase : RoomDatabase() {
    abstract fun dao(): FitPulseDao

    companion object {
        @Volatile private var instance: FitPulseDatabase? = null
        fun get(context: Context): FitPulseDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context, FitPulseDatabase::class.java, "fitpulse.db")
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { instance = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routine_templates` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `sourceDay` TEXT NOT NULL, " +
                        "`exerciseNames` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
            }
        }
    }
}
