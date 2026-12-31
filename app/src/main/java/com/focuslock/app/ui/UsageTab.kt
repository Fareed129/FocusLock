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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.AppUsageInfo
import com.focuslock.app.ui.theme.AccentCrimson
import com.focuslock.app.ui.theme.AccentEmerald
import com.focuslock.app.ui.theme.AccentIndigo
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.SurfaceVariantDark
import com.focuslock.app.ui.theme.TextPrimary

@Composable
fun UsageTab(
    usageList: List<AppUsageInfo>,
    totalScreenTimeMillis: Long,
    hasUsagePermission: Boolean,
    isLocked: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateUsageLimit: (packageName: String, appName: String) -> Unit
) {
    val maxUsage = usageList.maxOfOrNull { it.foregroundTimeMillis }?.coerceAtLeast(1L) ?: 1L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("App Usage Today", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "Total tracked: ${formatDurationShort(totalScreenTimeMillis)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = TextPrimary)
                }
            }
        }

        if (!hasUsagePermission) {
            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            "Usage Access Required",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Allow Usage Access in Settings so FocusLock can track daily screen time and block apps once they reach your limit.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = onOpenSettings, shape = RoundedCornerShape(12.dp)) {
                            Text("Open Settings")
                        }
                    }
                }
            }
        } else if (usageList.isEmpty()) {
            item {
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No significant app usage recorded today yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(usageList, key = { it.packageName }) { item ->
                val progress = if (item.dailyLimitMinutes != null) {
                    item.limitProgress
                } else {
                    (item.foregroundTimeMillis.toFloat() / maxUsage.toFloat()).coerceIn(0f, 1f)
                }
                val barColor = when {
                    item.isCurrentlyBlocked -> AccentCrimson
                    item.dailyLimitMinutes != null && item.limitProgress >= 0.85f -> AccentCrimson
                    item.dailyLimitMinutes != null -> AccentEmerald
                    else -> AccentIndigo
                }

                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(formatDurationShort(item.foregroundTimeMillis))
                                        if (item.dailyLimitMinutes != null) {
                                            append(" / ${item.dailyLimitMinutes}m limit")
                                        }
                                        if (item.isCurrentlyBlocked) {
                                            append(" · BLOCKED")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isCurrentlyBlocked) AccentCrimson else TextPrimary
                                )
                            }
                            if (!isLocked && item.dailyLimitMinutes == null) {
                                TextButton(
                                    onClick = { onCreateUsageLimit(item.packageName, item.appName) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(" Limit")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = barColor,
                            trackColor = SurfaceVariantDark
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}
