package com.irala.epubirala.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_positions")
data class ReadingPosition(
    @PrimaryKey val bookId: String,
    val chapterIndex: Int,
    val scrollProgress: Float
)
