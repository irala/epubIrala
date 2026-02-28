package com.irala.epubirala.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.irala.epubirala.EpubIralaApp
import com.irala.epubirala.data.db.entities.Book
import com.irala.epubirala.epub.EpubExtractor
import com.irala.epubirala.epub.EpubParser
import com.irala.epubirala.repository.BookRepository
import com.irala.epubirala.repository.BookmarkRepository
import com.irala.epubirala.repository.NoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val db         = (application as EpubIralaApp).database
    private val bookRepo   = BookRepository(db.bookDao())
    private val bmRepo     = BookmarkRepository(db.bookmarkDao())
    private val noteRepo   = NoteRepository(db.noteDao())

    val books: StateFlow<List<Book>> = bookRepo.getAllBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Import one or more EPUB URIs picked via the Storage Access Framework. */
    fun addBooks(uris: List<Uri>) {
        viewModelScope.launch {
            val app = getApplication<EpubIralaApp>()
            val resolver = app.contentResolver

            for (uri in uris) {
                // Take persistable permission so the URI survives across reboots.
                try {
                    resolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: SecurityException) {
                    android.util.Log.w("LibraryViewModel",
                        "Could not take persistable URI permission for $uri", e)
                }

                val metadata = EpubParser.parse(resolver, uri)
                val bookId   = UUID.randomUUID().toString()

                val extractedPath = EpubExtractor.extract(
                    resolver, uri, app.cacheDir, bookId
                ) ?: continue

                // Resolve cover path to an absolute file path if available.
                val coverPath = metadata.coverHref?.let {
                    java.io.File(extractedPath, it).takeIf { f -> f.exists() }?.absolutePath
                }

                val book = Book(
                    id            = bookId,
                    uri           = uri.toString(),
                    title         = metadata.title,
                    author        = metadata.author,
                    coverPath     = coverPath,
                    spineItems    = Json.encodeToString(metadata.spineItems),
                    extractedPath = extractedPath,
                    addedAt       = System.currentTimeMillis()
                )
                bookRepo.insertBook(book)
            }
        }
    }

    /** Remove a book and all its associated data from the library. */
    fun removeBook(book: Book) {
        viewModelScope.launch {
            bmRepo.deleteAllBookmarksForBook(book.id)
            noteRepo.deleteAllNotesForBook(book.id)
            db.readingPositionDao().deletePosition(book.id)
            bookRepo.deleteBook(book)
            EpubExtractor.deleteExtracted(
                getApplication<EpubIralaApp>().cacheDir, book.id
            )
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
            LibraryViewModel(application) as T
    }
}
