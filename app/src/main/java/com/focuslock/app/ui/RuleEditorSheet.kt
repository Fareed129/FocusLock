package com.focuslock.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.BlockRule
import com.focuslock.app.data.InstalledAppInfo
import com.focuslock.app.data.ScheduleType
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.TextPrimary
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleEditorSheet(
    initialRule: BlockRule?,
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (BlockRule) -> Unit
) {
    var name by remember { mutableStateOf(initialRule?.name ?: "") }
    var scheduleType by remember {
        mutableStateOf(
            initialRule?.scheduleType?.takeIf { it != ScheduleType.INSTANT }
                ?: ScheduleType.DAILY
        )
    }
    var selectedPackages by remember { mutableStateOf(initialRule?.packageNames ?: emptySet()) }
    var startHour by remember { mutableIntStateOf((initialRule?.startMinuteOfDay ?: 9 * 60) / 60) }
    var startMinute by remember { mutableIntStateOf((initialRule?.startMinuteOfDay ?: 0) % 60) }
    var endHour by remember { mutableIntStateOf((initialRule?.endMinuteOfDay ?: 17 * 60) / 60) }
    var endMinute by remember { mutableIntStateOf((initialRule?.endMinuteOfDay ?: 0) % 60) }
    var selectedDays by remember { mutableStateOf(initialRule?.daysOfWeek ?: setOf(1, 2, 3, 4, 5)) }
    var specificDateIso by remember {
        mutableStateOf(initialRule?.specificDateIso ?: LocalDate.now().toString())
    }
    var dailyLimitMinutesText by remember {
        mutableStateOf((initialRule?.dailyLimitMinutes ?: 30).toString())
    }
    var appQuery by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(appQuery, ignoreCase = true) ||
                it.packageName.contains(appQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text(
                text = if (initialRule == null) "New Blocking Rule" else "Edit Rule",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Rule name") },
                        placeholder = { Text("e.g., Deep Work Morning") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Text("Trigger Type", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            ScheduleType.DAILY,
                            ScheduleType.DAYS_OF_WEEK,
                            ScheduleType.SPECIFIC_DATE,
                            ScheduleType.USAGE_LIMIT
                        ).forEach { type ->
                            FilterChip(
                                selected = scheduleType == type,
                                onClick = { scheduleType = type },
                                label = { Text(type.label) }
                            )
                        }
                    }
                }

                if (scheduleType == ScheduleType.USAGE_LIMIT) {
                    item {
                        OutlinedTextField(
                            value = dailyLimitMinutesText,
                            onValueChange = { input ->
                                dailyLimitMinutesText = input.filter { it.isDigit() }
                            },
                            label = { Text("Daily usage limit (minutes)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    if (scheduleType == ScheduleType.SPECIFIC_DATE) {
                        item {
                            OutlinedTextField(
                                value = specificDateIso,
                                onValueChange = { specificDateIso = it.trim() },
                                label = { Text("Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (scheduleType == ScheduleType.DAYS_OF_WEEK) {
                        item {
                            Text("Days of Week", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                (1..7).forEach { day ->
                                    val chosen = day in selectedDays
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            selectedDays = if (chosen && selectedDays.size > 1) {
                                                selectedDays - day
                                            } else {
                                                selectedDays + day
                                            }
                                        },
                                        label = { Text(BlockRule.shortDay(day)) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Time Window (24h)", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = String.format("%02d", startHour),
                                onValueChange = {
                                    startHour = it.filter { c -> c.isDigit() }
                                        .toIntOrNull()?.coerceIn(0, 23) ?: 0
                                },
                                label = { Text("Start H") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = String.format("%02d", startMinute),
                                onValueChange = {
                                    startMinute = it.filter { c -> c.isDigit() }
                                        .toIntOrNull()?.coerceIn(0, 59) ?: 0
                                },
                                label = { Text("Start M") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = String.format("%02d", endHour),
                                onValueChange = {
                                    endHour = it.filter { c -> c.isDigit() }
                                        .toIntOrNull()?.coerceIn(0, 23) ?: 0
                                },
                                label = { Text("End H") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = String.format("%02d", endMinute),
                                onValueChange = {
                                    endMinute = it.filter { c -> c.isDigit() }
                                        .toIntOrNull()?.coerceIn(0, 59) ?: 0
                                },
                                label = { Text("End M") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Select Apps (${selectedPackages.size} selected)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = appQuery,
                        onValueChange = { appQuery = it },
                        placeholder = { Text("Search installed apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(filteredApps.take(50), key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPackages = if (checked) {
                                    selectedPackages - app.packageName
                                } else {
                                    selectedPackages + app.packageName
                                }
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedPackages = if (checked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(app.appName, color = TextPrimary, maxLines = 1)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                enabled = selectedPackages.isNotEmpty(),
                onClick = {
                    val limitMins = dailyLimitMinutesText.toIntOrNull()?.coerceAtLeast(1) ?: 30
                    val rule = BlockRule(
                        id = initialRule?.id ?: java.util.UUID.randomUUID().toString(),
                        name = name.ifBlank { "${scheduleType.label} Block" },
                        packageNames = selectedPackages,
                        scheduleType = scheduleType,
                        startMinuteOfDay = startHour * 60 + startMinute,
                        endMinuteOfDay = endHour * 60 + endMinute,
                        daysOfWeek = selectedDays,
                        specificDateIso = specificDateIso,
                        dailyLimitMinutes = limitMins,
                        isEnabled = initialRule?.isEnabled ?: true,
                        createdAtMillis = initialRule?.createdAtMillis ?: System.currentTimeMillis()
                    )
                    onSave(rule)
                }
            ) {
                Text("Save Rule")
            }
        }
    )
}
