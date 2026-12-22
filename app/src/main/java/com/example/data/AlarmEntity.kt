package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

/**
 * Represents a scheduled alarm stored locally in Room.
 * [repeatDaysMask] uses bit flags mapped to Calendar day constants:
 * bit 0 = Sunday (Calendar.SUNDAY = 1)
 * bit 1 = Monday
 * ...
 * bit 6 = Saturday (Calendar.SATURDAY = 7)
 * Mask 0 means a one-time alarm.
 */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    val repeatDaysMask: Int = 0,
    val vibrate: Boolean = true,
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "",
    val snoozeMinutes: Int = 10,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isRepeating: Boolean get() = repeatDaysMask != 0

    fun isDaySelected(calendarDayOfWeek: Int): Boolean {
        val bit = calendarDayOfWeek - Calendar.SUNDAY
        if (bit !in 0..6) return false
        return (repeatDaysMask and (1 shl bit)) != 0
    }

    companion object {
        const val MASK_ALL_DAYS = 0b1111111
        // Sun-Thu (common Arab workweek)
        const val MASK_ARAB_WORKDAYS = 0b0011111

        fun toggleDay(currentMask: Int, calendarDayOfWeek: Int): Int {
            val bit = calendarDayOfWeek - Calendar.SUNDAY
            if (bit !in 0..6) return currentMask
            return currentMask xor (1 shl bit)
        }
    }
}
