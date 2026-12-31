package com.focuslock.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.focuslock.app.MainViewModel
import com.focuslock.app.data.BlockRule
import com.focuslock.app.ui.theme.AccentIndigo
import com.focuslock.app.ui.theme.AccentIndigoSoft
import com.focuslock.app.ui.theme.BackgroundDark
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.TextMuted
import com.focuslock.app.ui.theme.TextPrimary

private enum class NavTab(val label: String, val icon: ImageVector) {
    Dashboard("Dashboard", Icons.Rounded.Shield),
    Schedules("Schedules", Icons.Rounded.Schedule),
    Usage("Usage", Icons.Rounded.BarChart),
    Settings("Settings", Icons.Rounded.Settings)
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val rules by viewModel.rules.collectAsState()
    val lockState by viewModel.lockState.collectAsState()
    val blockedToday by viewModel.blockedAttemptsToday.collectAsState()
    val tamperWarning by viewModel.tamperWarning.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val usageList by viewModel.usageList.collectAsState()
    val totalScreenTime by viewModel.totalScreenTimeMillis.collectAsState()
    val permissions by viewModel.permissions.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRule by remember { mutableStateOf<BlockRule?>(null) }
    var showRuleEditor by remember { mutableStateOf(false) }
    var showInstantBlockDialog by remember { mutableStateOf(false) }
    var showLockConfirmDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = BackgroundDark,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                NavTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentIndigo,
                            selectedTextColor = TextPrimary,
                            indicatorColor = AccentIndigoSoft,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (NavTab.entries[selectedTab]) {
                NavTab.Dashboard -> DashboardTab(
                    lockState = lockState,
                    rules = rules,
                    blockedToday = blockedToday,
                    totalScreenTimeMillis = totalScreenTime,
                    permissions = permissions,
                    tamperWarning = tamperWarning,
                    onInstantBlock = { showInstantBlockDialog = true },
                    onLockForWeek = { showLockConfirmDialog = true },
                    onAddRule = {
                        editingRule = null
                        showRuleEditor = true
                    },
                    onOpenPermissions = { selectedTab = NavTab.Settings.ordinal }
                )

                NavTab.Schedules -> SchedulesTab(
                    rules = rules,
                    lockState = lockState,
                    appNameResolver = { viewModel.appNameFor(it) },
                    onAddRule = {
                        editingRule = null
                        showRuleEditor = true
                    },
                    onEditRule = { rule ->
                        editingRule = rule
                        showRuleEditor = true
                    },
                    onToggleRule = { viewModel.toggleRule(it) },
                    onDeleteRule = { viewModel.deleteRule(it) }
                )

                NavTab.Usage -> UsageTab(
                    usageList = usageList,
                    totalScreenTimeMillis = totalScreenTime,
                    hasUsagePermission = permissions.usageStatsGranted,
                    isLocked = lockState.isLocked,
                    onRefresh = { viewModel.refreshUsageStats() },
                    onOpenSettings = { selectedTab = NavTab.Settings.ordinal },
                    onCreateUsageLimit = { pkg, appName ->
                        editingRule = BlockRule(
                            name = "$appName Limit",
                            packageNames = setOf(pkg),
                            scheduleType = com.focuslock.app.data.ScheduleType.USAGE_LIMIT,
                            dailyLimitMinutes = 30
                        )
                        showRuleEditor = true
                    }
                )

                NavTab.Settings -> SettingsTab(
                    permissions = permissions,
                    lockState = lockState,
                    onRefreshPermissions = { viewModel.refreshAll() }
                )
            }
        }
    }

    if (showRuleEditor) {
        RuleEditorSheet(
            initialRule = editingRule,
            installedApps = installedApps,
            onDismiss = { showRuleEditor = false },
            onSave = { rule ->
                viewModel.saveRule(rule)
                showRuleEditor = false
            }
        )
    }

    if (showInstantBlockDialog) {
        InstantBlockDialog(
            installedApps = installedApps,
            isAlreadyLocked = lockState.isLocked,
            onDismiss = { showInstantBlockDialog = false },
            onConfirm = { name, packages, durationMinutes, lockNow ->
                viewModel.triggerInstantBlock(name, packages, durationMinutes, lockNow)
                showInstantBlockDialog = false
            }
        )
    }

    if (showLockConfirmDialog) {
        LockConfirmDialog(
            activeRuleCount = rules.count { it.isEnabled },
            onDismiss = { showLockConfirmDialog = false },
            onConfirm = {
                viewModel.activateWeeklyLock()
                showLockConfirmDialog = false
            }
        )
    }
}
