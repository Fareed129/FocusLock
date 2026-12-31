package com.focuslock.app.blocking

import com.focuslock.app.data.BlockDecision
import com.focuslock.app.data.BlockRule
import com.focuslock.app.data.ScheduleType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Pure Kotlin rule evaluator — determines whether a given package should be blocked right now
 * across all rule types: instant, daily, specific days of week, specific date, and daily usage limit.
 */
object BlockingEngine {

    /** Never block FocusLock itself or core Android system packages that could lock out the user. */
    private val PROTECTED_PACKAGES = setOf(
        "com.focuslock.app",
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.emergency"
    )

    fun isProtected(packageName: String): Boolean {
        return packageName in PROTECTED_PACKAGES
    }

    fun evaluate(
        packageName: String,
        rules: List<BlockRule>,
        usageTodayMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        nowDateTime: LocalDateTime = LocalDateTime.now()
    ): BlockDecision {
        if (packageName.isBlank() || isProtected(packageName)) {
            return BlockDecision(isBlocked = false)
        }

        val today: LocalDate = nowDateTime.toLocalDate()
        val nowTime: LocalTime = nowDateTime.toLocalTime()
        val currentMinute = nowTime.hour * 60 + nowTime.minute
        val currentDayOfWeek = today.dayOfWeek.value // 1=Mon .. 7=Sun
        val todayIso = today.toString()

        for (rule in rules) {
            if (!rule.isEnabled) continue
            if (packageName !in rule.packageNames) continue

            when (rule.scheduleType) {
                ScheduleType.INSTANT -> {
                    val until = rule.instantUntilMillis
                    if (until == null || nowMillis < until) {
                        return BlockDecision(
                            isBlocked = true,
                            reason = "Instant Block active",
                            ruleName = rule.name,
                            scheduleType = rule.scheduleType,
                            ruleId = rule.id
                        )
                    }
                }

                ScheduleType.USAGE_LIMIT -> {
                    val limitMillis = rule.dailyLimitMinutes * 60_000L
                    if (usageTodayMillis >= limitMillis) {
                        val usedMin = usageTodayMillis / 60_000L
                        return BlockDecision(
                            isBlocked = true,
                            reason = "Daily limit reached (${usedMin}m / ${rule.dailyLimitMinutes}m)",
                            ruleName = rule.name,
                            scheduleType = rule.scheduleType,
                            ruleId = rule.id
                        )
                    }
                }

                ScheduleType.DAILY -> {
                    if (isMinuteInWindow(currentMinute, rule.startMinuteOfDay, rule.endMinuteOfDay)) {
                        return BlockDecision(
                            isBlocked = true,
                            reason = "Daily schedule (${rule.formattedWindow()})",
                            ruleName = rule.name,
                            scheduleType = rule.scheduleType,
                            ruleId = rule.id
                        )
                    }
                }

                ScheduleType.DAYS_OF_WEEK -> {
                    if (isDayAndMinuteInWindow(
                            currentDayOfWeek,
                            currentMinute,
                            rule.daysOfWeek,
                            rule.startMinuteOfDay,
                            rule.endMinuteOfDay
                        )
                    ) {
                        return BlockDecision(
                            isBlocked = true,
                            reason = "Scheduled for today (${rule.formattedWindow()})",
                            ruleName = rule.name,
                            scheduleType = rule.scheduleType,
                            ruleId = rule.id
                        )
                    }
                }

                ScheduleType.SPECIFIC_DATE -> {
                    val targetDate = runCatching { LocalDate.parse(rule.specificDateIso) }.getOrNull()
                    if (targetDate != null) {
                        val overnight = rule.endMinuteOfDay < rule.startMinuteOfDay
                        val matchesDay = today == targetDate && currentMinute >= rule.startMinuteOfDay &&
                            (if (overnight) true else currentMinute < rule.endMinuteOfDay)
                        val matchesNextDayOvernight = overnight &&
                            today == targetDate.plusDays(1) &&
                            currentMinute < rule.endMinuteOfDay

                        if (matchesDay || matchesNextDayOvernight) {
                            return BlockDecision(
                                isBlocked = true,
                                reason = "Blocked on $todayIso (${rule.formattedWindow()})",
                                ruleName = rule.name,
                                scheduleType = rule.scheduleType,
                                ruleId = rule.id
                            )
                        }
                    }
                }
            }
        }

        return BlockDecision(isBlocked = false)
    }

    /**
     * Handles both normal windows (09:00–17:00) and overnight windows (22:00–06:00).
     */
    internal fun isMinuteInWindow(current: Int, start: Int, end: Int): Boolean {
        return if (start == end) {
            true // Full 24h window
        } else if (start < end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }

    internal fun isDayAndMinuteInWindow(
        currentDay: Int,
        currentMinute: Int,
        allowedDays: Set<Int>,
        start: Int,
        end: Int
    ): Boolean {
        if (allowedDays.isEmpty()) return false
        return if (start <= end) {
            currentDay in allowedDays && isMinuteInWindow(currentMinute, start, end)
        } else {
            // Overnight: either today started the window, or yesterday started it and we're before end.
            val prevDay = if (currentDay == 1) 7 else currentDay - 1
            (currentDay in allowedDays && currentMinute >= start) ||
                (prevDay in allowedDays && currentMinute < end)
        }
    }
}
