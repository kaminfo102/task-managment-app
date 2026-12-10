package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RoozchinDao {

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis DESC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Upsert
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE isSampleData = 1")
    suspend fun deleteSampleTasks()

    // Checklist items
    @Query("SELECT * FROM task_checklist_items ORDER BY sortOrder ASC")
    fun observeAllChecklistItems(): Flow<List<TaskChecklistItemEntity>>

    @Query("SELECT * FROM task_checklist_items ORDER BY sortOrder ASC")
    suspend fun getAllChecklistItemsOnce(): List<TaskChecklistItemEntity>

    @Query("SELECT * FROM task_checklist_items WHERE taskId = :taskId ORDER BY sortOrder ASC")
    suspend fun getChecklistForTask(taskId: String): List<TaskChecklistItemEntity>

    @Upsert
    suspend fun upsertChecklistItem(item: TaskChecklistItemEntity)

    @Upsert
    suspend fun upsertChecklistItems(items: List<TaskChecklistItemEntity>)

    @Query("DELETE FROM task_checklist_items WHERE id = :id")
    suspend fun deleteChecklistItemById(id: String)

    @Query("DELETE FROM task_checklist_items WHERE taskId = :taskId")
    suspend fun deleteChecklistForTask(taskId: String)

    // Occurrence completions (idempotent via IGNORE on composite PK)
    @Query("SELECT * FROM task_occurrence_completions")
    fun observeAllOccurrenceCompletions(): Flow<List<TaskOccurrenceCompletionEntity>>

    @Query("SELECT * FROM task_occurrence_completions")
    suspend fun getAllOccurrenceCompletionsOnce(): List<TaskOccurrenceCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOccurrenceCompletionIdempotent(entry: TaskOccurrenceCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOccurrenceCompletions(entries: List<TaskOccurrenceCompletionEntity>)

    @Query("DELETE FROM task_occurrence_completions WHERE taskId = :taskId AND occurrenceEpochDay = :epochDay")
    suspend fun deleteOccurrenceCompletion(taskId: String, epochDay: Long)

    // Recurrence exceptions
    @Query("SELECT * FROM recurrence_exceptions")
    fun observeAllRecurrenceExceptions(): Flow<List<RecurrenceExceptionEntity>>

    @Query("SELECT * FROM recurrence_exceptions")
    suspend fun getAllRecurrenceExceptionsOnce(): List<RecurrenceExceptionEntity>

    @Upsert
    suspend fun upsertRecurrenceException(exception: RecurrenceExceptionEntity)

    @Upsert
    suspend fun upsertRecurrenceExceptions(exceptions: List<RecurrenceExceptionEntity>)

    // Goals & Milestones
    @Query("SELECT * FROM goals ORDER BY createdAtMillis DESC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY createdAtMillis DESC")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Upsert
    suspend fun upsertGoal(goal: GoalEntity)

    @Upsert
    suspend fun upsertGoals(goals: List<GoalEntity>)

    @Query("DELETE FROM goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: String)

    @Query("DELETE FROM goals WHERE isSampleData = 1")
    suspend fun deleteSampleGoals()

    @Query("SELECT * FROM milestones ORDER BY sortOrder ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones ORDER BY sortOrder ASC")
    suspend fun getAllMilestonesOnce(): List<MilestoneEntity>

    @Upsert
    suspend fun upsertMilestone(milestone: MilestoneEntity)

    @Upsert
    suspend fun upsertMilestones(milestones: List<MilestoneEntity>)

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: String)

    // Attachments
    @Query("SELECT * FROM attachments ORDER BY createdAtMillis DESC")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAtMillis DESC")
    suspend fun getAllAttachmentsOnce(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE taskId = :taskId")
    suspend fun getAttachmentsForTask(taskId: String): List<AttachmentEntity>

    @Upsert
    suspend fun upsertAttachment(attachment: AttachmentEntity)

    @Upsert
    suspend fun upsertAttachments(attachments: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: String)

    // Clear & Atomic Restore
    @Query("DELETE FROM attachments")
    suspend fun clearAttachments()

    @Query("DELETE FROM recurrence_exceptions")
    suspend fun clearRecurrenceExceptions()

    @Query("DELETE FROM task_occurrence_completions")
    suspend fun clearOccurrenceCompletions()

    @Query("DELETE FROM task_checklist_items")
    suspend fun clearChecklistItems()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM milestones")
    suspend fun clearMilestones()

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    @Transaction
    suspend fun replaceAllDataAtomic(
        goals: List<GoalEntity>,
        milestones: List<MilestoneEntity>,
        tasks: List<TaskEntity>,
        checklistItems: List<TaskChecklistItemEntity>,
        occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
        recurrenceExceptions: List<RecurrenceExceptionEntity>,
        attachments: List<AttachmentEntity>,
    ) {
        clearAttachments()
        clearRecurrenceExceptions()
        clearOccurrenceCompletions()
        clearChecklistItems()
        clearTasks()
        clearMilestones()
        clearGoals()

        upsertGoals(goals)
        upsertMilestones(milestones)
        upsertTasks(tasks)
        upsertChecklistItems(checklistItems)
        insertOccurrenceCompletions(occurrenceCompletions)
        upsertRecurrenceExceptions(recurrenceExceptions)
        upsertAttachments(attachments)
    }
}
