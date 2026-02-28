package com.irala.epubirala.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey val id: String,
    val uri: String,
    val title: String,
    val author: String,
    val coverPath: String?,
    val spineItems: String,       // JSON array of chapter hrefs
    val extractedPath: String,
    val addedAt: Long
)
