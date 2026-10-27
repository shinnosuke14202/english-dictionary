package com.example.dictionary.data.preferences

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "app_settings_prefs"
        const val KEY_AUTO_ADD_STUDY = "key_auto_add_study"
        const val KEY_DAILY_NOTIFICATION = "key_daily_notification"
        const val KEY_NOTIFICATION_HOUR = "key_notification_hour"
        const val KEY_NOTIFICATION_MINUTE = "key_notification_minute"
        const val KEY_STUDY_BATCH_SIZE = "key_study_batch_size"
    }

    var isAutoAddEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_ADD_STUDY, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_ADD_STUDY, value).apply()

    var isDailyNotificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_DAILY_NOTIFICATION, true)
        set(value) = prefs.edit().putBoolean(KEY_DAILY_NOTIFICATION, value).apply()

    var notificationHour: Int
        get() = prefs.getInt(KEY_NOTIFICATION_HOUR, 9)
        set(value) = prefs.edit().putInt(KEY_NOTIFICATION_HOUR, value).apply()

    var notificationMinute: Int
        get() = prefs.getInt(KEY_NOTIFICATION_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_NOTIFICATION_MINUTE, value).apply()

    var studyBatchSize: Int
        get() = prefs.getInt(KEY_STUDY_BATCH_SIZE, 10)
        set(value) = prefs.edit().putInt(KEY_STUDY_BATCH_SIZE, value).apply()
}
