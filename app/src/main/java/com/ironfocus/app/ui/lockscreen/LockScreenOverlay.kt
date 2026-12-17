package com.ironfocus.app.ui.lockscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ironfocus.app.R
import com.ironfocus.app.domain.model.InstalledAppInfo
import com.ironfocus.app.domain.model.LockState
import com.ironfocus.app.ui.theme.IronColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MOTIVATIONAL_PROMPTS = listOf(
    "Discipline is choosing between what you want now and what you want most.",
    "One uninterrupted hour beats ten fragmented ones.",
    "Protect your attention. Everything else can wait.",
    "The urge to check your phone fades in 90 seconds. Outlast it.",
    "Small daily victories forge unbreakable momentum."
)

@Composable
fun LockScreenOverlay(
    lockState: LockState,
    whitelistedApps: List<InstalledAppInfo>,
    onLaunchWhitelistedApp: (String) -> Unit,
    onEmergencyUnlockCompleted: () -> Unit
) {
    var showEmergencyDialog by remember { mutableStateOf(false) }

    val totalSec = (lockState.remainingMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    val countdownText = String.format("%02d:%02d:%02d", hours, minutes, seconds)

    val progressFraction = if (lockState.totalDurationMillis > 0L) {
        1f - (lockState.remainingMillis.toFloat() / lockState.totalDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val promptIndex = ((totalSec / 45L) % MOTIVATIONAL_PROMPTS.size).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack)
            .padding(horizontal = 24.dp, vertical = 40.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge: Incoming calls allowed + blocked attempts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = IronColors.Obsidian,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, IronColors.SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = IronColors.Emerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Calls Allowed",
                            color = IronColors.SilverText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    color = IronColors.Obsidian,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, IronColors.SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = IronColors.AmberPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${lockState.blockedAttempts} Blocked",
                            color = IronColors.MutedText,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Center emblem, countdown, active task & prompt
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_ironfocus_emblem),
                    contentDescription = "IronFocus Emblem",
                    modifier = Modifier.size(92.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "IRONFOCUS LOCKED",
                    color = IronColors.AmberPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = countdownText,
                    style = TextStyle(
                        color = IronColors.SilverText,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        letterSpacing = 2.sp
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = IronColors.AmberPrimary,
                    trackColor = IronColors.SlateSurface
                )

                Spacer(modifier = Modifier.height(28.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                    border = BorderStroke(1.dp, IronColors.SlateBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "CURRENT OBJECTIVE",
                            color = IronColors.MutedText,
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lockState.activeTaskTitle,
                            color = IronColors.SilverText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Today's Goal Progress: ${lockState.todayProgressPercent}%",
                            color = IronColors.Emerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "\"${MOTIVATIONAL_PROMPTS[promptIndex]}\"",
                    color = IronColors.MutedText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Bottom: Optional Whitelisted Utility Apps + Hidden Friction Emergency Exit
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (whitelistedApps.isNotEmpty()) {
                    Text(
                        text = "WHITELISTED UTILITIES",
                        color = IronColors.MutedText,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        whitelistedApps.forEach { app ->
                            OutlinedButton(
                                onClick = { onLaunchWhitelistedApp(app.packageName) },
                                border = BorderStroke(1.dp, IronColors.SlateBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = app.label,
                                    color = IronColors.SilverText,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Text(
                    text = "Emergency Unlock",
                    color = Color(0xFF475569),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showEmergencyDialog = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }

    if (showEmergencyDialog) {
        EmergencyFrictionDialog(
            onDismiss = { showEmergencyDialog = false },
            onUnlocked = {
                showEmergencyDialog = false
                onEmergencyUnlockCompleted()
            }
        )
    }
}

@Composable
fun WhitelistedFloatingPill(
    remainingMillis: Long,
    onReturnToLock: () -> Unit
) {
    val totalSec = (remainingMillis / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60
    val secs = totalSec % 60
    Surface(
        color = IronColors.Obsidian,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, IronColors.AmberPrimary),
        shadowElevation = 8.dp,
        modifier = Modifier.clickable { onReturnToLock() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = IronColors.AmberPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = String.format("%02d:%02d • Return", mins, secs),
                color = IronColors.SilverText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EmergencyFrictionDialog(
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = 60s Hold, 1 = 40-char String
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    var holdJob by remember { mutableStateOf<Job?>(null) }

    val challengeString = remember {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%"
        (1..40).map { chars.random() }.joinToString("")
    }
    var typedInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(1.dp, IronColors.Crimson.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = IronColors.Crimson
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Emergency Exit",
                        color = IronColors.SilverText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Breaking focus early requires intentional friction.",
                    color = IronColors.MutedText,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                TabRow(
                    selectedTabIndex = selectedMode,
                    containerColor = IronColors.SlateSurface,
                    contentColor = IronColors.AmberPrimary
                ) {
                    Tab(
                        selected = selectedMode == 0,
                        onClick = { selectedMode = 0 },
                        text = { Text("60s Hold", fontSize = 13.sp) }
                    )
                    Tab(
                        selected = selectedMode == 1,
                        onClick = { selectedMode = 1 },
                        text = { Text("40-Char Key", fontSize = 13.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (selectedMode == 0) {
                    val remainingHoldSec = ((1f - holdProgress) * 60f).toInt().coerceIn(0, 60)
                    Text(
                        text = if (isHolding) {
                            "Keep holding without lifting... ${remainingHoldSec}s left"
                        } else {
                            "Press and hold continuously for 60 full seconds."
                        },
                        color = if (isHolding) IronColors.AmberBright else IronColors.SilverText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { holdProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = IronColors.Crimson,
                        trackColor = IronColors.SlateSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isHolding) IronColors.Crimson else Color(0xFF3F1315))
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    isHolding = true
                                    holdJob?.cancel()
                                    holdJob = coroutineScope.launch {
                                        val start = System.currentTimeMillis()
                                        val targetMs = 60_000L
                                        while (true) {
                                            val elapsed = System.currentTimeMillis() - start
                                            val p = (elapsed.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
                                            holdProgress = p
                                            if (p >= 1f) {
                                                onUnlocked()
                                                break
                                            }
                                            delay(50L)
                                        }
                                    }
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })

                                    // Finger lifted early -> reset!
                                    holdJob?.cancel()
                                    isHolding = false
                                    holdProgress = 0f
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isHolding) "HOLDING (${(holdProgress * 100).toInt()}%)" else "PRESS & HOLD 60 SECONDS",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Text(
                        text = "Type this exact 40-character string (no paste):",
                        color = IronColors.MutedText,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = IronColors.SlateSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, IronColors.SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = challengeString,
                            color = IronColors.AmberBright,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { next ->
                            // Reject bulk paste (>2 chars inserted at once)
                            if (next.length - typedInput.length <= 2) {
                                typedInput = next
                            }
                        },
                        placeholder = { Text("Type 40 characters...", fontSize = 13.sp) },
                        singleLine = false,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IronColors.AmberPrimary,
                            unfocusedBorderColor = IronColors.SlateBorder,
                            focusedTextColor = IronColors.SilverText,
                            unfocusedTextColor = IronColors.SilverText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${typedInput.length} / 40 characters",
                        color = IronColors.MutedText,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onUnlocked,
                        enabled = typedInput == challengeString,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.Crimson,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm Emergency Unlock")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Return to Focus", color = IronColors.AmberPrimary)
                }
            }
        }
    }
}
