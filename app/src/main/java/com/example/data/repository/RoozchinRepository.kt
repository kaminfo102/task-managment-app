package com.example.data.repository

import com.example.core.attachments.AttachmentStorageManager
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.RecurrenceEndType
import com.example.core.date.RecurrenceEngine
import com.example.core.date.RecurrenceFrequency
import com.example.core.date.RecurrenceRule
import com.example.core.l10n.AppLanguage
import com.example.core.notifications.ReminderScheduler
import com.example.data.db.AttachmentEntity
import com.example.data.db.GoalEntity
import com.example.data.db.GoalProgressMode
import com.example.data.db.GoalStatus
import com.example.data.db.MilestoneEntity
import com.example.data.db.RecurrenceExceptionEntity
import com.example.data.db.RecurrenceExceptionType
import com.example.data.db.RoozchinDao
import com.example.data.db.TaskChecklistItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskOccurrenceCompletionEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import kotlinx.coroutines.flow.Flow
import java.util.TimeZone
import java.util.UUID

data class GoalProgressResult(
    val fraction: Float?,
    val completedCount: Int,
    val totalCount: Int,
    val hasMembers: Boolean,
)

data class LocalReportSummary(
    val completedLast7Days: Int,
    val completedThisMonth: Int,
    val activeGoalsCount: Int,
    val averageGoalProgressPercent: Int?,
    val currentStreakDays: Int = 0,
    val bestWeekdayIso: Int? = null,
    val weeklyCompletionRatePercent: Int? = null,
    val last7DaysSeries: List<Pair<Long, Int>> = emptyList(),
)

class RoozchinRepository(
    private val dao: RoozchinDao,
    private val attachmentManager: AttachmentStorageManager,
    private val reminderScheduler: ReminderScheduler,
) {
    val allTasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val allChecklistItems: Flow<List<TaskChecklistItemEntity>> = dao.observeAllChecklistItems()
    val allOccurrenceCompletions: Flow<List<TaskOccurrenceCompletionEntity>> = dao.observeAllOccurrenceCompletions()
    val allRecurrenceExceptions: Flow<List<RecurrenceExceptionEntity>> = dao.observeAllRecurrenceExceptions()
    val allGoals: Flow<List<GoalEntity>> = dao.observeAllGoals()
    val allMilestones: Flow<List<MilestoneEntity>> = dao.observeAllMilestones()
    val allAttachments: Flow<List<AttachmentEntity>> = dao.observeAllAttachments()

    suspend fun saveTask(task: TaskEntity) {
        val normalized = task.copy(
            dueZoneId = if (task.dueTimeMinutes != null) (task.dueZoneId ?: TimeZone.getDefault().id) else null,
            updatedAtMillis = System.currentTimeMillis(),
        )
        dao.upsertTask(normalized)
        if ((normalized.status == TaskStatus.ACTIVE || normalized.status == TaskStatus.IN_PROGRESS) &&
            normalized.reminderMinutesBefore != null
        ) {
            reminderScheduler.scheduleForTask(normalized)
        } else {
            reminderScheduler.cancelForTask(normalized.id)
        }
    }

    suspend fun toggleTaskCompletion(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val newStatus = if (task.status == TaskStatus.COMPLETED) TaskStatus.ACTIVE else TaskStatus.COMPLETED
        val updated = task.copy(
            status = newStatus,
            completedAtMillis = if (newStatus == TaskStatus.COMPLETED) now else null,
            updatedAtMillis = now,
        )
        dao.upsertTask(updated)
        if (newStatus == TaskStatus.COMPLETED) {
            reminderScheduler.cancelForTask(task.id)
        } else if (updated.reminderMinutesBefore != null) {
            reminderScheduler.scheduleForTask(updated)
        }
    }

    /** Idempotent occurrence completion for recurring tasks. */
    suspend fun setOccurrenceCompleted(taskId: String, occurrenceEpochDay: Long, completed: Boolean) {
        if (completed) {
            dao.insertOccurrenceCompletionIdempotent(
                TaskOccurrenceCompletionEntity(
                    taskId = taskId,
                    occurrenceEpochDay = occurrenceEpochDay,
                    completedAtMillis = System.currentTimeMillis(),
                )
            )
        } else {
            dao.deleteOccurrenceCompletion(taskId, occurrenceEpochDay)
        }
    }

    suspend fun rescheduleTask(task: TaskEntity, newEpochDay: Long?) {
        val updated = task.copy(dueEpochDay = newEpochDay, updatedAtMillis = System.currentTimeMillis())
        saveTask(updated)
    }

    /**
     * Handles recurring edit scope:
     * - thisOnly = true: adds an exception for [occurrenceEpochDay] and creates a standalone task with the edited details.
     * - thisOnly = false: ends the previous series before [occurrenceEpochDay] (if needed) or updates the series from [occurrenceEpochDay] forward.
     */
    suspend fun editRecurringOccurrence(
        originalTask: TaskEntity,
        occurrenceEpochDay: Long,
        editedTask: TaskEntity,
        thisOnly: Boolean,
    ) {
        if (thisOnly) {
            dao.upsertRecurrenceException(
                RecurrenceExceptionEntity(
                    id = UUID.randomUUID().toString(),
                    taskId = originalTask.id,
                    occurrenceEpochDay = occurrenceEpochDay,
                    exceptionType = RecurrenceExceptionType.SKIPPED,
                )
            )
            val detached = editedTask.copy(
                id = UUID.randomUUID().toString(),
                recurrenceJson = null,
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis(),
            )
            saveTask(detached)
        } else {
            val anchor = originalTask.dueEpochDay ?: occurrenceEpochDay
            if (occurrenceEpochDay > anchor) {
                val prevRule = RecurrenceRule.fromJson(originalTask.recurrenceJson)
                if (prevRule != null) {
                    val trimmedRule = prevRule.copy(
                        endType = RecurrenceEndType.UNTIL_DATE,
                        endEpochDay = occurrenceEpochDay - 1L,
                    )
                    saveTask(originalTask.copy(recurrenceJson = trimmedRule.toJson()))
                }
                val newSeries = editedTask.copy(
                    id = UUID.randomUUID().toString(),
                    dueEpochDay = editedTask.dueEpochDay ?: occurrenceEpochDay,
                    createdAtMillis = System.currentTimeMillis(),
                    updatedAtMillis = System.currentTimeMillis(),
                )
                saveTask(newSeries)
            } else {
                saveTask(editedTask)
            }
        }
    }

    suspend fun setTaskStatus(task: TaskEntity, status: TaskStatus) {
        val now = System.currentTimeMillis()
        val updated = task.copy(
            status = status,
            completedAtMillis = if (status == TaskStatus.COMPLETED) (task.completedAtMillis ?: now) else null,
            updatedAtMillis = now,
        )
        dao.upsertTask(updated)
        if (status != TaskStatus.ACTIVE && status != TaskStatus.IN_PROGRESS) {
            reminderScheduler.cancelForTask(task.id)
        } else if (updated.reminderMinutesBefore != null) {
            reminderScheduler.scheduleForTask(updated)
        }
    }

    suspend fun deleteTaskForever(taskId: String) {
        reminderScheduler.cancelForTask(taskId)
        val attachments = dao.getAttachmentsForTask(taskId)
        dao.deleteTaskById(taskId)
        attachments.forEach { attachmentManager.deleteFileSafely(it.storageFileName) }
    }

    suspend fun addChecklistItem(taskId: String, title: String, sortOrder: Int) {
        dao.upsertChecklistItem(
            TaskChecklistItemEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                title = title.trim(),
                isDone = false,
                sortOrder = sortOrder,
            )
        )
    }

    suspend fun toggleChecklistItem(item: TaskChecklistItemEntity) {
        dao.upsertChecklistItem(item.copy(isDone = !item.isDone))
    }

    suspend fun deleteChecklistItem(id: String) = dao.deleteChecklistItemById(id)

    suspend fun saveAttachment(attachment: AttachmentEntity, fallbackTask: TaskEntity? = null) {
        if (dao.getTaskById(attachment.taskId) == null && fallbackTask != null) {
            saveTask(fallbackTask)
        }
        dao.upsertAttachment(attachment)
    }

    suspend fun removeAttachment(attachment: AttachmentEntity) {
        dao.deleteAttachmentById(attachment.id)
        attachmentManager.deleteFileSafely(attachment.storageFileName)
    }

    suspend fun cleanupOrphanAttachmentFiles(): Int {
        val referenced = dao.getAllAttachmentsOnce().map { it.storageFileName }.toSet()
        return attachmentManager.cleanupOrphanFiles(referenced)
    }

    suspend fun saveGoal(goal: GoalEntity, draftMilestones: List<MilestoneEntity> = emptyList()) {
        dao.upsertGoal(goal.copy(updatedAtMillis = System.currentTimeMillis()))
        if (draftMilestones.isNotEmpty()) {
            dao.upsertMilestones(draftMilestones)
        }
    }

    suspend fun deleteGoal(goalId: String) = dao.deleteGoalById(goalId)

    suspend fun addMilestone(goalId: String, title: String, sortOrder: Int, fallbackGoal: GoalEntity? = null) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        if (fallbackGoal != null) {
            val existing = dao.getAllGoalsOnce().any { it.id == goalId }
            if (!existing) {
                dao.upsertGoal(fallbackGoal.copy(updatedAtMillis = System.currentTimeMillis()))
            }
        }
        dao.upsertMilestone(
            MilestoneEntity(
                id = UUID.randomUUID().toString(),
                goalId = goalId,
                title = trimmed,
                sortOrder = sortOrder,
            )
        )
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        val next = !milestone.isCompleted
        dao.upsertMilestone(
            milestone.copy(
                isCompleted = next,
                completedAtMillis = if (next) System.currentTimeMillis() else null,
            )
        )
    }

    suspend fun deleteMilestone(id: String) = dao.deleteMilestoneById(id)

    /**
     * Computes goal progress honestly:
     * - MANUAL: uses manualProgress directly (hasMembers = true).
     * - MILESTONES: if 0 milestones, returns hasMembers = false & fraction = null (no misleading 0%/100%).
     * - LINKED_TASKS: counts non-trashed linked tasks; recurring tasks count once (never expanding future occurrences into denominator!).
     */
    fun computeGoalProgress(
        goal: GoalEntity,
        milestones: List<MilestoneEntity>,
        tasks: List<TaskEntity>,
    ): GoalProgressResult {
        return when (goal.progressMode) {
            GoalProgressMode.MANUAL -> GoalProgressResult(
                fraction = goal.manualProgress.coerceIn(0f, 1f),
                completedCount = (goal.manualProgress * 100).toInt().coerceIn(0, 100),
                totalCount = 100,
                hasMembers = true,
            )
            GoalProgressMode.MILESTONES -> {
                val list = milestones.filter { it.goalId == goal.id }
                if (list.isEmpty()) {
                    GoalProgressResult(null, 0, 0, hasMembers = false)
                } else {
                    val done = list.count { it.isCompleted }
                    GoalProgressResult(done.toFloat() / list.size, done, list.size, hasMembers = true)
                }
            }
            GoalProgressMode.LINKED_TASKS -> {
                val linked = tasks.filter { it.goalId == goal.id && it.status != TaskStatus.TRASHED }
                if (linked.isEmpty()) {
                    GoalProgressResult(null, 0, 0, hasMembers = false)
                } else {
                    val done = linked.count { it.status == TaskStatus.COMPLETED }
                    GoalProgressResult(done.toFloat() / linked.size, done, linked.size, hasMembers = true)
                }
            }
        }
    }

    fun computeLocalReport(
        tasks: List<TaskEntity>,
        occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
        goals: List<GoalEntity>,
        milestones: List<MilestoneEntity>,
        language: AppLanguage,
        today: CivilDate = CivilDate.today(),
    ): LocalReportSummary {
        val validTaskIds = tasks.filter { it.status != TaskStatus.TRASHED }.map { it.id }.toSet()
        val weekAgoMillis = System.currentTimeMillis() - 7L * 24L * 3600L * 1000L

        val completedTasks7d = tasks.count {
            it.status == TaskStatus.COMPLETED && (it.completedAtMillis ?: 0L) >= weekAgoMillis
        }
        val completedOcc7d = occurrenceCompletions.count {
            it.taskId in validTaskIds && it.completedAtMillis >= weekAgoMillis
        }

        val monthStartEpochDay = if (language == AppLanguage.FA) {
            val j = today.toJalali()
            CivilDate.fromJalali(j.year, j.month, 1).epochDay
        } else {
            val g = today.toGregorian()
            CivilDate.fromGregorian(g.year, g.month, 1).epochDay
        }
        val monthStartMillis = JalaliCalendar.toLocalEpochMillis(monthStartEpochDay, 0, null)

        val completedTasksMonth = tasks.count {
            it.status == TaskStatus.COMPLETED && (it.completedAtMillis ?: 0L) >= monthStartMillis
        }
        val completedOccMonth = occurrenceCompletions.count {
            it.taskId in validTaskIds && it.completedAtMillis >= monthStartMillis
        }

        val activeGoals = goals.filter { it.status == GoalStatus.ACTIVE }
        val progressValues = activeGoals.mapNotNull { g ->
            computeGoalProgress(g, milestones, tasks).fraction
        }
        val avgPercent = if (progressValues.isEmpty()) null else ((progressValues.average() * 100).toInt())

        // Build per-epochDay completion counts from real local completions
        val completionsByDay = mutableMapOf<Long, Int>()
        val zoneId = TimeZone.getDefault().id
        tasks.filter { it.status == TaskStatus.COMPLETED }.forEach { t ->
            val day = t.completedAtMillis?.let { millis ->
                epochDayFromMillis(millis, zoneId)
            } ?: t.dueEpochDay
            if (day != null) {
                completionsByDay[day] = (completionsByDay[day] ?: 0) + 1
            }
        }
        occurrenceCompletions.filter { it.taskId in validTaskIds }.forEach { occ ->
            completionsByDay[occ.occurrenceEpochDay] = (completionsByDay[occ.occurrenceEpochDay] ?: 0) + 1
        }

        // Last 7 days bar chart data (oldest .. today)
        val last7Series = (-6L..0L).map { offset ->
            val d = today.epochDay + offset
            d to (completionsByDay[d] ?: 0)
        }

        // Streak ending today or yesterday
        var streak = 0
        var checkDay = if ((completionsByDay[today.epochDay] ?: 0) > 0) today.epochDay else today.epochDay - 1L
        while ((completionsByDay[checkDay] ?: 0) > 0 && streak < 365) {
            streak++
            checkDay--
        }

        // Most productive weekday across all completions
        val weekdayCounts = mutableMapOf<Int, Int>()
        completionsByDay.forEach { (epochDay, count) ->
            val iso = CivilDate(epochDay).isoDayOfWeek()
            weekdayCounts[iso] = (weekdayCounts[iso] ?: 0) + count
        }
        val bestWeekday = weekdayCounts.maxByOrNull { it.value }?.key

        // Weekly completion rate: tasks completed in last 7d vs non-trashed active+completed due this 7d window
        val weekStartDay = today.epochDay - 6L
        val scheduledLast7 = tasks.count {
            it.status != TaskStatus.TRASHED && it.dueEpochDay != null && it.dueEpochDay in weekStartDay..today.epochDay
        }
        val doneLast7 = completedTasks7d + completedOcc7d
        val totalWeekDenominator = scheduledLast7.coerceAtLeast(doneLast7)
        val weeklyRate = if (totalWeekDenominator == 0) null else ((doneLast7 * 100f / totalWeekDenominator).toInt().coerceIn(0, 100))

        return LocalReportSummary(
            completedLast7Days = doneLast7,
            completedThisMonth = completedTasksMonth + completedOccMonth,
            activeGoalsCount = activeGoals.size,
            averageGoalProgressPercent = avgPercent,
            currentStreakDays = streak,
            bestWeekdayIso = bestWeekday,
            weeklyCompletionRatePercent = weeklyRate,
            last7DaysSeries = last7Series,
        )
    }

    private fun epochDayFromMillis(millis: Long, zoneId: String): Long {
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply { timeInMillis = millis }
        return CivilDate.fromGregorian(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH),
        ).epochDay
    }

    suspend fun createGoalFromTemplate(templateType: String, language: AppLanguage) {
        val isFa = language == AppLanguage.FA
        val today = CivilDate.today()
        val goalId = UUID.randomUUID().toString()
        when (templateType) {
            "WEEKLY_REVIEW" -> {
                val goal = GoalEntity(
                    id = goalId,
                    title = if (isFa) "مرور هفتگی منظم" else "Consistent Weekly Review",
                    description = if (isFa) "بازبینی صندوق ورودی، عقب‌افتاده‌ها و برنامه‌ریزی هفتهٔ پیش‌رو" else "Clear inbox, review overdue items, and plan the week ahead",
                    category = if (isFa) "بهره‌وری" else "Productivity",
                    targetEpochDay = today.plusDays(28).epochDay,
                    progressMode = GoalProgressMode.LINKED_TASKS,
                    colorKey = "INDIGO",
                )
                dao.upsertGoal(goal)
                val stepTitles = if (isFa) {
                    listOf("پاک‌سازی صندوق ورودی", "بررسی کارهای عقب‌افتاده", "انتخاب ۳ اولویت هفتهٔ جدید")
                } else {
                    listOf("Clear inbox tasks", "Review overdue items", "Pick top 3 priorities for next week")
                }
                stepTitles.forEachIndexed { idx, t ->
                    saveTask(
                        TaskEntity(
                            id = UUID.randomUUID().toString(),
                            title = t,
                            dueEpochDay = today.plusDays(idx.toLong()).epochDay,
                            priority = TaskPriority.MEDIUM,
                            goalId = goalId,
                            project = if (isFa) "مرور هفتگی" else "Weekly Review",
                        )
                    )
                }
            }
            "FITNESS" -> {
                val goal = GoalEntity(
                    id = goalId,
                    title = if (isFa) "تندرستی و تحرک روزانه" else "Daily Movement & Fitness",
                    description = if (isFa) "۳۰ دقیقه پیاده‌روی یا تمرین منظم" else "30 minutes of daily movement and stretching",
                    category = if (isFa) "سلامت" else "Health",
                    targetEpochDay = today.plusDays(30).epochDay,
                    progressMode = GoalProgressMode.MILESTONES,
                    colorKey = "TEAL",
                )
                dao.upsertGoal(goal)
                val ms = if (isFa) {
                    listOf("هفتهٔ اول: ۳ جلسه تمرین", "هفتهٔ دوم: تنظیم برنامهٔ خواب", "هفتهٔ سوم: ۴ جلسه تمرین", "جمع‌بندی ماه")
                } else {
                    listOf("Week 1: 3 active sessions", "Week 2: Steady sleep schedule", "Week 3: 4 active sessions", "Monthly check-in")
                }
                ms.forEachIndexed { idx, title -> addMilestone(goalId, title, idx) }
            }
            else -> {
                val goal = GoalEntity(
                    id = goalId,
                    title = if (isFa) "یادگیری مهارت تخصصی" else "Master a Core Skill",
                    description = if (isFa) "مطالعهٔ عمیق و انجام تمرین عملی" else "Focused study blocks and hands-on practice",
                    category = if (isFa) "آموزش" else "Learning",
                    targetEpochDay = today.plusDays(45).epochDay,
                    progressMode = GoalProgressMode.MILESTONES,
                    colorKey = "AMBER",
                )
                dao.upsertGoal(goal)
                val ms = if (isFa) {
                    listOf("تعیین منابع اصلی", "ساخت نخستین پروژهٔ تمرینی", "مرور و یادداشت‌برداری")
                } else {
                    listOf("Select core study resources", "Build first practice mini-project", "Synthesize notes & review")
                }
                ms.forEachIndexed { idx, title -> addMilestone(goalId, title, idx) }
            }
        }
    }

    suspend fun loadSampleDataset(language: AppLanguage) {
        clearSampleDataset()
        val isFa = language == AppLanguage.FA
        val today = CivilDate.today()
        val goal1Id = "sample-goal-1"
        val goal2Id = "sample-goal-2"

        dao.upsertGoal(
            GoalEntity(
                id = goal1Id,
                title = if (isFa) "ساخت عادت برنامه‌ریزی روزانه" else "Build Daily Planning Habit",
                description = if (isFa) "نظم‌دهی کارها و مرور تقویم در آغاز روز" else "Organize daily focus and review calendar each morning",
                category = if (isFa) "رشد فردی" else "Personal Growth",
                targetEpochDay = today.plusDays(30).epochDay,
                progressMode = GoalProgressMode.MILESTONES,
                colorKey = "TEAL",
                isSampleData = true,
            )
        )
        addMilestone(goal1Id, if (isFa) "ثبت برنامهٔ ۳ روز پیاپی" else "Plan 3 consecutive days", 0)
        addMilestone(goal1Id, if (isFa) "مرتب‌سازی صندوق ورودی" else "Empty the inbox", 1)

        dao.upsertGoal(
            GoalEntity(
                id = goal2Id,
                title = if (isFa) "تحویل پروژهٔ پاییزی" else "Autumn Project Delivery",
                description = if (isFa) "تکمیل مراحل طراحی، پیاده‌سازی و مستندسازی" else "Complete design, implementation, and documentation",
                category = if (isFa) "کار" else "Work",
                targetEpochDay = today.plusDays(14).epochDay,
                progressMode = GoalProgressMode.LINKED_TASKS,
                colorKey = "INDIGO",
                isSampleData = true,
            )
        )

        val sampleTasks = listOf(
            TaskEntity(
                id = "sample-task-1",
                title = if (isFa) "مرور برنامهٔ امروز و اولویت‌بندی" else "Review today's agenda & priorities",
                description = if (isFa) "۳ کار کلیدی امروز را مشخص کن." else "Identify top 3 high-impact tasks.",
                dueEpochDay = today.epochDay,
                dueTimeMinutes = 9 * 60 + 30,
                priority = TaskPriority.HIGH,
                goalId = goal1Id,
                project = if (isFa) "روزانه" else "Daily",
                tagsCsv = if (isFa) "برنامه, تمرکز" else "focus, morning",
                recurrenceJson = RecurrenceRule(
                    frequency = RecurrenceFrequency.DAILY,
                    interval = 1,
                ).toJson(),
                isSampleData = true,
            ),
            TaskEntity(
                id = "sample-task-2",
                title = if (isFa) "آماده‌سازی ارائهٔ تیمی" else "Prepare team design walkthrough",
                dueEpochDay = today.epochDay,
                dueTimeMinutes = 14 * 60,
                estimatedMinutes = 45,
                priority = TaskPriority.URGENT,
                goalId = goal2Id,
                project = if (isFa) "پروژه" else "Work",
                isSampleData = true,
            ),
            TaskEntity(
                id = "sample-task-3",
                title = if (isFa) "پیگیری فاکتور ماه گذشته" else "Follow up on last month's invoice",
                dueEpochDay = today.minusDays(1).epochDay,
                priority = TaskPriority.MEDIUM,
                isSampleData = true,
            ),
            TaskEntity(
                id = "sample-task-4",
                title = if (isFa) "خرید کتاب طراحی محصول" else "Pick up product design book",
                dueEpochDay = null, // Inbox
                priority = TaskPriority.LOW,
                isSampleData = true,
            ),
        )
        sampleTasks.forEach { saveTask(it) }
    }

    suspend fun clearSampleDataset() {
        dao.deleteSampleTasks()
        dao.deleteSampleGoals()
    }
}
