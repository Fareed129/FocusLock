package com.focuslock.app.blocking

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.focuslock.app.data.FocusRepository
import com.focuslock.app.ui.BlockOverlayActivity
import com.focuslock.app.usage.UsageTracker

/**
 * AccessibilityService providing instantaneous app-open interception.
 * Fires immediately on TYPE_WINDOW_STATE_CHANGED so a blocked app never gets
 * a usable frame before FocusLock pushes the user back to the block shield.
 */
class FocusAccessibilityService : AccessibilityService() {

    private lateinit var repository: FocusRepository
    private lateinit var usageTracker: UsageTracker

    private var lastBlockedPkg: String? = null
    private var lastBlockedAt: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        repository = FocusRepository.getInstance(this)
        usageTracker = UsageTracker(this)
        // Ensure foreground polling service is also running alongside accessibility.
        AppMonitorService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (BlockingEngine.isProtected(pkg)) return

        val usageMillis = if (usageTracker.hasUsageStatsPermission()) {
            usageTracker.getTodayUsageByPackage()[pkg] ?: 0L
        } else 0L

        val decision = BlockingEngine.evaluate(
            packageName = pkg,
            rules = repository.rules.value,
            usageTodayMillis = usageMillis
        )

        if (decision.isBlocked) {
            val now = System.currentTimeMillis()
            if (pkg == lastBlockedPkg && now - lastBlockedAt < 1_000L) return
            lastBlockedPkg = pkg
            lastBlockedAt = now
            repository.recordBlockedAttempt()

            // Return user home immediately, then display the block overlay cleanly.
            performGlobalAction(GLOBAL_ACTION_HOME)
            val appName = usageTracker.getAppName(pkg)
            BlockOverlayActivity.launch(this, pkg, appName, decision)
        }
    }

    override fun onInterrupt() {
        // No-op
    }
}
