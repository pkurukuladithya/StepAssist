package com.stepassist.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.stepassist.app.data.db.StepAssistDatabase
import com.stepassist.app.data.pref.UserPreferences

class StepAssistApp : Application() {

    val database: StepAssistDatabase by lazy { StepAssistDatabase.getDatabase(this) }
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "StepAssist Live Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live step count, distance, and recording status"
                setSound(null, null)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "stepassist_tracking_channel"
        const val NOTIFICATION_ID = 1001
    }
}
