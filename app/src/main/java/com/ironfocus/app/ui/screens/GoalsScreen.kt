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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ironfocus.app.data.local.entity.DailyTaskEntity
import com.ironfocus.app.data.local.entity.MonthlyMilestoneEntity
import com.ironfocus.app.data.local.entity.WeeklySprintEntity
import com.ironfocus.app.data.local.entity.YearlyGoalEntity
import com.ironfocus.app.domain.model.TaskPriority
import com.ironfocus.app.ui.theme.IronColors
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    yearlyGoals: List<YearlyGoalEntity>,
    monthlyMilestones: List<MonthlyMilestoneEntity>,
    weeklySprints: List<WeeklySprintEntity>,
    allDailyTasks: List<DailyTaskEntity>,
    onAddYearlyGoal: (title: String, description: String) -> Unit,
    onDeleteYearlyGoal: (YearlyGoalEntity) -> Unit,
    onAddMonthlyMilestone: (yearlyGoalId: Long, title: String, month: Int) -> Unit,
    onDeleteMonthlyMilestone: (MonthlyMilestoneEntity) -> Unit,
    onAddWeeklySprint: (milestoneId: Long, title: String, weekOfYear: Int) -> Unit,
    onDeleteWeeklySprint: (WeeklySprintEntity) -> Unit,
    onAddDailyTask: (sprintId: Long, title: String) -> Unit,
    onToggleTask: (DailyTaskEntity, Boolean) -> Unit,
    onDeleteTask: (DailyTaskEntity) -> Unit
) {
    val expandedYears = remember { mutableStateMapOf<Long, Boolean>() }
    val expandedMonths = remember { mutableStateMapOf<Long, Boolean>() }
    val expandedSprints = remember { mutableStateMapOf<Long, Boolean>() }

    var showAddYearly by remember { mutableStateOf(false) }
    var targetYearForMilestone by remember { mutableStateOf<YearlyGoalEntity?>(null) }
    var targetMilestoneForSprint by remember { mutableStateOf<MonthlyMilestoneEntity?>(null) }
    var targetSprintForTask by remember { mutableStateOf<WeeklySprintEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IronColors.OledBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Goal Hierarchy",
                        color = IronColors.SilverText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Year → Month → Week → Daily Tasks",
                        color = IronColors.MutedText,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = { showAddYearly = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IronColors.AmberPrimary,
                        contentColor = IronColors.OledBlack
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Yearly Goal", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        items(yearlyGoals, key = { it.id }) { yearly ->
            val isYearExpanded = expandedYears[yearly.id] ?: true
            val milestones = monthlyMilestones.filter { it.yearlyGoalId == yearly.id }

            Card(
                colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
                border = BorderStroke(1.dp, IronColors.Violet.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedYears[yearly.id] = !isYearExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YEARLY GOAL • ${yearly.year}",
                                color = IronColors.Violet,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = yearly.title,
                                color = IronColors.SilverText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${(yearly.progress * 100).roundToInt()}%",
                            color = IronColors.Violet,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        IconButton(onClick = { onDeleteYearlyGoal(yearly) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = IronColors.MutedText, modifier = Modifier.size(16.dp))
                        }
                        Icon(
                            imageVector = if (isYearExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = IronColors.MutedText
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { yearly.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = IronColors.Violet,
                        trackColor = IronColors.SlateSurface
                    )

                    if (isYearExpanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { targetYearForMilestone = yearly },
                            border = BorderStroke(1.dp, IronColors.SkyCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = IronColors.SkyCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Monthly Milestone", color = IronColors.SkyCyan, fontSize = 11.sp)
                        }

                        milestones.forEach { milestone ->
                            val isMonthExpanded = expandedMonths[milestone.id] ?: true
                            val sprints = weeklySprints.filter { it.monthlyMilestoneId == milestone.id }
                            val monthName = Month.of(milestone.month.coerceIn(1, 12))
                                .getDisplayName(TextStyle.SHORT, Locale.getDefault())

                            Spacer(modifier = Modifier.height(10.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = IronColors.SlateSurface),
                                border = BorderStroke(1.dp, IronColors.SkyCyan.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedMonths[milestone.id] = !isMonthExpanded },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "MONTH: $monthName",
                                                color = IronColors.SkyCyan,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = milestone.title,
                                                color = IronColors.SilverText,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "${(milestone.progress * 100).roundToInt()}%",
                                            color = IronColors.SkyCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        IconButton(onClick = { onDeleteMonthlyMilestone(milestone) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = IronColors.MutedText, modifier = Modifier.size(15.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { milestone.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = IronColors.SkyCyan,
                                        trackColor = IronColors.Obsidian
                                    )

                                    if (isMonthExpanded) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(
                                            onClick = { targetMilestoneForSprint = milestone },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = IronColors.Emerald, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Weekly Sprint", color = IronColors.Emerald, fontSize = 11.sp)
                                        }

                                        sprints.forEach { sprint ->
                                            val isSprintExpanded = expandedSprints[sprint.id] ?: true
                                            val tasks = allDailyTasks.filter { it.weeklySprintId == sprint.id }

                                            Spacer(modifier = Modifier.height(6.dp))
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(IronColors.Obsidian)
                                                    .padding(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { expandedSprints[sprint.id] = !isSprintExpanded },
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "WEEK ${sprint.weekOfYear}",
                                                            color = IronColors.Emerald,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = sprint.title,
                                                            color = IronColors.SilverText,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                    Text(
                                                        text = "${(sprint.progress * 100).roundToInt()}%",
                                                        color = IronColors.Emerald,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
                                                    )
                                                    IconButton(onClick = { onDeleteWeeklySprint(sprint) }, modifier = Modifier.size(26.dp)) {
                                                        Icon(Icons.Default.Delete, contentDescription = null, tint = IronColors.MutedText, modifier = Modifier.size(14.dp))
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(5.dp))
                                                LinearProgressIndicator(
                                                    progress = { sprint.progress.coerceIn(0f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                        .clip(RoundedCornerShape(3.dp)),
                                                    color = IronColors.Emerald,
                                                    trackColor = IronColors.SlateSurface
                                                )

                                                if (isSprintExpanded) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    tasks.forEach { task ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable { onToggleTask(task, !task.isCompleted) }
                                                                .padding(vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                                contentDescription = null,
                                                                tint = if (task.isCompleted) IronColors.Emerald else IronColors.AmberPrimary,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = task.title,
                                                                color = if (task.isCompleted) IronColors.MutedText else IronColors.SilverText,
                                                                fontSize = 12.sp,
                                                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            IconButton(onClick = { onDeleteTask(task) }, modifier = Modifier.size(24.dp)) {
                                                                Icon(Icons.Default.Delete, contentDescription = null, tint = IronColors.MutedText, modifier = Modifier.size(13.dp))
                                                            }
                                                        }
                                                    }

                                                    TextButton(
                                                        onClick = { targetSprintForTask = sprint },
                                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(26.dp)
                                                    ) {
                                                        Icon(Icons.Default.Add, contentDescription = null, tint = IronColors.AmberPrimary, modifier = Modifier.size(13.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Add Daily Task", color = IronColors.AmberPrimary, fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddYearly) {
        SimpleGoalDialog(
            title = "New Yearly Goal (${LocalDate.now().year})",
            placeholder = "e.g., Ship 3 Products & Read 24 Books",
            onDismiss = { showAddYearly = false },
            onConfirm = { input ->
                onAddYearlyGoal(input, "")
                showAddYearly = false
            }
        )
    }

    targetYearForMilestone?.let { yearGoal ->
        SimpleGoalDialog(
            title = "New Monthly Milestone",
            placeholder = "e.g., Finish MVP Architecture",
            onDismiss = { targetYearForMilestone = null },
            onConfirm = { input ->
                onAddMonthlyMilestone(yearGoal.id, input, LocalDate.now().monthValue)
                targetYearForMilestone = null
            }
        )
    }

    targetMilestoneForSprint?.let { milestone ->
        val week = LocalDate.now().get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
        SimpleGoalDialog(
            title = "New Weekly Sprint (Week $week)",
            placeholder = "e.g., Complete Core Modules",
            onDismiss = { targetMilestoneForSprint = null },
            onConfirm = { input ->
                onAddWeeklySprint(milestone.id, input, week)
                targetMilestoneForSprint = null
            }
        )
    }

    targetSprintForTask?.let { sprint ->
        SimpleGoalDialog(
            title = "New Daily Task",
            placeholder = "e.g., 60m Deep Work on API",
            onDismiss = { targetSprintForTask = null },
            onConfirm = { input ->
                onAddDailyTask(sprint.id, input)
                targetSprintForTask = null
            }
        )
    }
}

@Composable
private fun SimpleGoalDialog(
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = IronColors.Obsidian),
            border = BorderStroke(1.dp, IronColors.SlateBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, color = IronColors.SilverText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(placeholder, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IronColors.AmberPrimary,
                        unfocusedBorderColor = IronColors.SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = IronColors.MutedText)
                    }
                    Button(
                        onClick = { onConfirm(text) },
                        enabled = text.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IronColors.AmberPrimary,
                            contentColor = IronColors.OledBlack
                        )
                    ) {
                        Text("Create", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
