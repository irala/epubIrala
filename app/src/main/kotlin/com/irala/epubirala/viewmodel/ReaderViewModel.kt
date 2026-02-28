package com.irala.epubirala.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.irala.epubirala.EpubIralaApp
import com.irala.epubirala.data.db.entities.Book
import com.irala.epubirala.data.db.entities.Bookmark
import com.irala.epubirala.data.db.entities.Note
import com.irala.epubirala.data.db.entities.ReadingPosition
import com.irala.epubirala.repository.BookRepository
import com.irala.epubirala.repository.BookmarkRepository
import com.irala.epubirala.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class ReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val db       = (application as EpubIralaApp).database
    private val bookRepo = BookRepository(db.bookDao())
    private val bmRepo   = BookmarkRepository(db.bookmarkDao())
    private val noteRepo = NoteRepository(db.noteDao())
    private val posDao   = db.readingPositionDao()

    // ── Book state ────────────────────────────────────────────────────────────
    private val _book = MutableStateFlow<Book?>(null)
    val book: StateFlow<Book?> = _book.asStateFlow()

    private val _spineItems = MutableStateFlow<List<String>>(emptyList())
    val spineItems: StateFlow<List<String>> = _spineItems.asStateFlow()

    // ── Chapter navigation ────────────────────────────────────────────────────
    private val _currentChapterIndex = MutableStateFlow(0)
    val currentChapterIndex: StateFlow<Int> = _currentChapterIndex.asStateFlow()

    private val _scrollProgress = MutableStateFlow(0f)
    val scrollProgress: StateFlow<Float> = _scrollProgress.asStateFlow()

    // ── Bookmarks ─────────────────────────────────────────────────────────────
    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _isCurrentChapterBookmarked = MutableStateFlow(false)
    val isCurrentChapterBookmarked: StateFlow<Boolean> = _isCurrentChapterBookmarked.asStateFlow()

    // ── Notes ─────────────────────────────────────────────────────────────────
    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    // ─────────────────────────────────────────────────────────────────────────

    fun loadBook(bookId: String) {
        viewModelScope.launch {
            val b = bookRepo.getBookById(bookId) ?: return@launch
            _book.value = b

            val spine = try {
                Json.decodeFromString<List<String>>(b.spineItems)
            } catch (_: Exception) { emptyList() }
            _spineItems.value = spine

            // Restore last reading position
            val pos = posDao.getPosition(bookId)
            _currentChapterIndex.value = pos?.chapterIndex ?: 0
            _scrollProgress.value      = pos?.scrollProgress ?: 0f

            // Observe bookmarks
            launch {
                bmRepo.getBookmarksForBook(bookId).collect { list ->
                    _bookmarks.value = list
                    _isCurrentChapterBookmarked.value =
                        list.any { it.chapterIndex == _currentChapterIndex.value }
                }
            }

            // Observe notes
            launch {
                noteRepo.getNotesForBook(bookId).collect { _notes.value = it }
            }
        }
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    fun goToPreviousChapter() {
        if (_currentChapterIndex.value > 0) {
            _currentChapterIndex.value--
            _scrollProgress.value = 0f
            onChapterChanged()
        }
    }

    fun goToNextChapter() {
        if (_currentChapterIndex.value < _spineItems.value.size - 1) {
            _currentChapterIndex.value++
            _scrollProgress.value = 0f
            onChapterChanged()
        }
    }

    fun goToChapter(index: Int) {
        val clamped = index.coerceIn(0, (_spineItems.value.size - 1).coerceAtLeast(0))
        _currentChapterIndex.value = clamped
        _scrollProgress.value = 0f
        onChapterChanged()
    }

    private fun onChapterChanged() {
        _isCurrentChapterBookmarked.value =
            _bookmarks.value.any { it.chapterIndex == _currentChapterIndex.value }
        savePosition()
    }

    // ── Scroll position ───────────────────────────────────────────────────────

    fun onScrollProgressChanged(progress: Float) {
        _scrollProgress.value = progress
        savePosition()
    }

    private fun savePosition() {
        val bookId = _book.value?.id ?: return
        viewModelScope.launch {
            posDao.upsertPosition(
                ReadingPosition(
                    bookId         = bookId,
                    chapterIndex   = _currentChapterIndex.value,
                    scrollProgress = _scrollProgress.value
                )
            )
        }
    }

    // ── Bookmarks ─────────────────────────────────────────────────────────────

    fun toggleBookmark() {
        val bookId  = _book.value?.id ?: return
        val chapter = _currentChapterIndex.value
        val spine   = _spineItems.value

        viewModelScope.launch {
            if (_isCurrentChapterBookmarked.value) {
                bmRepo.deleteBookmarkForChapter(bookId, chapter)
            } else {
                val title = spine.getOrNull(chapter)
                    ?.substringAfterLast('/')
                    ?.removeSuffix(".xhtml")
                    ?.removeSuffix(".html")
                    ?: "Chapter ${chapter + 1}"
                bmRepo.insertBookmark(
                    Bookmark(
                        bookId       = bookId,
                        chapterIndex = chapter,
                        chapterTitle = title,
                        createdAt    = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch { bmRepo.deleteBookmark(bookmark) }
    }

    // ── Notes ─────────────────────────────────────────────────────────────────

    fun addNote(text: String) {
        val bookId = _book.value?.id ?: return
        viewModelScope.launch {
            noteRepo.insertNote(
                Note(
                    bookId       = bookId,
                    chapterIndex = _currentChapterIndex.value,
                    progress     = _scrollProgress.value,
                    text         = text,
                    createdAt    = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch { noteRepo.deleteNote(note) }
    }

    // ── Chapter file path ─────────────────────────────────────────────────────

    /** Returns the file:// URL for the current chapter's extracted HTML/XHTML. */
    fun currentChapterFileUrl(): String? {
        val b     = _book.value ?: return null
        val spine = _spineItems.value
        val href  = spine.getOrNull(_currentChapterIndex.value) ?: return null
        return "file://${b.extractedPath}/$href"
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
            ReaderViewModel(application) as T
    }
}
