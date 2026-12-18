package com.ironfocus.app.ui.lockscreen

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironfocus.app.R
import com.ironfocus.app.domain.model.InstalledAppInfo
import com.ironfocus.app.domain.model.LockState
import com.ironfocus.app.ui.theme.IronColors
import kotlinx.coroutines.delay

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
    onLaunchWhitelistedApp: (String) -> Unit
) {
    var liveRemainingMillis by remember(lockState.endElapsedRealtime, lockState.isLocked) {
        mutableLongStateOf(lockState.remainingMillis)
    }

    LaunchedEffect(lockState.endElapsedRealtime, lockState.isLocked) {
        if (lockState.isLocked && lockState.endElapsedRealtime > 0L) {
            while (true) {
                liveRemainingMillis =
                    (lockState.endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                delay(250L)
            }
        } else {
            liveRemainingMillis = lockState.remainingMillis
        }
    }

    val effectiveRemaining = if (lockState.endElapsedRealtime > 0L) {
        liveRemainingMillis
    } else {
        lockState.remainingMillis
    }

    val totalSec = (effectiveRemaining / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    val countdownText = String.format("%02d:%02d:%02d", hours, minutes, seconds)

    val progressFraction = if (lockState.totalDurationMillis > 0L) {
        1f - (effectiveRemaining.toFloat() / lockState.totalDurationMillis.toFloat()).coerceIn(0f, 1f)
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

            // Bottom: Optional Whitelisted Utility Apps + Strict Lock Footer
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
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "Strict mode active • Unlocks automatically when timer ends",
                    color = Color(0xFF475569),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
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
