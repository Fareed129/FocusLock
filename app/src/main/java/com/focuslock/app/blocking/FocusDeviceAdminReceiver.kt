package com.focuslock.app.blocking

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * Optional Device Admin receiver to prevent casual uninstallation of FocusLock
 * while a 1-week commitment lock is active. User explicitly enables this in Settings.
 */
class FocusDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling Device Admin will allow FocusLock to be uninstalled and interrupt your 1-week commitment."
    }
}
