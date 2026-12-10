package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class RoozchinTypeConverters {
    @TypeConverter fun fromPriority(v: TaskPriority): String = v.name
    @TypeConverter fun toPriority(v: String): TaskPriority =
        runCatching { TaskPriority.valueOf(v) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter fun fromTaskStatus(v: TaskStatus): String = v.name
    @TypeConverter fun toTaskStatus(v: String): TaskStatus =
        runCatching { TaskStatus.valueOf(v) }.getOrDefault(TaskStatus.ACTIVE)

    @TypeConverter fun fromGoalStatus(v: GoalStatus): String = v.name
    @TypeConverter fun toGoalStatus(v: String): GoalStatus =
        runCatching { GoalStatus.valueOf(v) }.getOrDefault(GoalStatus.ACTIVE)

    @TypeConverter fun fromGoalProgressMode(v: GoalProgressMode): String = v.name
    @TypeConverter fun toGoalProgressMode(v: String): GoalProgressMode =
        runCatching { GoalProgressMode.valueOf(v) }.getOrDefault(GoalProgressMode.MILESTONES)

    @TypeConverter fun fromRecurrenceExceptionType(v: RecurrenceExceptionType): String = v.name
    @TypeConverter fun toRecurrenceExceptionType(v: String): RecurrenceExceptionType =
        runCatching { RecurrenceExceptionType.valueOf(v) }.getOrDefault(RecurrenceExceptionType.SKIPPED)
}

@Database(
    entities = [
        GoalEntity::class,
        MilestoneEntity::class,
        TaskEntity::class,
        TaskChecklistItemEntity::class,
        TaskOccurrenceCompletionEntity::class,
        RecurrenceExceptionEntity::class,
        AttachmentEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(RoozchinTypeConverters::class)
abstract class RoozchinDatabase : RoomDatabase() {
    abstract fun roozchinDao(): RoozchinDao

    companion object {
        const val DATABASE_NAME = "roozchin.db"

        @Volatile
        private var INSTANCE: RoozchinDatabase? = null

        fun getInstance(context: Context): RoozchinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoozchinDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { INSTANCE = it }
            }
        }
    }
}
