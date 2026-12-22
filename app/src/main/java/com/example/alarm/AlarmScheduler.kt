package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity

object AlarmConstants {
    const val CHANNEL_ID = "clock_alarm_ringing_channel"
    const val CHANNEL_TIMER_ID = "clock_timer_finished_channel"
    const val NOTIFICATION_ID_ALARM = 4001
    const val NOTIFICATION_ID_TIMER = 4002

    const val ACTION_ALARM_TRIGGER = "com.example.alarm.ACTION_ALARM_TRIGGER"
    const val ACTION_ALARM_DISMISS = "com.example.alarm.ACTION_ALARM_DISMISS"
    const val ACTION_ALARM_SNOOZE = "com.example.alarm.ACTION_ALARM_SNOOZE"
    const val ACTION_TIMER_TRIGGER = "com.example.alarm.ACTION_TIMER_TRIGGER"
    const val ACTION_STOP_SERVICE = "com.example.alarm.ACTION_STOP_SERVICE"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_ALARM_VIBRATE = "extra_alarm_vibrate"
    const val EXTRA_ALARM_RINGTONE_URI = "extra_alarm_ringtone_uri"
    const val EXTRA_ALARM_SNOOZE_MINUTES = "extra_alarm_snooze_minutes"
    const val EXTRA_IS_TIMER = "extra_is_timer"
    const val EXTRA_IS_TEST = "extra_is_test"

    const val REQUEST_CODE_TIMER = 999_001
    const val REQUEST_CODE_SNOOZE_OFFSET = 500_000
}

class AlarmScheduler(private val context: Context) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: AlarmEntity): Long {
        val triggerAt = TimeFormatter.computeNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask
        )
        scheduleExactAt(
            requestCode = alarm.id,
            triggerAtMillis = triggerAt,
            intent = buildAlarmIntent(alarm, isTimer = false, isTest = false)
        )
        return triggerAt
    }

    fun scheduleSnooze(
        alarmId: Int,
        label: String,
        hour: Int,
        minute: Int,
        vibrate: Boolean,
        ringtoneUri: String,
        snoozeMinutes: Int
    ): Long {
        val triggerAt = System.currentTimeMillis() + (snoozeMinutes.coerceAtLeast(1) * 60_000L)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_TRIGGER
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmConstants.EXTRA_ALARM_HOUR, hour)
            putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, minute)
            putExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmConstants.EXTRA_IS_TIMER, false)
            putExtra(AlarmConstants.EXTRA_IS_TEST, false)
        }
        scheduleExactAt(
            requestCode = AlarmConstants.REQUEST_CODE_SNOOZE_OFFSET + alarmId,
            triggerAtMillis = triggerAt,
            intent = intent
        )
        return triggerAt
    }

    fun cancelAlarm(alarmId: Int) {
        val mainPi = PendingIntent.getBroadcast(
            context,
            alarmId,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmConstants.ACTION_ALARM_TRIGGER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(mainPi)

        val snoozePi = PendingIntent.getBroadcast(
            context,
            AlarmConstants.REQUEST_CODE_SNOOZE_OFFSET + alarmId,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmConstants.ACTION_ALARM_TRIGGER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(snoozePi)
    }

    fun scheduleTimer(triggerAtMillis: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_TIMER_TRIGGER
            putExtra(AlarmConstants.EXTRA_ALARM_ID, AlarmConstants.REQUEST_CODE_TIMER)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, "انتهى المؤقت")
            putExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, true)
            putExtra(AlarmConstants.EXTRA_IS_TIMER, true)
        }
        scheduleExactAt(AlarmConstants.REQUEST_CODE_TIMER, triggerAtMillis, intent)
    }

    fun cancelTimer() {
        val pi = PendingIntent.getBroadcast(
            context,
            AlarmConstants.REQUEST_CODE_TIMER,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmConstants.ACTION_TIMER_TRIGGER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    private fun buildAlarmIntent(alarm: AlarmEntity, isTimer: Boolean, isTest: Boolean): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_TRIGGER
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmConstants.EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, alarm.vibrate)
            putExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(AlarmConstants.EXTRA_IS_TIMER, isTimer)
            putExtra(AlarmConstants.EXTRA_IS_TEST, isTest)
        }
    }

    private fun scheduleExactAt(requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
