package com.betona.jebudo.data.repository

import com.betona.jebudo.data.local.AlarmDao
import com.betona.jebudo.data.model.TideAlarm
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepository @Inject constructor(
    private val alarmDao: AlarmDao
) {
    fun getAllAlarms(): Flow<List<TideAlarm>> = alarmDao.getAllAlarms()

    fun getAlarmsForDate(date: String): Flow<List<TideAlarm>> = alarmDao.getAlarmsForDate(date)

    suspend fun getActiveAlarms(): List<TideAlarm> = alarmDao.getActiveAlarms()

    suspend fun getAlarmById(id: String): TideAlarm? = alarmDao.getAlarmById(id)

    suspend fun upsertAlarm(alarm: TideAlarm) = alarmDao.upsertAlarm(alarm)

    suspend fun deleteAlarm(id: String) = alarmDao.deleteAlarmById(id)

    suspend fun deleteAlarmsByDate(date: String) = alarmDao.deleteAlarmsByDate(date)

    suspend fun markFired(id: String) = alarmDao.markFired(id)

    suspend fun cleanupExpired() {
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000
        alarmDao.cleanupExpired(cutoff)
    }

    fun countAlarmsForDate(date: String): Flow<Int> = alarmDao.countAlarmsForDate(date)
}
