package com.example.data

import android.content.Context
import android.content.SharedPreferences

class ClockPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var is24HourFormat: Boolean
        get() = prefs.getBoolean(KEY_24_HOUR, false)
        set(value) = prefs.edit().putBoolean(KEY_24_HOUR, value).apply()

    var isAnalogHero: Boolean
        get() = prefs.getBoolean(KEY_ANALOG_HERO, true)
        set(value) = prefs.edit().putBoolean(KEY_ANALOG_HERO, value).apply()

    companion object {
        private const val PREFS_NAME = "clock_app_prefs"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_24_HOUR = "is_24_hour"
        private const val KEY_ANALOG_HERO = "is_analog_hero"
    }
}
