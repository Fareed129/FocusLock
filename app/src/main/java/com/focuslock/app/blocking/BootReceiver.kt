package com.focuslock.app.blocking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focuslock.app.data.FocusRepository

/**
 * Restarts blocking enforcement immediately after device reboot or app update,
 * and re-anchors the monotonic uptime baseline for the 1-week lock timer.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            FocusRepository.getInstance(context).onDeviceBoot()
            AppMonitorService.start(context)
        }
    }
}
