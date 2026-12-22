package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClockPreferences
import com.example.ui.theme.ClockAppTheme
import com.example.ui.theme.ClockHeroStyle

class AlarmRingingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenBehavior()

        val alarmId = intent.getIntExtra(AlarmConstants.EXTRA_ALARM_ID, -1)
        val label = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty()
        val hour = intent.getIntExtra(AlarmConstants.EXTRA_ALARM_HOUR, 0)
        val minute = intent.getIntExtra(AlarmConstants.EXTRA_ALARM_MINUTE, 0)
        val vibrate = intent.getBooleanExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, true)
        val ringtoneUri = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI).orEmpty()
        val snoozeMinutes = intent.getIntExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, 10)
        val isTimer = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_TIMER, false)
        val is24Hour = ClockPreferences(this).is24HourFormat

        setContent {
            ClockAppTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AlarmRingingScreen(
                        label = label,
                        hour = hour,
                        minute = minute,
                        is24Hour = is24Hour,
                        snoozeMinutes = snoozeMinutes,
                        isTimer = isTimer,
                        onDismiss = {
                            AlarmService.stop(this)
                            finish()
                        },
                        onSnooze = {
                            val triggerAt = AlarmScheduler(this).scheduleSnooze(
                                alarmId = alarmId,
                                label = label,
                                hour = hour,
                                minute = minute,
                                vibrate = vibrate,
                                ringtoneUri = ringtoneUri,
                                snoozeMinutes = snoozeMinutes
                            )
                            val timeStr = TimeFormatter.formatTimeFromMillis(triggerAt, is24Hour)
                            Toast.makeText(
                                this,
                                getString(R.string.alarm_snoozed_status, timeStr),
                                Toast.LENGTH_SHORT
                            ).show()
                            AlarmService.stop(this)
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun configureLockScreenBehavior() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }

    companion object {
        fun createIntent(
            context: Context,
            alarmId: Int,
            label: String,
            hour: Int,
            minute: Int,
            vibrate: Boolean,
            ringtoneUri: String,
            snoozeMinutes: Int,
            isTimer: Boolean
        ): Intent {
            return Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmConstants.EXTRA_ALARM_HOUR, hour)
                putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, minute)
                putExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, vibrate)
                putExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
                putExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, snoozeMinutes)
                putExtra(AlarmConstants.EXTRA_IS_TIMER, isTimer)
            }
        }
    }
}

@Composable
private fun AlarmRingingScreen(
    label: String,
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    snoozeMinutes: Int,
    isTimer: Boolean,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "ring_pulse")
    val outerScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outer_scale"
    )
    val midScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mid_scale"
    )

    val (hm, period) = TimeFormatter.formatHourMinute(hour, minute, is24Hour)
    val displayTitle = when {
        isTimer -> stringResource(R.string.timer_finished_title)
        label.isNotBlank() -> label
        else -> stringResource(R.string.alarm_ringing_title)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .safeDrawingPadding()
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(24.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .scale(outerScale)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    )
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .scale(midScale)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    )
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                if (!isTimer) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = hm,
                            style = ClockHeroStyle.merge(
                                TextStyle(
                                    fontSize = 76.sp,
                                    textDirection = TextDirection.Ltr
                                )
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (period.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = period,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 14.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isTimer) {
                    FilledTonalButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .testTag("ringing_snooze_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Snooze, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.alarm_snooze_for, snoozeMinutes),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("ringing_dismiss_button")
                ) {
                    Icon(imageVector = Icons.Rounded.AlarmOff, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.alarm_dismiss),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    }
}
