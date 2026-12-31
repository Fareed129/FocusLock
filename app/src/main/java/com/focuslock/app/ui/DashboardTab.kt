package com.focuslock.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.BlockRule
import com.focuslock.app.data.LockCycleState
import com.focuslock.app.ui.theme.AccentAmber
import com.focuslock.app.ui.theme.AccentAmberSoft
import com.focuslock.app.ui.theme.AccentCrimson
import com.focuslock.app.ui.theme.AccentCrimsonSoft
import com.focuslock.app.ui.theme.AccentEmerald
import com.focuslock.app.ui.theme.AccentEmeraldSoft
import com.focuslock.app.ui.theme.AccentIndigo
import com.focuslock.app.ui.theme.BackgroundDark
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.SurfaceVariantDark
import com.focuslock.app.ui.theme.TextPrimary
import com.focuslock.app.ui.theme.TextSecondary

@Composable
fun DashboardTab(
    lockState: LockCycleState,
    rules: List<BlockRule>,
    blockedToday: Int,
    totalScreenTimeMillis: Long,
    permissions: PermissionsStatus,
    tamperWarning: String?,
    onInstantBlock: () -> Unit,
    onLockForWeek: () -> Unit,
    onAddRule: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val activeRules = rules.filter { it.isEnabled }
    val blockedAppsCount = activeRules.flatMap { it.packageNames }.toSet().size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FocusLock",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = if (lockState.isLocked) {
                            "Cycle #${lockState.cycleNumber} locked"
                        } else if (lockState.hasEverLocked) {
                            "Week completed · Rules still active"
                        } else {
                            "Configure rules, then lock for 1 week"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (lockState.isLocked) AccentAmberSoft else AccentEmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (lockState.isLocked) Icons.Rounded.Lock else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (lockState.isLocked) AccentAmber else AccentEmerald
                    )
                }
            }
        }

        if (!permissions.allCoreGranted) {
            item {
                Surface(
                    color = AccentAmberSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AccentAmber
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Setup incomplete (${permissions.coreGrantedCount}/3)",
                                style = MaterialTheme.typography.titleMedium,
                                color = AccentAmber
                            )
                            Text(
                                text = "Grant Usage, Overlay & Accessibility to block apps instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        TextButton(onClick = onOpenPermissions) {
                            Text("Fix", color = AccentAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (tamperWarning != null) {
            item {
                Surface(
                    color = AccentCrimsonSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tamperWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentCrimson,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 1-Week Commitment Lock Hero Card
        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (lockState.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (lockState.isLocked) AccentAmber else AccentEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    lockState.isLocked -> "1-Week Lock Active"
                                    lockState.hasEverLocked -> "Reschedule Window Open"
                                    else -> "Ready to Commit"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (lockState.isLocked) AccentAmber else AccentEmerald
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (lockState.isLocked) {
                        Text(
                            text = lockState.formattedRemaining,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "until schedule & unblock buttons unlock again",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { lockState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = AccentAmber,
                            trackColor = SurfaceVariantDark
                        )
                    } else {
                        Text(
                            text = if (lockState.hasEverLocked) {
                                "Your week is complete. Blocking is STILL ACTIVE — you can now reschedule, then re-lock for another 7 days."
                            } else {
                                "Pick apps, schedules, or daily usage limits. Once you lock, all disable/edit/unblock buttons stay disabled for 7 full days."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onLockForWeek,
                            enabled = activeRules.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentAmber,
                                contentColor = BackgroundDark,
                                disabledContainerColor = SurfaceVariantDark,
                                disabledContentColor = TextSecondary
                            )
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lock & Commit for 1 Week", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onInstantBlock,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentCrimson,
                        contentColor = BackgroundDark
                    )
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Instant Block", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onAddRule,
                    enabled = !lockState.isLocked,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Rule", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "Apps Guarded",
                    value = blockedAppsCount.toString(),
                    accent = AccentIndigo,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Blocked Today",
                    value = blockedToday.toString(),
                    accent = AccentCrimson,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Screen Time",
                    value = formatDurationShort(totalScreenTimeMillis),
                    accent = AccentEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Rules Snapshot
        item {
            Text(
                text = "Active Rules (${activeRules.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (activeRules.isEmpty()) {
            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No active rules yet. Tap \"New Rule\" to schedule blocks or \"Instant Block\" to stop an app right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(activeRules.size) { idx ->
                val rule = activeRules[idx]
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${rule.packageNames.size} app(s) · ${rule.formattedWindow()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (lockState.isLocked) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = AccentAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

fun formatDurationShort(millis: Long): String {
    val totalMinutes = millis / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}
