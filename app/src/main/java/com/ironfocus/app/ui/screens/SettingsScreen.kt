package com.ironfocus.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ironfocus.app.BuildConfig
import com.ironfocus.app.data.repository.UpdateUiState
import com.ironfocus.app.domain.model.InstalledAppInfo
import com.ironfocus.app.domain.model.PermissionChecklistState
import com.ironfocus.app.domain.model.WhitelistMode
import com.ironfocus.app.ui.theme.IronColors

@Composable
fun SettingsScreen(
    permissions: PermissionChecklistState,
    isLocked: Boolean,
    whitelistMode: WhitelistMode,
    whitelistedPackages: Set<String>,
    installedApps: List<InstalledAppInfo>,
    autoCompleteTask: Boolean,
    onWhitelistModeChange: (WhitelistMode) -> Unit,
    onWhitelistedPackagesChange: (Set<String>) -> Unit,
    onAutoCompleteTaskChange: (Boolean) -> Unit,
    onOpenWizard: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestBattery: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onDeactivateDeviceAdmin: () -> Unit,
    onUninstallApp: () -> Unit,
    updateState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onInstallDownloadedUpdate: () -> Unit
) {
    var showAppPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings & Safeguards",
                color = IronColors.SilverText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // System Permissions Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = IronColors.AmberPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Lockdown Permissions (${permissions.grantedCount}/6)",
                            color = IronColors.SilverText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionBadgeRow("Overlay Screen", Icons.Default.Layers, permissions.overlayGranted, onRequestOverlay)
                    PermissionBadgeRow("Accessibility Guard", Icons.Default.AccessibilityNew, permissions.accessibilityGranted, onRequestAccessibility)
                    PermissionBadgeRow("Incoming Call Listener", Icons.Default.Call, permissions.phoneStateGranted, onRequestPhoneState)
                    PermissionBadgeRow("Battery Unrestricted", Icons.Default.BatteryChargingFull, permissions.batteryOptimizationIgnored, onRequestBattery)
                    PermissionBadgeRow("Notifications", Icons.Default.NotificationsActive, permissions.notificationsGranted, onRequestNotifications)
                    PermissionBadgeRow("Device Admin Anti-Uninstall", Icons.Default.AdminPanelSettings, permissions.deviceAdminActive, onRequestDeviceAdmin)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenWizard,
                        border = BorderStroke(1.dp, IronColors.AmberPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Guided Permission Manager", color = IronColors.AmberPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Emergency App Whitelist (Locked during active session)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Emergency App Whitelist",
                            color = IronColors.SilverText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isLocked) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = IronColors.Crimson, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = if (isLocked) {
                            "Locked while a focus session is active."
                        } else {
                            "Defaults to Calls Only. Optionally allow up to 2 utility apps (e.g., Calculator)."
                        },
                        color = IronColors.MutedText,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLocked) {
                                onWhitelistModeChange(WhitelistMode.CALLS_ONLY)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = whitelistMode == WhitelistMode.CALLS_ONLY,
                            onClick = { if (!isLocked) onWhitelistModeChange(WhitelistMode.CALLS_ONLY) },
                            enabled = !isLocked,
                            colors = RadioButtonDefaults.colors(selectedColor = IronColors.AmberPrimary)
                        )
                        Text("Calls Only (Strictest)", color = IronColors.SilverText, fontSize = 14.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLocked) {
                                onWhitelistModeChange(WhitelistMode.CALLS_AND_UTILITY)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = whitelistMode == WhitelistMode.CALLS_AND_UTILITY,
                            onClick = { if (!isLocked) onWhitelistModeChange(WhitelistMode.CALLS_AND_UTILITY) },
                            enabled = !isLocked,
                            colors = RadioButtonDefaults.colors(selectedColor = IronColors.AmberPrimary)
                        )
                        Text("Calls + Up to 2 Utility Apps", color = IronColors.SilverText, fontSize = 14.sp)
                    }

                    if (whitelistMode == WhitelistMode.CALLS_AND_UTILITY) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val selectedLabels = installedApps
                            .filter { whitelistedPackages.contains(it.packageName) }
                            .joinToString(", ") { it.label }
                            .ifBlank { "None selected" }

                        Text(
                            text = "Selected (${whitelistedPackages.size}/2): $selectedLabels",
                            color = IronColors.AmberBright,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showAppPicker = true },
                            enabled = !isLocked,
                            border = BorderStroke(1.dp, IronColors.SlateBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Choose Utility Apps (Max 2)", color = IronColors.SilverText, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Focus Session Behavior
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Complete Linked Task",
                            color = IronColors.SilverText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Automatically mark a Daily Task complete when its Lock & Focus timer finishes.",
                            color = IronColors.MutedText,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = autoCompleteTask,
                        onCheckedChange = onAutoCompleteTaskChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = IronColors.OledBlack,
                            checkedTrackColor = IronColors.AmberPrimary
                        )
                    )
                }
            }
        }

        // App Updates (GitHub hexcrest/ironfocus)
        item {
            AppUpdatesCard(
                isLocked = isLocked,
                updateState = updateState,
                onCheckForUpdates = onCheckForUpdates,
                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                onInstallDownloadedUpdate = onInstallDownloadedUpdate
            )
        }

        // Device Admin & Uninstall Management (only available when unlocked)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Uninstall & Device Admin",
                        color = IronColors.SilverText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isLocked) {
                            "Unavailable while a focus lockdown session is active."
                        } else {
                            "Android requires Device Admin to be deactivated before uninstalling. You can safely deactivate or uninstall below when not locked."
                        },
                        color = IronColors.MutedText,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (permissions.deviceAdminActive) {
                        OutlinedButton(
                            onClick = onDeactivateDeviceAdmin,
                            enabled = !isLocked,
                            border = BorderStroke(1.dp, IronColors.AmberPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Deactivate Device Admin", color = IronColors.AmberPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = onUninstallApp,
                        enabled = !isLocked,
                        border = BorderStroke(1.dp, IronColors.Crimson),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Uninstall IronFocus", color = IronColors.Crimson, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        UtilityAppPickerDialog(
            installedApps = installedApps,
            initialSelection = whitelistedPackages,
            onDismiss = { showAppPicker = false },
            onConfirm = { updated ->
                onWhitelistedPackagesChange(updated)
                showAppPicker = false
            }
        )
    }
}

@Composable
private fun AppUpdatesCard(
    isLocked: Boolean,
    updateState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onInstallDownloadedUpdate: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
        border = BorderStroke(
            1.dp,
            if (updateState is UpdateUiState.UpdateAvailable || updateState is UpdateUiState.ReadyToInstall) {
                IronColors.AmberPrimary.copy(alpha = 0.6f)
            } else {
                IronColors.SlateBorder
            }
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = IronColors.AmberPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "App Updates",
                            color = IronColors.SilverText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            color = IronColors.MutedText,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (updateState) {
                is UpdateUiState.Idle -> {
                    Text(
                        text = "Checks GitHub (hexcrest/ironfocus) for newer releases.",
                        color = IronColors.MutedText,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = !isLocked,
                        border = BorderStroke(1.dp, IronColors.AmberPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Check for Updates", color = IronColors.AmberPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateUiState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            color = IronColors.AmberPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Checking GitHub releases...",
                            color = IronColors.SilverText,
                            fontSize = 13.sp
                        )
                    }
                }

                is UpdateUiState.UpToDate -> {
                    Text(
                        text = "You are on the latest version (${updateState.latestVersion}).",
                        color = IronColors.Emerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = !isLocked,
                        border = BorderStroke(1.dp, IronColors.SlateBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Check Again", color = IronColors.SilverText, fontSize = 12.sp)
                    }
                }

                is UpdateUiState.UpdateAvailable -> {
                    val sizeMb = if (updateState.fileSizeBytes > 0L) {
                        String.format("%.1f MB", updateState.fileSizeBytes / (1024f * 1024f))
                    } else {
                        "APK"
                    }
                    Text(
                        text = "Update available: ${updateState.latestVersion} ($sizeMb)",
                        color = IronColors.AmberBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (updateState.releaseNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = updateState.releaseNotes,
                            color = IronColors.MutedText,
                            fontSize = 12.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onDownloadAndInstallUpdate,
                        enabled = !isLocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Download & Install", fontWeight = FontWeight.Bold)
                    }
                }

                is UpdateUiState.Downloading -> {
                    val pct = (updateState.progress * 100).toInt().coerceIn(0, 100)
                    val downloadedMb = String.format("%.1f", updateState.downloadedBytes / (1024f * 1024f))
                    val totalMb = if (updateState.totalBytes > 0L) {
                        String.format(" / %.1f MB", updateState.totalBytes / (1024f * 1024f))
                    } else " MB"

                    Text(
                        text = "Downloading ${updateState.latestVersion}... $pct% ($downloadedMb$totalMb)",
                        color = IronColors.SilverText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { updateState.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = IronColors.AmberPrimary,
                        trackColor = IronColors.SlateSurface
                    )
                }

                is UpdateUiState.ReadyToInstall -> {
                    Text(
                        text = if (updateState.needsInstallPermission) {
                            "Allow 'Install unknown apps' for IronFocus, then tap Install Update."
                        } else {
                            "${updateState.latestVersion} downloaded and ready to install."
                        },
                        color = IronColors.Emerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onInstallDownloadedUpdate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Install Update", fontWeight = FontWeight.Bold)
                    }
                }

                is UpdateUiState.Error -> {
                    Text(
                        text = updateState.message,
                        color = IronColors.Crimson,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCheckForUpdates,
                        enabled = !isLocked,
                        border = BorderStroke(1.dp, IronColors.AmberPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Retry Check", color = IronColors.AmberPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBadgeRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    granted: Boolean,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted) { onActionClick() }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) IronColors.Emerald else IronColors.AmberPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, color = IronColors.SilverText, fontSize = 13.sp)
        }
        Surface(
            color = if (granted) IronColors.Emerald.copy(alpha = 0.14f) else IronColors.AmberPrimary.copy(alpha = 0.15f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (granted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = IronColors.Emerald,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Enabled", color = IronColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Text("Tap to Enable", color = IronColors.AmberBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun UtilityAppPickerDialog(
    installedApps: List<InstalledAppInfo>,
    initialSelection: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initialSelection.take(2).toSet()) }

    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(1.dp, IronColors.SlateBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Whitelist Up to 2 Utility Apps", color = IronColors.SilverText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps (e.g. Calculator)", fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IronColors.AmberPrimary,
                        unfocusedBorderColor = IronColors.SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = selected.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) {
                                        selected - app.packageName
                                    } else if (selected.size < 2) {
                                        selected + app.packageName
                                    } else {
                                        selected
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (checked) {
                                        selected - app.packageName
                                    } else if (selected.size < 2) {
                                        selected + app.packageName
                                    } else {
                                        selected
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = IronColors.AmberPrimary)
                            )
                            Column {
                                Text(app.label, color = IronColors.SilverText, fontSize = 14.sp)
                                Text(app.packageName, color = IronColors.MutedText, fontSize = 10.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = IronColors.MutedText)
                    }
                    Button(
                        onClick = { onConfirm(selected) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        )
                    ) {
                        Text("Save (${selected.size}/2)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
