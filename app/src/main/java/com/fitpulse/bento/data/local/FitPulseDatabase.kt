package com.fitpulse.bento.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        SetEntryEntity::class,
        DailyActivityEntity::class,
        BodyMetricEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FitPulseDatabase : RoomDatabase() {
    abstract fun dao(): FitPulseDao

    companion object {
        @Volatile private var instance: FitPulseDatabase? = null
        fun get(context: Context): FitPulseDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context, FitPulseDatabase::class.java, "fitpulse.db")
                .build()
                .also { instance = it }
        }
    }
}
