package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.TimeFormatter
import com.example.data.CityCatalogItem
import com.example.data.WorldCitiesCatalog
import com.example.data.WorldClockEntity
import com.example.ui.NextAlarmSummary
import com.example.ui.components.AnalogClockFace
import com.example.ui.theme.ClockHeroStyle
import com.example.ui.theme.ClockSecondsStyle
import com.example.ui.theme.WorldClockTimeStyle
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun ClockScreen(
    nowMillis: Long,
    is24Hour: Boolean,
    isDarkTheme: Boolean,
    isAnalogHero: Boolean,
    nextAlarm: NextAlarmSummary?,
    worldClocks: List<WorldClockEntity>,
    onToggleTheme: () -> Unit,
    onToggle24Hour: () -> Unit,
    onSelectAnalogHero: (Boolean) -> Unit,
    onEnterNightstand: () -> Unit,
    onOpenAlarms: () -> Unit,
    onAddCity: (CityCatalogItem) -> Unit,
    onRemoveCity: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCityPicker by remember { mutableStateOf(false) }

    val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val (hm, period) = TimeFormatter.formatHourMinute(
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        is24Hour
    )
    val secondsStr = String.format(Locale.US, "%02d", calendar.get(Calendar.SECOND))
    val dateStr = TimeFormatter.formatFullArabicDate(calendar)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row with app title + quick controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 12h / 24h toggle pill
                        Surface(
                            onClick = onToggle24Hour,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .testTag("format_toggle_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (is24Hour) "24H" else "12H",
                                    style = MaterialTheme.typography.labelLarge.merge(
                                        TextStyle(textDirection = TextDirection.Ltr)
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = onEnterNightstand,
                            modifier = Modifier.testTag("nightstand_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = stringResource(R.string.clock_nightstand),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Hero Analog / Digital Clock section
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(32.dp)
                        )
                        .padding(vertical = 22.dp, horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Analog/Digital segmented switch
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.widthIn(max = 240.dp)
                        ) {
                            SegmentedButton(
                                selected = isAnalogHero,
                                onClick = { onSelectAnalogHero(true) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("mode_analog_button")
                            ) {
                                Text(stringResource(R.string.clock_mode_analog))
                            }
                            SegmentedButton(
                                selected = !isAnalogHero,
                                onClick = { onSelectAnalogHero(false) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("mode_digital_button")
                            ) {
                                Text(stringResource(R.string.clock_mode_digital))
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        AnimatedContent(
                            targetState = isAnalogHero,
                            label = "hero_clock_mode"
                        ) { analog ->
                            if (analog) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnalogClockFace(
                                        timeMillis = nowMillis,
                                        modifier = Modifier.size(226.dp)
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$hm:$secondsStr",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = ClockSecondsStyle.fontFamily,
                                                fontFeatureSettings = "tnum",
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (period.isNotEmpty()) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = period,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(bottom = 3.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 36.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = hm,
                                            style = ClockHeroStyle.merge(
                                                TextStyle(
                                                    fontSize = 74.sp,
                                                    textDirection = TextDirection.Ltr
                                                )
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Column(
                                            modifier = Modifier.padding(bottom = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            if (period.isNotEmpty()) {
                                                Text(
                                                    text = period,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = secondsStr,
                                                style = ClockSecondsStyle.merge(
                                                    TextStyle(textDirection = TextDirection.Ltr)
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Upcoming Alarm Card
            item {
                NextAlarmBannerCard(
                    nextAlarm = nextAlarm,
                    nowMillis = nowMillis,
                    is24Hour = is24Hour,
                    onClick = onOpenAlarms
                )
            }

            // World Clocks header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.clock_world_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    TextButton(
                        onClick = { showCityPicker = true },
                        modifier = Modifier.testTag("add_world_clock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.clock_add_city))
                    }
                }
            }

            if (worldClocks.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.clock_world_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            val quickCities = remember {
                                WorldCitiesCatalog.cities.filter {
                                    it.zoneId in setOf(
                                        "Asia/Riyadh#makkah",
                                        "Asia/Dubai",
                                        "Africa/Cairo",
                                        "Europe/London"
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickCities, key = { it.zoneId }) { city ->
                                    AssistChip(
                                        onClick = { onAddCity(city) },
                                        label = { Text(city.arabicCity) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(worldClocks, key = { it.zoneId }) { worldClock ->
                    WorldClockCard(
                        worldClock = worldClock,
                        nowMillis = nowMillis,
                        is24Hour = is24Hour,
                        onRemove = { onRemoveCity(worldClock.zoneId) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCityPicker) {
        WorldClockPickerSheet(
            addedZoneIds = worldClocks.map { it.zoneId }.toSet(),
            nowMillis = nowMillis,
            is24Hour = is24Hour,
            onAddCity = onAddCity,
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun NextAlarmBannerCard(
    nextAlarm: NextAlarmSummary?,
    nowMillis: Long,
    is24Hour: Boolean,
    onClick: () -> Unit
) {
    val hasAlarm = nextAlarm != null
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (hasAlarm) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_alarm_banner_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasAlarm) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasAlarm) Icons.Rounded.Alarm else Icons.Rounded.AlarmOff,
                        contentDescription = null,
                        tint = if (hasAlarm) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column {
                    Text(
                        text = if (hasAlarm) {
                            stringResource(R.string.clock_next_alarm_title)
                        } else {
                            stringResource(R.string.clock_no_active_alarm)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (hasAlarm) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (nextAlarm != null) {
                        val countdown = TimeFormatter.formatCountdownArabic(nextAlarm.triggerAtMillis, nowMillis)
                        val labelPart = nextAlarm.alarm.label.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                        Text(
                            text = "بعد $countdown$labelPart",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.clock_add_alarm_cta),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (nextAlarm != null) {
                val (hm, period) = TimeFormatter.formatHourMinute(
                    nextAlarm.alarm.hour,
                    nextAlarm.alarm.minute,
                    is24Hour
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = hm,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ClockSecondsStyle.fontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            textDirection = TextDirection.Ltr
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (period.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = period,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldClockCard(
    worldClock: WorldClockEntity,
    nowMillis: Long,
    is24Hour: Boolean,
    onRemove: () -> Unit
) {
    val realTz = WorldCitiesCatalog.resolveTimeZoneId(worldClock.zoneId)
    val cityCal = Calendar.getInstance(TimeZone.getTimeZone(realTz)).apply {
        timeInMillis = nowMillis
    }
    val hour24 = cityCal.get(Calendar.HOUR_OF_DAY)
    val isDaytime = hour24 in 6..18
    val (hm, period) = TimeFormatter.formatHourMinute(hour24, cityCal.get(Calendar.MINUTE), is24Hour)
    val (dayLabel, offsetText) = TimeFormatter.formatRelativeDayAndOffset(realTz, nowMillis)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = if (isDaytime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = worldClock.arabicCity,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$dayLabel • $offsetText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = hm,
                        style = WorldClockTimeStyle.merge(
                            TextStyle(textDirection = TextDirection.Ltr)
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (period.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = period,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.clock_remove_city),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NightstandOverlay(
    nowMillis: Long,
    is24Hour: Boolean,
    nextAlarm: NextAlarmSummary?,
    onExit: () -> Unit
) {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val (hm, period) = TimeFormatter.formatHourMinute(
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        is24Hour
    )
    val seconds = String.format(Locale.US, "%02d", cal.get(Calendar.SECOND))
    val dateStr = TimeFormatter.formatFullArabicDate(cal)
    val amberDim = Color(0xFFFFB547).copy(alpha = 0.85f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onExit)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = hm,
                    style = ClockHeroStyle.copy(
                        fontSize = 96.sp,
                        lineHeight = 104.sp,
                        textDirection = TextDirection.Ltr
                    ),
                    color = amberDim
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.padding(bottom = 18.dp)) {
                    if (period.isNotEmpty()) {
                        Text(
                            text = period,
                            style = MaterialTheme.typography.titleLarge,
                            color = amberDim.copy(alpha = 0.65f)
                        )
                    }
                    Text(
                        text = seconds,
                        style = ClockSecondsStyle.merge(
                            TextStyle(textDirection = TextDirection.Ltr)
                        ),
                        color = amberDim.copy(alpha = 0.45f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = dateStr,
                style = MaterialTheme.typography.titleMedium,
                color = amberDim.copy(alpha = 0.5f)
            )
            if (nextAlarm != null) {
                Spacer(Modifier.height(22.dp))
                val (aHm, aPeriod) = TimeFormatter.formatHourMinute(
                    nextAlarm.alarm.hour,
                    nextAlarm.alarm.minute,
                    is24Hour
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = amberDim.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (aPeriod.isNotEmpty()) "$aHm $aPeriod" else aHm,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ClockSecondsStyle.fontFamily,
                            fontFeatureSettings = "tnum",
                            textDirection = TextDirection.Ltr
                        ),
                        color = amberDim.copy(alpha = 0.55f)
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.clock_exit_nightstand),
            style = MaterialTheme.typography.labelMedium,
            color = amberDim.copy(alpha = 0.28f),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
