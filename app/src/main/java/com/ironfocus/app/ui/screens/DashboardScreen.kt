package com.ironfocus.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ironfocus.app.R
import com.ironfocus.app.data.local.entity.DailyTaskEntity
import com.ironfocus.app.data.local.entity.WeeklySprintEntity
import com.ironfocus.app.domain.model.AnalyticsSummary
import com.ironfocus.app.domain.model.DashboardRingProgress
import com.ironfocus.app.domain.model.PermissionChecklistState
import com.ironfocus.app.domain.model.TaskPriority
import com.ironfocus.app.ui.components.AnimatedProgressRing
import com.ironfocus.app.ui.components.YearlyContributionHeatmap
import com.ironfocus.app.ui.theme.IronColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    rings: DashboardRingProgress,
    todayTasks: List<DailyTaskEntity>,
    weeklySprints: List<WeeklySprintEntity>,
    analytics: AnalyticsSummary,
    permissions: PermissionChecklistState,
    defaultLockMinutes: Int,
    onStartPhoneLock: (Long) -> Unit,
    onStartTaskLock: (DailyTaskEntity, Long) -> Unit,
    onAddTask: (title: String, notes: String, priority: TaskPriority, sprintId: Long?) -> Unit,
    onUpdateTask: (DailyTaskEntity) -> Unit,
    onToggleTask: (DailyTaskEntity, Boolean) -> Unit,
    onDeleteTask: (DailyTaskEntity) -> Unit,
    onOpenPermissionsWizard: () -> Unit
) {
    val presets = listOf(
        900L to "15m",
        1800L to "30m",
        3600L to "1h",
        7200L to "2h",
        14400L to "4h"
    )
    var selectedSeconds by remember(defaultLockMinutes) {
        mutableLongStateOf(defaultLockMinutes.coerceAtLeast(1) * 60L)
    }
    var showCustomPicker by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<DailyTaskEntity?>(null) }
    var showPermissionWarning by remember { mutableStateOf(false) }

    fun attemptLock(action: () -> Unit) {
        if (!permissions.overlayGranted || !permissions.accessibilityGranted) {
            showPermissionWarning = true
        } else {
            action()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ironfocus_emblem),
                        contentDescription = "IronFocus",
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "IronFocus",
                            color = IronColors.SilverText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${rings.todayCompletedCount}/${rings.todayTotalCount} tasks today",
                            color = IronColors.MutedText,
                            fontSize = 12.sp
                        )
                    }
                }

                // Streak badge
                Surface(
                    color = IronColors.Obsidian,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, IronColors.AmberPrimary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = IronColors.AmberPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${analytics.currentStreakDays}d streak",
                            color = IronColors.AmberBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Missing Critical Permission Banner
        if (!permissions.allCriticalGranted) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2B1C06)),
                    border = BorderStroke(1.dp, IronColors.AmberPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPermissionsWizard() }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = IronColors.AmberBright
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Setup Incomplete (${permissions.grantedCount}/6)",
                                color = IronColors.AmberBright,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap to enable Overlay, Accessibility & Call protection.",
                                color = IronColors.SilverText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 4 Animated Circular Progress Rings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CASCADING GOAL PROGRESS",
                        color = IronColors.MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedProgressRing(
                            progress = rings.todayProgress,
                            label = "Today",
                            accentColor = IronColors.AmberPrimary
                        )
                        AnimatedProgressRing(
                            progress = rings.weekProgress,
                            label = "This Week",
                            accentColor = IronColors.Emerald
                        )
                        AnimatedProgressRing(
                            progress = rings.monthProgress,
                            label = "This Month",
                            accentColor = IronColors.SkyCyan
                        )
                        AnimatedProgressRing(
                            progress = rings.yearProgress,
                            label = "This Year",
                            accentColor = IronColors.Violet
                        )
                    }
                }
            }
        }

        // One-Tap Strict Phone Lockdown Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.AmberPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Strict Phone Lockdown",
                                color = IronColors.SilverText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Blocks all apps & distractions • Calls stay reachable",
                                color = IronColors.MutedText,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { showCustomPicker = true }) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Custom Duration",
                                tint = IronColors.AmberPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (secs, label) ->
                            val selected = selectedSeconds == secs
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSeconds = secs },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IronColors.AmberPrimary,
                                    selectedLabelColor = IronColors.OledBlack,
                                    containerColor = IronColors.SlateSurface,
                                    labelColor = IronColors.SilverText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = IronColors.SlateBorder
                                )
                            )
                        }
                        val isCustom = presets.none { it.first == selectedSeconds }
                        FilterChip(
                            selected = isCustom,
                            onClick = { showCustomPicker = true },
                            label = {
                                Text(
                                    text = if (isCustom) formatDurationSecondsLabel(selectedSeconds) else "Custom",
                                    fontWeight = if (isCustom) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IronColors.AmberPrimary,
                                selectedLabelColor = IronColors.OledBlack,
                                containerColor = IronColors.SlateSurface,
                                labelColor = IronColors.SilverText
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { attemptLock { onStartPhoneLock(selectedSeconds) } },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Lock Phone for ${formatDurationSecondsLabel(selectedSeconds)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Daily Tasks Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY'S FOCUS TASKS",
                    color = IronColors.MutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                OutlinedButton(
                    onClick = {
                        editingTask = null
                        showTaskDialog = true
                    },
                    border = BorderStroke(1.dp, IronColors.AmberPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = IronColors.AmberPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Task", color = IronColors.AmberPrimary, fontSize = 12.sp)
                }
            }
        }

        if (todayTasks.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                    border = BorderStroke(1.dp, IronColors.SlateBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No daily tasks yet",
                            color = IronColors.SilverText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add a task and tap 'Lock & Focus' to link your session.",
                            color = IronColors.MutedText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(todayTasks, key = { it.id }) { task ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.StartToEnd) {
                            onToggleTask(task, !task.isCompleted)
                            false // keep item visible in completed state
                        } else if (value == SwipeToDismissBoxValue.EndToStart) {
                            onDeleteTask(task)
                            true
                        } else {
                            false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        val color by animateColorAsState(
                            when (dismissState.targetValue) {
                                SwipeToDismissBoxValue.StartToEnd -> IronColors.Emerald.copy(alpha = 0.25f)
                                SwipeToDismissBoxValue.EndToStart -> IronColors.Crimson.copy(alpha = 0.25f)
                                else -> Color.Transparent
                            },
                            label = "swipe_bg"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(color)
                                .padding(horizontal = 20.dp),
                            contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                Alignment.CenterStart
                            } else {
                                Alignment.CenterEnd
                            }
                        ) {
                            if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                Icon(Icons.Default.Check, contentDescription = "Complete", tint = IronColors.Emerald)
                            } else if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = IronColors.Crimson)
                            }
                        }
                    }
                ) {
                    DailyTaskCard(
                        task = task,
                        onToggle = { onToggleTask(task, !task.isCompleted) },
                        onEdit = {
                            editingTask = task
                            showTaskDialog = true
                        },
                        onDelete = { onDeleteTask(task) },
                        onLockAndFocus = {
                            attemptLock { onStartTaskLock(task, selectedSeconds) }
                        }
                    )
                }
            }
        }

        // Yearly Contribution Heatmap
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.SlateBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "YEARLY DISCIPLINE HEATMAP",
                            color = IronColors.MutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Best: ${analytics.longestStreakDays}d",
                            color = IronColors.AmberPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    YearlyContributionHeatmap(days = analytics.heatmapDays)
                }
            }
        }
    }

    if (showCustomPicker) {
        CustomDurationDialog(
            initialSeconds = selectedSeconds,
            onDismiss = { showCustomPicker = false },
            onConfirm = { secs ->
                selectedSeconds = secs
                showCustomPicker = false
            }
        )
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            existingTask = editingTask,
            weeklySprints = weeklySprints,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, priority, sprintId ->
                val current = editingTask
                if (current == null) {
                    onAddTask(title, notes, priority, sprintId)
                } else {
                    onUpdateTask(
                        current.copy(
                            title = title,
                            notes = notes,
                            priority = priority,
                            weeklySprintId = sprintId
                        )
                    )
                }
                showTaskDialog = false
            }
        )
    }

    if (showPermissionWarning) {
        Dialog(onDismissRequest = { showPermissionWarning = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.AmberPrimary),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Permissions Needed",
                        color = IronColors.SilverText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Overlay and Accessibility permissions must be enabled before engaging strict lockdown.",
                        color = IronColors.MutedText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showPermissionWarning = false }) {
                            Text("Cancel", color = IronColors.MutedText)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showPermissionWarning = false
                                onOpenPermissionsWizard()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IronColors.AmberPrimary,
                                contentColor = IronColors.OledBlack
                            )
                        ) {
                            Text("Open Setup Wizard", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTaskCard(
    task: DailyTaskEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLockAndFocus: () -> Unit
) {
    val priorityColor = when (task.priority) {
        TaskPriority.HIGH -> IronColors.Crimson
        TaskPriority.MEDIUM -> IronColors.AmberPrimary
        TaskPriority.LOW -> IronColors.SkyCyan
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
        border = BorderStroke(
            1.dp,
            if (task.isCompleted) IronColors.Emerald.copy(alpha = 0.35f) else IronColors.SlateBorder
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Toggle Complete",
                        tint = if (task.isCompleted) IronColors.Emerald else IronColors.MutedText
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        color = if (task.isCompleted) IronColors.MutedText else IronColors.SilverText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (task.notes.isNotBlank()) {
                        Text(
                            text = task.notes,
                            color = IronColors.MutedText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = IronColors.MutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = IronColors.MutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = priorityColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = task.priority.label.uppercase(),
                            color = priorityColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (task.focusedMinutes > 0) {
                        Text(
                            text = "${task.focusedMinutes}m focused",
                            color = IronColors.AmberBright,
                            fontSize = 11.sp
                        )
                    }
                }

                if (!task.isCompleted) {
                    Button(
                        onClick = onLockAndFocus,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.SlateSurface,
                            contentColor = IronColors.AmberPrimary
                        ),
                        border = BorderStroke(1.dp, IronColors.AmberPrimary.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Lock & Focus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomDurationDialog(
    initialSeconds: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initH = (initialSeconds / 3600L).toInt().coerceIn(0, 23)
    val initM = ((initialSeconds % 3600L) / 60L).toInt().coerceIn(0, 59)
    val initS = (initialSeconds % 60L).toInt().coerceIn(0, 59)

    var hoursText by remember { mutableStateOf(initH.toString()) }
    var minutesText by remember { mutableStateOf(initM.toString()) }
    var secondsText by remember { mutableStateOf(initS.toString()) }

    val hVal = hoursText.toIntOrNull()?.coerceIn(0, 23) ?: 0
    val mVal = minutesText.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val sVal = secondsText.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val totalSeconds = (hVal * 3600L + mVal * 60L + sVal).coerceAtLeast(1L)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(1.dp, IronColors.SlateBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Custom Lock Duration",
                    color = IronColors.SilverText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Enter any hours, minutes, and seconds",
                    color = IronColors.MutedText,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DurationFieldColumn(
                        label = "Hours",
                        textValue = hoursText,
                        onTextChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            hoursText = if (digits.isEmpty()) "" else digits.toInt().coerceAtMost(23).toString()
                        },
                        onDecrement = {
                            val next = if (hVal > 0) hVal - 1 else 23
                            hoursText = next.toString()
                        },
                        onIncrement = {
                            val next = (hVal + 1) % 24
                            hoursText = next.toString()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", color = IronColors.AmberPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    DurationFieldColumn(
                        label = "Min",
                        textValue = minutesText,
                        onTextChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            minutesText = if (digits.isEmpty()) "" else digits.toInt().coerceAtMost(59).toString()
                        },
                        onDecrement = {
                            val next = if (mVal > 0) mVal - 1 else 59
                            minutesText = next.toString()
                        },
                        onIncrement = {
                            val next = (mVal + 1) % 60
                            minutesText = next.toString()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", color = IronColors.AmberPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    DurationFieldColumn(
                        label = "Sec",
                        textValue = secondsText,
                        onTextChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            secondsText = if (digits.isEmpty()) "" else digits.toInt().coerceAtMost(59).toString()
                        },
                        onDecrement = {
                            val next = if (sVal > 0) sVal - 1 else 59
                            secondsText = next.toString()
                        },
                        onIncrement = {
                            val next = (sVal + 1) % 60
                            secondsText = next.toString()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = IronColors.MutedText)
                    }
                    Button(
                        onClick = { onConfirm(totalSeconds) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        )
                    ) {
                        Text("Set ${formatDurationSecondsLabel(totalSeconds)}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationFieldColumn(
    label: String,
    textValue: String,
    onTextChange: (String) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = IronColors.MutedText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
            onClick = onIncrement,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            Text("+", color = IronColors.AmberPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = textValue,
            onValueChange = onTextChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(
                color = IronColors.SilverText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = IronColors.AmberPrimary,
                unfocusedBorderColor = IronColors.SlateBorder,
                focusedContainerColor = IronColors.SlateSurface,
                unfocusedContainerColor = IronColors.SlateSurface
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onDecrement,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            Text("-", color = IronColors.AmberPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    existingTask: DailyTaskEntity?,
    weeklySprints: List<WeeklySprintEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String, priority: TaskPriority, sprintId: Long?) -> Unit
) {
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var notes by remember { mutableStateOf(existingTask?.notes ?: "") }
    var priority by remember { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var selectedSprintId by remember {
        mutableStateOf(existingTask?.weeklySprintId ?: weeklySprints.firstOrNull()?.id)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(1.dp, IronColors.SlateBorder),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (existingTask == null) "New Daily Task" else "Edit Daily Task",
                    color = IronColors.SilverText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IronColors.AmberPrimary,
                        unfocusedBorderColor = IronColors.SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IronColors.AmberPrimary,
                        unfocusedBorderColor = IronColors.SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Priority", color = IronColors.MutedText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IronColors.AmberPrimary,
                                selectedLabelColor = IronColors.OledBlack
                            )
                        )
                    }
                }
                if (weeklySprints.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Link to Weekly Sprint", color = IronColors.MutedText, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weeklySprints.take(4).forEach { sprint ->
                            FilterChip(
                                selected = selectedSprintId == sprint.id,
                                onClick = {
                                    selectedSprintId = if (selectedSprintId == sprint.id) null else sprint.id
                                },
                                label = { Text(sprint.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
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
                        onClick = { onSave(title, notes, priority, selectedSprintId) },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

fun formatDurationLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

fun formatDurationSecondsLabel(totalSeconds: Long): String {
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    val parts = buildList {
        if (h > 0) add("${h}h")
        if (m > 0) add("${m}m")
        if (s > 0 || isEmpty()) add("${s}s")
    }
    return parts.joinToString(" ")
}
