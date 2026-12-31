package com.focuslock.app.ui

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.focuslock.app.blocking.FocusAccessibilityService
import com.focuslock.app.blocking.FocusDeviceAdminReceiver
import com.focuslock.app.usage.UsageTracker

data class PermissionsStatus(
    val usageStatsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val deviceAdminEnabled: Boolean = false
) {
    val coreGrantedCount: Int
        get() = listOf(usageStatsGranted, overlayGranted, accessibilityGranted).count { it }

    val allCoreGranted: Boolean
        get() = usageStatsGranted && overlayGranted && accessibilityGranted

    companion object {
        fun check(context: Context, tracker: UsageTracker): PermissionsStatus {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val adminComponent = ComponentName(context, FocusDeviceAdminReceiver::class.java)

            return PermissionsStatus(
                usageStatsGranted = tracker.hasUsageStatsPermission(),
                overlayGranted = tracker.hasOverlayPermission(),
                accessibilityGranted = tracker.isAccessibilityServiceEnabled(
                    FocusAccessibilityService::class.java.name
                ),
                batteryOptimizationIgnored = pm.isIgnoringBatteryOptimizations(context.packageName),
                deviceAdminEnabled = dpm.isAdminActive(adminComponent)
            )
        }

        fun openUsageStatsSettings(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }

        fun openOverlaySettings(context: Context) {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }

        fun openAccessibilitySettings(context: Context) {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }

        fun requestIgnoreBatteryOptimization(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        fun requestDeviceAdmin(context: Context) {
            val adminComponent = ComponentName(context, FocusDeviceAdminReceiver::class.java)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Prevents casual uninstallation of FocusLock during your 1-week commitment."
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
