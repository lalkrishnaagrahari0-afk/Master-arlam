package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_items ORDER BY startMinutes ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<RoutineItemEntity>>

    @Query("SELECT * FROM routine_items ORDER BY startMinutes ASC, sortOrder ASC, id ASC")
    suspend fun getAll(): List<RoutineItemEntity>

    @Query("SELECT * FROM routine_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): RoutineItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RoutineItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RoutineItemEntity)

    @Update
    suspend fun update(item: RoutineItemEntity)

    @Query("DELETE FROM routine_items WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM routine_items")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM routine_items")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(id), 100) FROM routine_items")
    suspend fun maxId(): Int
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions WHERE dateKey = :dateKey ORDER BY timestampMillis DESC")
    fun observeByDate(dateKey: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecent(): Flow<List<StudySessionEntity>>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM study_sessions WHERE dateKey = :dateKey")
    fun observeTotalSecondsForDate(dateKey: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionEntity): Long
}

@Dao
interface SleepLogDao {
    @Query("SELECT * FROM sleep_logs ORDER BY sleepStartMillis DESC LIMIT 30")
    fun observeRecent(): Flow<List<SleepLogEntity>>

    @Query("SELECT * FROM sleep_logs WHERE wakeEndMillis IS NULL ORDER BY sleepStartMillis DESC LIMIT 1")
    fun observeActiveSleep(): Flow<SleepLogEntity?>

    @Query("SELECT * FROM sleep_logs WHERE wakeEndMillis IS NULL ORDER BY sleepStartMillis DESC LIMIT 1")
    suspend fun getActiveSleep(): SleepLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SleepLogEntity): Long

    @Update
    suspend fun update(log: SleepLogEntity)
}

@Dao
interface NotificationLogDao {
    @Query("SELECT * FROM notification_logs ORDER BY triggeredAtMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<NotificationLogEntity>>

    @Query("SELECT COUNT(*) FROM notification_logs WHERE routineId = :routineId AND eventType = :eventType AND dateKey = :dateKey")
    suspend fun countForEvent(routineId: Int, eventType: String, dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: NotificationLogEntity)

    @Query("DELETE FROM notification_logs")
    suspend fun clearAll()
}
