package com.example.alarm

import com.example.data.AlarmEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object TimeFormatter {
    private val arabicLocale = Locale.forLanguageTag("ar")

    private val arabicDaysFull = mapOf(
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة",
        Calendar.SATURDAY to "السبت"
    )

    private val arabicDaysShort = listOf(
        Calendar.SUNDAY to "ح",
        Calendar.MONDAY to "ن",
        Calendar.TUESDAY to "ث",
        Calendar.WEDNESDAY to "ر",
        Calendar.THURSDAY to "خ",
        Calendar.FRIDAY to "ج",
        Calendar.SATURDAY to "س"
    )

    private val arabicMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun dayShortItems(): List<Pair<Int, String>> = arabicDaysShort

    fun formatHourMinute(hour24: Int, minute: Int, is24Hour: Boolean): Pair<String, String> {
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", hour24, minute) to ""
        } else {
            val isPm = hour24 >= 12
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            String.format(Locale.US, "%02d:%02d", hour12, minute) to if (isPm) "م" else "ص"
        }
    }

    fun formatFullArabicDate(calendar: Calendar): String {
        val dayName = arabicDaysFull[calendar.get(Calendar.DAY_OF_WEEK)].orEmpty()
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = arabicMonths.getOrElse(calendar.get(Calendar.MONTH)) { "" }
        val year = calendar.get(Calendar.YEAR)
        return "$dayName، $day $month $year"
    }

    fun formatRepeatSummary(repeatDaysMask: Int): String {
        if (repeatDaysMask == 0) return "مرة واحدة"
        if (repeatDaysMask == AlarmEntity.MASK_ALL_DAYS) return "يومياً"
        if (repeatDaysMask == AlarmEntity.MASK_ARAB_WORKDAYS) return "أيام العمل (أحد - خميس)"
        val names = mutableListOf<String>()
        for (day in Calendar.SUNDAY..Calendar.SATURDAY) {
            val bit = day - Calendar.SUNDAY
            if ((repeatDaysMask and (1 shl bit)) != 0) {
                arabicDaysFull[day]?.let { names.add(it) }
            }
        }
        return names.joinToString("، ")
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayOfWeek = check.get(Calendar.DAY_OF_WEEK)
            val bit = dayOfWeek - Calendar.SUNDAY
            val isSelectedDay = (repeatDaysMask and (1 shl bit)) != 0
            if (isSelectedDay && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }

        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun formatCountdownArabic(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = (diff + 59_999L) / 60_000L
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        val parts = mutableListOf<String>()
        if (days > 0) {
            parts.add(
                when (days) {
                    1L -> "يوم واحد"
                    2L -> "يومين"
                    in 3L..10L -> "$days أيام"
                    else -> "$days يوماً"
                }
            )
        }
        if (hours > 0) {
            parts.add(
                when (hours) {
                    1L -> "ساعة"
                    2L -> "ساعتين"
                    in 3L..10L -> "$hours ساعات"
                    else -> "$hours ساعة"
                }
            )
        }
        if (minutes > 0 || parts.isEmpty()) {
            parts.add(
                when {
                    minutes == 0L -> "أقل من دقيقة"
                    minutes == 1L -> "دقيقة"
                    minutes == 2L -> "دقيقتين"
                    minutes in 3L..10L -> "$minutes دقائق"
                    else -> "$minutes دقيقة"
                }
            )
        }
        return parts.joinToString(" و")
    }

    fun formatRelativeDayAndOffset(targetZoneId: String, nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val localTz = TimeZone.getDefault()
        val targetTz = TimeZone.getTimeZone(targetZoneId)
        val offsetDiffMillis = targetTz.getOffset(nowMillis) - localTz.getOffset(nowMillis)
        val offsetHours = offsetDiffMillis / 3_600_000.0

        val localCal = Calendar.getInstance(localTz).apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance(targetTz).apply { timeInMillis = nowMillis }

        val dayLabel = when {
            targetCal.get(Calendar.YEAR) > localCal.get(Calendar.YEAR) ||
                targetCal.get(Calendar.DAY_OF_YEAR) > localCal.get(Calendar.DAY_OF_YEAR) -> "غداً"
            targetCal.get(Calendar.YEAR) < localCal.get(Calendar.YEAR) ||
                targetCal.get(Calendar.DAY_OF_YEAR) < localCal.get(Calendar.DAY_OF_YEAR) -> "أمس"
            else -> "اليوم"
        }

        val offsetText = if (abs(offsetHours) < 0.01) {
            "نفس التوقيت"
        } else {
            val sign = if (offsetHours > 0) "+" else "-"
            val absHours = abs(offsetHours)
            val numStr = if (absHours % 1.0 == 0.0) {
                absHours.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", absHours)
            }
            "$sign$numStr س"
        }

        return dayLabel to offsetText
    }

    fun formatDurationTimer(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatch(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1000L
        val hundredths = (safe % 1000L) / 10L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d.%02d", hours, minutes, seconds, hundredths)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, hundredths)
        }
    }

    fun formatTimeFromMillis(millis: Long, is24Hour: Boolean): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val (hm, period) = formatHourMinute(
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            is24Hour
        )
        return if (period.isNotEmpty()) "$hm $period" else hm
    }

    @Suppress("unused")
    fun safeArabicFormatter(pattern: String): SimpleDateFormat = SimpleDateFormat(pattern, arabicLocale)
}
