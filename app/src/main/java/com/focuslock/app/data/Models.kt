package com.focuslock.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

/**
 * How a blocking rule is triggered.
 */
enum class ScheduleType(val label: String, val subtitle: String) {
    DAILY("Daily", "Repeats every day during the chosen time window"),
    DAYS_OF_WEEK("Specific Days", "Repeats on selected weekdays during the time window"),
    SPECIFIC_DATE("Specific Date", "Blocks during the time window on one calendar date"),
    USAGE_LIMIT("Daily Usage Limit", "Blocks for the rest of the day after reaching limit"),
    INSTANT("Instant Block", "Blocks immediately, even if the app is currently open")
}

/**
 * A single blocking rule created by the user.
 * Rules remain active continuously — even when the 1-week lock expires and the
 * reschedule window opens — until the user explicitly edits or removes them.
 */
data class BlockRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val packageNames: Set<String>,
    val scheduleType: ScheduleType,
    /** Minutes from midnight [0..1439] for scheduled windows. */
    val startMinuteOfDay: Int = 9 * 60,
    /** Minutes from midnight [0..1439]. If < startMinuteOfDay, spans overnight. */
    val endMinuteOfDay: Int = 17 * 60,
    /** Days of week (java.time.DayOfWeek values 1=Mon..7=Sun) for DAYS_OF_WEEK. */
    val daysOfWeek: Set<Int> = setOf(
        DayOfWeek.MONDAY.value,
        DayOfWeek.TUESDAY.value,
        DayOfWeek.WEDNESDAY.value,
        DayOfWeek.THURSDAY.value,
        DayOfWeek.FRIDAY.value
    ),
    /** ISO-8601 date string (yyyy-MM-dd) for SPECIFIC_DATE. */
    val specificDateIso: String = LocalDate.now().toString(),
    /** Daily usage threshold in minutes for USAGE_LIMIT (also optional cap). */
    val dailyLimitMinutes: Int = 30,
    /** For INSTANT block: optional expiry timestamp (null = until unlocked in next week window). */
    val instantUntilMillis: Long? = null,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedWindow(): String {
        return when (scheduleType) {
            ScheduleType.INSTANT -> {
                if (instantUntilMillis != null) "Instant · Timed"
                else "Instant · Until unlocked"
            }
            ScheduleType.USAGE_LIMIT -> "$dailyLimitMinutes min / day"
            ScheduleType.DAILY -> "${formatMinutes(startMinuteOfDay)} – ${formatMinutes(endMinuteOfDay)} daily"
            ScheduleType.DAYS_OF_WEEK -> {
                val dayLabels = daysOfWeek.sorted().joinToString(" ") { shortDay(it) }
                "${formatMinutes(startMinuteOfDay)} – ${formatMinutes(endMinuteOfDay)} · $dayLabels"
            }
            ScheduleType.SPECIFIC_DATE -> {
                "$specificDateIso · ${formatMinutes(startMinuteOfDay)} – ${formatMinutes(endMinuteOfDay)}"
            }
        }
    }

    companion object {
        fun formatMinutes(minuteOfDay: Int): String {
            val h = (minuteOfDay / 60).coerceIn(0, 23)
            val m = (minuteOfDay % 60).coerceIn(0, 59)
            val period = if (h >= 12) "PM" else "AM"
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            return String.format("%d:%02d %s", h12, m, period)
        }

        fun shortDay(dayValue: Int): String = when (dayValue) {
            1 -> "Mon"
            2 -> "Tue"
            3 -> "Wed"
            4 -> "Thu"
            5 -> "Fri"
            6 -> "Sat"
            7 -> "Sun"
            else -> ""
        }
    }
}

/**
 * Result of evaluating whether a package should be blocked right now.
 */
data class BlockDecision(
    val isBlocked: Boolean,
    val reason: String = "",
    val ruleName: String = "",
    val scheduleType: ScheduleType? = null,
    val ruleId: String? = null
)

/**
 * State of the 7-day (1-week) commitment lock.
 *
 * Lifecycle:
 * 1. Before first lock (hasEverLocked = false): User can freely configure rules, then press
 *    "Lock & Commit for 1 Week".
 * 2. During the 7-day lock (isLocked = true): Blocking runs continuously. All edit, toggle,
 *    reschedule, unblock, and delete buttons are DISABLED so the user cannot turn blocks on/off.
 * 3. After 7 full days pass (isLocked = false, hasEverLocked = true):
 *    Blocking STILL CONTINUES automatically, and the reschedule/edit controls become ENABLED
 *    again so the user can adjust their schedule and commit the next 1-week lock.
 */
data class LockCycleState(
    val hasEverLocked: Boolean = false,
    val isLocked: Boolean = false,
    val cycleNumber: Int = 0,
    val lockStartedWallMillis: Long = 0L,
    val remainingMillis: Long = 0L,
    val elapsedMillis: Long = 0L,
    val totalCycleMillis: Long = WEEK_DURATION_MS,
    val clockTamperDetected: Boolean = false
) {
    val progress: Float
        get() = if (totalCycleMillis <= 0L) 0f
        else (elapsedMillis.toFloat() / totalCycleMillis.toFloat()).coerceIn(0f, 1f)

    val formattedRemaining: String
        get() {
            if (!isLocked || remainingMillis <= 0L) return "Unlocked"
            val totalSeconds = remainingMillis / 1000L
            val days = totalSeconds / 86_400L
            val hours = (totalSeconds % 86_400L) / 3_600L
            val minutes = (totalSeconds % 3_600L) / 60L
            val seconds = totalSeconds % 60L
            return when {
                days > 0 -> "${days}d ${hours}h ${minutes}m"
                hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
                else -> "${minutes}m ${seconds}s"
            }
        }

    companion object {
        const val WEEK_DURATION_MS: Long = 7L * 24L * 60L * 60L * 1000L // 604,800,000 ms
    }
}

/**
 * Installed user app metadata for pickers and display.
 */
data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

/**
 * Daily usage statistic entry for an app.
 */
data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val foregroundTimeMillis: Long,
    val dailyLimitMinutes: Int? = null,
    val isCurrentlyBlocked: Boolean = false,
    val blockedReason: String = ""
) {
    val foregroundMinutes: Long get() = foregroundTimeMillis / 60_000L
    val limitProgress: Float
        get() = if (dailyLimitMinutes == null || dailyLimitMinutes <= 0) 0f
        else (foregroundTimeMillis.toFloat() / (dailyLimitMinutes * 60_000f)).coerceIn(0f, 1f)
}
