package com.irala.epubirala.epub

import android.content.ContentResolver
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Extracts the contents of an EPUB (ZIP) archive to the app's cache directory.
 * Each book gets its own directory: <cacheDir>/books/<bookId>/
 */
object EpubExtractor {

    /**
     * Extracts all entries in the EPUB at [uri] to a directory named [bookId]
     * inside [cacheDir]/books/.
     *
     * @return The absolute path to the extracted directory, or null on failure.
     */
    fun extract(
        contentResolver: ContentResolver,
        uri: Uri,
        cacheDir: File,
        bookId: String
    ): String? {
        val outDir = File(cacheDir, "books/$bookId")
        if (outDir.exists()) {
            // Already extracted – return cached path.
            return outDir.absolutePath
        }
        outDir.mkdirs()

        return try {
            contentResolver.openInputStream(uri)?.use { stream ->
                extractStream(stream, outDir)
            }
            outDir.absolutePath
        } catch (e: Exception) {
            outDir.deleteRecursively()
            null
        }
    }

    /**
     * Extract all entries from [stream] into [outDir].
     * Skips directory entries and sanitises entry names to prevent path traversal.
     */
    fun extractStream(stream: InputStream, outDir: File) {
        val outCanonical = outDir.canonicalPath
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val outFile = File(outDir, entry.name.replace('\\', '/'))
                    // Guard against path traversal: ensure the resolved path
                    // still lives inside outDir.
                    if (outFile.canonicalPath.startsWith(outCanonical + File.separator) ||
                        outFile.canonicalPath == outCanonical) {
                        outFile.parentFile?.mkdirs()
                        outFile.outputStream().use { zis.copyTo(it) }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    /**
     * Delete the extracted directory for a book when it is removed from the library.
     */
    fun deleteExtracted(cacheDir: File, bookId: String) {
        File(cacheDir, "books/$bookId").deleteRecursively()
    }
}
