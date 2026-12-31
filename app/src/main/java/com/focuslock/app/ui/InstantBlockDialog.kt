package com.focuslock.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focuslock.app.data.InstalledAppInfo
import com.focuslock.app.ui.theme.AccentAmber
import com.focuslock.app.ui.theme.AccentCrimson
import com.focuslock.app.ui.theme.BackgroundDark
import com.focuslock.app.ui.theme.SurfaceDark
import com.focuslock.app.ui.theme.TextPrimary

@Composable
fun InstantBlockDialog(
    installedApps: List<InstalledAppInfo>,
    isAlreadyLocked: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        packageNames: Set<String>,
        durationMinutes: Int?,
        lockImmediately: Boolean
    ) -> Unit
) {
    var selectedPackages by remember { mutableStateOf(emptySet<String>()) }
    var search by remember { mutableStateOf("") }
    var lockNow by remember { mutableStateOf(!isAlreadyLocked) }

    val filtered = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter { it.appName.contains(search, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text("Instant Block", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Selected apps are blocked immediately — even if currently open on screen.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filtered.take(60), key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPackages = if (checked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                                .padding(vertical = 4.dp)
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

                if (!isAlreadyLocked) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { lockNow = !lockNow }
                    ) {
                        Checkbox(checked = lockNow, onCheckedChange = { lockNow = it })
                        Text(
                            text = "Also engage 1-week commitment lock now",
                            style = MaterialTheme.typography.bodySmall
                        )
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentCrimson,
                    contentColor = BackgroundDark
                ),
                onClick = {
                    onConfirm(
                        "Instant Block (${selectedPackages.size} app)",
                        selectedPackages,
                        null,
                        lockNow
                    )
                }
            ) {
                Text("Block Now")
            }
        }
    )
}

@Composable
fun LockConfirmDialog(
    activeRuleCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text("Lock for 1 Full Week?", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(
                "You are locking $activeRuleCount active rule(s) for 7 full days (168 hours).\n\n" +
                    "• All toggle, edit, delete, and unblock buttons will be DISABLED.\n" +
                    "• You cannot turn blocking off and on during the week.\n" +
                    "• After 7 days complete, blocking CONTINUES automatically and the reschedule buttons unlock again.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not yet") }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentAmber,
                    contentColor = BackgroundDark
                ),
                onClick = onConfirm
            ) {
                Text("Confirm 1-Week Lock")
            }
        }
    )
}
