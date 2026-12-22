package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmConstants
import com.example.alarm.AlarmService
import com.example.alarm.TimeFormatter
import com.example.data.AlarmEntity
import com.example.data.CityCatalogItem
import com.example.data.ClockPreferences
import com.example.data.ClockRepository
import com.example.data.WorldClockEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ClockTab(val route: String) {
    CLOCK("clock"),
    ALARM("alarm"),
    TIMER("timer"),
    STOPWATCH("stopwatch")
}

data class NextAlarmSummary(
    val alarm: AlarmEntity,
    val triggerAtMillis: Long
)

data class TimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val totalDurationMillis: Long = 5 * 60_000L,
    val remainingMillis: Long = 5 * 60_000L,
    val targetEndMillis: Long = 0L,
    val pickerHours: Int = 0,
    val pickerMinutes: Int = 5,
    val pickerSeconds: Int = 0
)

data class StopwatchLap(
    val index: Int,
    val lapDurationMillis: Long,
    val totalElapsedMillis: Long
)

data class StopwatchState(
    val isRunning: Boolean = false,
    val elapsedMillis: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
)

class ClockViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ClockRepository(application)
    private val prefs = ClockPreferences(application)

    private val _selectedTab = MutableStateFlow(ClockTab.CLOCK)
    val selectedTab: StateFlow<ClockTab> = _selectedTab.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(prefs.isDarkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _is24Hour = MutableStateFlow(prefs.is24HourFormat)
    val is24Hour: StateFlow<Boolean> = _is24Hour.asStateFlow()

    private val _isAnalogHero = MutableStateFlow(prefs.isAnalogHero)
    val isAnalogHero: StateFlow<Boolean> = _isAnalogHero.asStateFlow()

    private val _isNightstandMode = MutableStateFlow(false)
    val isNightstandMode: StateFlow<Boolean> = _isNightstandMode.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val worldClocks: StateFlow<List<WorldClockEntity>> = repository.worldClocks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val nextAlarm: StateFlow<NextAlarmSummary?> = alarms.map { list ->
        val now = System.currentTimeMillis()
        list.filter { it.isEnabled }
            .map { alarm ->
                NextAlarmSummary(
                    alarm = alarm,
                    triggerAtMillis = TimeFormatter.computeNextTriggerMillis(
                        alarm.hour, alarm.minute, alarm.repeatDaysMask, now
                    )
                )
            }
            .minByOrNull { it.triggerAtMillis }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _stopwatchState = MutableStateFlow(StopwatchState())
    val stopwatchState: StateFlow<StopwatchState> = _stopwatchState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private var timerJob: Job? = null
    private var stopwatchJob: Job? = null
    private var stopwatchStartTime = 0L
    private var stopwatchBaseElapsed = 0L

    init {
        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = System.currentTimeMillis()
                delay(50L)
            }
        }
    }

    fun selectTab(tab: ClockTab) {
        _selectedTab.value = tab
    }

    fun toggleDarkTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        prefs.isDarkTheme = next
    }

    fun toggle24HourFormat() {
        val next = !_is24Hour.value
        _is24Hour.value = next
        prefs.is24HourFormat = next
    }

    fun setAnalogHero(analog: Boolean) {
        _isAnalogHero.value = analog
        prefs.isAnalogHero = analog
    }

    fun setNightstandMode(enabled: Boolean) {
        _isNightstandMode.value = enabled
    }

    fun canScheduleExactAlarms(): Boolean = repository.scheduler.canScheduleExactAlarms()

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val triggerAt = repository.saveAlarm(alarm)
            if (alarm.isEnabled && triggerAt > 0L) {
                val countdown = TimeFormatter.formatCountdownArabic(triggerAt)
                _toastMessage.tryEmit("سيعمل المنبه بعد $countdown")
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val triggerAt = repository.toggleAlarm(alarm, enabled)
            if (enabled && triggerAt > 0L) {
                val countdown = TimeFormatter.formatCountdownArabic(triggerAt)
                _toastMessage.tryEmit("سيعمل المنبه بعد $countdown")
            } else {
                _toastMessage.tryEmit("تم إيقاف المنبه")
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm)
            _toastMessage.tryEmit("تم حذف المنبه")
        }
    }

    fun triggerTestAlarm(alarm: AlarmEntity) {
        val context = getApplication<Application>()
        val nowCal = Calendar.getInstance()
        val intent = Intent(context, AlarmService::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_TRIGGER
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarm.id.takeIf { it > 0 } ?: 9999)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, alarm.label.ifBlank { "تجربة المنبه" })
            putExtra(AlarmConstants.EXTRA_ALARM_HOUR, alarm.hour.takeIf { alarm.id > 0 } ?: nowCal.get(Calendar.HOUR_OF_DAY))
            putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, alarm.minute.takeIf { alarm.id > 0 } ?: nowCal.get(Calendar.MINUTE))
            putExtra(AlarmConstants.EXTRA_ALARM_VIBRATE, alarm.vibrate)
            putExtra(AlarmConstants.EXTRA_ALARM_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(AlarmConstants.EXTRA_ALARM_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(AlarmConstants.EXTRA_IS_TIMER, false)
            putExtra(AlarmConstants.EXTRA_IS_TEST, true)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun addWorldClock(city: CityCatalogItem) {
        viewModelScope.launch {
            repository.addWorldClock(city, sortOrder = worldClocks.value.size)
        }
    }

    fun removeWorldClock(zoneId: String) {
        viewModelScope.launch {
            repository.removeWorldClock(zoneId)
        }
    }

    // ---- Timer Controls ----

    fun updateTimerPicker(hours: Int? = null, minutes: Int? = null, seconds: Int? = null) {
        _timerState.update { state ->
            val h = (hours ?: state.pickerHours).coerceIn(0, 23)
            val m = (minutes ?: state.pickerMinutes).coerceIn(0, 59)
            val s = (seconds ?: state.pickerSeconds).coerceIn(0, 59)
            val duration = ((h * 3600L) + (m * 60L) + s) * 1000L
            state.copy(
                pickerHours = h,
                pickerMinutes = m,
                pickerSeconds = s,
                totalDurationMillis = duration,
                remainingMillis = duration,
                isFinished = false
            )
        }
    }

    fun selectTimerPreset(minutes: Int) {
        updateTimerPicker(hours = minutes / 60, minutes = minutes % 60, seconds = 0)
    }

    fun startTimer() {
        val current = _timerState.value
        val duration = if (current.isPaused && current.remainingMillis > 0L) {
            current.remainingMillis
        } else {
            ((current.pickerHours * 3600L) + (current.pickerMinutes * 60L) + current.pickerSeconds) * 1000L
        }
        if (duration <= 0L) return

        val total = if (current.isPaused && current.totalDurationMillis > 0L) {
            current.totalDurationMillis
        } else {
            duration
        }
        val endMillis = System.currentTimeMillis() + duration

        repository.scheduler.scheduleTimer(endMillis)

        _timerState.value = current.copy(
            isRunning = true,
            isPaused = false,
            isFinished = false,
            totalDurationMillis = total,
            remainingMillis = duration,
            targetEndMillis = endMillis
        )

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = (endMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                _timerState.update { it.copy(remainingMillis = left) }
                if (left <= 0L) {
                    _timerState.update {
                        it.copy(isRunning = false, isPaused = false, isFinished = true, remainingMillis = 0L)
                    }
                    break
                }
                delay(50L)
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        repository.scheduler.cancelTimer()
        _timerState.update { state ->
            val left = (state.targetEndMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            state.copy(isRunning = false, isPaused = true, remainingMillis = left)
        }
    }

    fun addOneMinuteToTimer() {
        val current = _timerState.value
        if (!current.isRunning && !current.isPaused) {
            val newTotalSecs = (current.pickerHours * 3600) + (current.pickerMinutes * 60) + current.pickerSeconds + 60
            updateTimerPicker(
                hours = (newTotalSecs / 3600).coerceAtMost(23),
                minutes = (newTotalSecs % 3600) / 60,
                seconds = newTotalSecs % 60
            )
            return
        }

        val added = 60_000L
        val newRemaining = current.remainingMillis + added
        val newTotal = current.totalDurationMillis + added
        if (current.isRunning) {
            val newEnd = System.currentTimeMillis() + newRemaining
            repository.scheduler.scheduleTimer(newEnd)
            _timerState.update {
                it.copy(
                    totalDurationMillis = newTotal,
                    remainingMillis = newRemaining,
                    targetEndMillis = newEnd
                )
            }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (isActive) {
                    val left = (newEnd - System.currentTimeMillis()).coerceAtLeast(0L)
                    _timerState.update { it.copy(remainingMillis = left) }
                    if (left <= 0L) {
                        _timerState.update {
                            it.copy(isRunning = false, isPaused = false, isFinished = true, remainingMillis = 0L)
                        }
                        break
                    }
                    delay(50L)
                }
            }
        } else {
            _timerState.update {
                it.copy(totalDurationMillis = newTotal, remainingMillis = newRemaining)
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        repository.scheduler.cancelTimer()
        _timerState.update { state ->
            val duration = ((state.pickerHours * 3600L) + (state.pickerMinutes * 60L) + state.pickerSeconds) * 1000L
            state.copy(
                isRunning = false,
                isPaused = false,
                isFinished = false,
                totalDurationMillis = duration,
                remainingMillis = duration,
                targetEndMillis = 0L
            )
        }
    }

    // ---- Stopwatch Controls ----

    fun startStopwatch() {
        if (_stopwatchState.value.isRunning) return
        stopwatchStartTime = System.currentTimeMillis()
        stopwatchBaseElapsed = _stopwatchState.value.elapsedMillis
        _stopwatchState.update { it.copy(isRunning = true) }

        stopwatchJob?.cancel()
        stopwatchJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = stopwatchBaseElapsed + (System.currentTimeMillis() - stopwatchStartTime)
                _stopwatchState.update { it.copy(elapsedMillis = elapsed) }
                delay(25L)
            }
        }
    }

    fun pauseStopwatch() {
        stopwatchJob?.cancel()
        val elapsed = if (_stopwatchState.value.isRunning) {
            stopwatchBaseElapsed + (System.currentTimeMillis() - stopwatchStartTime)
        } else {
            _stopwatchState.value.elapsedMillis
        }
        _stopwatchState.update { it.copy(isRunning = false, elapsedMillis = elapsed) }
    }

    fun recordLap() {
        val current = _stopwatchState.value
        if (!current.isRunning && current.elapsedMillis == 0L) return
        val total = current.elapsedMillis
        val previousTotal = current.laps.firstOrNull()?.totalElapsedMillis ?: 0L
        val lapDuration = (total - previousTotal).coerceAtLeast(0L)
        val newLap = StopwatchLap(
            index = current.laps.size + 1,
            lapDurationMillis = lapDuration,
            totalElapsedMillis = total
        )
        _stopwatchState.update { it.copy(laps = listOf(newLap) + it.laps) }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchStartTime = 0L
        stopwatchBaseElapsed = 0L
        _stopwatchState.value = StopwatchState()
    }

    override fun onCleared() {
        timerJob?.cancel()
        stopwatchJob?.cancel()
        super.onCleared()
    }
}
