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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.TimeFormatter
import com.example.ui.StopwatchState
import com.example.ui.theme.StopwatchDisplayStyle
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StopwatchScreen(
    stopwatchState: StopwatchState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycleProgress = ((stopwatchState.elapsedMillis % 60_000L) / 60_000f).coerceIn(0f, 1f)
    val hasStarted = stopwatchState.elapsedMillis > 0L || stopwatchState.isRunning

    val fastestLapId = if (stopwatchState.laps.size >= 2) {
        stopwatchState.laps.minByOrNull { it.lapDurationMillis }?.index
    } else null
    val slowestLapId = if (stopwatchState.laps.size >= 2) {
        stopwatchState.laps.maxByOrNull { it.lapDurationMillis }?.index
    } else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.stopwatch_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            // Dial readout
            val primary = MaterialTheme.colorScheme.secondary
            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            val ringCd = stringResource(R.string.cd_stopwatch_ring)

            Box(
                modifier = Modifier
                    .size(252.dp)
                    .semantics { contentDescription = ringCd },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 6.dp.toPx()
                    val diameter = min(size.width, size.height) - strokeWidth * 2f - 12.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = diameter / 2f
                    val topLeft = Offset(center.x - radius, center.y - radius)

                    // Outer subtle minute ticks
                    for (i in 0 until 60) {
                        val angleRad = ((i * 6f) - 90f) * (PI / 180.0)
                        val isMajor = i % 5 == 0
                        val outerR = radius + 12.dp.toPx()
                        val innerR = radius + if (isMajor) 4.dp.toPx() else 8.dp.toPx()
                        drawLine(
                            color = if (isMajor) primary.copy(alpha = 0.4f) else tickColor,
                            start = Offset(
                                center.x + (outerR * cos(angleRad)).toFloat(),
                                center.y + (outerR * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (innerR * cos(angleRad)).toFloat(),
                                center.y + (innerR * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth)
                    )

                    if (hasStarted) {
                        val sweep = cycleProgress * 360f
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        val endRad = (sweep - 90f) * (PI / 180.0)
                        val dotPos = Offset(
                            center.x + (radius * cos(endRad)).toFloat(),
                            center.y + (radius * sin(endRad)).toFloat()
                        )
                        drawCircle(color = primary, radius = 5.dp.toPx(), center = dotPos)
                    }
                }

                Text(
                    text = TimeFormatter.formatStopwatch(stopwatchState.elapsedMillis),
                    style = StopwatchDisplayStyle.merge(
                        TextStyle(textDirection = TextDirection.Ltr)
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(22.dp))

            // Action buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasStarted) {
                    OutlinedButton(
                        onClick = { if (stopwatchState.isRunning) onLap() else onReset() },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(54.dp)
                            .widthIn(min = 120.dp)
                            .testTag("stopwatch_secondary_action_button")
                    ) {
                        Icon(
                            imageVector = if (stopwatchState.isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(
                                if (stopwatchState.isRunning) R.string.stopwatch_lap else R.string.stopwatch_reset
                            )
                        )
                    }
                }

                Button(
                    onClick = { if (stopwatchState.isRunning) onPause() else onStart() },
                    shape = CircleShape,
                    modifier = Modifier
                        .height(54.dp)
                        .widthIn(min = 152.dp)
                        .testTag("stopwatch_primary_action_button")
                ) {
                    Icon(
                        imageVector = if (stopwatchState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            when {
                                stopwatchState.isRunning -> R.string.stopwatch_pause
                                hasStarted -> R.string.stopwatch_resume
                                else -> R.string.stopwatch_start
                            }
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Laps card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (stopwatchState.laps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.stopwatch_empty_laps),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.stopwatch_lap_number),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.stopwatch_lap_split),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.stopwatch_lap_total),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            items(stopwatchState.laps, key = { it.index }) { lap ->
                                val isFastest = lap.index == fastestLapId
                                val isSlowest = lap.index == slowestLapId
                                val rowColor = when {
                                    isFastest -> MaterialTheme.colorScheme.secondary
                                    isSlowest -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "#${lap.index}",
                                            style = TabularNumberStyle.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = rowColor
                                        )
                                        if (isFastest || isSlowest) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = rowColor.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (isFastest) R.string.stopwatch_fastest
                                                        else R.string.stopwatch_slowest
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = rowColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = TimeFormatter.formatStopwatch(lap.lapDurationMillis),
                                        style = TabularNumberStyle.merge(
                                            TextStyle(textDirection = TextDirection.Ltr)
                                        ),
                                        color = rowColor
                                    )

                                    Text(
                                        text = TimeFormatter.formatStopwatch(lap.totalElapsedMillis),
                                        style = TabularNumberStyle.merge(
                                            TextStyle(textDirection = TextDirection.Ltr)
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }
    }
}
