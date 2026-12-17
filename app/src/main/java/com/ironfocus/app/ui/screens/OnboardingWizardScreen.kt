package com.ironfocus.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironfocus.app.R
import com.ironfocus.app.domain.model.PermissionChecklistState
import com.ironfocus.app.ui.theme.IronColors

@Composable
fun OnboardingWizardScreen(
    permissions: PermissionChecklistState,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestBattery: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onFinish: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_ironfocus_emblem),
                contentDescription = "IronFocus",
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = "IronFocus Setup Wizard",
                    color = IronColors.SilverText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${permissions.grantedCount} of 6 protections enabled",
                    color = IronColors.AmberPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { permissions.grantedCount / 6f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = IronColors.AmberPrimary,
            trackColor = IronColors.SlateSurface
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Grant these system permissions so IronFocus can enforce distraction-free lockdowns while keeping incoming phone calls reachable.",
            color = IronColors.MutedText,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        PermissionStepCard(
            stepNumber = "1",
            title = "Display Over Other Apps",
            description = "Required to render the un-dismissible full-screen focus lock overlay.",
            icon = Icons.Default.Layers,
            isGranted = permissions.overlayGranted,
            isCritical = true,
            onGrantClick = onRequestOverlay
        )

        PermissionStepCard(
            stepNumber = "2",
            title = "Accessibility Service",
            description = "Blocks Recents, Settings, Notification Shade, and distracting apps during lockdowns.",
            icon = Icons.Default.AccessibilityNew,
            isGranted = permissions.accessibilityGranted,
            isCritical = true,
            onGrantClick = onRequestAccessibility
        )

        PermissionStepCard(
            stepNumber = "3",
            title = "Phone State (Incoming Calls)",
            description = "Critical: detects incoming calls so the lock screen hides automatically when your phone rings.",
            icon = Icons.Default.Call,
            isGranted = permissions.phoneStateGranted,
            isCritical = true,
            onGrantClick = onRequestPhoneState
        )

        PermissionStepCard(
            stepNumber = "4",
            title = "Ignore Battery Optimizations",
            description = "Prevents OEM battery savers from killing your active lock timer in the background.",
            icon = Icons.Default.BatteryChargingFull,
            isGranted = permissions.batteryOptimizationIgnored,
            isCritical = false,
            onGrantClick = onRequestBattery
        )

        PermissionStepCard(
            stepNumber = "5",
            title = "Notifications",
            description = "Displays the persistent focus countdown notification in the background.",
            icon = Icons.Default.NotificationsActive,
            isGranted = permissions.notificationsGranted,
            isCritical = false,
            onGrantClick = onRequestNotifications
        )

        PermissionStepCard(
            stepNumber = "6",
            title = "Device Admin (Anti-Uninstall)",
            description = "Optional: blocks uninstalling IronFocus while an active lockdown session is running.",
            icon = Icons.Default.AdminPanelSettings,
            isGranted = permissions.deviceAdminActive,
            isCritical = false,
            onGrantClick = onRequestDeviceAdmin
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onFinish,
            colors = ButtonDefaults.buttonColors(
                containerColor = IronColors.AmberPrimary,
                contentColor = IronColors.OledBlack
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = if (permissions.allCriticalGranted) "Enter IronFocus" else "Continue to Dashboard",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        if (!permissions.allCriticalGranted) {
            TextButton(
                onClick = onFinish,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "You can complete remaining permissions later in Settings",
                    color = IronColors.MutedText,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    isCritical: Boolean,
    onGrantClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
        border = BorderStroke(
            width = 1.dp,
            color = if (isGranted) IronColors.Emerald.copy(alpha = 0.5f) else IronColors.SlateBorder
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Default.CheckCircle else icon,
                contentDescription = null,
                tint = if (isGranted) IronColors.Emerald else IronColors.AmberPrimary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$stepNumber. $title",
                        color = IronColors.SilverText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isCritical && !isGranted) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "REQUIRED",
                            color = IronColors.AmberBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    color = IronColors.MutedText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (isGranted) {
                Text(
                    text = "Active",
                    color = IronColors.Emerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                OutlinedButton(
                    onClick = onGrantClick,
                    border = BorderStroke(1.dp, IronColors.AmberPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Enable", color = IronColors.AmberPrimary, fontSize = 12.sp)
                }
            }
        }
    }
}
