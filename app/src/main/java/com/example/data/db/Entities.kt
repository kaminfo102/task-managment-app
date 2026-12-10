package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class TaskPriority(val weight: Int) {
    LOW(0),
    MEDIUM(1),
    HIGH(2),
    URGENT(3),
}

@Serializable
enum class TaskStatus {
    ACTIVE,
    IN_PROGRESS,
    COMPLETED,
    ARCHIVED,
    TRASHED,
}

@Serializable
enum class GoalStatus {
    ACTIVE,
    COMPLETED,
    ARCHIVED,
}

@Serializable
enum class GoalProgressMode {
    MANUAL,
    MILESTONES,
    LINKED_TASKS,
}

@Serializable
enum class RecurrenceExceptionType {
    SKIPPED,
    OVERRIDE,
}

@Serializable
@Entity(
    tableName = "goals",
    indices = [Index("status")],
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val category: String = "",
    val targetEpochDay: Long? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val progressMode: GoalProgressMode = GoalProgressMode.MILESTONES,
    val manualProgress: Float = 0f,
    val colorKey: String = "TEAL",
    val isSampleData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("goalId")],
)
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val completedAtMillis: Long? = null,
)

@Serializable
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [
        Index("dueEpochDay"),
        Index("status"),
        Index("goalId"),
        Index("title"),
    ],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    /** Timezone-independent civil date (epochDay). Null means Inbox (no due date). */
    val dueEpochDay: Long? = null,
    /** Minutes from 00:00 (0..1439). Null means All-Day task. */
    val dueTimeMinutes: Int? = null,
    /** Original timezone ID preserved for timed tasks */
    val dueZoneId: String? = null,
    val estimatedMinutes: Int? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.ACTIVE,
    val completedAtMillis: Long? = null,
    val goalId: String? = null,
    val project: String = "",
    val tagsCsv: String = "",
    val recurrenceJson: String? = null,
    /** Minutes before due time for local reminder (0 = at due time, 15, 60). Null = no reminder. */
    val reminderMinutesBefore: Int? = null,
    val isSampleData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "task_checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("taskId")],
)
data class TaskChecklistItemEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
@Entity(
    tableName = "task_occurrence_completions",
    primaryKeys = ["taskId", "occurrenceEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("occurrenceEpochDay")],
)
data class TaskOccurrenceCompletionEntity(
    val taskId: String,
    val occurrenceEpochDay: Long,
    val completedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "recurrence_exceptions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("taskId"), Index("occurrenceEpochDay")],
)
data class RecurrenceExceptionEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val occurrenceEpochDay: Long,
    val exceptionType: RecurrenceExceptionType,
    val overrideTitle: String? = null,
    val overrideEpochDay: Long? = null,
    val overrideTimeMinutes: Int? = null,
)

@Serializable
@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("taskId")],
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val originalName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val storageFileName: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
