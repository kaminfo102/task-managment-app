package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.FileOutputStream
import com.example.RoozchinApplication
import com.example.core.attachments.AttachmentCopyResult
import com.example.core.backup.BackupDocument
import com.example.core.backup.BackupManifest
import com.example.core.backup.RestoreApplyResult
import com.example.core.backup.RestoreInspectResult
import com.example.core.cloud.CloudUserProfile
import com.example.core.cloud.CloudWorkspaceSnapshot
import com.example.core.date.CivilDate
import com.example.core.date.PersianDigits
import com.example.core.date.RecurrenceEngine
import com.example.core.date.RecurrenceRule
import com.example.core.date.WeekStartDay
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.stringsFor
import com.example.core.notifications.ReminderNotificationHelper
import com.example.core.security.AppLockManager
import com.example.data.db.AttachmentEntity
import com.example.data.db.GoalEntity
import com.example.data.db.MilestoneEntity
import com.example.data.db.RecurrenceExceptionEntity
import com.example.data.db.RecurrenceExceptionType
import com.example.data.db.TaskChecklistItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskOccurrenceCompletionEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import com.example.data.preferences.CustomFocusPreset
import com.example.data.preferences.LockMethod
import com.example.data.preferences.UserPreferences
import com.example.data.repository.LocalReportSummary
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class TaskSortOption { DUE_DATE, PRIORITY, TITLE }

enum class CalendarViewMode { MONTH, WEEK, DAY }

enum class FocusPreset(val minutes: Int) {
    FOCUS(25),
    SHORT_BREAK(5),
    LONG_BREAK(15),
}

data class FocusTimerState(
    val preset: FocusPreset = FocusPreset.FOCUS,
    val activeCustomPresetId: String? = null,
    val activePresetTitle: String? = null,
    val totalSeconds: Int = FocusPreset.FOCUS.minutes * 60,
    val remainingSeconds: Int = FocusPreset.FOCUS.minutes * 60,
    val isRunning: Boolean = false,
    val selectedTaskId: String? = null,
)

data class CalendarOccurrenceItem(
    val task: TaskEntity,
    val epochDay: Long,
    val isRecurringInstance: Boolean,
    val isCompletedOnThisDay: Boolean,
)

data class TaskFilterState(
    val searchQuery: String = "",
    val priorityFilter: TaskPriority? = null,
    val statusFilter: TaskStatus? = TaskStatus.ACTIVE,
    val goalFilterId: String? = null,
    val sortOption: TaskSortOption = TaskSortOption.DUE_DATE,
)

data class BackupRestorePreviewState(
    val manifest: BackupManifest,
    val document: BackupDocument,
)

data class RoozchinUiState(
    val preferences: UserPreferences = UserPreferences(),
    val isPrefsLoaded: Boolean = false,
    val tasks: List<TaskEntity> = emptyList(),
    val checklistItems: List<TaskChecklistItemEntity> = emptyList(),
    val occurrenceCompletions: List<TaskOccurrenceCompletionEntity> = emptyList(),
    val recurrenceExceptions: List<RecurrenceExceptionEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    val filter: TaskFilterState = TaskFilterState(),
    val selectedCalendarDay: CivilDate = CivilDate.today(),
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val isAppLocked: Boolean = false,
    val pendingDeepLinkTaskId: String? = null,
    val restorePreview: BackupRestorePreviewState? = null,
    val attachmentStorageBytes: Long = 0L,
    val reportSummary: LocalReportSummary = LocalReportSummary(0, 0, 0, null),
)

sealed class UiEvent {
    data class ShowMessage(val message: String) : UiEvent()
    data class ShowUndoTaskStatus(val message: String, val task: TaskEntity, val previousStatus: TaskStatus) : UiEvent()
}

class RoozchinViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RoozchinApplication
    private val repo = app.roozchinRepository
    private val prefsRepo = app.preferencesRepository
    val attachmentManager = app.attachmentStorageManager
    val appLockManager = app.appLockManager
    val backupManager = app.backupManager

    private val _filter = MutableStateFlow(TaskFilterState())
    private val _selectedCalendarDay = MutableStateFlow(CivilDate.today())
    private val _calendarViewMode = MutableStateFlow(CalendarViewMode.MONTH)
    private val _isLocked = MutableStateFlow(false)
    private val _pendingDeepLinkTaskId = MutableStateFlow<String?>(null)
    private val _restorePreview = MutableStateFlow<BackupRestorePreviewState?>(null)
    private val _storageBytes = MutableStateFlow(0L)
    private val _prefsLoaded = MutableStateFlow(false)

    private val _focusState = MutableStateFlow(FocusTimerState())
    val focusState: StateFlow<FocusTimerState> = _focusState.asStateFlow()
    private var focusTickerJob: Job? = null

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    private var backgroundTimestampElapsed: Long? = null
    private var suppressNextAutoLockFlag = false
    private var initialLockEvaluated = false

    @Volatile
    var pendingBackupPassphrase: String = ""

    val uiState: StateFlow<RoozchinUiState> = combine(
        prefsRepo.preferencesFlow,
        repo.allTasks,
        repo.allChecklistItems,
        repo.allOccurrenceCompletions,
        repo.allRecurrenceExceptions,
        repo.allGoals,
        repo.allMilestones,
        repo.allAttachments,
        _filter,
        _selectedCalendarDay,
        _calendarViewMode,
        _isLocked,
        _pendingDeepLinkTaskId,
        _restorePreview,
        _storageBytes,
        _prefsLoaded,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val tasks = values[1] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val checklists = values[2] as List<TaskChecklistItemEntity>
        @Suppress("UNCHECKED_CAST")
        val occCompletions = values[3] as List<TaskOccurrenceCompletionEntity>
        @Suppress("UNCHECKED_CAST")
        val recExceptions = values[4] as List<RecurrenceExceptionEntity>
        @Suppress("UNCHECKED_CAST")
        val goals = values[5] as List<GoalEntity>
        @Suppress("UNCHECKED_CAST")
        val milestones = values[6] as List<MilestoneEntity>
        @Suppress("UNCHECKED_CAST")
        val attachments = values[7] as List<AttachmentEntity>
        val filter = values[8] as TaskFilterState
        val selectedDay = values[9] as CivilDate
        val calMode = values[10] as CalendarViewMode
        val locked = values[11] as Boolean
        val deepLinkId = values[12] as String?
        val preview = values[13] as BackupRestorePreviewState?
        val storage = values[14] as Long
        val loaded = values[15] as Boolean

        RoozchinUiState(
            preferences = prefs,
            isPrefsLoaded = loaded,
            tasks = tasks,
            checklistItems = checklists,
            occurrenceCompletions = occCompletions,
            recurrenceExceptions = recExceptions,
            goals = goals,
            milestones = milestones,
            attachments = attachments,
            filter = filter,
            selectedCalendarDay = selectedDay,
            calendarViewMode = calMode,
            isAppLocked = locked,
            pendingDeepLinkTaskId = deepLinkId,
            restorePreview = preview,
            attachmentStorageBytes = storage,
            reportSummary = repo.computeLocalReport(tasks, occCompletions, goals, milestones, prefs.language),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoozchinUiState(),
    )

    init {
        viewModelScope.launch {
            val prefs = prefsRepo.getCurrent()
            if (!initialLockEvaluated) {
                initialLockEvaluated = true
                _isLocked.value = shouldRequireLock(prefs)
            }
            _prefsLoaded.value = true
            refreshStorageStats()
        }
    }

    private fun shouldRequireLock(prefs: UserPreferences): Boolean {
        return when (prefs.lockMethod) {
            LockMethod.NONE -> false
            LockMethod.FINGERPRINT, LockMethod.FACE, LockMethod.BIOMETRIC, LockMethod.PATTERN ->
                appLockManager.isMethodSupportedAndReady(prefs.lockMethod) || appLockManager.hasCustomCredential()
            LockMethod.PIN, LockMethod.PASSWORD -> appLockManager.hasCustomCredential()
        }
    }

    fun suppressNextAutoLock() {
        suppressNextAutoLockFlag = true
    }

    fun onAppEnteredBackground() {
        backgroundTimestampElapsed = SystemClock.elapsedRealtime()
    }

    fun onAppReturnedForeground() {
        viewModelScope.launch {
            if (suppressNextAutoLockFlag) {
                suppressNextAutoLockFlag = false
                backgroundTimestampElapsed = null
                return@launch
            }
            val prefs = prefsRepo.getCurrent()
            if (!shouldRequireLock(prefs)) return@launch
            val leftAt = backgroundTimestampElapsed ?: return@launch
            val elapsedSecs = (SystemClock.elapsedRealtime() - leftAt) / 1000L
            if (elapsedSecs >= prefs.autoLockDelaySeconds) {
                _isLocked.value = true
            }
            backgroundTimestampElapsed = null
        }
    }

    fun unlockApp() {
        _isLocked.value = false
        backgroundTimestampElapsed = null
        suppressNextAutoLockFlag = false
    }

    fun setPendingDeepLinkTask(taskId: String?) {
        _pendingDeepLinkTaskId.value = taskId
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageBytes.value = attachmentManager.totalStorageBytes()
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch { _events.emit(UiEvent.ShowMessage(message)) }
    }

    // Focus Timer Controls + Custom Presets CRUD & Manual Duration
    fun selectFocusPreset(preset: FocusPreset) {
        focusTickerJob?.cancel()
        val secs = preset.minutes * 60
        _focusState.value = _focusState.value.copy(
            preset = preset,
            activeCustomPresetId = null,
            activePresetTitle = null,
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false,
        )
    }

    fun selectCustomFocusPreset(custom: CustomFocusPreset) {
        focusTickerJob?.cancel()
        val clampedMinutes = custom.minutes.coerceIn(1, 180)
        val secs = clampedMinutes * 60
        _focusState.value = _focusState.value.copy(
            preset = if (custom.isBreak) FocusPreset.SHORT_BREAK else FocusPreset.FOCUS,
            activeCustomPresetId = custom.id,
            activePresetTitle = custom.title,
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false,
        )
    }

    fun setCustomFocusMinutes(minutes: Int) {
        focusTickerJob?.cancel()
        val clamped = minutes.coerceIn(1, 180)
        val secs = clamped * 60
        _focusState.value = _focusState.value.copy(
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false,
        )
    }

    fun saveCustomFocusPreset(
        id: String?,
        title: String,
        minutes: Int,
        isBreak: Boolean,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val clamped = minutes.coerceIn(1, 180)
        viewModelScope.launch {
            val existing = uiState.value.preferences.customFocusPresets.toMutableList()
            val targetId = id ?: UUID.randomUUID().toString()
            val entry = CustomFocusPreset(
                id = targetId,
                title = cleanTitle,
                minutes = clamped,
                isBreak = isBreak,
            )
            val idx = existing.indexOfFirst { it.id == targetId }
            if (idx >= 0) existing[idx] = entry else existing.add(entry)
            prefsRepo.saveCustomFocusPresets(existing)
            selectCustomFocusPreset(entry)
        }
    }

    fun deleteCustomFocusPreset(id: String) {
        viewModelScope.launch {
            val remaining = uiState.value.preferences.customFocusPresets.filterNot { it.id == id }
            prefsRepo.saveCustomFocusPresets(remaining)
            if (_focusState.value.activeCustomPresetId == id) {
                selectFocusPreset(FocusPreset.FOCUS)
            }
        }
    }

    fun selectFocusTask(taskId: String?) {
        _focusState.value = _focusState.value.copy(selectedTaskId = taskId)
    }

    fun toggleFocusRunning() {
        val current = _focusState.value
        if (current.isRunning) {
            focusTickerJob?.cancel()
            _focusState.value = current.copy(isRunning = false)
        } else {
            _focusState.value = current.copy(isRunning = true)
            focusTickerJob?.cancel()
            focusTickerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val cur = _focusState.value
                    if (!cur.isRunning) break
                    if (cur.remainingSeconds > 1) {
                        _focusState.value = cur.copy(remainingSeconds = cur.remainingSeconds - 1)
                    } else {
                        val loggedMinutes = (cur.totalSeconds / 60).coerceAtLeast(1)
                        _focusState.value = cur.copy(
                            remainingSeconds = cur.totalSeconds,
                            isRunning = false,
                        )
                        if (cur.preset == FocusPreset.FOCUS) {
                            prefsRepo.recordFocusSession(loggedMinutes)
                        }
                        val lang = uiState.value.preferences.language
                        _events.emit(UiEvent.ShowMessage(stringsFor(lang).focusSessionCompleted))
                        break
                    }
                }
            }
        }
    }

    fun stopAndResetFocusTimer() {
        focusTickerJob?.cancel()
        val cur = _focusState.value
        val elapsedSeconds = cur.totalSeconds - cur.remainingSeconds
        val completedWholeMinutes = elapsedSeconds / 60
        if (cur.preset == FocusPreset.FOCUS && completedWholeMinutes >= 1) {
            viewModelScope.launch { prefsRepo.recordFocusSession(completedWholeMinutes) }
        }
        _focusState.value = cur.copy(
            remainingSeconds = cur.totalSeconds,
            isRunning = false,
        )
    }

    // Filter & Calendar controls
    fun updateSearchQuery(query: String) {
        _filter.value = _filter.value.copy(searchQuery = query)
    }

    fun updatePriorityFilter(priority: TaskPriority?) {
        _filter.value = _filter.value.copy(priorityFilter = priority)
    }

    fun updateStatusFilter(status: TaskStatus?) {
        _filter.value = _filter.value.copy(statusFilter = status)
    }

    fun updateGoalFilter(goalId: String?) {
        _filter.value = _filter.value.copy(goalFilterId = goalId)
    }

    fun updateSortOption(sort: TaskSortOption) {
        _filter.value = _filter.value.copy(sortOption = sort)
    }

    fun clearFilters() {
        _filter.value = TaskFilterState()
    }

    fun selectCalendarDay(day: CivilDate) {
        _selectedCalendarDay.value = day
    }

    fun setCalendarViewMode(mode: CalendarViewMode) {
        _calendarViewMode.value = mode
    }

    fun filteredTasks(state: RoozchinUiState): List<TaskEntity> {
        val normQuery = PersianDigits.normalizePersianSearch(state.filter.searchQuery)
        val filtered = state.tasks.filter { task ->
            val matchesStatus = when (state.filter.statusFilter) {
                null -> true
                TaskStatus.ACTIVE -> task.status == TaskStatus.ACTIVE || task.status == TaskStatus.IN_PROGRESS
                else -> task.status == state.filter.statusFilter
            }
            val matchesPriority = state.filter.priorityFilter == null || task.priority == state.filter.priorityFilter
            val matchesGoal = state.filter.goalFilterId == null || task.goalId == state.filter.goalFilterId
            val matchesSearch = if (normQuery.isEmpty()) true else {
                val titleNorm = PersianDigits.normalizePersianSearch(task.title)
                val descNorm = PersianDigits.normalizePersianSearch(task.description)
                val projNorm = PersianDigits.normalizePersianSearch(task.project)
                val tagsNorm = PersianDigits.normalizePersianSearch(task.tagsCsv)
                titleNorm.contains(normQuery) || descNorm.contains(normQuery) ||
                    projNorm.contains(normQuery) || tagsNorm.contains(normQuery)
            }
            matchesStatus && matchesPriority && matchesGoal && matchesSearch
        }
        return when (state.filter.sortOption) {
            TaskSortOption.DUE_DATE -> filtered.sortedWith(
                compareBy<TaskEntity> { it.dueEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.dueTimeMinutes ?: Int.MAX_VALUE }
                    .thenByDescending { it.priority.weight }
            )
            TaskSortOption.PRIORITY -> filtered.sortedWith(
                compareByDescending<TaskEntity> { it.priority.weight }
                    .thenBy { it.dueEpochDay ?: Long.MAX_VALUE }
            )
            TaskSortOption.TITLE -> filtered.sortedBy { PersianDigits.normalizePersianSearch(it.title) }
        }
    }

    fun occurrencesForRange(
        state: RoozchinUiState,
        startEpochDay: Long,
        endEpochDay: Long,
    ): List<CalendarOccurrenceItem> {
        val completionSet = state.occurrenceCompletions.map { it.taskId to it.occurrenceEpochDay }.toSet()
        val skippedByTask = state.recurrenceExceptions
            .filter { it.exceptionType == RecurrenceExceptionType.SKIPPED }
            .groupBy { it.taskId }
            .mapValues { (_, list) -> list.map { it.occurrenceEpochDay }.toSet() }

        val items = mutableListOf<CalendarOccurrenceItem>()
        for (task in state.tasks) {
            if (task.status == TaskStatus.ARCHIVED || task.status == TaskStatus.TRASHED) continue
            val anchor = task.dueEpochDay ?: continue
            val rule = RecurrenceRule.fromJson(task.recurrenceJson)
            if (rule == null) {
                if (anchor in startEpochDay..endEpochDay) {
                    items.add(
                        CalendarOccurrenceItem(
                            task = task,
                            epochDay = anchor,
                            isRecurringInstance = false,
                            isCompletedOnThisDay = task.status == TaskStatus.COMPLETED,
                        )
                    )
                }
            } else {
                val skipped = skippedByTask[task.id].orEmpty()
                val days = RecurrenceEngine.occurrencesInRange(
                    anchorEpochDay = anchor,
                    rule = rule,
                    rangeStartEpochDay = startEpochDay,
                    rangeEndEpochDay = endEpochDay,
                    skippedDays = skipped,
                )
                days.forEach { occDay ->
                    items.add(
                        CalendarOccurrenceItem(
                            task = task,
                            epochDay = occDay,
                            isRecurringInstance = true,
                            isCompletedOnThisDay = (task.id to occDay) in completionSet,
                        )
                    )
                }
            }
        }
        return items.sortedWith(
            compareBy<CalendarOccurrenceItem> { it.epochDay }
                .thenBy { it.task.dueTimeMinutes ?: -1 }
                .thenByDescending { it.task.priority.weight }
        )
    }

    // Task CRUD
    fun saveTask(
        task: TaskEntity,
        checklistDrafts: List<TaskChecklistItemEntity>? = null,
    ) {
        viewModelScope.launch {
            repo.saveTask(task)
            if (checklistDrafts != null) {
                checklistDrafts.forEachIndexed { idx, item ->
                    repo.addChecklistItem(task.id, item.title, idx)
                }
            }
        }
    }

    fun editRecurringOccurrence(
        original: TaskEntity,
        occurrenceEpochDay: Long,
        edited: TaskEntity,
        thisOnly: Boolean,
    ) {
        viewModelScope.launch {
            repo.editRecurringOccurrence(original, occurrenceEpochDay, edited, thisOnly)
        }
    }

    fun toggleTaskOrOccurrence(task: TaskEntity, occurrenceEpochDay: Long? = null, isRecurringInstance: Boolean = false) {
        viewModelScope.launch {
            if (isRecurringInstance && occurrenceEpochDay != null) {
                val currentlyDone = uiState.value.occurrenceCompletions.any {
                    it.taskId == task.id && it.occurrenceEpochDay == occurrenceEpochDay
                }
                repo.setOccurrenceCompleted(task.id, occurrenceEpochDay, !currentlyDone)
            } else {
                repo.toggleTaskCompletion(task)
            }
        }
    }

    fun setTaskStatus(task: TaskEntity, status: TaskStatus) {
        viewModelScope.launch {
            repo.setTaskStatus(task, status)
        }
    }

    fun rescheduleTask(task: TaskEntity, newEpochDay: Long?) {
        viewModelScope.launch {
            repo.rescheduleTask(task, newEpochDay)
        }
    }

    fun moveTaskToTrash(task: TaskEntity, undoMessage: String) {
        viewModelScope.launch {
            val prev = task.status
            repo.setTaskStatus(task, TaskStatus.TRASHED)
            _events.emit(UiEvent.ShowUndoTaskStatus(undoMessage, task, prev))
        }
    }

    fun archiveTask(task: TaskEntity, undoMessage: String) {
        viewModelScope.launch {
            val prev = task.status
            repo.setTaskStatus(task, TaskStatus.ARCHIVED)
            _events.emit(UiEvent.ShowUndoTaskStatus(undoMessage, task, prev))
        }
    }

    fun restoreTaskStatus(task: TaskEntity, targetStatus: TaskStatus) {
        viewModelScope.launch {
            repo.setTaskStatus(task, targetStatus)
        }
    }

    fun deleteTaskForever(taskId: String) {
        viewModelScope.launch {
            repo.deleteTaskForever(taskId)
            refreshStorageStats()
        }
    }

    fun addChecklistItem(taskId: String, title: String, nextOrder: Int) {
        if (title.isBlank()) return
        viewModelScope.launch { repo.addChecklistItem(taskId, title, nextOrder) }
    }

    fun toggleChecklistItem(item: TaskChecklistItemEntity) {
        viewModelScope.launch { repo.toggleChecklistItem(item) }
    }

    fun deleteChecklistItem(id: String) {
        viewModelScope.launch { repo.deleteChecklistItem(id) }
    }

    fun attachFileFromUri(
        uri: Uri,
        taskId: String,
        tooLargeMsg: String,
        noSpaceMsg: String,
        failedMsg: String,
        pendingTaskToSave: TaskEntity? = null,
        pendingChecklists: List<TaskChecklistItemEntity>? = null,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { attachmentManager.copyFromUri(uri, taskId) }
            when (result) {
                is AttachmentCopyResult.Success -> {
                    runCatching {
                        if (pendingTaskToSave != null) {
                            repo.saveTask(pendingTaskToSave)
                            pendingChecklists?.forEachIndexed { idx, item ->
                                repo.addChecklistItem(pendingTaskToSave.id, item.title, idx)
                            }
                        }
                        repo.saveAttachment(result.attachment, pendingTaskToSave)
                        refreshStorageStats()
                    }.onFailure {
                        _events.emit(UiEvent.ShowMessage(failedMsg))
                    }
                }
                AttachmentCopyResult.FileTooLarge -> _events.emit(UiEvent.ShowMessage(tooLargeMsg))
                AttachmentCopyResult.InsufficientSpace -> _events.emit(UiEvent.ShowMessage(noSpaceMsg))
                AttachmentCopyResult.CopyFailed -> _events.emit(UiEvent.ShowMessage(failedMsg))
            }
        }
    }

    fun removeAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch {
            repo.removeAttachment(attachment)
            refreshStorageStats()
        }
    }

    fun cleanupOrphans(doneMessage: (Int) -> String) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { repo.cleanupOrphanAttachmentFiles() }
            refreshStorageStats()
            _events.emit(UiEvent.ShowMessage(doneMessage(count)))
        }
    }

    // Goals & Milestones
    fun saveGoal(goal: GoalEntity, draftMilestones: List<MilestoneEntity> = emptyList()) {
        viewModelScope.launch { repo.saveGoal(goal, draftMilestones) }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch { repo.deleteGoal(goalId) }
    }

    fun addMilestone(goalId: String, title: String, sortOrder: Int, fallbackGoal: GoalEntity? = null) {
        if (title.isBlank()) return
        viewModelScope.launch { repo.addMilestone(goalId, title, sortOrder, fallbackGoal) }
    }

    fun toggleMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch { repo.toggleMilestone(milestone) }
    }

    fun deleteMilestone(id: String) {
        viewModelScope.launch { repo.deleteMilestone(id) }
    }

    fun createGoalFromTemplate(templateType: String) {
        viewModelScope.launch {
            repo.createGoalFromTemplate(templateType, uiState.value.preferences.language)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repo.loadSampleDataset(uiState.value.preferences.language)
            prefsRepo.setSampleDataLoaded(true)
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            repo.clearSampleDataset()
            prefsRepo.setSampleDataLoaded(false)
        }
    }

    // Preferences
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(lang) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentPalette(accent: AccentPalette) = viewModelScope.launch { prefsRepo.setAccentPalette(accent) }
    fun setDensity(density: DisplayDensity) = viewModelScope.launch { prefsRepo.setDensity(density) }
    fun setReduceMotion(reduce: Boolean) = viewModelScope.launch { prefsRepo.setReduceMotion(reduce) }
    fun setWeekStartDay(day: WeekStartDay) = viewModelScope.launch { prefsRepo.setWeekStartDay(day) }
    fun setUse24HourTime(use24: Boolean) = viewModelScope.launch { prefsRepo.setUse24HourTime(use24) }
    fun setOnboardingCompleted(done: Boolean) = viewModelScope.launch { prefsRepo.setOnboardingCompleted(done) }
    fun setReminderPermissionAsked() = viewModelScope.launch { prefsRepo.setReminderPermissionAsked(true) }
    fun setHideNotificationContent(hide: Boolean) = viewModelScope.launch { prefsRepo.setHideNotificationContent(hide) }
    fun setHideInRecents(hide: Boolean) = viewModelScope.launch { prefsRepo.setHideInRecents(hide) }
    fun setAutoLockDelaySeconds(sec: Int) = viewModelScope.launch { prefsRepo.setAutoLockDelaySeconds(sec) }

    fun setSystemReminderSound(uriString: String, title: String, savedMsg: String) {
        viewModelScope.launch {
            prefsRepo.setReminderSound(uriString, title)
            runCatching { ReminderNotificationHelper.resolveActiveChannelId(app, uriString) }
            _events.emit(UiEvent.ShowMessage(savedMsg))
        }
    }

    fun copyAndSetCustomReminderSound(uri: Uri, savedMsg: String, errorMsg: String) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) { attachmentManager.copyCustomReminderSound(uri) }
            if (copied != null) {
                val (contentUri, title) = copied
                prefsRepo.setReminderSound(contentUri, title)
                runCatching { ReminderNotificationHelper.resolveActiveChannelId(app, contentUri) }
                _events.emit(UiEvent.ShowMessage(savedMsg))
            } else {
                _events.emit(UiEvent.ShowMessage(errorMsg))
            }
        }
    }

    fun updateUserProfile(
        name: String,
        role: String,
        email: String,
        bio: String,
        avatarColorIndex: Int,
        savedMsg: String,
    ) {
        viewModelScope.launch {
            prefsRepo.updateUserProfile(name, role, email, bio, avatarColorIndex)
            _events.emit(UiEvent.ShowMessage(savedMsg))
        }
    }

    fun updateProfileAvatar(uri: Uri, errorMsg: String) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                try {
                    val resolver = app.contentResolver
                    val decoded: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(resolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val maxDim = maxOf(info.size.width, info.size.height)
                            if (maxDim > 720) {
                                val ratio = 720f / maxDim.toFloat()
                                decoder.setTargetSize(
                                    (info.size.width * ratio).toInt().coerceAtLeast(1),
                                    (info.size.height * ratio).toInt().coerceAtLeast(1),
                                )
                            }
                        }
                    } else {
                        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                            null
                        } else {
                            var sampleSize = 1
                            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                            while (maxDim / sampleSize > 720) sampleSize *= 2
                            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                        }
                    }

                    if (decoded == null || decoded.width <= 0 || decoded.height <= 0) return@withContext null

                    val squareSize = minOf(decoded.width, decoded.height)
                    val cropX = ((decoded.width - squareSize) / 2).coerceAtLeast(0)
                    val cropY = ((decoded.height - squareSize) / 2).coerceAtLeast(0)
                    val cropped = Bitmap.createBitmap(decoded, cropX, cropY, squareSize, squareSize)
                    val scaled = if (squareSize != 320) {
                        Bitmap.createScaledBitmap(cropped, 320, 320, true)
                    } else cropped

                    val dir = File(app.filesDir, "profile").apply { if (!exists()) mkdirs() }
                    val target = File(dir, "avatar.png")
                    val temp = File(dir, "avatar.png.tmp")
                    FileOutputStream(temp).use { out ->
                        scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
                        out.fd.sync()
                    }
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }
                    if (scaled !== cropped) scaled.recycle()
                    if (cropped !== decoded) cropped.recycle()
                    decoded.recycle()
                    target.absolutePath
                } catch (_: Throwable) {
                    null
                }
            }
            if (savedPath != null) {
                prefsRepo.updateProfileAvatarPath(savedPath)
            } else {
                _events.emit(UiEvent.ShowMessage(errorMsg))
            }
        }
    }

    fun removeProfileAvatar() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    File(app.filesDir, "profile/avatar.png").delete()
                }
            }
            prefsRepo.updateProfileAvatarPath("")
        }
    }

    fun setBackupReminderDays(days: Int) {
        viewModelScope.launch {
            prefsRepo.setBackupReminderDays(days)
            val current = prefsRepo.getCurrent()
            if (days > 0) {
                app.reminderScheduler.scheduleBackupReminder(days, current.lastBackupMillis)
            } else {
                app.reminderScheduler.cancelBackupReminder()
            }
        }
    }

    fun configureLock(method: LockMethod, rawSecret: String? = null) {
        viewModelScope.launch {
            when (method) {
                LockMethod.NONE -> {
                    appLockManager.clearCredential()
                    prefsRepo.setLockMethod(LockMethod.NONE)
                    _isLocked.value = false
                }
                LockMethod.FINGERPRINT, LockMethod.FACE, LockMethod.BIOMETRIC, LockMethod.PATTERN -> {
                    prefsRepo.setLockMethod(method)
                }
                LockMethod.PIN, LockMethod.PASSWORD -> {
                    if (!rawSecret.isNullOrBlank()) {
                        withContext(Dispatchers.IO) {
                            appLockManager.saveCustomCredential(method, rawSecret)
                        }
                        prefsRepo.setLockMethod(method)
                    }
                }
            }
        }
    }

    fun configureFallbackCredential(method: LockMethod, rawSecret: String) {
        if (rawSecret.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            appLockManager.saveCustomCredential(method, rawSecret)
        }
    }

    fun verifyLockCredential(input: String): AppLockManager.VerifyResult =
        appLockManager.verifyCustomCredential(input)

    // Crash-proof Backup & Restore
    fun exportBackup(uri: Uri, passphrase: String, successMsg: String, failMsg: String) {
        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) { backupManager.exportToUri(uri, passphrase) }
            }.getOrDefault(false)
            pendingBackupPassphrase = ""
            if (ok) {
                val prefs = prefsRepo.getCurrent()
                if (prefs.backupReminderDays > 0) {
                    app.reminderScheduler.scheduleBackupReminder(prefs.backupReminderDays, prefs.lastBackupMillis)
                }
            }
            _events.emit(UiEvent.ShowMessage(if (ok) successMsg else failMsg))
        }
    }

    fun exportBackupLocalFallback(passphrase: String, successMsg: String, failMsg: String) {
        viewModelScope.launch {
            val fileName = "roozchin_backup_${CivilDate.today().epochDay}.rbackup"
            val savedPath = runCatching {
                withContext(Dispatchers.IO) { backupManager.exportToLocalFallback(passphrase, fileName) }
            }.getOrNull()
            pendingBackupPassphrase = ""
            if (savedPath != null) {
                val prefs = prefsRepo.getCurrent()
                if (prefs.backupReminderDays > 0) {
                    app.reminderScheduler.scheduleBackupReminder(prefs.backupReminderDays, prefs.lastBackupMillis)
                }
                _events.emit(UiEvent.ShowMessage("$successMsg ($savedPath)"))
            } else {
                _events.emit(UiEvent.ShowMessage(failMsg))
            }
        }
    }

    fun exportBackupForShare(
        passphrase: String,
        failMsg: String,
        onReady: (Uri, String) -> Unit,
    ) {
        viewModelScope.launch {
            val fileName = "roozchin_backup_${CivilDate.today().epochDay}.rbackup"
            val result = runCatching {
                val file = withContext(Dispatchers.IO) { backupManager.exportToShareFile(passphrase, fileName) }
                    ?: return@runCatching null
                val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                uri to fileName
            }.getOrNull()

            if (result != null) {
                val prefs = prefsRepo.getCurrent()
                if (prefs.backupReminderDays > 0) {
                    app.reminderScheduler.scheduleBackupReminder(prefs.backupReminderDays, prefs.lastBackupMillis)
                }
                suppressNextAutoLock()
                onReady(result.first, result.second)
            } else {
                _events.emit(UiEvent.ShowMessage(failMsg))
            }
        }
    }

    fun inspectBackupForRestore(uri: Uri, passphrase: String, errorMsg: String) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { backupManager.inspectFromUri(uri, passphrase) }
            }.getOrDefault(RestoreInspectResult.InvalidOrWrongPassword)
            pendingBackupPassphrase = ""
            when (result) {
                is RestoreInspectResult.Ready -> {
                    _restorePreview.value = BackupRestorePreviewState(result.manifest, result.document)
                }
                RestoreInspectResult.InvalidOrWrongPassword -> {
                    _events.emit(UiEvent.ShowMessage(errorMsg))
                }
            }
        }
    }

    fun cancelRestorePreview() {
        _restorePreview.value = null
    }

    fun confirmRestore(successMsg: String, errorMsg: String) {
        val preview = _restorePreview.value ?: return
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    backupManager.applyRestoreWithRollback(preview.document)
                }
            }.getOrDefault(RestoreApplyResult.FailedRolledBack("Restore aborted"))
            _restorePreview.value = null
            refreshStorageStats()
            when (result) {
                RestoreApplyResult.Success -> {
                    runCatching {
                        preview.document.payload.tasks
                            .filter { it.status == TaskStatus.ACTIVE && it.reminderMinutesBefore != null }
                            .forEach { app.reminderScheduler.scheduleForTask(it) }
                    }
                    _events.emit(UiEvent.ShowMessage(successMsg))
                }
                is RestoreApplyResult.FailedRolledBack -> _events.emit(UiEvent.ShowMessage(errorMsg))
            }
        }
    }

    fun syncAuthIdentityToLocalProfileIfEmpty(displayName: String?, email: String?) {
        viewModelScope.launch {
            val prefs = prefsRepo.getCurrent()
            val cleanName = displayName?.trim().orEmpty()
            val cleanEmail = email?.trim().orEmpty()
            val nextName = prefs.profileName.ifBlank { cleanName }
            val nextEmail = prefs.profileEmail.ifBlank { cleanEmail }
            if (nextName != prefs.profileName || nextEmail != prefs.profileEmail) {
                prefsRepo.updateUserProfile(
                    name = nextName,
                    role = prefs.profileRole,
                    email = nextEmail,
                    bio = prefs.profileBio,
                    avatarColorIndex = prefs.profileAvatarColorIndex,
                )
            }
        }
    }

    fun buildCurrentCloudProfile(
        uid: String,
        authEmail: String?,
        authPhone: String?,
        authDisplayName: String?,
    ): CloudUserProfile {
        val prefs = uiState.value.preferences
        return CloudUserProfile(
            id = uid,
            userId = uid,
            displayName = prefs.profileName.ifBlank { authDisplayName?.takeIf { it.isNotBlank() } ?: "Roozchin User" }.take(80),
            email = prefs.profileEmail.ifBlank { authEmail.orEmpty() }.takeIf { it.isNotBlank() },
            phoneNumber = authPhone?.takeIf { it.isNotBlank() },
            roleTitle = prefs.profileRole.takeIf { it.isNotBlank() },
            bio = prefs.profileBio.takeIf { it.isNotBlank() },
            avatarColorIndex = prefs.profileAvatarColorIndex.toLong().coerceIn(0L, 10L),
            language = prefs.language.name,
            themeMode = prefs.themeMode.name,
            accentPalette = prefs.accentPalette.name,
        )
    }

    fun mergeCloudWorkspaceSnapshot(snapshot: CloudWorkspaceSnapshot, successMsg: String) {
        viewModelScope.launch {
            var imported = 0
            snapshot.goals.forEach { cg ->
                repo.saveGoal(cg.toLocalEntity())
                imported++
            }
            snapshot.tasks.forEach { ct ->
                repo.saveTask(ct.toLocalEntity())
                imported++
            }
            snapshot.profile?.let { cp ->
                val prefs = prefsRepo.getCurrent()
                prefsRepo.updateUserProfile(
                    name = cp.displayName.ifBlank { prefs.profileName },
                    role = cp.roleTitle ?: prefs.profileRole,
                    email = cp.email ?: prefs.profileEmail,
                    bio = cp.bio ?: prefs.profileBio,
                    avatarColorIndex = cp.avatarColorIndex.toInt().coerceIn(0, 10),
                )
                runCatching { AppLanguage.valueOf(cp.language) }.getOrNull()?.let { prefsRepo.setLanguage(it) }
                runCatching { ThemeMode.valueOf(cp.themeMode) }.getOrNull()?.let { prefsRepo.setThemeMode(it) }
                runCatching { AccentPalette.valueOf(cp.accentPalette) }.getOrNull()?.let { prefsRepo.setAccentPalette(it) }
            }
            _events.emit(UiEvent.ShowMessage(String.format(successMsg, imported)))
        }
    }

    suspend fun createEncryptedBackupBytesForCloud(passphrase: String): ByteArray? =
        runCatching {
            withContext(Dispatchers.IO) { backupManager.createEncryptedBackupBytes(passphrase) }
        }.getOrNull()

    fun inspectBackupBytesForRestore(bytes: ByteArray, passphrase: String, errorMsg: String) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { backupManager.inspectEncryptedBackupBytes(bytes, passphrase) }
            }.getOrDefault(RestoreInspectResult.InvalidOrWrongPassword)
            pendingBackupPassphrase = ""
            when (result) {
                is RestoreInspectResult.Ready -> {
                    _restorePreview.value = BackupRestorePreviewState(result.manifest, result.document)
                }
                RestoreInspectResult.InvalidOrWrongPassword -> {
                    _events.emit(UiEvent.ShowMessage(errorMsg))
                }
            }
        }
    }

    fun markBackupTimestampNow() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            prefsRepo.setLastBackupMillis(now)
            val prefs = prefsRepo.getCurrent()
            if (prefs.backupReminderDays > 0) {
                app.reminderScheduler.scheduleBackupReminder(prefs.backupReminderDays, now)
            }
        }
    }

    fun setVerifiedPhoneNumber(phone: String) {
        viewModelScope.launch {
            prefsRepo.setVerifiedPhoneNumber(phone)
        }
    }
}
