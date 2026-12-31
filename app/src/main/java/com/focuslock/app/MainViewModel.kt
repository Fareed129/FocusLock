package com.focuslock.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focuslock.app.blocking.BlockingEngine
import com.focuslock.app.data.AppUsageInfo
import com.focuslock.app.data.BlockRule
import com.focuslock.app.data.FocusRepository
import com.focuslock.app.data.InstalledAppInfo
import com.focuslock.app.data.LockCycleState
import com.focuslock.app.ui.PermissionsStatus
import com.focuslock.app.usage.UsageTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FocusRepository.getInstance(application)
    private val usageTracker = UsageTracker(application)

    val rules: StateFlow<List<BlockRule>> = repository.rules
    val lockState: StateFlow<LockCycleState> = repository.lockState
    val blockedAttemptsToday: StateFlow<Int> = repository.blockedAttemptsToday
    val tamperWarning: StateFlow<String?> = repository.lastTamperWarning

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _usageList = MutableStateFlow<List<AppUsageInfo>>(emptyList())
    val usageList: StateFlow<List<AppUsageInfo>> = _usageList.asStateFlow()

    private val _totalScreenTimeMillis = MutableStateFlow(0L)
    val totalScreenTimeMillis: StateFlow<Long> = _totalScreenTimeMillis.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionsStatus())
    val permissions: StateFlow<PermissionsStatus> = _permissions.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refreshAll()
        startLiveTicker()
    }

    private fun startLiveTicker() {
        viewModelScope.launch {
            while (isActive) {
                repository.refreshLockState()
                delay(1_000L)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                refreshUsageStats()
            }
        }
    }

    fun refreshAll() {
        repository.refreshLockState()
        _permissions.value = PermissionsStatus.check(getApplication(), usageTracker)
        loadInstalledApps()
        refreshUsageStats()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                usageTracker.getInstalledApps()
            }
            _installedApps.value = apps
        }
    }

    fun refreshUsageStats() {
        viewModelScope.launch {
            val (entries, total) = withContext(Dispatchers.IO) {
                val usageMap = usageTracker.getTodayUsageByPackage()
                val currentRules = repository.rules.value
                val appMap = _installedApps.value.associateBy { it.packageName }

                val items = usageMap.entries
                    .filter { (pkg, time) -> time >= 30_000L && !BlockingEngine.isProtected(pkg) }
                    .map { (pkg, time) ->
                        val name = appMap[pkg]?.appName ?: usageTracker.getAppName(pkg)
                        val limit = repository.getDailyLimitForPackage(pkg)
                        val decision = BlockingEngine.evaluate(
                            packageName = pkg,
                            rules = currentRules,
                            usageTodayMillis = time
                        )
                        AppUsageInfo(
                            packageName = pkg,
                            appName = name,
                            foregroundTimeMillis = time,
                            dailyLimitMinutes = limit,
                            isCurrentlyBlocked = decision.isBlocked,
                            blockedReason = decision.reason
                        )
                    }
                    .sortedByDescending { it.foregroundTimeMillis }

                val sum = items.sumOf { it.foregroundTimeMillis }
                items to sum
            }
            _usageList.value = entries
            _totalScreenTimeMillis.value = total
        }
    }

    fun saveRule(rule: BlockRule) {
        val ok = repository.upsertRule(rule)
        if (ok) {
            _messages.tryEmit("Saved \"${rule.name}\". Lock for 1 week when ready.")
            refreshUsageStats()
        } else {
            _messages.tryEmit("Locked until week ends (${lockState.value.formattedRemaining} left).")
        }
    }

    fun toggleRule(ruleId: String) {
        val ok = repository.toggleRule(ruleId)
        if (!ok) {
            _messages.tryEmit("Cannot toggle while 1-week lock is active.")
        } else {
            refreshUsageStats()
        }
    }

    fun deleteRule(ruleId: String) {
        val ok = repository.deleteRule(ruleId)
        if (ok) {
            _messages.tryEmit("Rule removed.")
            refreshUsageStats()
        } else {
            _messages.tryEmit("Cannot delete while 1-week lock is active.")
        }
    }

    fun activateWeeklyLock() {
        val ok = repository.activateWeeklyLock()
        if (ok) {
            _messages.tryEmit("1-week lock engaged! Edit buttons are now disabled for 7 days.")
        } else {
            _messages.tryEmit("Add at least one active rule before locking.")
        }
    }

    fun triggerInstantBlock(
        name: String,
        packageNames: Set<String>,
        durationMinutes: Int?,
        lockImmediately: Boolean
    ) {
        if (packageNames.isEmpty()) {
            _messages.tryEmit("Select at least one app to block instantly.")
            return
        }
        repository.addInstantBlock(
            name = name,
            packageNames = packageNames,
            durationMinutes = durationMinutes,
            lockImmediately = lockImmediately
        )
        _messages.tryEmit(
            if (lockImmediately) "Instant block active & 1-week lock engaged."
            else "Instant block active right now."
        )
        refreshUsageStats()
    }

    fun appNameFor(packageName: String): String {
        return _installedApps.value.firstOrNull { it.packageName == packageName }?.appName
            ?: usageTracker.getAppName(packageName)
    }
}
