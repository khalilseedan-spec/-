package com.example

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ClockTab
import com.example.ui.ClockViewModel
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.NightstandOverlay
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.ClockAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: ClockViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()

            ClockAppTheme(darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ClockAppRoot(viewModel = viewModel)
                }
            }
        }
    }
}

private data class NavTabItem(
    val tab: ClockTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavTabItem(
        tab = ClockTab.CLOCK,
        labelRes = R.string.tab_clock,
        selectedIcon = Icons.Rounded.Schedule,
        unselectedIcon = Icons.Outlined.Schedule,
        testTag = "nav_tab_clock"
    ),
    NavTabItem(
        tab = ClockTab.ALARM,
        labelRes = R.string.tab_alarm,
        selectedIcon = Icons.Rounded.Alarm,
        unselectedIcon = Icons.Outlined.Alarm,
        testTag = "nav_tab_alarm"
    ),
    NavTabItem(
        tab = ClockTab.TIMER,
        labelRes = R.string.tab_timer,
        selectedIcon = Icons.Rounded.HourglassFull,
        unselectedIcon = Icons.Outlined.HourglassEmpty,
        testTag = "nav_tab_timer"
    ),
    NavTabItem(
        tab = ClockTab.STOPWATCH,
        labelRes = R.string.tab_stopwatch,
        selectedIcon = Icons.Rounded.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "nav_tab_stopwatch"
    )
)

@Composable
private fun ClockAppRoot(viewModel: ClockViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val is24Hour by viewModel.is24Hour.collectAsStateWithLifecycle()
    val isAnalogHero by viewModel.isAnalogHero.collectAsStateWithLifecycle()
    val isNightstand by viewModel.isNightstandMode.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val nextAlarm by viewModel.nextAlarm.collectAsStateWithLifecycle()
    val worldClocks by viewModel.worldClocks.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var requestOpenAlarmEditor by remember { mutableStateOf(false) }

    // Keep screen awake in Nightstand bedside mode
    val view = LocalView.current
    DisposableEffect(isNightstand) {
        val window = (view.context as? Activity)?.window
        if (isNightstand) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back navigation handling for Nightstand mode and secondary tabs
    BackHandler(enabled = isNightstand) {
        viewModel.setNightstandMode(false)
    }
    BackHandler(enabled = !isNightstand && selectedTab != ClockTab.CLOCK) {
        viewModel.selectTab(ClockTab.CLOCK)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (selectedTab == ClockTab.ALARM && !isNightstand) {
                        FloatingActionButton(
                            onClick = { requestOpenAlarmEditor = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_alarm_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.alarm_new)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail && !isNightstand) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            navItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && !isNightstand) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab_content",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            ClockTab.CLOCK -> ClockScreen(
                                nowMillis = nowMillis,
                                is24Hour = is24Hour,
                                isDarkTheme = isDarkTheme,
                                isAnalogHero = isAnalogHero,
                                nextAlarm = nextAlarm,
                                worldClocks = worldClocks,
                                onToggleTheme = viewModel::toggleDarkTheme,
                                onToggle24Hour = viewModel::toggle24HourFormat,
                                onSelectAnalogHero = viewModel::setAnalogHero,
                                onEnterNightstand = { viewModel.setNightstandMode(true) },
                                onOpenAlarms = { viewModel.selectTab(ClockTab.ALARM) },
                                onAddCity = viewModel::addWorldClock,
                                onRemoveCity = viewModel::removeWorldClock
                            )

                            ClockTab.ALARM -> AlarmScreen(
                                alarms = alarms,
                                nextAlarm = nextAlarm,
                                nowMillis = nowMillis,
                                is24Hour = is24Hour,
                                canScheduleExactAlarms = viewModel.canScheduleExactAlarms(),
                                onToggleAlarm = viewModel::toggleAlarm,
                                onSaveAlarm = viewModel::saveAlarm,
                                onDeleteAlarm = viewModel::deleteAlarm,
                                onTestRing = viewModel::triggerTestAlarm,
                                showCreateSheetRequest = requestOpenAlarmEditor,
                                onCreateSheetConsumed = { requestOpenAlarmEditor = false }
                            )

                            ClockTab.TIMER -> TimerScreen(
                                timerState = timerState,
                                onUpdatePicker = viewModel::updateTimerPicker,
                                onSelectPreset = viewModel::selectTimerPreset,
                                onStart = viewModel::startTimer,
                                onPause = viewModel::pauseTimer,
                                onReset = viewModel::resetTimer,
                                onAddMinute = viewModel::addOneMinuteToTimer
                            )

                            ClockTab.STOPWATCH -> StopwatchScreen(
                                stopwatchState = stopwatchState,
                                onStart = viewModel::startStopwatch,
                                onPause = viewModel::pauseStopwatch,
                                onLap = viewModel::recordLap,
                                onReset = viewModel::resetStopwatch
                            )
                        }
                    }
                }
            }
        }

        // Full-screen OLED Nightstand Bedside Mode
        AnimatedVisibility(
            visible = isNightstand,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            NightstandOverlay(
                nowMillis = nowMillis,
                is24Hour = is24Hour,
                nextAlarm = nextAlarm,
                onExit = { viewModel.setNightstandMode(false) }
            )
        }
    }
}
