package com.focuslock.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.focuslock.app.blocking.AppMonitorService

class FocusLockApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val monitorChannel = NotificationChannel(
                AppMonitorService.CHANNEL_ID,
                "FocusLock Protection",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps your app schedules and daily usage limits enforced."
                setShowBadge(false)
            }
            manager.createNotificationChannel(monitorChannel)
        }
    }
}
