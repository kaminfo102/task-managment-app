package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.PersianDigits
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.db.GoalEntity
import com.example.data.db.GoalProgressMode
import com.example.data.db.MilestoneEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskStatus
import com.example.data.repository.GoalProgressResult
import com.example.ui.RoozchinUiState
import com.example.ui.components.AccordionFormCard
import com.example.ui.components.EditorFormCard
import com.example.ui.components.RoozchinDatePickerDialog
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.LocalRoozchinSpacing
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    state: RoozchinUiState,
    createGoalSignal: Int = 0,
    computeProgress: (GoalEntity) -> GoalProgressResult,
    onSaveGoal: (GoalEntity, List<MilestoneEntity>) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onAddMilestone: (String, String, Int, GoalEntity?) -> Unit,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onCreateFromTemplate: (String) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val spacing = LocalRoozchinSpacing.current
    val summary = state.reportSummary

    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    LaunchedEffect(createGoalSignal) {
        if (createGoalSignal > 0) {
            editingGoal = GoalEntity(
                id = UUID.randomUUID().toString(),
                title = "",
            )
            isCreatingNew = true
        }
    }

    val milestonesByGoal = remember(state.milestones) {
        state.milestones.groupBy { it.goalId }.mapValues { (_, list) -> list.sortedBy { it.sortOrder } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("goals_screen"),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
        // Image 2 Screen 4 Analytics Card (Arc Gauge + Side Metrics + Streak/Focus/Best Day + 7-Day Activity Bars)
        item {
            ElevatedCard(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.BarChart, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            strings.localReportsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    // Top row: 180-deg Arc Progress Gauge + Side Metric Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val gaugeColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val pct = summary.weeklyCompletionRatePercent
                        val sweep = 180f * ((pct ?: 0) / 100f).coerceIn(0f, 1f)

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(width = 124.dp, height = 74.dp),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .padding(top = 6.dp)
                                    ) {
                                        val stroke = 12.dp.toPx()
                                        drawArc(
                                            color = trackColor,
                                            startAngle = 180f,
                                            sweepAngle = 180f,
                                            useCenter = false,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                                        )
                                        if (sweep > 0f) {
                                            drawArc(
                                                color = gaugeColor,
                                                startAngle = 180f,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                                            )
                                        }
                                    }
                                    Text(
                                        text = pct?.let { "${PersianDigits.formatNumber(it, lang)}%" } ?: "—",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    )
                                }
                                Text(
                                    text = strings.analyticsWeeklyRateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ReportMetricTile(
                                label = strings.reportCompletedLast7Days,
                                value = PersianDigits.formatNumber(summary.completedLast7Days, lang),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ReportMetricTile(
                                label = strings.reportCompletedThisMonth,
                                value = PersianDigits.formatNumber(summary.completedThisMonth, lang),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // 3-Column Insight Strip (Streak, Focus Time, Best Weekday)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val bestDayText = summary.bestWeekdayIso?.let { iso ->
                            if (lang == AppLanguage.FA) JalaliCalendar.persianWeekdayFull(iso)
                            else JalaliCalendar.englishWeekdayShort(iso)
                        } ?: "—"

                        AnalyticsInsightTile(
                            icon = Icons.Default.LocalFireDepartment,
                            iconTint = CoralAccent,
                            value = "${PersianDigits.formatNumber(summary.currentStreakDays, lang)} ${strings.analyticsDaysSuffix}",
                            label = strings.analyticsStreakLabel,
                            modifier = Modifier.weight(1f),
                        )
                        AnalyticsInsightTile(
                            icon = Icons.Default.HourglassBottom,
                            iconTint = MaterialTheme.colorScheme.primary,
                            value = "${PersianDigits.formatNumber(state.preferences.focusMinutesTotal, lang)} ${strings.durationMinutesSuffix}",
                            label = strings.analyticsFocusTotalLabel,
                            modifier = Modifier.weight(1f),
                        )
                        AnalyticsInsightTile(
                            icon = Icons.Default.CalendarMonth,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            value = bestDayText,
                            label = strings.analyticsBestDayLabel,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Last 7 Days Bar Chart (Image 2 Screen 4)
                    if (summary.last7DaysSeries.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.analyticsDailyActivityTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val maxCount = (summary.last7DaysSeries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                summary.last7DaysSeries.forEach { (epochDay, count) ->
                                    val dayDate = CivilDate(epochDay)
                                    val weekdayLabel = if (lang == AppLanguage.FA) {
                                        JalaliCalendar.persianWeekdayShort(dayDate.isoDayOfWeek())
                                    } else {
                                        JalaliCalendar.englishWeekdayShort(dayDate.isoDayOfWeek()).take(2)
                                    }
                                    val barFraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                    ) {
                                        if (count > 0) {
                                            Text(
                                                text = PersianDigits.formatNumber(count, lang),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height((50f * if (count > 0) barFraction else 0.12f).dp)
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                                .background(
                                                    if (count > 0) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = weekdayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.reportCriteriaNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Templates & Weekly Review Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(strings.templatesAndReviewTitle, style = MaterialTheme.typography.titleSmall)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(onClick = { onCreateFromTemplate("WEEKLY_REVIEW") }) {
                        Text(strings.weeklyReviewTemplate)
                    }
                    OutlinedButton(onClick = { onCreateFromTemplate("FITNESS") }) {
                        Text(strings.goalTemplateFitness)
                    }
                    OutlinedButton(onClick = { onCreateFromTemplate("LEARNING") }) {
                        Text(strings.goalTemplateLearning)
                    }
                }
            }
        }

        // Goals Header + Add Goal button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.goalsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                FilledTonalButton(
                    onClick = {
                        editingGoal = GoalEntity(
                            id = UUID.randomUUID().toString(),
                            title = "",
                        )
                        isCreatingNew = true
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("add_goal_button"),
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addGoal)
                }
            }
        }

        if (state.goals.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(strings.emptyGoalsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            strings.emptyGoalsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(state.goals, key = { it.id }) { goal ->
                val progress = computeProgress(goal)
                val goalMilestones = milestonesByGoal[goal.id].orEmpty()
                val modeLabel = when (goal.progressMode) {
                    GoalProgressMode.MANUAL -> strings.progressModeManual
                    GoalProgressMode.MILESTONES -> strings.progressModeMilestones
                    GoalProgressMode.LINKED_TASKS -> strings.progressModeLinkedTasks
                }

                // Image 2 Screen 6 Goal Card with inline interactive milestone preview + trailing progress ring
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingGoal = goal
                            isCreatingNew = false
                        }
                        .testTag("goal_card_${goal.id}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (goal.category.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = goal.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = modeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                            if (goal.description.isNotBlank()) {
                                Text(
                                    goal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (goalMilestones.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    goalMilestones.take(4).forEach { ms ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onToggleMilestone(ms) }
                                                .padding(vertical = 2.dp),
                                        ) {
                                            Checkbox(
                                                checked = ms.isCompleted,
                                                onCheckedChange = { onToggleMilestone(ms) },
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = ms.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (ms.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    if (goalMilestones.size > 4) {
                                        Text(
                                            text = "+${PersianDigits.formatNumber(goalMilestones.size - 4, lang)} ${strings.milestonesLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            if (!progress.hasMembers) {
                                Text(
                                    text = strings.goalNoMembersYet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralAccent,
                                )
                            } else {
                                val parts = buildList {
                                    if (goal.progressMode != GoalProgressMode.MANUAL) {
                                        add("${PersianDigits.formatNumber(progress.completedCount, lang)} / ${PersianDigits.formatNumber(progress.totalCount, lang)}")
                                    }
                                    goal.targetEpochDay?.let { add(CivilDate(it).format(lang, includeYear = false)) }
                                }
                                if (parts.isNotEmpty()) {
                                    Text(
                                        text = parts.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // Trailing Circular Percentage Ring (Image 2 Screen 6)
                        Box(
                            modifier = Modifier.size(62.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                progress = { progress.fraction ?: 0f },
                                modifier = Modifier.size(60.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer,
                                strokeWidth = 6.dp,
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = progress.fraction?.let {
                                    "${PersianDigits.formatNumber((it * 100).toInt(), lang)}%"
                                } ?: "—",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    editingGoal?.let { targetGoal ->
        GoalDetailEditorSheet(
            goal = targetGoal,
            isNew = isCreatingNew,
            milestones = milestonesByGoal[targetGoal.id].orEmpty(),
            linkedTasks = state.tasks.filter { it.goalId == targetGoal.id && it.status != TaskStatus.TRASHED },
            weekStartDay = state.preferences.weekStartDay,
            onDismiss = { editingGoal = null },
            onSave = { saved, drafts ->
                onSaveGoal(saved, drafts)
                editingGoal = null
            },
            onDelete = {
                onDeleteGoal(targetGoal.id)
                editingGoal = null
            },
            onAddMilestone = { title, order, fallback ->
                onAddMilestone(targetGoal.id, title, order, fallback)
            },
            onToggleMilestone = onToggleMilestone,
            onDeleteMilestone = onDeleteMilestone,
        )
    }
}

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AnalyticsInsightTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GoalDetailEditorSheet(
    goal: GoalEntity,
    isNew: Boolean,
    milestones: List<MilestoneEntity>,
    linkedTasks: List<TaskEntity>,
    weekStartDay: com.example.core.date.WeekStartDay,
    onDismiss: () -> Unit,
    onSave: (GoalEntity, List<MilestoneEntity>) -> Unit,
    onDelete: () -> Unit,
    onAddMilestone: (String, Int, GoalEntity?) -> Unit,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (String) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    var title by remember(goal) { mutableStateOf(goal.title) }
    var description by remember(goal) { mutableStateOf(goal.description) }
    var category by remember(goal) { mutableStateOf(goal.category) }
    var targetEpochDay by remember(goal) { mutableStateOf(goal.targetEpochDay) }
    var progressMode by remember(goal) { mutableStateOf(goal.progressMode) }
    var manualProgress by remember(goal) { mutableFloatStateOf(goal.manualProgress) }
    var newMilestoneTitle by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    // Draft milestones when creating a new goal before its initial Save!
    val draftMilestones = remember(goal.id) { mutableStateListOf<MilestoneEntity>() }

    fun currentGoalSnapshot(): GoalEntity = goal.copy(
        title = title.trim(),
        description = description.trim(),
        category = category.trim(),
        targetEpochDay = targetEpochDay,
        progressMode = progressMode,
        manualProgress = manualProgress,
    )

    fun performSave() {
        if (title.isBlank()) return
        val unclickedDraft = newMilestoneTitle.trim()
        if (unclickedDraft.isNotEmpty()) {
            if (isNew) {
                draftMilestones.add(
                    MilestoneEntity(
                        id = UUID.randomUUID().toString(),
                        goalId = goal.id,
                        title = unclickedDraft,
                        sortOrder = draftMilestones.size,
                    )
                )
            } else {
                onAddMilestone(unclickedDraft, milestones.size, currentGoalSnapshot())
            }
            newMilestoneTitle = ""
        }
        onSave(currentGoalSnapshot(), if (isNew) draftMilestones.toList() else emptyList())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("goal_editor_fullscreen"),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = strings.close)
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Flag, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isNew) strings.addGoal else strings.edit,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                    actions = {
                        if (!isNew) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(
                            onClick = { performSave() },
                            enabled = title.isNotBlank(),
                        ) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.save, fontWeight = FontWeight.Bold)
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EditorFormCard(icon = Icons.Default.Flag, title = strings.goalTitleLabel) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.goalTitleLabel) },
                        leadingIcon = { Icon(Icons.Default.Flag, null, tint = MaterialTheme.colorScheme.primary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.goalDescLabel) },
                        leadingIcon = { Icon(Icons.Default.Description, null) },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text(strings.goalCategoryLabel) },
                            leadingIcon = { Icon(Icons.Default.Category, null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = targetEpochDay != null,
                            onClick = { showDatePicker = true },
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(targetEpochDay?.let { CivilDate(it).format(lang, false) } ?: strings.pickDate)
                            },
                        )
                    }
                }

                val progressSummary = when (progressMode) {
                    GoalProgressMode.MILESTONES -> strings.progressModeMilestones
                    GoalProgressMode.LINKED_TASKS -> strings.progressModeLinkedTasks
                    GoalProgressMode.MANUAL -> "${strings.progressModeManual} (${PersianDigits.formatNumber((manualProgress * 100).toInt(), lang)}%)"
                }
                AccordionFormCard(
                    icon = Icons.Default.TrackChanges,
                    title = strings.goalProgressModeLabel,
                    summary = progressSummary,
                    testTag = "goal_accordion_progress",
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            GoalProgressMode.MILESTONES to strings.progressModeMilestones,
                            GoalProgressMode.LINKED_TASKS to strings.progressModeLinkedTasks,
                            GoalProgressMode.MANUAL to strings.progressModeManual,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = progressMode == mode,
                                onClick = { progressMode = mode },
                                label = { Text(label) },
                            )
                        }
                    }

                    if (progressMode == GoalProgressMode.MANUAL) {
                        Text(
                            "${PersianDigits.formatNumber((manualProgress * 100).toInt(), lang)}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Slider(
                            value = manualProgress,
                            onValueChange = { manualProgress = it },
                        )
                    }

                    if (progressMode == GoalProgressMode.LINKED_TASKS) {
                        Text(
                            strings.goalRecurringNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val displayedMilestones = if (isNew) draftMilestones else milestones
                AccordionFormCard(
                    icon = Icons.Default.Checklist,
                    title = strings.milestonesLabel,
                    summary = if (displayedMilestones.isNotEmpty()) PersianDigits.formatNumber(displayedMilestones.size, lang) else null,
                    testTag = "goal_accordion_milestones",
                ) {
                    displayedMilestones.forEach { ms ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = ms.isCompleted,
                                onCheckedChange = {
                                    if (isNew) {
                                        val idx = draftMilestones.indexOfFirst { it.id == ms.id }
                                        if (idx >= 0) {
                                            draftMilestones[idx] = ms.copy(isCompleted = !ms.isCompleted)
                                        }
                                    } else {
                                        onToggleMilestone(ms)
                                    }
                                },
                            )
                            Text(ms.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = {
                                if (isNew) {
                                    draftMilestones.removeAll { it.id == ms.id }
                                } else {
                                    onDeleteMilestone(ms.id)
                                }
                            }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = strings.delete)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newMilestoneTitle,
                            onValueChange = { newMilestoneTitle = it },
                            placeholder = { Text(strings.addMilestone) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("goal_new_milestone_input"),
                        )
                        IconButton(
                            onClick = {
                                val trimmed = newMilestoneTitle.trim()
                                if (trimmed.isNotEmpty()) {
                                    if (isNew) {
                                        draftMilestones.add(
                                            MilestoneEntity(
                                                id = UUID.randomUUID().toString(),
                                                goalId = goal.id,
                                                title = trimmed,
                                                sortOrder = draftMilestones.size,
                                            )
                                        )
                                    } else {
                                        onAddMilestone(trimmed, milestones.size, currentGoalSnapshot())
                                    }
                                    newMilestoneTitle = ""
                                }
                            },
                            modifier = Modifier.testTag("goal_add_milestone_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = strings.addMilestone)
                        }
                    }
                }

                if (!isNew && linkedTasks.isNotEmpty()) {
                    AccordionFormCard(
                        icon = Icons.Default.Category,
                        title = strings.linkedTasksLabel,
                        summary = PersianDigits.formatNumber(linkedTasks.size, lang),
                        testTag = "goal_accordion_linked_tasks",
                    ) {
                        linkedTasks.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(t.title, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    when (t.status) {
                                        TaskStatus.COMPLETED -> strings.statusCompleted
                                        TaskStatus.IN_PROGRESS -> strings.statusInProgress
                                        else -> strings.statusActive
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (t.status == TaskStatus.COMPLETED) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { performSave() },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_goal_button"),
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.save)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        RoozchinDatePickerDialog(
            initialDate = targetEpochDay?.let { CivilDate(it) } ?: CivilDate.today().plusDays(14),
            weekStartDay = weekStartDay,
            onDismiss = { showDatePicker = false },
            onConfirmDate = { picked ->
                targetEpochDay = picked.epochDay
                showDatePicker = false
            },
        )
    }
}
