package com.stepassist.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WalkEntity::class, GpsPointEntity::class, SensorSampleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class StepAssistDatabase : RoomDatabase() {

    abstract fun walkDao(): WalkDao
    abstract fun gpsPointDao(): GpsPointDao
    abstract fun sensorSampleDao(): SensorSampleDao

    companion object {
        @Volatile
        private var INSTANCE: StepAssistDatabase? = null

        fun getDatabase(context: Context): StepAssistDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StepAssistDatabase::class.java,
                    "stepassist_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
