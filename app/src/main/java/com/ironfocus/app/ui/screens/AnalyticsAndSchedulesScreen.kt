package com.ironfocus.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ironfocus.app.data.local.entity.FocusSessionEntity
import com.ironfocus.app.data.local.entity.LockScheduleEntity
import com.ironfocus.app.domain.model.AnalyticsSummary
import com.ironfocus.app.ui.components.WeeklyFocusBarChart
import com.ironfocus.app.ui.components.YearlyContributionHeatmap
import com.ironfocus.app.ui.theme.IronColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsAndSchedulesScreen(
    analytics: AnalyticsSummary,
    sessions: List<FocusSessionEntity>,
    schedules: List<LockScheduleEntity>,
    onUpsertSchedule: (LockScheduleEntity) -> Unit,
    onToggleSchedule: (LockScheduleEntity, Boolean) -> Unit,
    onDeleteSchedule: (LockScheduleEntity) -> Unit
) {
    var showAddSchedule by remember { mutableStateOf(false) }

    val totalHours = analytics.totalFocusedMinutes / 60
    val remMins = analytics.totalFocusedMinutes % 60
    val totalTimeText = if (totalHours > 0) "${totalHours}h ${remMins}m" else "${remMins}m"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Focus Analytics & Schedules",
                color = IronColors.SilverText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Key metrics grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "Total Locked",
                    value = totalTimeText,
                    accent = IronColors.AmberPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Distractions Blocked",
                    value = "${analytics.totalBlockedAttempts}",
                    accent = IronColors.Crimson,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Completed",
                    value = "${analytics.totalSessionsCompleted}",
                    accent = IronColors.Emerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-day Bar Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "LAST 7 DAYS FOCUS (MINUTES)",
                        color = IronColors.MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    WeeklyFocusBarChart(bars = analytics.weeklyBars)
                }
            }
        }

        // Yearly Heatmap
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "YEARLY FOCUS CONSISTENCY",
                        color = IronColors.MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    YearlyContributionHeatmap(days = analytics.heatmapDays)
                }
            }
        }

        // Recurring Auto-Lock Schedules
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AUTO-LOCK SCHEDULES",
                        color = IronColors.MutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Exact AlarmManager deep-work & sleep windows",
                        color = IronColors.MutedText,
                        fontSize = 11.sp
                    )
                }
                OutlinedButton(
                    onClick = { showAddSchedule = true },
                    border = BorderStroke(1.dp, IronColors.AmberPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = IronColors.AmberPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Schedule", color = IronColors.AmberPrimary, fontSize = 12.sp)
                }
            }
        }

        if (schedules.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                    border = BorderStroke(1.dp, IronColors.SlateBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No recurring auto-lock schedules configured yet.",
                        color = IronColors.MutedText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(schedules, key = { it.id }) { schedule ->
                ScheduleCard(
                    schedule = schedule,
                    onToggle = { onToggleSchedule(schedule, it) },
                    onDelete = { onDeleteSchedule(schedule) }
                )
            }
        }

        // Recent Focus Sessions
        item {
            Text(
                text = "RECENT FOCUS SESSIONS",
                color = IronColors.MutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }

        if (sessions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                    border = BorderStroke(1.dp, IronColors.SlateBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Completed and exited lock sessions will appear here.",
                        color = IronColors.MutedText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(sessions.take(15), key = { it.id }) { session ->
                SessionHistoryCard(session = session)
            }
        }
    }

    if (showAddSchedule) {
        AddScheduleDialog(
            onDismiss = { showAddSchedule = false },
            onSave = { schedule ->
                onUpsertSchedule(schedule)
                showAddSchedule = false
            }
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
        border = BorderStroke(1.dp, IronColors.SlateBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = IronColors.MutedText, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScheduleCard(
    schedule: LockScheduleEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val timeText = String.format("%02d:%02d", schedule.startHour, schedule.startMinute)
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val activeDays = days.mapIndexedNotNull { index, label ->
        if ((schedule.daysOfWeekMask and (1 shl index)) != 0) label else null
    }.joinToString(" ")

    Card(
        colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
        border = BorderStroke(1.dp, IronColors.SlateBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Alarm, contentDescription = null, tint = IronColors.AmberPrimary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(schedule.label, color = IronColors.SilverText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    text = "$timeText • ${formatDurationLabel(schedule.durationMinutes)} • $activeDays",
                    color = IronColors.MutedText,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = schedule.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = IronColors.OledBlack,
                    checkedTrackColor = IronColors.AmberPrimary
                )
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = IronColors.MutedText, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(session: FocusSessionEntity) {
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    Card(
        colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
        border = BorderStroke(1.dp, IronColors.SlateBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (session.completedNormally) Icons.Default.Shield else Icons.Default.Timer,
                contentDescription = null,
                tint = if (session.completedNormally) IronColors.Emerald else IronColors.Crimson
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(session.taskTitle, color = IronColors.SilverText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    text = "${dateFmt.format(Date(session.startedAt))} • ${session.blockedAttempts} blocked",
                    color = IronColors.MutedText,
                    fontSize = 11.sp
                )
            }
            Text(
                text = "${session.actualMinutes}m",
                color = if (session.completedNormally) IronColors.Emerald else IronColors.AmberBright,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddScheduleDialog(
    onDismiss: () -> Unit,
    onSave: (LockScheduleEntity) -> Unit
) {
    var label by remember { mutableStateOf("Deep Work Lock") }
    var startHour by remember { mutableIntStateOf(9) }
    var startMinute by remember { mutableIntStateOf(0) }
    var durationMinutes by remember { mutableIntStateOf(60) }
    var daysMask by remember { mutableIntStateOf(0b0011111) } // Mon-Fri default

    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(1.dp, IronColors.SlateBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("New Auto-Lock Schedule", color = IronColors.SilverText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Schedule Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IronColors.AmberPrimary,
                        unfocusedBorderColor = IronColors.SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Start Time: ${String.format("%02d:%02d", startHour, startMinute)}", color = IronColors.SilverText, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { startHour = (startHour + 1) % 24 }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("+1h", fontSize = 12.sp, color = IronColors.AmberPrimary)
                        }
                        OutlinedButton(onClick = { startMinute = (startMinute + 15) % 60 }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("+15m", fontSize = 12.sp, color = IronColors.AmberPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Duration: ${formatDurationLabel(durationMinutes)}", color = IronColors.SilverText, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (durationMinutes > 15) durationMinutes -= 15 }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("-15m", fontSize = 12.sp, color = IronColors.AmberPrimary)
                        }
                        OutlinedButton(onClick = { if (durationMinutes < 480) durationMinutes += 15 }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("+15m", fontSize = 12.sp, color = IronColors.AmberPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Repeat Days", color = IronColors.MutedText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayLabels.forEachIndexed { idx, day ->
                        val active = (daysMask and (1 shl idx)) != 0
                        FilterChip(
                            selected = active,
                            onClick = { daysMask = daysMask xor (1 shl idx) },
                            label = { Text(day, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IronColors.AmberPrimary,
                                selectedLabelColor = IronColors.OledBlack
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = IronColors.MutedText)
                    }
                    Button(
                        onClick = {
                            onSave(
                                LockScheduleEntity(
                                    label = label.ifBlank { "Scheduled Lock" },
                                    startHour = startHour,
                                    startMinute = startMinute,
                                    durationMinutes = durationMinutes,
                                    daysOfWeekMask = daysMask,
                                    isEnabled = true
                                )
                            )
                        },
                        enabled = daysMask != 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        )
                    ) {
                        Text("Save Schedule", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
