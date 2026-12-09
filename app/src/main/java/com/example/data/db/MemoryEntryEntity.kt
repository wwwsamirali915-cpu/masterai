package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memory_entries")
data class MemoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,
    val content: String,
    val category: String = "Preference",
    val updatedAt: Long = System.currentTimeMillis()
)
