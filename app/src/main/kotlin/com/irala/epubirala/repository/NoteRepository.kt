package com.irala.epubirala.repository

import com.irala.epubirala.data.db.dao.NoteDao
import com.irala.epubirala.data.db.entities.Note
import kotlinx.coroutines.flow.Flow

class NoteRepository(private val noteDao: NoteDao) {

    fun getNotesForBook(bookId: String): Flow<List<Note>> =
        noteDao.getNotesForBook(bookId)

    suspend fun insertNote(note: Note) = noteDao.insertNote(note)

    suspend fun deleteNote(note: Note) = noteDao.deleteNote(note)

    suspend fun deleteAllNotesForBook(bookId: String) =
        noteDao.deleteAllNotesForBook(bookId)
}
