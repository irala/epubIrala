package com.irala.epubirala.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: String,
    val chapterIndex: Int,
    val progress: Float,   // 0.0–1.0 scroll position within chapter
    val text: String,
    val createdAt: Long
)
