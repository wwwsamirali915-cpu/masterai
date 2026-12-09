package com.example.data.repository

import com.example.data.db.MasterDao
import com.example.data.db.MemoryEntryEntity
import com.example.data.db.ReminderEntity
import kotlinx.coroutines.flow.Flow

class MemoryRepository(private val dao: MasterDao) {
    val allMemories: Flow<List<MemoryEntryEntity>> = dao.getAllMemories()
    val allReminders: Flow<List<ReminderEntity>> = dao.getAllReminders()

    suspend fun addMemory(label: String, content: String, category: String = "Preference"): Long {
        return dao.insertMemory(
            MemoryEntryEntity(
                label = label.trim(),
                content = content.trim(),
                category = category.trim().ifEmpty { "Preference" }
            )
        )
    }

    suspend fun updateMemory(entry: MemoryEntryEntity) {
        dao.updateMemory(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteMemory(id: Int) {
        dao.deleteMemoryById(id)
    }

    suspend fun clearAllMemories() {
        dao.clearAllMemories()
    }

    suspend fun addReminder(reminder: ReminderEntity): Long {
        return dao.insertReminder(reminder)
    }

    suspend fun setReminderCompleted(id: Int, completed: Boolean) {
        dao.setReminderCompleted(id, completed)
    }

    suspend fun deleteReminder(id: Int) {
        dao.deleteReminderById(id)
    }
}
