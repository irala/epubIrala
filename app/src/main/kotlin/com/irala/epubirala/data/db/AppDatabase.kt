package com.irala.epubirala.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.irala.epubirala.data.db.dao.BookDao
import com.irala.epubirala.data.db.dao.BookmarkDao
import com.irala.epubirala.data.db.dao.NoteDao
import com.irala.epubirala.data.db.dao.ReadingPositionDao
import com.irala.epubirala.data.db.entities.Book
import com.irala.epubirala.data.db.entities.Bookmark
import com.irala.epubirala.data.db.entities.Note
import com.irala.epubirala.data.db.entities.ReadingPosition

@Database(
    entities = [Book::class, Bookmark::class, Note::class, ReadingPosition::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun noteDao(): NoteDao
    abstract fun readingPositionDao(): ReadingPositionDao
}
