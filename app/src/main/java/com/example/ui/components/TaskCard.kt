package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.PersianDigits
import com.example.core.date.RecurrenceRule
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.data.db.GoalEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralOnContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    task: TaskEntity,
    isCompleted: Boolean = task.status == TaskStatus.COMPLETED,
    displayEpochDay: Long? = task.dueEpochDay,
    goal: GoalEntity? = null,
    checklistDoneCount: Int = 0,
    checklistTotalCount: Int = 0,
    attachmentCount: Int = 0,
    use24HourTime: Boolean = true,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onReschedule: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onStartFocus: (() -> Unit)? = null,
    onSetInProgress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }

    val todayEpoch = remember { CivilDate.today().epochDay }
    val isInProgress = !isCompleted && task.status == TaskStatus.IN_PROGRESS
    val isOngoing = !isCompleted && (task.status == TaskStatus.ACTIVE || task.status == TaskStatus.IN_PROGRESS)
    val isOverdue = isOngoing && displayEpochDay != null && displayEpochDay < todayEpoch

    val priorityLabel = when (task.priority) {
        TaskPriority.LOW -> strings.priorityLow
        TaskPriority.MEDIUM -> strings.priorityMedium
        TaskPriority.HIGH -> strings.priorityHigh
        TaskPriority.URGENT -> strings.priorityUrgent
    }
    val priorityBg = when (task.priority) {
        TaskPriority.URGENT -> CoralContainer
        TaskPriority.HIGH -> MaterialTheme.colorScheme.tertiaryContainer
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.primaryContainer
        TaskPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
    }
    val priorityFg = when (task.priority) {
        TaskPriority.URGENT -> CoralOnContainer
        TaskPriority.HIGH -> MaterialTheme.colorScheme.onTertiaryContainer
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.onPrimaryContainer
        TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val badgeBorderColor = when {
        isCompleted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
        isOverdue || task.priority == TaskPriority.URGENT -> CoralAccent.copy(alpha = 0.55f)
        isInProgress -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }
    val badgeIconTint = when {
        isCompleted -> MaterialTheme.colorScheme.secondary
        isOverdue || task.priority == TaskPriority.URGENT -> CoralAccent
        isInProgress -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("task_card_${task.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_toggle_${task.id}")
                    .semantics {
                        contentDescription = if (isCompleted) strings.statusCompleted else strings.statusActive
                    },
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )

                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Compact single-flow metadata row (Time + In Progress + Priority + Checklist + Goal + Repeat + Reminder + Files)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (displayEpochDay != null) {
                        val dateText = CivilDate(displayEpochDay).format(lang, includeYear = false)
                        val timeText = task.dueTimeMinutes?.let {
                            " • ${JalaliCalendar.formatTime(it, use24HourTime, lang)}"
                        } ?: ""
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (isOverdue) Icons.Default.WarningAmber else Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isOverdue) CoralAccent else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "$dateText$timeText",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) CoralAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    if (isInProgress) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    Icons.Default.PlayCircleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = strings.statusInProgress,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }

                    if (task.priority != TaskPriority.MEDIUM) {
                        Surface(
                            color = priorityBg,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = priorityFg,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = priorityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = priorityFg,
                                )
                            }
                        }
                    }

                    if (checklistTotalCount > 0) {
                        val pct = (checklistDoneCount * 100) / checklistTotalCount
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    Icons.Default.Checklist,
                                    contentDescription = strings.checklistLabel,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "${PersianDigits.formatNumber(pct, lang)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    if (goal != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (RecurrenceRule.fromJson(task.recurrenceJson) != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventRepeat,
                                contentDescription = strings.recurrenceLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }

                    if (task.reminderMinutesBefore != null) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = strings.reminderLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 1.dp).size(13.dp),
                        )
                    }

                    if (attachmentCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                Icons.Default.AttachFile,
                                contentDescription = strings.attachmentsLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = PersianDigits.formatNumber(attachmentCount, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(4.dp))

            // Trailing framed icon square + overflow menu (48dp touch target)
            Box {
                Surface(
                    onClick = { menuExpanded = true },
                    shape = RoundedCornerShape(12.dp),
                    color = badgeIconTint.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, badgeBorderColor),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                isCompleted -> Icons.Default.TaskAlt
                                isInProgress -> Icons.Default.PlayCircleOutline
                                task.goalId != null -> Icons.Default.EditNote
                                else -> Icons.Default.MoreVert
                            },
                            contentDescription = strings.edit,
                            tint = badgeIconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (onSetInProgress != null && isOngoing) {
                        DropdownMenuItem(
                            text = {
                                Text(if (isInProgress) strings.statusActive else strings.notifMarkInProgress)
                            },
                            leadingIcon = {
                                Icon(
                                    if (isInProgress) Icons.Default.PendingActions else Icons.Default.PlayCircleOutline,
                                    null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSetInProgress()
                            },
                        )
                    }
                    if (onStartFocus != null && isOngoing) {
                        DropdownMenuItem(
                            text = { Text(strings.focusActionLabel) },
                            leadingIcon = { Icon(Icons.Default.HourglassTop, null) },
                            onClick = {
                                menuExpanded = false
                                onStartFocus()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(strings.reschedule) },
                        leadingIcon = { Icon(Icons.Default.Schedule, null) },
                        onClick = {
                            menuExpanded = false
                            onReschedule()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.archive) },
                        leadingIcon = { Icon(Icons.Default.Inventory2, null) },
                        onClick = {
                            menuExpanded = false
                            onArchive()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.delete) },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, null) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
