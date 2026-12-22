package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import java.util.Calendar

class AlarmService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: AlarmConstants.ACTION_ALARM_TRIGGER

        if (action == AlarmConstants.ACTION_STOP_SERVICE || action == AlarmConstants.ACTION_ALARM_DISMISS) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getIntExtra(AlarmConstants.EXTRA_ALARM_ID, -1) ?: -1
        val label = intent?.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty()
        val hour = intent?.getIntExtra(
            AlarmConstants.EXTRA_ALARM_HOUR,
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        ) ?: 0
        val minute = intent?.getIntExtra(
            AlarmConstants.EXTRA_ALARM_MINUTE,
            Calendar.getInstance().get(Calendar.MINUTE)
        ) ?: 0
        val vibrate = intent?.getBooleanExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, true) ?: true
        val ringtoneUri = intent?.getStringExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI).orEmpty()
        val snoozeMinutes = intent?.getIntExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, 10) ?: 10
        val isTimer = intent?.getBooleanExtra(AlarmConstants.EXTRA_IS_TIMER, false) ?: false

        if (action == AlarmConstants.ACTION_ALARM_SNOOZE && !isTimer) {
            AlarmScheduler(this).scheduleSnooze(
                alarmId = alarmId,
                label = label,
                hour = hour,
                minute = minute,
                vibrate = vibrate,
                ringtoneUri = ringtoneUri,
                snoozeMinutes = snoozeMinutes
            )
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        acquireWakeLock()

        val notification = buildRingingNotification(
            alarmId = alarmId,
            label = label,
            hour = hour,
            minute = minute,
            vibrate = vibrate,
            ringtoneUri = ringtoneUri,
            snoozeMinutes = snoozeMinutes,
            isTimer = isTimer
        )

        startForeground(
            if (isTimer) AlarmConstants.NOTIFICATION_ID_TIMER else AlarmConstants.NOTIFICATION_ID_ALARM,
            notification
        )

        startAudio(ringtoneUri)
        if (vibrate) startVibration()

        // Also attempt to show ringing screen immediately
        val ringingIntent = AlarmRingingActivity.createIntent(
            context = this,
            alarmId = alarmId,
            label = label,
            hour = hour,
            minute = minute,
            vibrate = vibrate,
            ringtoneUri = ringtoneUri,
            snoozeMinutes = snoozeMinutes,
            isTimer = isTimer
        )
        runCatching { startActivity(ringingIntent) }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "ClockApp:AlarmWakeLock"
                )
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(10 * 60_000L)
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                AlarmConstants.CHANNEL_ID,
                getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.alarm_channel_desc)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildRingingNotification(
        alarmId: Int,
        label: String,
        hour: Int,
        minute: Int,
        vibrate: Boolean,
        ringtoneUri: String,
        snoozeMinutes: Int,
        isTimer: Boolean
    ): Notification {
        val fullScreenIntent = AlarmRingingActivity.createIntent(
            context = this,
            alarmId = alarmId,
            label = label,
            hour = hour,
            minute = minute,
            vibrate = vibrate,
            ringtoneUri = ringtoneUri,
            snoozeMinutes = snoozeMinutes,
            isTimer = isTimer
        )
        val fullScreenPi = PendingIntent.getActivity(
            this,
            alarmId.coerceAtLeast(1) + 100,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmService::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_DISMISS
        }
        val dismissPi = PendingIntent.getService(
            this,
            101,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayTitle = when {
            isTimer -> getString(R.string.timer_finished_title)
            label.isNotBlank() -> label
            else -> getString(R.string.alarm_ringing_title)
        }
        val (hm, period) = TimeFormatter.formatHourMinute(hour, minute, false)
        val displayContent = if (isTimer) getString(R.string.timer_title) else "$hm $period"

        val builder = NotificationCompat.Builder(this, AlarmConstants.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(displayTitle)
            .setContentText(displayContent)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .addAction(0, getString(R.string.alarm_dismiss), dismissPi)

        if (!isTimer) {
            val snoozeIntent = Intent(this, AlarmService::class.java).apply {
                action = AlarmConstants.ACTION_ALARM_SNOOZE
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmConstants.EXTRA_ALARM_HOUR, hour)
                putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, minute)
                putExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, vibrate)
                putExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
                putExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, snoozeMinutes)
            }
            val snoozePi = PendingIntent.getService(
                this,
                102,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, getString(R.string.alarm_snooze), snoozePi)
        }

        return builder.build()
    }

    private fun startAudio(ringtoneUriStr: String) {
        stopAudio()
        val candidateUri = if (ringtoneUriStr.isNotBlank()) {
            Uri.parse(ringtoneUriStr)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        }

        if (candidateUri == null) return

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, candidateUri)
                isLooping = true
                prepare()
                start()
            }
            mediaPlayer = player
        }.onFailure {
            val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            if (fallback != null && fallback != candidateUri) {
                runCatching {
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(this@AlarmService, fallback)
                        isLooping = true
                        prepare()
                        start()
                    }
                }
            }
        }
    }

    private fun startVibration() {
        stopVibration()
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 600, 350, 600, 650)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        }
    }

    private fun stopAudio() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }

    private fun stopVibration() {
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun stopAlarmAndSelf() {
        stopAudio()
        stopVibration()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudio()
        stopVibration()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        super.onDestroy()
    }

    companion object {
        fun stop(context: Context) {
            val intent = Intent(context, AlarmService::class.java).apply {
                action = AlarmConstants.ACTION_STOP_SERVICE
            }
            runCatching { context.stopService(intent) }
        }
    }
}
