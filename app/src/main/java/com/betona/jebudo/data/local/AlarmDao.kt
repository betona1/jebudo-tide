package com.betona.jebudo.data.local

import androidx.room.*
import com.betona.jebudo.data.model.TideAlarm
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM tide_alarms ORDER BY triggerTimeMillis ASC")
    fun getAllAlarms(): Flow<List<TideAlarm>>

    @Query("SELECT * FROM tide_alarms WHERE enabled = 1 AND fired = 0 ORDER BY triggerTimeMillis ASC")
    suspend fun getActiveAlarms(): List<TideAlarm>

    @Query("SELECT * FROM tide_alarms WHERE date = :date")
    fun getAlarmsForDate(date: String): Flow<List<TideAlarm>>

    @Query("SELECT * FROM tide_alarms WHERE id = :id")
    suspend fun getAlarmById(id: String): TideAlarm?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: TideAlarm)

    @Delete
    suspend fun deleteAlarm(alarm: TideAlarm)

    @Query("DELETE FROM tide_alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: String)

    @Query("DELETE FROM tide_alarms WHERE date = :date")
    suspend fun deleteAlarmsByDate(date: String)

    @Query("UPDATE tide_alarms SET fired = 1 WHERE id = :id")
    suspend fun markFired(id: String)

    @Query("DELETE FROM tide_alarms WHERE fired = 1 AND triggerTimeMillis < :cutoff")
    suspend fun cleanupExpired(cutoff: Long)

    @Query("SELECT COUNT(*) FROM tide_alarms WHERE date = :date AND enabled = 1")
    fun countAlarmsForDate(date: String): Flow<Int>
}
