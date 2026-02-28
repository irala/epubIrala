# epubIrala

An Android EPUB reader app built with Kotlin, Jetpack Compose, and Material 3.

## Features

- **Library screen** — import one or more `.epub` files via the system file picker; books are listed with title, author, and chapter count. Long-press a book to remove it from the library.
- **Reader screen** — renders EPUB chapters in a WebView; navigate between chapters with prev/next buttons.
- **Bookmarks** — add/remove a bookmark for any chapter; browse all bookmarks and jump back to a chapter.
- **Notes** — attach a free-text note to your current reading position; browse and delete notes per book.
- **Reading position** — automatically saves and restores the chapter and scroll position across app restarts.
- **Night mode** — dark/light theme toggle in Settings.
- **Font size** — choose Small / Medium / Large in Settings.

## Requirements

| Item | Version |
|------|---------|
| Android Studio | Hedgehog (2023.1.1) or newer |
| Gradle | 8.9 (downloaded automatically via wrapper) |
| Android Gradle Plugin | 8.7.3 |
| Kotlin | 2.0.21 |
| Minimum SDK | 26 (Android 8.0) |
| Target SDK | 35 |

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/irala/epubIrala.git
cd epubIrala
```

### 2. Bootstrap the Gradle wrapper (first-time only)

The repository ships `gradlew` scripts and `gradle/wrapper/gradle-wrapper.properties`, but the
`gradle-wrapper.jar` binary is not checked in. Android Studio downloads it automatically when you
open the project. Alternatively, if you have Gradle 8.9 installed locally:

```bash
gradle wrapper
```

### 3. Open in Android Studio

1. Open **Android Studio**.
2. Choose **File → Open** and select the `epubIrala` directory.
3. Android Studio will sync Gradle and download all dependencies automatically.

### 4. Run the app

Connect an Android device (API 26+) or start an emulator, then click the **Run ▶** button or:

```bash
./gradlew :app:installDebug
```

## Build from the command line

```bash
# Debug build
./gradlew :app:assembleDebug

# Release build
./gradlew :app:assembleRelease

# Run unit tests
./gradlew :app:testDebugUnitTest
```

## Project Structure

```
epubIrala/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── kotlin/com/irala/epubirala/
│       │   │   ├── MainActivity.kt
│       │   │   ├── EpubIralaApp.kt          # Application class, Room DB init
│       │   │   ├── data/db/                 # Room entities, DAOs, AppDatabase
│       │   │   ├── epub/                    # EpubParser + EpubExtractor
│       │   │   ├── repository/              # Repository wrappers
│       │   │   ├── ui/                      # Compose screens, theme, navigation
│       │   │   └── viewmodel/               # AndroidViewModels
│       │   └── res/values/
│       └── test/                            # JVM unit tests (EpubParserTest)
├── gradle/
│   ├── libs.versions.toml                   # Version catalog
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts
└── settings.gradle.kts
```

## Architecture

- **EPUB rendering** — each EPUB is unzipped to the app's cache directory once on import. Chapters (XHTML/HTML) are loaded via `file://` URLs in a `WebView` wrapped in Compose `AndroidView`. CSS is injected at runtime to apply the night-mode and font-size settings.
- **Persistence** — [Room](https://developer.android.com/training/data-storage/room) database with four entities: `Book`, `Bookmark`, `Note`, `ReadingPosition`. Settings (theme, font size) are stored in [DataStore Preferences](https://developer.android.com/topic/libraries/architecture/datastore).
- **Storage Access Framework** — books are picked with `OpenMultipleDocuments` (`application/epub+zip`); `takePersistableUriPermission` is called so the URI remains accessible after a reboot.
- **Navigation** — Jetpack Navigation Compose with five destinations: Library, Settings, Reader, Bookmarks, Notes.