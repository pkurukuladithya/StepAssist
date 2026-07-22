package com.stepassist.app.data.pref

import android.content.Context
import android.content.SharedPreferences

class UserPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("stepassist_prefs", Context.MODE_PRIVATE)

    var isDarkModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var samplingRateMs: Long
        get() = prefs.getLong(KEY_SAMPLING_RATE, 100L) // Default 100ms
        set(value) = prefs.edit().putLong(KEY_SAMPLING_RATE, value).apply()

    var isMetricUnits: Boolean
        get() = prefs.getBoolean(KEY_METRIC_UNITS, true)
        set(value) = prefs.edit().putBoolean(KEY_METRIC_UNITS, value).apply()

    var isNotificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS, value).apply()

    var isAutoPauseEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_PAUSE, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_PAUSE, value).apply()

    var gpsAccuracyMode: Int
        get() = prefs.getInt(KEY_GPS_MODE, 0) // 0: High Accuracy, 1: Balanced, 2: Low Power
        set(value) = prefs.edit().putInt(KEY_GPS_MODE, value).apply()

    var dailyStepGoal: Int
        get() = prefs.getInt(KEY_DAILY_STEP_GOAL, 10000)
        set(value) = prefs.edit().putInt(KEY_DAILY_STEP_GOAL, value).apply()

    companion object {
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_SAMPLING_RATE = "sampling_rate"
        private const val KEY_METRIC_UNITS = "metric_units"
        private const val KEY_NOTIFICATIONS = "notifications"
        private const val KEY_AUTO_PAUSE = "auto_pause"
        private const val KEY_GPS_MODE = "gps_mode"
        private const val KEY_DAILY_STEP_GOAL = "daily_step_goal"
    }
}
