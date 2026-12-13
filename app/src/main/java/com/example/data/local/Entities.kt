package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object OwnerTypes {
    const val MAIN_ACTIVITY = "MAIN_ACTIVITY"
    const val DUOLINGO_SUB = "DUOLINGO_SUB"
}

@Entity(tableName = "main_activities")
data class MainActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val iconKey: String = "exercise",
    val accentKey: String = "coral",
    val targetMinutes: Int = 20,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val reminderMessage: String = "",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "duolingo_sub_activities")
data class DuolingoActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Language",
    val iconKey: String = "language",
    val accentKey: String = "emerald",
    val targetMinutes: Int = 15,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val reminderMessage: String = "",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "completion_logs",
    indices = [
        Index(value = ["ownerType", "ownerId", "dateKey"]),
        Index(value = ["dateKey"]),
    ],
)
data class CompletionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String,
    val ownerId: Long,
    val dateKey: String,
    val durationMinutes: Int? = null,
    val note: String = "",
    val completedAtMillis: Long = System.currentTimeMillis(),
)
