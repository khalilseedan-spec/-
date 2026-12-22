package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.TimeFormatter
import com.example.ui.TimerState
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TimerDisplayStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TimerScreen(
    timerState: TimerState,
    onUpdatePicker: (hours: Int?, minutes: Int?, seconds: Int?) -> Unit,
    onSelectPreset: (minutes: Int) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onAddMinute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActiveSession = timerState.isRunning || timerState.isPaused || timerState.isFinished
    val progress = if (timerState.totalDurationMillis > 0L) {
        (timerState.remainingMillis.toFloat() / timerState.totalDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.timer_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            if (isActiveSession) {
                // Active circular countdown ring
                item {
                    val primary = if (timerState.isFinished) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    val ringCd = stringResource(R.string.cd_timer_ring)

                    Box(
                        modifier = Modifier
                            .size(270.dp)
                            .semantics { contentDescription = ringCd },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 10.dp.toPx()
                            val diameter = min(size.width, size.height) - strokeWidth * 2f
                            val topLeft = Offset(
                                (size.width - diameter) / 2f,
                                (size.height - diameter) / 2f
                            )
                            val arcSize = Size(diameter, diameter)

                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            val sweep = progress * 360f
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = primary,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )

                                // Glowing indicator bead at leading edge
                                val endAngleRad = (sweep - 90f) * (PI / 180.0)
                                val radius = diameter / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dotCenter = Offset(
                                    center.x + (radius * cos(endAngleRad)).toFloat(),
                                    center.y + (radius * sin(endAngleRad)).toFloat()
                                )
                                drawCircle(
                                    color = primary.copy(alpha = 0.28f),
                                    radius = 12.dp.toPx(),
                                    center = dotCenter
                                )
                                drawCircle(
                                    color = primary,
                                    radius = 6.dp.toPx(),
                                    center = dotCenter
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = TimeFormatter.formatDurationTimer(timerState.remainingMillis),
                                style = TimerDisplayStyle.merge(
                                    TextStyle(textDirection = TextDirection.Ltr)
                                ),
                                color = if (timerState.isFinished) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (timerState.isFinished) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.timer_finished_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            } else {
                                Spacer(Modifier.height(4.dp))
                                FilledTonalButton(
                                    onClick = onAddMinute,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("timer_add_minute_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.timer_add_minute))
                                }
                            }
                        }
                    }
                }
            } else {
                // Idle H:M:S Stepper card
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(32.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            // Keep H:M:S visually LTR inside RTL layout
                            TimerStepperColumn(
                                label = stringResource(R.string.timer_seconds),
                                value = timerState.pickerSeconds,
                                onIncrement = {
                                    onUpdatePicker(null, null, (timerState.pickerSeconds + 5) % 60)
                                },
                                onDecrement = {
                                    val next = if (timerState.pickerSeconds - 5 < 0) 55 else timerState.pickerSeconds - 5
                                    onUpdatePicker(null, null, next)
                                }
                            )
                            Text(
                                text = ":",
                                style = TimerDisplayStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 18.dp)
                            )
                            TimerStepperColumn(
                                label = stringResource(R.string.timer_minutes),
                                value = timerState.pickerMinutes,
                                onIncrement = {
                                    onUpdatePicker(null, (timerState.pickerMinutes + 1) % 60, null)
                                },
                                onDecrement = {
                                    val next = if (timerState.pickerMinutes - 1 < 0) 59 else timerState.pickerMinutes - 1
                                    onUpdatePicker(null, next, null)
                                }
                            )
                            Text(
                                text = ":",
                                style = TimerDisplayStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 18.dp)
                            )
                            TimerStepperColumn(
                                label = stringResource(R.string.timer_hours),
                                value = timerState.pickerHours,
                                onIncrement = {
                                    onUpdatePicker((timerState.pickerHours + 1) % 24, null, null)
                                },
                                onDecrement = {
                                    val next = if (timerState.pickerHours - 1 < 0) 23 else timerState.pickerHours - 1
                                    onUpdatePicker(next, null, null)
                                }
                            )
                        }
                    }
                }

                // Quick presets
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.timer_presets),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val presets = listOf(1, 5, 10, 15, 25, 45)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { mins ->
                                val isSelected = timerState.pickerHours == mins / 60 &&
                                    timerState.pickerMinutes == mins % 60 &&
                                    timerState.pickerSeconds == 0
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectPreset(mins) },
                                    label = { Text(stringResource(R.string.alarm_minutes_short, mins)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Action controls row
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isActiveSession) {
                        OutlinedButton(
                            onClick = onReset,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("timer_reset_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.timer_reset))
                        }

                        Spacer(Modifier.width(16.dp))

                        if (!timerState.isFinished) {
                            Button(
                                onClick = { if (timerState.isRunning) onPause() else onStart() },
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(56.dp)
                                    .widthIn(min = 148.dp)
                                    .testTag("timer_primary_action_button")
                            ) {
                                Icon(
                                    imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (timerState.isRunning) R.string.timer_pause else R.string.timer_resume
                                    ),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    } else {
                        val canStart = timerState.totalDurationMillis > 0L
                        Button(
                            onClick = onStart,
                            enabled = canStart,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(58.dp)
                                .widthIn(min = 180.dp)
                                .testTag("timer_start_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.timer_start),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerStepperColumn(
    label: String,
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        FilledTonalIconButton(
            onClick = onIncrement,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.cd_increase)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = String.format(Locale.US, "%02d", value),
            style = TimerDisplayStyle.merge(TabularNumberStyle.copy(fontSize = 42.sp)),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        FilledTonalIconButton(
            onClick = onDecrement,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_decrease)
            )
        }
    }
}
