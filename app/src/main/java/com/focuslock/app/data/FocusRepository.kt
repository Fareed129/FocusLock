package com.focuslock.app.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.max

/**
 * Single source of truth for rules, daily block counters, and the tamper-resistant
 * 7-day commitment lock cycle.
 *
 * Uses built-in SharedPreferences + org.json for zero annotation-processor complexity.
 * Tracks elapsed lock duration with BOTH wall-clock time and monotonic elapsedRealtime()
 * so rolling the device clock forward or backward cannot prematurely unlock a commitment week.
 */
class FocusRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _rules = MutableStateFlow<List<BlockRule>>(emptyList())
    val rules: StateFlow<List<BlockRule>> = _rules.asStateFlow()

    private val _lockState = MutableStateFlow(LockCycleState())
    val lockState: StateFlow<LockCycleState> = _lockState.asStateFlow()

    private val _blockedAttemptsToday = MutableStateFlow(0)
    val blockedAttemptsToday: StateFlow<Int> = _blockedAttemptsToday.asStateFlow()

    private val _lastTamperWarning = MutableStateFlow<String?>(null)
    val lastTamperWarning: StateFlow<String?> = _lastTamperWarning.asStateFlow()

    init {
        loadAll()
    }

    private fun loadAll() {
        _rules.value = readRules()
        _blockedAttemptsToday.value = readTodayBlockedCount()
        refreshLockState()
    }

    /**
     * Recomputes the 1-week lock state using the safer minimum of wall-clock elapsed
     * and monotonic accumulated elapsed time (persisted across reboots via BootReceiver).
     */
    @Synchronized
    fun refreshLockState(): LockCycleState {
        val hasEverLocked = prefs.getBoolean(KEY_HAS_EVER_LOCKED, false)
        val cycleNumber = prefs.getInt(KEY_CYCLE_NUMBER, 0)
        val lockActiveFlag = prefs.getBoolean(KEY_LOCK_ACTIVE, false)

        if (!hasEverLocked || !lockActiveFlag) {
            val state = LockCycleState(
                hasEverLocked = hasEverLocked,
                isLocked = false,
                cycleNumber = cycleNumber,
                lockStartedWallMillis = prefs.getLong(KEY_LOCK_STARTED_WALL, 0L),
                remainingMillis = 0L,
                elapsedMillis = if (hasEverLocked) LockCycleState.WEEK_DURATION_MS else 0L
            )
            _lockState.value = state
            return state
        }

        val lockStartedWall = prefs.getLong(KEY_LOCK_STARTED_WALL, 0L)
        val accumulatedBeforeBoot = prefs.getLong(KEY_LOCK_ACCUMULATED_MS, 0L)
        val lastRealtime = prefs.getLong(KEY_LOCK_LAST_REALTIME_MS, 0L)

        val currentWall = System.currentTimeMillis()
        val currentRealtime = SystemClock.elapsedRealtime()

        // Monotonic elapsed time since lock started, resilient to clock jumps.
        val monotonicDelta = if (currentRealtime >= lastRealtime) {
            currentRealtime - lastRealtime
        } else {
            // Device rebooted without BootReceiver firing first; use current boot uptime conservatively.
            currentRealtime
        }
        val newAccumulated = accumulatedBeforeBoot + max(0L, monotonicDelta)

        // Persist updated monotonic progress.
        prefs.edit()
            .putLong(KEY_LOCK_ACCUMULATED_MS, newAccumulated)
            .putLong(KEY_LOCK_LAST_REALTIME_MS, currentRealtime)
            .apply()

        val wallElapsed = max(0L, currentWall - lockStartedWall)

        // Detect obvious manual clock jumps (more than 15 minutes divergence).
        val divergence = kotlin.math.abs(wallElapsed - newAccumulated)
        val tamperDetected = divergence > 15L * 60L * 1000L

        // If user pushed clock forward, trust monotonic elapsed time.
        // If user rolled clock backward, still trust monotonic elapsed time so lock finishes honestly.
        val trustedElapsed = if (tamperDetected) newAccumulated else max(wallElapsed, newAccumulated)
        val remaining = max(0L, LockCycleState.WEEK_DURATION_MS - trustedElapsed)

        if (tamperDetected) {
            _lastTamperWarning.value =
                "System clock change detected. Lock timer is protected using device uptime."
        }

        if (remaining == 0L) {
            // 1 full week completed! Unlock editing/rescheduling controls,
            // while KEEPING all blocking rules enabled and active.
            prefs.edit()
                .putBoolean(KEY_LOCK_ACTIVE, false)
                .apply()

            val unlockedState = LockCycleState(
                hasEverLocked = true,
                isLocked = false,
                cycleNumber = cycleNumber,
                lockStartedWallMillis = lockStartedWall,
                remainingMillis = 0L,
                elapsedMillis = LockCycleState.WEEK_DURATION_MS,
                clockTamperDetected = tamperDetected
            )
            _lockState.value = unlockedState
            return unlockedState
        }

        val lockedState = LockCycleState(
            hasEverLocked = true,
            isLocked = true,
            cycleNumber = cycleNumber,
            lockStartedWallMillis = lockStartedWall,
            remainingMillis = remaining,
            elapsedMillis = trustedElapsed,
            clockTamperDetected = tamperDetected
        )
        _lockState.value = lockedState
        return lockedState
    }

    /**
     * Commits the current rules and starts a strict 7-day lock period.
     * During this week, editing, disabling, deleting, or unblocking rules is disabled.
     */
    @Synchronized
    fun activateWeeklyLock(): Boolean {
        val activeRules = _rules.value.filter { it.isEnabled && it.packageNames.isNotEmpty() }
        if (activeRules.isEmpty()) return false

        val nowWall = System.currentTimeMillis()
        val nowRealtime = SystemClock.elapsedRealtime()
        val nextCycle = prefs.getInt(KEY_CYCLE_NUMBER, 0) + 1

        prefs.edit()
            .putBoolean(KEY_HAS_EVER_LOCKED, true)
            .putBoolean(KEY_LOCK_ACTIVE, true)
            .putInt(KEY_CYCLE_NUMBER, nextCycle)
            .putLong(KEY_LOCK_STARTED_WALL, nowWall)
            .putLong(KEY_LOCK_ACCUMULATED_MS, 0L)
            .putLong(KEY_LOCK_LAST_REALTIME_MS, nowRealtime)
            .apply()

        _lastTamperWarning.value = null
        refreshLockState()
        return true
    }

    /**
     * Saves monotonic elapsed time on device boot before elapsedRealtime resets to 0.
     */
    @Synchronized
    fun onDeviceBoot() {
        if (!prefs.getBoolean(KEY_LOCK_ACTIVE, false)) return
        prefs.edit()
            .putLong(KEY_LOCK_LAST_REALTIME_MS, SystemClock.elapsedRealtime())
            .apply()
        refreshLockState()
    }

    /**
     * Adds or updates a rule.
     * Rejected if the 1-week lock is currently active.
     */
    @Synchronized
    fun upsertRule(rule: BlockRule): Boolean {
        if (refreshLockState().isLocked) return false
        val current = _rules.value.toMutableList()
        val idx = current.indexOfFirst { it.id == rule.id }
        if (idx >= 0) current[idx] = rule else current.add(0, rule)
        saveRules(current)
        return true
    }

    /**
     * Toggles a rule enabled/disabled.
     * Rejected if the 1-week lock is currently active.
     */
    @Synchronized
    fun toggleRule(ruleId: String): Boolean {
        if (refreshLockState().isLocked) return false
        val updated = _rules.value.map {
            if (it.id == ruleId) it.copy(isEnabled = !it.isEnabled) else it
        }
        saveRules(updated)
        return true
    }

    /**
     * Deletes a rule.
     * Rejected if the 1-week lock is currently active.
     */
    @Synchronized
    fun deleteRule(ruleId: String): Boolean {
        if (refreshLockState().isLocked) return false
        val updated = _rules.value.filterNot { it.id == ruleId }
        saveRules(updated)
        return true
    }

    /**
     * Adds an INSTANT block rule immediately (even during a locked week — you can always
     * add stricter protection, just never remove/disable it until the week completes!).
     * Automatically engages the 1-week lock if not already locked and [lockImmediately] is true.
     */
    @Synchronized
    fun addInstantBlock(
        name: String,
        packageNames: Set<String>,
        durationMinutes: Int?,
        lockImmediately: Boolean
    ): BlockRule {
        val until = durationMinutes?.let {
            System.currentTimeMillis() + it * 60_000L
        }
        val rule = BlockRule(
            name = name.ifBlank { "Instant Block" },
            packageNames = packageNames,
            scheduleType = ScheduleType.INSTANT,
            instantUntilMillis = until,
            isEnabled = true
        )
        val updated = listOf(rule) + _rules.value
        saveRules(updated)

        if (lockImmediately && !refreshLockState().isLocked) {
            activateWeeklyLock()
        }
        return rule
    }

    /**
     * Increments today's count of deflected/blocked launch attempts.
     */
    @Synchronized
    fun recordBlockedAttempt() {
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString(KEY_BLOCK_COUNT_DATE, "")
        val count = if (storedDate == today) prefs.getInt(KEY_BLOCK_COUNT_TODAY, 0) + 1 else 1
        prefs.edit()
            .putString(KEY_BLOCK_COUNT_DATE, today)
            .putInt(KEY_BLOCK_COUNT_TODAY, count)
            .apply()
        _blockedAttemptsToday.value = count
    }

    fun getDailyLimitForPackage(packageName: String): Int? {
        return _rules.value
            .filter {
                it.isEnabled &&
                    it.scheduleType == ScheduleType.USAGE_LIMIT &&
                    packageName in it.packageNames
            }
            .minOfOrNull { it.dailyLimitMinutes }
    }

    private fun readTodayBlockedCount(): Int {
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString(KEY_BLOCK_COUNT_DATE, "")
        return if (storedDate == today) prefs.getInt(KEY_BLOCK_COUNT_TODAY, 0) else 0
    }

    private fun saveRules(list: List<BlockRule>) {
        val array = JSONArray()
        for (rule in list) {
            val obj = JSONObject().apply {
                put("id", rule.id)
                put("name", rule.name)
                put("packages", JSONArray(rule.packageNames.toList()))
                put("scheduleType", rule.scheduleType.name)
                put("startMinuteOfDay", rule.startMinuteOfDay)
                put("endMinuteOfDay", rule.endMinuteOfDay)
                put("daysOfWeek", JSONArray(rule.daysOfWeek.toList()))
                put("specificDateIso", rule.specificDateIso)
                put("dailyLimitMinutes", rule.dailyLimitMinutes)
                if (rule.instantUntilMillis != null) {
                    put("instantUntilMillis", rule.instantUntilMillis)
                }
                put("isEnabled", rule.isEnabled)
                put("createdAtMillis", rule.createdAtMillis)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_RULES_JSON, array.toString()).apply()
        _rules.value = list
    }

    private fun readRules(): List<BlockRule> {
        val raw = prefs.getString(KEY_RULES_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val pkgs = buildSet {
                        val arr = obj.optJSONArray("packages") ?: JSONArray()
                        for (j in 0 until arr.length()) add(arr.getString(j))
                    }
                    val days = buildSet {
                        val arr = obj.optJSONArray("daysOfWeek") ?: JSONArray()
                        for (j in 0 until arr.length()) add(arr.getInt(j))
                    }
                    val until = if (obj.has("instantUntilMillis") && !obj.isNull("instantUntilMillis")) {
                        obj.getLong("instantUntilMillis")
                    } else null

                    add(
                        BlockRule(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            packageNames = pkgs,
                            scheduleType = ScheduleType.valueOf(obj.getString("scheduleType")),
                            startMinuteOfDay = obj.optInt("startMinuteOfDay", 9 * 60),
                            endMinuteOfDay = obj.optInt("endMinuteOfDay", 17 * 60),
                            daysOfWeek = days.ifEmpty { setOf(1, 2, 3, 4, 5) },
                            specificDateIso = obj.optString("specificDateIso", LocalDate.now().toString()),
                            dailyLimitMinutes = obj.optInt("dailyLimitMinutes", 30),
                            instantUntilMillis = until,
                            isEnabled = obj.optBoolean("isEnabled", true),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "focus_lock_prefs"
        private const val KEY_RULES_JSON = "rules_json"
        private const val KEY_HAS_EVER_LOCKED = "has_ever_locked"
        private const val KEY_LOCK_ACTIVE = "lock_active"
        private const val KEY_CYCLE_NUMBER = "cycle_number"
        private const val KEY_LOCK_STARTED_WALL = "lock_started_wall"
        private const val KEY_LOCK_ACCUMULATED_MS = "lock_accumulated_ms"
        private const val KEY_LOCK_LAST_REALTIME_MS = "lock_last_realtime_ms"
        private const val KEY_BLOCK_COUNT_DATE = "block_count_date"
        private const val KEY_BLOCK_COUNT_TODAY = "block_count_today"

        @Volatile
        private var instance: FocusRepository? = null

        fun getInstance(context: Context): FocusRepository {
            return instance ?: synchronized(this) {
                instance ?: FocusRepository(context).also { instance = it }
            }
        }
    }
}
