package com.example.data

import android.content.Context
import com.example.alarm.AlarmScheduler
import kotlinx.coroutines.flow.Flow

class ClockRepository(private val context: Context) {
    private val dao = ClockDatabase.getInstance(context).clockDao()
    val scheduler = AlarmScheduler(context)

    val alarms: Flow<List<AlarmEntity>> = dao.observeAlarms()
    val worldClocks: Flow<List<WorldClockEntity>> = dao.observeWorldClocks()

    suspend fun saveAlarm(alarm: AlarmEntity): Long {
        val savedId = if (alarm.id == 0) {
            dao.insertAlarm(alarm).toInt()
        } else {
            dao.updateAlarm(alarm)
            alarm.id
        }
        val persisted = alarm.copy(id = savedId)
        return if (persisted.isEnabled) {
            scheduler.scheduleAlarm(persisted)
        } else {
            scheduler.cancelAlarm(persisted.id)
            0L
        }
    }

    suspend fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean): Long {
        val updated = alarm.copy(isEnabled = enabled)
        dao.updateAlarm(updated)
        return if (enabled) {
            scheduler.scheduleAlarm(updated)
        } else {
            scheduler.cancelAlarm(updated.id)
            0L
        }
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) {
        scheduler.cancelAlarm(alarm.id)
        dao.deleteAlarm(alarm)
    }

    suspend fun addWorldClock(city: CityCatalogItem, sortOrder: Int) {
        dao.insertWorldClock(
            WorldClockEntity(
                zoneId = city.zoneId,
                arabicCity = city.arabicCity,
                arabicCountry = city.arabicCountry,
                sortOrder = sortOrder
            )
        )
    }

    suspend fun removeWorldClock(zoneId: String) {
        dao.deleteWorldClock(zoneId)
    }
}
