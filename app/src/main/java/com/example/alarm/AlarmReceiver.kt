package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.ClockDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != AlarmConstants.ACTION_ALARM_TRIGGER &&
            action != AlarmConstants.ACTION_TIMER_TRIGGER
        ) {
            return
        }

        val alarmId = intent.getIntExtra(AlarmConstants.EXTRA_ALARM_ID, -1)
        val isTimer = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_TIMER, false)
        val isTest = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_TEST, false)

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            this.action = AlarmConstants.ACTION_ALARM_TRIGGER
            putExtras(intent)
        }
        runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
        }

        // Update DB state: reschedule repeating alarms, turn off one-time alarms
        if (!isTimer && !isTest && alarmId > 0) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = ClockDatabase.getInstance(context).clockDao()
                    val alarm = dao.getAlarmById(alarmId)
                    if (alarm != null) {
                        if (alarm.isRepeating && alarm.isEnabled) {
                            AlarmScheduler(context).scheduleAlarm(alarm)
                        } else if (!alarm.isRepeating) {
                            dao.updateAlarm(alarm.copy(isEnabled = false))
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
