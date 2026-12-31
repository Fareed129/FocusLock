package com.focuslock.app.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.BlockRule
import com.focuslock.app.data.LockCycleState
import com.focuslock.app.ui.theme.AccentAmber
import com.focuslock.app.ui.theme.AccentAmberSoft
import com.focuslock.app.ui.theme.AccentCrimson
import com.focuslock.app.ui.theme.AccentIndigo
import com.focuslock.app.ui.theme.BackgroundDark
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.SurfaceVariantDark
import com.focuslock.app.ui.theme.TextMuted
import com.focuslock.app.ui.theme.TextPrimary

@Composable
fun SchedulesTab(
    rules: List<BlockRule>,
    lockState: LockCycleState,
    appNameResolver: (String) -> String,
    onAddRule: () -> Unit,
    onEditRule: (BlockRule) -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    val controlsEnabled = !lockState.isLocked

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Schedules & Rules",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = if (controlsEnabled) {
                        "Edit schedules, daily limits, or specific dates."
                    } else {
                        "All controls are disabled until this week ends (${lockState.formattedRemaining} left)."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (lockState.isLocked) {
                item {
                    Surface(
                        color = AccentAmberSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = AccentAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Commitment lock active — toggles, edits, and deletions are locked for ${lockState.formattedRemaining}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentAmber
                            )
                        }
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No schedules created yet. Tap + to block apps daily, on specific weekdays, on a chosen date, or by daily usage limit.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    RuleCard(
                        rule = rule,
                        controlsEnabled = controlsEnabled,
                        appNameResolver = appNameResolver,
                        onEdit = { onEditRule(rule) },
                        onToggle = { onToggleRule(rule.id) },
                        onDelete = { onDeleteRule(rule.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(84.dp)) }
        }

        FloatingActionButton(
            onClick = { if (controlsEnabled) onAddRule() },
            containerColor = if (controlsEnabled) AccentIndigo else SurfaceVariantDark,
            contentColor = if (controlsEnabled) BackgroundDark else TextMuted,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(
                imageVector = if (controlsEnabled) Icons.Rounded.Add else Icons.Rounded.Lock,
                contentDescription = if (controlsEnabled) "Add rule" else "Locked"
            )
        }
    }
}

@Composable
private fun RuleCard(
    rule: BlockRule,
    controlsEnabled: Boolean,
    appNameResolver: (String) -> String,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val previewApps = rule.packageNames
        .take(3)
        .joinToString(", ") { appNameResolver(it) }
        .let { if (rule.packageNames.size > 3) "$it +${rule.packageNames.size - 3}" else it }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (rule.isEnabled) TextPrimary else TextMuted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = rule.scheduleType.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentIndigo
                    )
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = { onToggle() },
                    enabled = controlsEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BackgroundDark,
                        checkedTrackColor = AccentIndigo,
                        disabledCheckedTrackColor = SurfaceVariantDark,
                        disabledCheckedThumbColor = TextMuted
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = rule.formattedWindow(),
                style = MaterialTheme.typography.bodyMedium
            )
            if (previewApps.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = previewApps,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!controlsEnabled) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = AccentAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Locked",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                IconButton(onClick = onEdit, enabled = controlsEnabled) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit rule",
                        tint = if (controlsEnabled) TextPrimary else TextMuted
                    )
                }
                IconButton(onClick = onDelete, enabled = controlsEnabled) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete rule",
                        tint = if (controlsEnabled) AccentCrimson else TextMuted
                    )
                }
            }
        }
    }
}
