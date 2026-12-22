package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun AnalogClockFace(
    timeMillis: Long,
    modifier: Modifier = Modifier
) {
    val calendar = Calendar.getInstance().apply { this.timeInMillis = timeMillis }
    val seconds = calendar.get(Calendar.SECOND) + calendar.get(Calendar.MILLISECOND) / 1000f
    val minutes = calendar.get(Calendar.MINUTE) + seconds / 60f
    val hours = (calendar.get(Calendar.HOUR) % 12) + minutes / 60f

    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outline = MaterialTheme.colorScheme.outline
    val mutedTick = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val cdText = stringResource(R.string.cd_analog_clock)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = cdText }
    ) {
        val radius = min(size.width, size.height) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle outer glow ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        val dialRadius = radius * 0.90f

        // Dial surface with subtle radial depth
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(surfaceHigh, surfaceLow),
                center = Offset(center.x, center.y - dialRadius * 0.25f),
                radius = dialRadius * 1.35f
            ),
            radius = dialRadius,
            center = center
        )

        // Outer metallic bezel
        drawCircle(
            color = outline.copy(alpha = 0.7f),
            radius = dialRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Subtle inner horology ring
        drawCircle(
            color = primary.copy(alpha = 0.18f),
            radius = dialRadius * 0.78f,
            center = center,
            style = Stroke(width = 0.75.dp.toPx())
        )

        // 60 tick marks
        for (i in 0 until 60) {
            val angleRad = ((i * 6f) - 90f) * (PI / 180.0)
            val isHour = i % 5 == 0
            val isCardinal = i % 15 == 0

            val outerR = dialRadius * 0.91f
            val innerR = when {
                isCardinal -> dialRadius * 0.77f
                isHour -> dialRadius * 0.81f
                else -> dialRadius * 0.87f
            }

            val start = Offset(
                center.x + (outerR * cos(angleRad)).toFloat(),
                center.y + (outerR * sin(angleRad)).toFloat()
            )
            val end = Offset(
                center.x + (innerR * cos(angleRad)).toFloat(),
                center.y + (innerR * sin(angleRad)).toFloat()
            )

            drawLine(
                color = when {
                    isCardinal -> primary
                    isHour -> onSurface.copy(alpha = 0.85f)
                    else -> mutedTick
                },
                start = start,
                end = end,
                strokeWidth = when {
                    isCardinal -> 3.5.dp.toPx()
                    isHour -> 2.dp.toPx()
                    else -> 1.dp.toPx()
                },
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        val hourAngle = ((hours * 30f) - 90f) * (PI / 180.0)
        val hourLen = dialRadius * 0.48f
        drawLine(
            color = onSurface,
            start = center,
            end = Offset(
                center.x + (hourLen * cos(hourAngle)).toFloat(),
                center.y + (hourLen * sin(hourAngle)).toFloat()
            ),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute hand
        val minuteAngle = ((minutes * 6f) - 90f) * (PI / 180.0)
        val minuteLen = dialRadius * 0.69f
        drawLine(
            color = onSurface.copy(alpha = 0.95f),
            start = center,
            end = Offset(
                center.x + (minuteLen * cos(minuteAngle)).toFloat(),
                center.y + (minuteLen * sin(minuteAngle)).toFloat()
            ),
            strokeWidth = 3.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Smooth sweeping second hand with counterweight tail
        val secondAngle = ((seconds * 6f) - 90f) * (PI / 180.0)
        val secondLen = dialRadius * 0.78f
        val tailLen = dialRadius * 0.16f
        val tip = Offset(
            center.x + (secondLen * cos(secondAngle)).toFloat(),
            center.y + (secondLen * sin(secondAngle)).toFloat()
        )
        val tail = Offset(
            center.x - (tailLen * cos(secondAngle)).toFloat(),
            center.y - (tailLen * sin(secondAngle)).toFloat()
        )
        drawLine(
            color = primary,
            start = tail,
            end = tip,
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Center jewel cap
        drawCircle(color = primary, radius = 6.5.dp.toPx(), center = center)
        drawCircle(color = surfaceLow, radius = 2.8.dp.toPx(), center = center)
    }
}
