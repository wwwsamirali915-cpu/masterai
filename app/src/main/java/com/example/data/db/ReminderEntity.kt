package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReminderKind {
    REMINDER,
    ALARM,
    TIMER
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val triggerAtMillis: Long,
    val kind: String = ReminderKind.REMINDER.name,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
