package com.example.ui.components

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.attachments.AttachmentStorageManager
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.PersianDigits
import com.example.core.date.RecurrenceRule
import com.example.core.date.WeekStartDay
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.core.notifications.ReminderNotificationHelper
import com.example.data.db.AttachmentEntity
import com.example.data.db.GoalEntity
import com.example.data.db.TaskChecklistItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskEntity? = null,
    occurrenceEpochDay: Long? = null,
    initialDateEpochDay: Long? = CivilDate.today().epochDay,
    goals: List<GoalEntity>,
    existingChecklist: List<TaskChecklistItemEntity>,
    existingAttachments: List<AttachmentEntity>,
    weekStartDay: WeekStartDay,
    use24HourTime: Boolean,
    reminderPermissionAsked: Boolean,
    reminderSoundTitle: String = "",
    attachmentManager: AttachmentStorageManager,
    onSuppressNextAutoLock: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (TaskEntity, List<TaskChecklistItemEntity>?) -> Unit,
    onSaveRecurringChoice: ((original: TaskEntity, occDay: Long, edited: TaskEntity, thisOnly: Boolean) -> Unit)? = null,
    onToggleChecklist: (TaskChecklistItemEntity) -> Unit,
    onAddChecklist: (String, String, Int) -> Unit,
    onDeleteChecklist: (String) -> Unit,
    onAttachUri: (Uri, String, TaskEntity?, List<TaskChecklistItemEntity>?) -> Unit,
    onDeleteAttachment: (AttachmentEntity) -> Unit,
    onReminderPermissionAsked: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val taskId = remember(existingTask) { existingTask?.id ?: UUID.randomUUID().toString() }
    var title by remember(existingTask) { mutableStateOf(existingTask?.title ?: "") }
    var titleError by remember { mutableStateOf(false) }
    var description by remember(existingTask) { mutableStateOf(existingTask?.description ?: "") }
    var status by remember(existingTask) { mutableStateOf(existingTask?.status ?: TaskStatus.ACTIVE) }
    var dueEpochDay by remember(existingTask, initialDateEpochDay) {
        mutableStateOf(if (existingTask != null) existingTask.dueEpochDay else initialDateEpochDay)
    }
    var dueTimeMinutes by remember(existingTask) { mutableStateOf(existingTask?.dueTimeMinutes) }
    var priority by remember(existingTask) { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var estimatedMinutesText by remember(existingTask) {
        mutableStateOf(existingTask?.estimatedMinutes?.toString() ?: "")
    }
    var project by remember(existingTask) { mutableStateOf(existingTask?.project ?: "") }
    var tagsCsv by remember(existingTask) { mutableStateOf(existingTask?.tagsCsv ?: "") }
    var goalId by remember(existingTask) { mutableStateOf(existingTask?.goalId) }
    var recurrenceRule by remember(existingTask) { mutableStateOf(RecurrenceRule.fromJson(existingTask?.recurrenceJson)) }
    var reminderMinutesBefore by remember(existingTask) { mutableStateOf(existingTask?.reminderMinutesBefore) }

    var autoPersistedDraft by remember(existingTask) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRecurringChoiceDialog by remember { mutableStateOf(false) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val draftChecklist = remember(existingTask) { mutableStateListOf<TaskChecklistItemEntity>() }
    var newChecklistText by remember { mutableStateOf("") }

    fun buildTaskEntity(): TaskEntity {
        val estMins = PersianDigits.toLatin(estimatedMinutesText).toIntOrNull()?.takeIf { it > 0 }
        val now = System.currentTimeMillis()
        return (existingTask ?: TaskEntity(id = taskId, title = title.trim())).copy(
            title = title.trim(),
            description = description.trim(),
            status = status,
            completedAtMillis = if (status == TaskStatus.COMPLETED) (existingTask?.completedAtMillis ?: now) else null,
            dueEpochDay = dueEpochDay,
            dueTimeMinutes = dueTimeMinutes,
            estimatedMinutes = estMins,
            priority = priority,
            project = project.trim(),
            tagsCsv = tagsCsv.trim(),
            goalId = goalId,
            recurrenceJson = recurrenceRule?.takeIf { it.isRecurring }?.toJson(),
            reminderMinutesBefore = if (dueEpochDay != null) reminderMinutesBefore else null,
        )
    }

    fun handlePickedUri(uri: Uri) {
        val needParentPersist = existingTask == null && !autoPersistedDraft
        val built = if (needParentPersist) buildTaskEntity() else null
        val drafts = if (needParentPersist) draftChecklist.toList() else null
        if (needParentPersist) autoPersistedDraft = true
        onAttachUri(uri, taskId, built, drafts)
    }

    val legacyDocPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) handlePickedUri(uri)
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handlePickedUri(uri)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onReminderPermissionAsked()
        permissionDeniedNote = !granted
    }

    fun launchDocumentPicker() {
        if (existingTask == null && title.trim().isEmpty()) {
            titleError = true
            onShowMessage(strings.titleRequiredError)
            return
        }
        onSuppressNextAutoLock()
        val opened = runCatching {
            docPickerLauncher.launch(arrayOf("*/*"))
        }.isSuccess
        if (!opened) {
            runCatching {
                legacyDocPickerLauncher.launch("*/*")
            }.onFailure {
                onShowMessage(strings.attachmentCopyFailed)
            }
        }
    }

    fun attemptSave() {
        if (title.trim().isEmpty()) {
            titleError = true
            return
        }
        val built = buildTaskEntity()
        if (existingTask != null && occurrenceEpochDay != null &&
            RecurrenceRule.fromJson(existingTask.recurrenceJson) != null &&
            onSaveRecurringChoice != null
        ) {
            showRecurringChoiceDialog = true
        } else {
            val checklists = if (existingTask == null && !autoPersistedDraft) draftChecklist.toList() else null
            onSave(built, checklists)
            onDismiss()
        }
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
                .testTag("task_editor_fullscreen"),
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
                            Icon(
                                imageVector = if (existingTask == null) Icons.Default.AddTask else Icons.Default.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (existingTask == null) strings.addTask else strings.edit,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        TextButton(onClick = { attemptSave() }) {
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
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Card 1: Core Info (Title + Description + Status)
                EditorFormCard(icon = Icons.Default.Title, title = strings.taskTitleLabel) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError && it.isNotBlank()) titleError = false
                        },
                        label = { Text(strings.taskTitleLabel) },
                        placeholder = { Text(strings.quickAddPlaceholder) },
                        leadingIcon = { Icon(Icons.Default.AddTask, null, tint = MaterialTheme.colorScheme.primary) },
                        isError = titleError,
                        supportingText = if (titleError) ({ Text(strings.titleRequiredError) }) else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_title_input"),
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.taskDescLabel) },
                        leadingIcon = { Icon(Icons.Default.Description, null) },
                        minLines = 1,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Status Pills (Active, In Progress, Completed)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            Triple(TaskStatus.ACTIVE, strings.statusActive, Icons.Default.PendingActions),
                            Triple(TaskStatus.IN_PROGRESS, strings.statusInProgress, Icons.Default.PlayCircleOutline),
                            Triple(TaskStatus.COMPLETED, strings.statusCompleted, Icons.Default.TaskAlt),
                        ).forEach { (st, label, icon) ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                // Accordion 1: Schedule & Priority (collapsed by default)
                val today = remember { CivilDate.today() }
                val tomorrow = remember { today.plusDays(1) }
                val dateSummary = when (dueEpochDay) {
                    today.epochDay -> strings.today
                    tomorrow.epochDay -> strings.tomorrow
                    null -> strings.noDateInbox
                    else -> CivilDate(dueEpochDay!!).format(lang, includeYear = false)
                }
                val prioritySummary = when (priority) {
                    TaskPriority.LOW -> strings.priorityLow
                    TaskPriority.MEDIUM -> strings.priorityMedium
                    TaskPriority.HIGH -> strings.priorityHigh
                    TaskPriority.URGENT -> strings.priorityUrgent
                }
                AccordionFormCard(
                    icon = Icons.Default.CalendarToday,
                    title = "${strings.today} • ${strings.priorityLabel}",
                    summary = "$dateSummary • $prioritySummary",
                    testTag = "task_accordion_schedule",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = dueEpochDay == today.epochDay,
                            onClick = { dueEpochDay = today.epochDay },
                            label = { Text(strings.today) },
                            modifier = Modifier.testTag("quick_date_today"),
                        )
                        FilterChip(
                            selected = dueEpochDay == tomorrow.epochDay,
                            onClick = { dueEpochDay = tomorrow.epochDay },
                            label = { Text(strings.tomorrow) },
                        )
                        FilterChip(
                            selected = dueEpochDay != null && dueEpochDay != today.epochDay && dueEpochDay != tomorrow.epochDay,
                            onClick = { showDatePicker = true },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(15.dp)) },
                            label = {
                                val customLabel = dueEpochDay?.let { CivilDate(it).format(lang, includeYear = false) }
                                    ?: strings.pickDate
                                Text(if (dueEpochDay != null) customLabel else strings.pickDate)
                            },
                            modifier = Modifier.testTag("quick_date_picker_btn"),
                        )
                        FilterChip(
                            selected = dueEpochDay == null,
                            onClick = {
                                dueEpochDay = null
                                dueTimeMinutes = null
                                reminderMinutesBefore = null
                            },
                            leadingIcon = { Icon(Icons.Default.Inbox, null, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.noDateInbox) },
                            modifier = Modifier.testTag("quick_date_inbox"),
                        )
                    }

                    if (dueEpochDay != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = dueTimeMinutes != null,
                                onClick = { showTimePicker = true },
                                leadingIcon = { Icon(Icons.Default.Schedule, null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(
                                        dueTimeMinutes?.let { JalaliCalendar.formatTime(it, use24HourTime, lang) }
                                            ?: strings.pickTime
                                    )
                                },
                            )
                            if (dueTimeMinutes != null) {
                                TextButton(onClick = { dueTimeMinutes = null }) {
                                    Text(strings.clearTime)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Flag, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(strings.priorityLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            TaskPriority.LOW to strings.priorityLow,
                            TaskPriority.MEDIUM to strings.priorityMedium,
                            TaskPriority.HIGH to strings.priorityHigh,
                            TaskPriority.URGENT to strings.priorityUrgent,
                        ).forEach { (p, label) ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                // Accordion 2: Duration, Project, Tags & Linked Goal (collapsed by default)
                val linkedGoalTitle = goals.firstOrNull { it.id == goalId }?.title
                val orgSummary = listOfNotNull(
                    project.trim().takeIf { it.isNotEmpty() },
                    linkedGoalTitle,
                ).joinToString(" • ").ifBlank { null }
                AccordionFormCard(
                    icon = Icons.Default.FolderOpen,
                    title = "${strings.projectLabel} • ${strings.tagsLabel}",
                    summary = orgSummary,
                    testTag = "task_accordion_organization",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = estimatedMinutesText,
                            onValueChange = { estimatedMinutesText = it },
                            label = { Text("${strings.durationLabel} (${strings.durationMinutesSuffix})") },
                            leadingIcon = { Icon(Icons.Default.Timer, null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = project,
                            onValueChange = { project = it },
                            label = { Text(strings.projectLabel) },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedTextField(
                        value = tagsCsv,
                        onValueChange = { tagsCsv = it },
                        label = { Text(strings.tagsLabel) },
                        placeholder = { Text(strings.tagsHint) },
                        leadingIcon = { Icon(Icons.Default.Label, null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (goals.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Flag, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Text(strings.linkedGoalLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = goalId == null,
                                onClick = { goalId = null },
                                label = { Text(strings.noGoal) },
                            )
                            goals.forEach { g ->
                                FilterChip(
                                    selected = goalId == g.id,
                                    onClick = { goalId = g.id },
                                    label = { Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                }

                // Accordion 3: Reminders & Recurrence (collapsed by default)
                if (dueEpochDay != null) {
                    val reminderSummary = when (reminderMinutesBefore) {
                        0 -> strings.reminderAtDueTime
                        15 -> strings.reminder15MinBefore
                        60 -> strings.reminder1HourBefore
                        else -> strings.reminderNone
                    }
                    AccordionFormCard(
                        icon = Icons.Default.NotificationsActive,
                        title = "${strings.reminderLabel} • ${strings.recurrenceLabel}",
                        summary = reminderSummary,
                        testTag = "task_accordion_reminders",
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                null to strings.reminderNone,
                                0 to strings.reminderAtDueTime,
                                15 to strings.reminder15MinBefore,
                                60 to strings.reminder1HourBefore,
                            ).forEach { (mins, label) ->
                                FilterChip(
                                    selected = reminderMinutesBefore == mins,
                                    onClick = {
                                        reminderMinutesBefore = mins
                                        if (mins != null &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !ReminderNotificationHelper.hasNotificationPermission(context)
                                        ) {
                                            if (!reminderPermissionAsked) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                permissionDeniedNote = true
                                            }
                                        }
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }

                        if (reminderMinutesBefore != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${strings.reminderSoundLabel}: ${reminderSoundTitle.ifBlank { strings.reminderSoundDefault }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (permissionDeniedNote) {
                            Text(
                                text = strings.reminderPermissionDeniedNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }

                        RecurrenceEditorSection(
                            rule = recurrenceRule,
                            weekStartDay = weekStartDay,
                            onRuleChanged = { recurrenceRule = it },
                        )
                    }
                }

                // Accordion 4: Checklist & Attachments (collapsed by default)
                val itemsToShow = if (existingTask != null) existingChecklist else draftChecklist
                val attachCount = existingAttachments.count { it.taskId == taskId }
                val checkSummary = if (itemsToShow.isNotEmpty() || attachCount > 0) {
                    PersianDigits.formatNumber(itemsToShow.size + attachCount, lang)
                } else null
                AccordionFormCard(
                    icon = Icons.Default.Checklist,
                    title = "${strings.checklistLabel} • ${strings.attachmentsLabel}",
                    summary = checkSummary,
                    testTag = "task_accordion_checklist",
                ) {
                    itemsToShow.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = {
                                    if (existingTask != null) onToggleChecklist(item)
                                    else {
                                        val idx = draftChecklist.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) draftChecklist[idx] = item.copy(isDone = !item.isDone)
                                    }
                                },
                            )
                            Text(item.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = {
                                if (existingTask != null) onDeleteChecklist(item.id)
                                else draftChecklist.removeAll { it.id == item.id }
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
                            value = newChecklistText,
                            onValueChange = { newChecklistText = it },
                            placeholder = { Text(strings.addChecklistItem) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            val trimmed = newChecklistText.trim()
                            if (trimmed.isNotEmpty()) {
                                if (existingTask != null || autoPersistedDraft) {
                                    onAddChecklist(taskId, trimmed, existingChecklist.size)
                                } else {
                                    draftChecklist.add(
                                        TaskChecklistItemEntity(
                                            id = UUID.randomUUID().toString(),
                                            taskId = taskId,
                                            title = trimmed,
                                            sortOrder = draftChecklist.size,
                                        )
                                    )
                                }
                                newChecklistText = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = strings.addChecklistItem)
                        }
                    }

                    AttachmentsEditorSection(
                        attachments = existingAttachments.filter { it.taskId == taskId },
                        attachmentManager = attachmentManager,
                        onAddClick = { launchDocumentPicker() },
                        onDeleteAttachment = onDeleteAttachment,
                        onMissingFileError = { onShowMessage(strings.attachmentMissingFile) },
                    )
                }

                Button(
                    onClick = { attemptSave() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_task_button"),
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
            initialDate = dueEpochDay?.let { CivilDate(it) } ?: CivilDate.today(),
            weekStartDay = weekStartDay,
            onDismiss = { showDatePicker = false },
            onConfirmDate = { picked ->
                dueEpochDay = picked.epochDay
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        val initHour = (dueTimeMinutes ?: (9 * 60)) / 60
        val initMin = (dueTimeMinutes ?: (9 * 60)) % 60
        val timeState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMin,
            is24Hour = use24HourTime,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.pickTime) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    dueTimeMinutes = timeState.hour * 60 + timeState.minute
                    showTimePicker = false
                }) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(strings.cancel) }
            },
        )
    }

    if (showRecurringChoiceDialog && existingTask != null && occurrenceEpochDay != null && onSaveRecurringChoice != null) {
        AlertDialog(
            onDismissRequest = { showRecurringChoiceDialog = false },
            title = { Text(strings.recurringEditPromptTitle) },
            confirmButton = {
                TextButton(onClick = {
                    onSaveRecurringChoice(existingTask, occurrenceEpochDay, buildTaskEntity(), true)
                    showRecurringChoiceDialog = false
                    onDismiss()
                }) { Text(strings.recurringEditThisOnly) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onSaveRecurringChoice(existingTask, occurrenceEpochDay, buildTaskEntity(), false)
                    showRecurringChoiceDialog = false
                    onDismiss()
                }) { Text(strings.recurringEditThisAndFuture) }
            },
        )
    }
}

@Composable
internal fun EditorFormCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
                content()
        }
    }
}

@Composable
internal fun AccordionFormCard(
    icon: ImageVector,
    title: String,
    summary: String? = null,
    initiallyExpanded: Boolean = false,
    testTag: String? = null,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "accordionChevron",
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { if (testTag != null) it.testTag(testTag) else it }
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!summary.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content()
                }
            }
        }
    }
}
