package com.focuslock.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.LockCycleState
import com.focuslock.app.ui.theme.AccentAmber
import com.focuslock.app.ui.theme.AccentEmerald
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.TextMuted
import com.focuslock.app.ui.theme.TextPrimary

@Composable
fun SettingsTab(
    permissions: PermissionsStatus,
    lockState: LockCycleState,
    onRefreshPermissions: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Settings & Protection", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Grant the 3 required permissions so blocking works even when apps are already open.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        item {
            PermissionRow(
                title = "Usage Access",
                description = "Tracks daily screen time and detects active apps in real time.",
                granted = permissions.usageStatsGranted,
                onAction = {
                    PermissionsStatus.openUsageStatsSettings(context)
                    onRefreshPermissions()
                }
            )
        }

        item {
            PermissionRow(
                title = "Display Over Other Apps",
                description = "Shows the full-screen blocking shield immediately over blocked apps.",
                granted = permissions.overlayGranted,
                onAction = {
                    PermissionsStatus.openOverlaySettings(context)
                    onRefreshPermissions()
                }
            )
        }

        item {
            PermissionRow(
                title = "Accessibility Service",
                description = "Intercepts blocked app launches instantaneously with zero delay.",
                granted = permissions.accessibilityGranted,
                onAction = {
                    PermissionsStatus.openAccessibilitySettings(context)
                    onRefreshPermissions()
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Hardening (Recommended)", style = MaterialTheme.typography.titleLarge)
        }

        item {
            PermissionRow(
                title = "Unrestricted Battery",
                description = "Prevents Android from pausing background blocking on idle.",
                granted = permissions.batteryOptimizationIgnored,
                onAction = {
                    PermissionsStatus.requestIgnoreBatteryOptimization(context)
                    onRefreshPermissions()
                }
            )
        }

        item {
            PermissionRow(
                title = "Prevent Uninstall (Device Admin)",
                description = "Adds an extra confirmation step before FocusLock can be uninstalled.",
                granted = permissions.deviceAdminEnabled,
                onAction = {
                    PermissionsStatus.requestDeviceAdmin(context)
                    onRefreshPermissions()
                }
            )
        }

        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = AccentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Weekly Lock Policy",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (lockState.isLocked) {
                                "Cycle #${lockState.cycleNumber} active · ${lockState.formattedRemaining} remaining. Blocking persists after unlock."
                            } else {
                                "When you commit, all edit/disable/unblock buttons lock for 7 days. After 7 days, blocking continues and editing re-enables."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (granted) AccentEmerald else TextMuted,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onAction,
                enabled = !granted,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (granted) AccentEmerald else TextPrimary
                )
            ) {
                Text(if (granted) "Done" else "Enable")
            }
        }
    }
}
