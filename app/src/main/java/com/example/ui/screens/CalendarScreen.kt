package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.date.CalendarSystem
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.PersianDigits
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.db.GoalEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import com.example.ui.CalendarOccurrenceItem
import com.example.ui.CalendarViewMode
import com.example.ui.RoozchinUiState
import com.example.ui.components.TaskCard
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.LocalRoozchinSpacing

@Composable
fun CalendarScreen(
    state: RoozchinUiState,
    occurrencesInRange: (Long, Long) -> List<CalendarOccurrenceItem>,
    onSelectDay: (CivilDate) -> Unit,
    onChangeMode: (CalendarViewMode) -> Unit,
    onAddTaskForDay: (CivilDate) -> Unit,
    onToggleOccurrence: (CalendarOccurrenceItem) -> Unit,
    onEditOccurrence: (CalendarOccurrenceItem) -> Unit,
    onRescheduleTask: (TaskEntity) -> Unit,
    onArchiveTask: (TaskEntity) -> Unit,
    onTrashTask: (TaskEntity) -> Unit,
    onStartFocusOnTask: (TaskEntity) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val spacing = LocalRoozchinSpacing.current
    val calendarSystem = if (lang == AppLanguage.FA) CalendarSystem.JALALI else CalendarSystem.GREGORIAN

    val selectedDay = state.selectedCalendarDay
    val today = remember { CivilDate.today() }
    val weekStartDay = state.preferences.weekStartDay

    val selectedYmd = remember(selectedDay, calendarSystem) {
        if (calendarSystem == CalendarSystem.JALALI) {
            val j = selectedDay.toJalali()
            Triple(j.year, j.month, j.day)
        } else {
            val g = selectedDay.toGregorian()
            Triple(g.year, g.month, g.day)
        }
    }
    var displayYear by remember(selectedYmd) { mutableIntStateOf(selectedYmd.first) }
    var displayMonth by remember(selectedYmd) { mutableIntStateOf(selectedYmd.second) }

    val monthLength = if (calendarSystem == CalendarSystem.JALALI) {
        JalaliCalendar.jalaliMonthLength(displayYear, displayMonth)
    } else {
        JalaliCalendar.gregorianMonthLength(displayYear, displayMonth)
    }
    val monthStart = if (calendarSystem == CalendarSystem.JALALI) {
        CivilDate.fromJalali(displayYear, displayMonth, 1)
    } else {
        CivilDate.fromGregorian(displayYear, displayMonth, 1)
    }
    val monthEnd = monthStart.plusDays((monthLength - 1).toLong())

    val weekStartDate = remember(selectedDay, weekStartDay) {
        JalaliCalendar.weekStartForDate(selectedDay, weekStartDay)
    }
    val weekEndDate = remember(weekStartDate) { weekStartDate.plusDays(6) }

    val queryStart = minOf(monthStart.epochDay, weekStartDate.epochDay)
    val queryEnd = maxOf(monthEnd.epochDay, weekEndDate.epochDay)
    val rangeOccurrences = remember(state.tasks, state.occurrenceCompletions, state.recurrenceExceptions, queryStart, queryEnd) {
        occurrencesInRange(queryStart, queryEnd)
    }
    val occByDay = remember(rangeOccurrences) { rangeOccurrences.groupBy { it.epochDay } }

    val goalsById = remember(state.goals) { state.goals.associateBy { it.id } }
    val checklistByTask = remember(state.checklistItems) { state.checklistItems.groupBy { it.taskId } }
    val attachmentsByTask = remember(state.attachments) { state.attachments.groupBy { it.taskId } }

    val thisWeekStart = remember(today, weekStartDay) { JalaliCalendar.weekStartForDate(today, weekStartDay) }
    val thisWeekOccs = remember(state.tasks, state.occurrenceCompletions, state.recurrenceExceptions, thisWeekStart) {
        occurrencesInRange(thisWeekStart.epochDay, thisWeekStart.epochDay + 6L)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
        // Schedule Title + Today jump pill (Image 1 Screen 3)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.navCalendar,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = {
                        onSelectDay(today)
                        if (calendarSystem == CalendarSystem.JALALI) {
                            val t = today.toJalali()
                            displayYear = t.year
                            displayMonth = t.month
                        } else {
                            val g = today.toGregorian()
                            displayYear = g.year
                            displayMonth = g.month
                        }
                    },
                    modifier = Modifier.testTag("calendar_jump_today"),
                ) {
                    Icon(Icons.Default.Today, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.today)
                }
            }
        }

        // View mode switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(
                    CalendarViewMode.MONTH to strings.calendarMonth,
                    CalendarViewMode.WEEK to strings.calendarWeek,
                    CalendarViewMode.DAY to strings.calendarDay,
                ).forEachIndexed { idx, (mode, label) ->
                    SegmentedButton(
                        selected = state.calendarViewMode == mode,
                        onClick = { onChangeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier.testTag("calendar_mode_${mode.name.lowercase()}"),
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        // This Week overview strip
        item {
            val doneThisWeek = thisWeekOccs.count { it.isCompletedOnThisDay }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.thisWeekTitle}: ${thisWeekStart.format(lang, false)} – ${thisWeekStart.plusDays(6).format(lang, false)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${PersianDigits.formatNumber(doneThisWeek, lang)}/${PersianDigits.formatNumber(thisWeekOccs.size, lang)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        when (state.calendarViewMode) {
            CalendarViewMode.MONTH -> {
                item {
                    val orderedWeekdays = remember(weekStartDay) { JalaliCalendar.orderedWeekdays(weekStartDay) }
                    val leadingEmpty = orderedWeekdays.indexOf(monthStart.isoDayOfWeek()).coerceAtLeast(0)
                    val totalSlots = leadingEmpty + monthLength
                    val rows = (totalSlots + 6) / 7

                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        if (displayMonth == 1) {
                                            displayMonth = 12
                                            displayYear -= 1
                                        } else displayMonth -= 1
                                    },
                                    modifier = Modifier.testTag("calendar_prev_month"),
                                ) {
                                    Icon(
                                        if (lang == AppLanguage.FA) Icons.AutoMirrored.Filled.KeyboardArrowRight
                                        else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous month",
                                    )
                                }

                                val monthLabel = if (calendarSystem == CalendarSystem.JALALI) {
                                    "${JalaliCalendar.persianMonthName(displayMonth)} ${PersianDigits.toPersian(displayYear)}"
                                } else {
                                    "${JalaliCalendar.englishMonthName(displayMonth)} $displayYear"
                                }
                                Text(
                                    text = monthLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )

                                IconButton(
                                    onClick = {
                                        if (displayMonth == 12) {
                                            displayMonth = 1
                                            displayYear += 1
                                        } else displayMonth += 1
                                    },
                                    modifier = Modifier.testTag("calendar_next_month"),
                                ) {
                                    Icon(
                                        if (lang == AppLanguage.FA) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                                        else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next month",
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                orderedWeekdays.forEach { isoDay ->
                                    val label = if (lang == AppLanguage.FA) {
                                        JalaliCalendar.persianWeekdayShort(isoDay)
                                    } else {
                                        JalaliCalendar.englishWeekdayShort(isoDay)
                                    }
                                    Text(
                                        text = label,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            for (r in 0 until rows) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val slot = r * 7 + c
                                        val dayNum = slot - leadingEmpty + 1
                                        if (dayNum !in 1..monthLength) {
                                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val cellDate = if (calendarSystem == CalendarSystem.JALALI) {
                                                CivilDate.fromJalali(displayYear, displayMonth, dayNum)
                                            } else {
                                                CivilDate.fromGregorian(displayYear, displayMonth, dayNum)
                                            }
                                            val isSelected = cellDate == selectedDay
                                            val isToday = cellDate == today
                                            val dayItems = occByDay[cellDate.epochDay].orEmpty()
                                            val hasPending = dayItems.any { !it.isCompletedOnThisDay }
                                            val hasDone = dayItems.any { it.isCompletedOnThisDay }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(2.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primary
                                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                                        }
                                                    )
                                                    .clickable { onSelectDay(cellDate) }
                                                    .testTag("calendar_day_${cellDate.epochDay}"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = PersianDigits.formatNumber(dayNum, lang),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                        color = when {
                                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                                            isToday -> MaterialTheme.colorScheme.primary
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        },
                                                    )
                                                    if (dayItems.isNotEmpty()) {
                                                        Spacer(Modifier.height(2.dp))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            if (hasPending) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                            else CoralAccent
                                                                        )
                                                                )
                                                            }
                                                            if (hasDone) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                                                            else MaterialTheme.colorScheme.secondary
                                                                        )
                                                                )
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

            // Image 1 Screen 3 Tall Mint Capsule Week Strip
            CalendarViewMode.WEEK -> {
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            (0..6).forEach { offset ->
                                val d = weekStartDate.plusDays(offset.toLong())
                                val isSelected = d == selectedDay
                                val weekdayLabel = if (lang == AppLanguage.FA) {
                                    JalaliCalendar.persianWeekdayShort(d.isoDayOfWeek())
                                } else {
                                    JalaliCalendar.englishWeekdayShort(d.isoDayOfWeek())
                                }
                                val dayNum = if (calendarSystem == CalendarSystem.JALALI) d.toJalali().day else d.toGregorian().day
                                val count = occByDay[d.epochDay]?.size ?: 0
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else Color.Transparent
                                        )
                                        .clickable { onSelectDay(d) }
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = PersianDigits.formatNumber(dayNum, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = weekdayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    count == 0 -> Color.Transparent
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    else -> MaterialTheme.colorScheme.primary
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.DAY -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onSelectDay(selectedDay.minusDays(1)) }) {
                            Icon(
                                if (lang == AppLanguage.FA) Icons.AutoMirrored.Filled.KeyboardArrowRight
                                else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                            )
                        }
                        Text(
                            text = selectedDay.format(lang, includeYear = true),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { onSelectDay(selectedDay.plusDays(1)) }) {
                            Icon(
                                if (lang == AppLanguage.FA) Icons.AutoMirrored.Filled.KeyboardArrowLeft
                                else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day",
                            )
                        }
                    }
                }
            }
        }

        // Selected Day Agenda Header + "+ Add task for this day"
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = selectedDay.format(lang, includeYear = true),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val weekdayFull = if (lang == AppLanguage.FA) {
                        JalaliCalendar.persianWeekdayFull(selectedDay.isoDayOfWeek())
                    } else {
                        JalaliCalendar.englishWeekdayFull(selectedDay.isoDayOfWeek())
                    }
                    Text(
                        text = weekdayFull,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = { onAddTaskForDay(selectedDay) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("calendar_add_for_day"),
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addForSelectedDay)
                }
            }
        }

        val selectedItems = occByDay[selectedDay.epochDay].orEmpty()
        val allDayItems = selectedItems.filter { it.task.dueTimeMinutes == null }
        val timedItems = selectedItems.filter { it.task.dueTimeMinutes != null }

        if (selectedItems.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                ) {
                    Text(
                        text = strings.noTasksForDay,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                    )
                }
            }
        } else {
            if (allDayItems.isNotEmpty()) {
                item {
                    Text(
                        text = strings.allDay,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                items(allDayItems, key = { "cal_allday_${it.task.id}_${it.epochDay}" }) { item ->
                    val checks = checklistByTask[item.task.id].orEmpty()
                    TaskCard(
                        task = item.task,
                        isCompleted = item.isCompletedOnThisDay,
                        displayEpochDay = item.epochDay,
                        goal = item.task.goalId?.let { goalsById[it] },
                        checklistDoneCount = checks.count { it.isDone },
                        checklistTotalCount = checks.size,
                        attachmentCount = attachmentsByTask[item.task.id]?.size ?: 0,
                        use24HourTime = state.preferences.use24HourTime,
                        onToggleComplete = { onToggleOccurrence(item) },
                        onClick = { onEditOccurrence(item) },
                        onReschedule = { onRescheduleTask(item.task) },
                        onArchive = { onArchiveTask(item.task) },
                        onDelete = { onTrashTask(item.task) },
                        onStartFocus = { onStartFocusOnTask(item.task) },
                    )
                }
            }

            if (timedItems.isNotEmpty()) {
                item {
                    Text(
                        text = strings.pickTime,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                items(timedItems, key = { "cal_timed_${it.task.id}_${it.epochDay}" }) { item ->
                    val isUrgentOrOverdue = !item.isCompletedOnThisDay &&
                        (item.task.priority == TaskPriority.URGENT || item.epochDay < today.epochDay)
                    TimelineTaskRow(
                        item = item,
                        goal = item.task.goalId?.let { goalsById[it] },
                        use24HourTime = state.preferences.use24HourTime,
                        highlightCoral = isUrgentOrOverdue,
                        onToggleComplete = { onToggleOccurrence(item) },
                        onClick = { onEditOccurrence(item) },
                        onStartFocus = { onStartFocusOnTask(item.task) },
                    )
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun TimelineTaskRow(
    item: CalendarOccurrenceItem,
    goal: GoalEntity?,
    use24HourTime: Boolean,
    highlightCoral: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onStartFocus: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val startMin = item.task.dueTimeMinutes ?: 0
    val startText = JalaliCalendar.formatTime(startMin, use24HourTime, lang)
    val endText = item.task.estimatedMinutes?.takeIf { it > 0 }?.let { dur ->
        val endMin = (startMin + dur).coerceAtMost(23 * 60 + 59)
        " – ${JalaliCalendar.formatTime(endMin, use24HourTime, lang)}"
    } ?: ""

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Image 1 Mint divider indicator above highlighted urgent timeline slot
        if (highlightCoral) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(70.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.primary,
                    thickness = 1.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = startText,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlightCoral) CoralAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (highlightCoral) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .width(70.dp)
                    .padding(top = 14.dp),
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (highlightCoral) CoralAccent else MaterialTheme.colorScheme.surface,
                contentColor = if (highlightCoral) Color.White else MaterialTheme.colorScheme.onSurface,
                tonalElevation = if (highlightCoral) 3.dp else 1.dp,
                shadowElevation = if (highlightCoral) 2.dp else 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .testTag("timeline_task_${item.task.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleComplete) {
                        Icon(
                            imageVector = if (item.isCompletedOnThisDay) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (item.isCompletedOnThisDay) strings.statusCompleted else strings.statusActive,
                            tint = when {
                                highlightCoral -> Color.White
                                item.isCompletedOnThisDay -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = item.task.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (item.isCompletedOnThisDay) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (highlightCoral) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$startText$endText" + (goal?.let { " • ${it.title}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (highlightCoral) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (!item.isCompletedOnThisDay &&
                        (item.task.status == TaskStatus.ACTIVE || item.task.status == TaskStatus.IN_PROGRESS)
                    ) {
                        IconButton(onClick = onStartFocus) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = strings.focusActionLabel,
                                tint = if (highlightCoral) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
