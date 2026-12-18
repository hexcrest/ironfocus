package com.ironfocus.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    onOpenAppInfo: () -> Unit,
    onFinish: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        // Polished Header Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(
                1.dp,
                if (permissions.allCriticalGranted) IronColors.Emerald.copy(alpha = 0.45f)
                else IronColors.AmberPrimary.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ironfocus_emblem),
                        contentDescription = "IronFocus",
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permission Manager",
                            color = IronColors.SilverText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${permissions.grantedCount} of 6 safeguards active",
                            color = IronColors.MutedText,
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        color = if (permissions.allCriticalGranted) {
                            IronColors.Emerald.copy(alpha = 0.16f)
                        } else {
                            IronColors.AmberPrimary.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (permissions.allCriticalGranted) "READY" else "SETUP",
                            color = if (permissions.allCriticalGranted) IronColors.Emerald else IronColors.AmberBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                    color = if (permissions.allCriticalGranted) IronColors.Emerald else IronColors.AmberPrimary,
                    trackColor = IronColors.SlateSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Enable core permissions to enforce distraction-free lockdowns while keeping incoming phone calls reachable.",
                    color = IronColors.MutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "CORE PROTECTIONS (REQUIRED)",
            color = IronColors.AmberPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        PermissionStepCard(
            title = "Display Over Other Apps",
            description = "Renders the full-screen un-dismissible focus lock overlay.",
            icon = Icons.Default.Layers,
            isGranted = permissions.overlayGranted,
            isCritical = true,
            onGrantClick = onRequestOverlay
        )

        PermissionStepCard(
            title = "Accessibility Guard",
            description = "Blocks Recents, Settings, Notification Shade, and other apps while locked.",
            icon = Icons.Default.AccessibilityNew,
            isGranted = permissions.accessibilityGranted,
            isCritical = true,
            onGrantClick = onRequestAccessibility
        )

        if (!permissions.accessibilityGranted) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141B24)),
                border = BorderStroke(1.dp, IronColors.SkyCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = IronColors.SkyCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Android 13–16: If Accessibility says 'Restricted setting', open App Info → ⋮ → Allow restricted settings.",
                        color = IronColors.SilverText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onOpenAppInfo,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("App Info", color = IronColors.SkyCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        PermissionStepCard(
            title = "Phone State (Incoming Calls)",
            description = "Detects incoming calls so the lock screen hides automatically when your phone rings.",
            icon = Icons.Default.Call,
            isGranted = permissions.phoneStateGranted,
            isCritical = true,
            onGrantClick = onRequestPhoneState
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "RELIABILITY & ANTI-TAMPER (RECOMMENDED)",
            color = IronColors.MutedText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        PermissionStepCard(
            title = "Ignore Battery Optimizations",
            description = "Prevents OEM battery killers from pausing or stopping the countdown timer.",
            icon = Icons.Default.BatteryChargingFull,
            isGranted = permissions.batteryOptimizationIgnored,
            isCritical = false,
            onGrantClick = onRequestBattery
        )

        PermissionStepCard(
            title = "Notifications",
            description = "Shows the live persistent focus countdown notification in the status bar.",
            icon = Icons.Default.NotificationsActive,
            isGranted = permissions.notificationsGranted,
            isCritical = false,
            onGrantClick = onRequestNotifications
        )

        PermissionStepCard(
            title = "Device Admin (Anti-Uninstall)",
            description = "Blocks uninstalling IronFocus during an active focus lockdown session.",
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
                .height(50.dp)
        ) {
            Text(
                text = if (permissions.allCriticalGranted) "Enter IronFocus" else "Continue to Dashboard",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        if (!permissions.allCriticalGranted) {
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onFinish,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "You can complete remaining permissions anytime in Settings",
                    color = IronColors.MutedText,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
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
            color = if (isGranted) IronColors.Emerald.copy(alpha = 0.45f) else IronColors.SlateBorder
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isGranted) { onGrantClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isGranted) IronColors.Emerald.copy(alpha = 0.14f)
                        else IronColors.AmberPrimary.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isGranted) IronColors.Emerald else IronColors.AmberPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = IronColors.SilverText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    color = IronColors.MutedText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                if (!isGranted) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = if (isCritical) {
                            IronColors.AmberPrimary.copy(alpha = 0.15f)
                        } else {
                            IronColors.SlateSurface
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isCritical) "REQUIRED" else "OPTIONAL",
                            color = if (isCritical) IronColors.AmberBright else IronColors.MutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (isGranted) {
                Surface(
                    color = IronColors.Emerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Active",
                        color = IronColors.Emerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onGrantClick,
                    border = BorderStroke(1.dp, IronColors.AmberPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Enable",
                        color = IronColors.AmberPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
