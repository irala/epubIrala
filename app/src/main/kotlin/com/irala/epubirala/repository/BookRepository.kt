package com.irala.epubirala.repository

import com.irala.epubirala.data.db.dao.BookDao
import com.irala.epubirala.data.db.entities.Book
import kotlinx.coroutines.flow.Flow

class BookRepository(private val bookDao: BookDao) {

    fun getAllBooks(): Flow<List<Book>> = bookDao.getAllBooks()

    suspend fun getBookById(id: String): Book? = bookDao.getBookById(id)

    suspend fun insertBook(book: Book) = bookDao.insertBook(book)

    suspend fun deleteBook(book: Book) = bookDao.deleteBook(book)

    suspend fun deleteBookById(id: String) = bookDao.deleteBookById(id)
}
