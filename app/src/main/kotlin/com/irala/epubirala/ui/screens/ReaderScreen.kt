package com.irala.epubirala.ui.screens

import android.annotation.SuppressLint
import android.app.Application
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import com.irala.epubirala.R
import com.irala.epubirala.viewmodel.FontSize
import com.irala.epubirala.viewmodel.ReaderViewModel
import com.irala.epubirala.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    bookId: String,
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNotes: () -> Unit
) {
    val context = LocalContext.current
    val vm: ReaderViewModel = viewModel(
        factory = ReaderViewModel.Factory(context.applicationContext as Application)
    )

    LaunchedEffect(bookId) { vm.loadBook(bookId) }

    val book             by vm.book.collectAsState()
    val spineItems       by vm.spineItems.collectAsState()
    val chapterIndex     by vm.currentChapterIndex.collectAsState()
    val scrollProgress   by vm.scrollProgress.collectAsState()
    val isBookmarked     by vm.isCurrentChapterBookmarked.collectAsState()
    val settings         by settingsViewModel.settings.collectAsState()
    val chapterUrl        = vm.currentChapterFileUrl()

    // Handle "jump to chapter" requests coming back from Bookmarks/Notes screens
    val currentEntry = androidx.navigation.compose.currentBackStackEntryAsState()
    LaunchedEffect(currentEntry.value) {
        val jump = currentEntry.value?.savedStateHandle?.get<Int>("jumpToChapter")
        if (jump != null) {
            vm.goToChapter(jump)
            currentEntry.value?.savedStateHandle?.remove<Int>("jumpToChapter")
        }
    }

    // Add note dialog state
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteText       by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text     = book?.title ?: "",
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    // Bookmark toggle
                    IconButton(onClick = { vm.toggleBookmark() }) {
                        Icon(
                            imageVector   = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = stringResource(R.string.add_bookmark),
                            tint          = if (isBookmarked) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    // Bookmarks list
                    IconButton(onClick = onOpenBookmarks) {
                        Icon(Icons.Default.List, contentDescription = stringResource(R.string.bookmarks))
                    }
                    // Notes list
                    IconButton(onClick = onOpenNotes) {
                        Icon(Icons.Default.StickyNote2, contentDescription = stringResource(R.string.notes))
                    }
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                // Previous chapter
                IconButton(
                    onClick  = { vm.goToPreviousChapter() },
                    enabled  = chapterIndex > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous chapter")
                }

                // Chapter indicator
                Text(
                    text     = if (spineItems.isNotEmpty())
                                   stringResource(R.string.chapter_indicator, chapterIndex + 1, spineItems.size)
                               else "",
                    modifier = Modifier
                        .weight(2f)
                        .wrapContentWidth(Alignment.CenterHorizontally),
                    style    = MaterialTheme.typography.labelMedium
                )

                // Add note
                IconButton(
                    onClick  = { showNoteDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.NoteAdd, contentDescription = stringResource(R.string.add_note))
                }

                // Next chapter
                IconButton(
                    onClick  = { vm.goToNextChapter() },
                    enabled  = chapterIndex < spineItems.size - 1,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next chapter")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(padding)
        ) {
            if (chapterUrl != null) {
                EpubWebView(
                    url            = chapterUrl,
                    nightMode      = settings.nightMode,
                    fontSize       = settings.fontSize,
                    initialScroll  = scrollProgress,
                    onScrollChanged = { vm.onScrollProgressChanged(it) },
                    modifier       = Modifier.fillMaxSize()
                )
            } else if (book == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                Text(
                    text     = "No chapters found.",
                    modifier = Modifier.align(Alignment.Center),
                    style    = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }

    // Add note dialog
    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false; noteText = "" },
            title   = { Text(stringResource(R.string.add_note)) },
            text    = {
                OutlinedTextField(
                    value         = noteText,
                    onValueChange = { noteText = it },
                    placeholder   = { Text(stringResource(R.string.note_hint)) },
                    modifier      = Modifier.fillMaxWidth(),
                    minLines      = 3
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (noteText.isNotBlank()) vm.addNote(noteText.trim())
                    showNoteDialog = false
                    noteText = ""
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false; noteText = "" }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

// ── WebView composable ────────────────────────────────────────────────────────

private class ScrollJsInterface(private val onScroll: (Float) -> Unit) {
    @JavascriptInterface
    fun reportScroll(progress: Float) {
        onScroll(progress)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EpubWebView(
    url: String,
    nightMode: Boolean,
    fontSize: FontSize,
    initialScroll: Float,
    onScrollChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontSizePx = when (fontSize) {
        FontSize.SMALL  -> 14
        FontSize.MEDIUM -> 18
        FontSize.LARGE  -> 22
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    // Track the last URL/style combination to decide when to re-inject CSS
    var lastUrl by remember { mutableStateOf("") }

    // When night mode or font size changes, re-inject CSS without reloading
    LaunchedEffect(nightMode, fontSizePx) {
        webViewRef?.let { wv ->
            if (lastUrl == url) injectStyles(wv, nightMode, fontSizePx)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply {
                    javaScriptEnabled      = true
                    domStorageEnabled      = true
                    allowFileAccess        = true
                    mixedContentMode       = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    allowContentAccess     = true
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = true
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = true
                }
                addJavascriptInterface(
                    ScrollJsInterface { progress -> onScrollChanged(progress) },
                    "ScrollTracker"
                )
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        // Stay within EPUB files
                        val scheme = request.url.scheme ?: ""
                        return scheme != "file"
                    }

                    override fun onPageFinished(view: WebView, finishedUrl: String) {
                        injectStyles(view, nightMode, fontSizePx)
                        // Restore saved scroll position
                        if (initialScroll > 0f) {
                            val js = """
                                (function(){
                                  var h = document.body.scrollHeight - window.innerHeight;
                                  if(h > 0) window.scrollTo(0, h * $initialScroll);
                                })();
                            """.trimIndent()
                            view.evaluateJavascript(js, null)
                        }
                        // Attach scroll listener
                        val scrollJs = """
                            (function(){
                              window.addEventListener('scroll', function(){
                                var h = document.body.scrollHeight - window.innerHeight;
                                var p = h > 0 ? window.scrollY / h : 0;
                                ScrollTracker.reportScroll(p);
                              });
                            })();
                        """.trimIndent()
                        view.evaluateJavascript(scrollJs, null)
                    }
                }
                webViewRef = this
            }
        },
        update = { wv ->
            if (wv.url != url) {
                lastUrl = url
                wv.loadUrl(url)
            }
            webViewRef = wv
        }
    )
}

private fun injectStyles(webView: WebView, nightMode: Boolean, fontSizePx: Int) {
    val bg   = if (nightMode) "#121212" else "#FFFFFF"
    val fg   = if (nightMode) "#E0E0E0" else "#000000"
    val link = if (nightMode) "#BB86FC" else "#6200EE"
    val css  = """
        body {
            background-color: $bg !important;
            color: $fg !important;
            font-size: ${fontSizePx}px !important;
            line-height: 1.6 !important;
            margin: 16px !important;
            padding: 0 !important;
            font-family: Georgia, serif !important;
        }
        a { color: $link !important; }
        img { max-width: 100% !important; height: auto !important; }
    """.trimIndent()

    // Pass the CSS via a JSON-encoded string to avoid any injection risk from
    // special characters (quotes, backslashes, etc.) inside the CSS text.
    val cssJson = org.json.JSONObject.quote(css)
    val js = """
        (function(){
          var existing = document.getElementById('__epubirala_style__');
          if(existing) existing.remove();
          var s = document.createElement('style');
          s.id = '__epubirala_style__';
          s.type = 'text/css';
          s.innerHTML = $cssJson;
          document.head.appendChild(s);
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}
