package com.example.core.cloud

import androidx.annotation.Keep
import com.example.data.db.GoalEntity
import com.example.data.db.GoalProgressMode
import com.example.data.db.TaskEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phoneNumber: String? = null,
    val roleTitle: String? = null,
    val bio: String? = null,
    val avatarColorIndex: Long = 0L,
    val language: String = "FA",
    val themeMode: String = "LIGHT",
    val accentPalette: String = "MINT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "displayName" to displayName.take(80),
            "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
            "phoneNumber" to phoneNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
            "roleTitle" to roleTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "bio" to bio?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            "avatarColorIndex" to avatarColorIndex.coerceIn(0L, 10L),
            "language" to (if (language == "EN") "EN" else "FA"),
            "themeMode" to (if (themeMode in listOf("LIGHT", "DARK", "SYSTEM")) themeMode else "LIGHT"),
            "accentPalette" to (if (accentPalette in listOf("MINT", "INDIGO", "TEAL", "CORAL", "AMBER")) accentPalette else "MINT"),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any?> = mapOf(
        "displayName" to displayName.take(80),
        "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
        "phoneNumber" to phoneNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
        "roleTitle" to roleTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
        "bio" to bio?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
        "avatarColorIndex" to avatarColorIndex.coerceIn(0L, 10L),
        "language" to (if (language == "EN") "EN" else "FA"),
        "themeMode" to (if (themeMode in listOf("LIGHT", "DARK", "SYSTEM")) themeMode else "LIGHT"),
        "accentPalette" to (if (accentPalette in listOf("MINT", "INDIGO", "TEAL", "CORAL", "AMBER")) accentPalette else "MINT"),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CloudTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = TaskStatus.ACTIVE.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val dueEpochDay: Long? = null,
    val dueTimeMinutes: Long? = null,
    val goalId: String? = null,
    val estimatedMinutes: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "title" to title.trim().ifEmpty { "Task" }.take(200),
            "description" to description.take(2000),
            "status" to (enumValues<TaskStatus>().firstOrNull { it.name == status } ?: TaskStatus.ACTIVE).name,
            "priority" to (enumValues<TaskPriority>().firstOrNull { it.name == priority } ?: TaskPriority.MEDIUM).name,
            "dueEpochDay" to dueEpochDay,
            "dueTimeMinutes" to dueTimeMinutes?.coerceIn(0L, 1439L),
            "goalId" to goalId?.takeIf { it.isNotBlank() }?.take(128),
            "estimatedMinutes" to estimatedMinutes?.coerceIn(1L, 1440L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any?> = mapOf(
        "title" to title.trim().ifEmpty { "Task" }.take(200),
        "description" to description.take(2000),
        "status" to (enumValues<TaskStatus>().firstOrNull { it.name == status } ?: TaskStatus.ACTIVE).name,
        "priority" to (enumValues<TaskPriority>().firstOrNull { it.name == priority } ?: TaskPriority.MEDIUM).name,
        "dueEpochDay" to dueEpochDay,
        "dueTimeMinutes" to dueTimeMinutes?.coerceIn(0L, 1439L),
        "goalId" to goalId?.takeIf { it.isNotBlank() }?.take(128),
        "estimatedMinutes" to estimatedMinutes?.coerceIn(1L, 1440L),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toLocalEntity(): TaskEntity = TaskEntity(
        id = id,
        title = title.ifBlank { "Task" },
        description = description,
        status = enumValues<TaskStatus>().firstOrNull { it.name == status } ?: TaskStatus.ACTIVE,
        priority = enumValues<TaskPriority>().firstOrNull { it.name == priority } ?: TaskPriority.MEDIUM,
        dueEpochDay = dueEpochDay,
        dueTimeMinutes = dueTimeMinutes?.toInt(),
        goalId = goalId,
        estimatedMinutes = estimatedMinutes?.toInt(),
    )

    companion object {
        fun fromLocal(entity: TaskEntity, uid: String): CloudTask = CloudTask(
            id = entity.id,
            userId = uid,
            title = entity.title.trim().ifEmpty { "Task" }.take(200),
            description = entity.description.take(2000),
            status = entity.status.name,
            priority = entity.priority.name,
            dueEpochDay = entity.dueEpochDay,
            dueTimeMinutes = entity.dueTimeMinutes?.toLong(),
            goalId = entity.goalId,
            estimatedMinutes = entity.estimatedMinutes?.toLong(),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val progressMode: String = GoalProgressMode.MILESTONES.name,
    val manualProgress: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifEmpty { "Goal" }.take(160),
        "description" to description.take(1000),
        "category" to category.take(80),
        "progressMode" to (enumValues<GoalProgressMode>().firstOrNull { it.name == progressMode } ?: GoalProgressMode.MILESTONES).name,
        "manualProgress" to manualProgress.coerceIn(0.0, 1.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().ifEmpty { "Goal" }.take(160),
        "description" to description.take(1000),
        "category" to category.take(80),
        "progressMode" to (enumValues<GoalProgressMode>().firstOrNull { it.name == progressMode } ?: GoalProgressMode.MILESTONES).name,
        "manualProgress" to manualProgress.coerceIn(0.0, 1.0),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toLocalEntity(): GoalEntity = GoalEntity(
        id = id,
        title = title.ifBlank { "Goal" },
        description = description,
        category = category,
        progressMode = enumValues<GoalProgressMode>().firstOrNull { it.name == progressMode } ?: GoalProgressMode.MILESTONES,
        manualProgress = manualProgress.toFloat().coerceIn(0f, 1f),
    )

    companion object {
        fun fromLocal(entity: GoalEntity, uid: String): CloudGoal = CloudGoal(
            id = entity.id,
            userId = uid,
            title = entity.title.trim().ifEmpty { "Goal" }.take(160),
            description = entity.description.take(1000),
            category = entity.category.take(80),
            progressMode = entity.progressMode.name,
            manualProgress = entity.manualProgress.toDouble().coerceIn(0.0, 1.0),
        )
    }
}
