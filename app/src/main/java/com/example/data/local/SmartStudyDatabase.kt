package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RoutineItemEntity::class,
        StudySessionEntity::class,
        SleepLogEntity::class,
        NotificationLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartStudyDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun sleepLogDao(): SleepLogDao
    abstract fun notificationLogDao(): NotificationLogDao

    companion object {
        @Volatile
        private var INSTANCE: SmartStudyDatabase? = null

        fun getInstance(context: Context): SmartStudyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartStudyDatabase::class.java,
                    "smart_study_alarm.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
