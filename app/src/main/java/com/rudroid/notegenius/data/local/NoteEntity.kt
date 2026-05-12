package com.rudroid.notegenius.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val noteId: Int = 0,

    val title: String,
    val content: String,
    val summary: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val reminderTime: Long? = null,
    val isSynced: Boolean = false
)

data class UserSession(
    val userId: String,
    val email: String,
    val username: String
)
