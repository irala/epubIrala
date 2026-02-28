package com.irala.epubirala.repository

import com.irala.epubirala.data.db.dao.BookmarkDao
import com.irala.epubirala.data.db.entities.Bookmark
import kotlinx.coroutines.flow.Flow

class BookmarkRepository(private val bookmarkDao: BookmarkDao) {

    fun getBookmarksForBook(bookId: String): Flow<List<Bookmark>> =
        bookmarkDao.getBookmarksForBook(bookId)

    suspend fun getBookmarkForChapter(bookId: String, chapterIndex: Int): Bookmark? =
        bookmarkDao.getBookmarkForChapter(bookId, chapterIndex)

    suspend fun insertBookmark(bookmark: Bookmark) = bookmarkDao.insertBookmark(bookmark)

    suspend fun deleteBookmark(bookmark: Bookmark) = bookmarkDao.deleteBookmark(bookmark)

    suspend fun deleteBookmarkForChapter(bookId: String, chapterIndex: Int) =
        bookmarkDao.deleteBookmarkForChapter(bookId, chapterIndex)

    suspend fun deleteAllBookmarksForBook(bookId: String) =
        bookmarkDao.deleteAllBookmarksForBook(bookId)
}
