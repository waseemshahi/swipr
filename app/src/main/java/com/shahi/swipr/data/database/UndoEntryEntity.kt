package com.shahi.swipr.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "undo_history")
data class UndoEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val mediaId: Long,
    val previousDecision: String,
    val newDecision: String,
    val timestamp: Long
)
