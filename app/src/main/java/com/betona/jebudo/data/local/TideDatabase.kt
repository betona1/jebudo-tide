package com.betona.jebudo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.betona.jebudo.data.model.TideAlarm

@Database(entities = [TideAlarm::class], version = 1, exportSchema = false)
abstract class TideDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
}
