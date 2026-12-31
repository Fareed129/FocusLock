package com.focuslock.app.blocking

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focuslock.app.MainActivity
import com.focuslock.app.R
import com.focuslock.app.data.BlockDecision
import com.focuslock.app.data.FocusRepository
import com.focuslock.app.ui.BlockOverlayActivity
import com.focuslock.app.usage.UsageTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground monitoring service that checks the currently active app every 1 second.
 *
 * Why BOTH this service AND FocusAccessibilityService exist:
 * - AccessibilityService fires instantaneously on app launch / window switch.
 * - AppMonitorService catches apps that are *already open and in use* the exact second
 *   a user taps Instant Block, a schedule window begins, or a daily usage limit is hit!
 */
class AppMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    private lateinit var repository: FocusRepository
    private lateinit var usageTracker: UsageTracker

    private var lastBlockedPkg: String? = null
    private var lastBlockedAtMillis: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = FocusRepository.getInstance(this)
        usageTracker = UsageTracker(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        startMonitoringLoop()
        return START_STICKY
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            var tick = 0
            while (isActive) {
                try {
                    // Refresh 1-week lock countdown regularly.
                    if (tick % 5 == 0) {
                        repository.refreshLockState()
                    }
                    checkForegroundApp()
                } catch (_: Exception) {
                    // Keep monitoring resilient across transient OS errors.
                }
                tick++
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun checkForegroundApp() {
        val currentPkg = usageTracker.getCurrentForegroundPackage() ?: return
        if (BlockingEngine.isProtected(currentPkg)) return

        val usageMap = usageTracker.getTodayUsageByPackage()
        val usageMillis = usageMap[currentPkg] ?: 0L
        val decision = BlockingEngine.evaluate(
            packageName = currentPkg,
            rules = repository.rules.value,
            usageTodayMillis = usageMillis
        )

        if (decision.isBlocked) {
            launchBlockOverlayIfNeeded(this, currentPkg, decision)
        }
    }

    private fun launchBlockOverlayIfNeeded(
        context: Context,
        packageName: String,
        decision: BlockDecision
    ) {
        val now = System.currentTimeMillis()
        // Prevent spamming overlay launches inside a 1.5s window for the same app.
        if (packageName == lastBlockedPkg && now - lastBlockedAtMillis < 1_500L) return

        lastBlockedPkg = packageName
        lastBlockedAtMillis = now
        repository.recordBlockedAttempt()

        val appName = usageTracker.getAppName(packageName)
        BlockOverlayActivity.launch(context, packageName, appName, decision)
    }

    private fun buildNotification(): Notification {
        val lockState = repository.lockState.value
        val activeRuleCount = repository.rules.value.count { it.isEnabled }
        val statusText = when {
            lockState.isLocked -> "Locked (${lockState.formattedRemaining} left) · $activeRuleCount active rules"
            activeRuleCount > 0 -> "Active protection · $activeRuleCount rules enforced"
            else -> "Ready · Add a schedule or instant block"
        }

        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FocusLock Protection")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_shield_notif)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "focuslock_monitor_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 1_000L

        fun start(context: Context) {
            val intent = Intent(context, AppMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
