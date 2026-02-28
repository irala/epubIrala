package com.irala.epubirala.epub

import android.content.ContentResolver
import android.net.Uri
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Parsed EPUB metadata returned by [EpubParser].
 * [spineItems] holds the relative hrefs of chapters in reading order.
 */
data class EpubMetadata(
    val title: String,
    val author: String,
    val spineItems: List<String>,
    val coverHref: String?
)

/**
 * Parses an EPUB file (which is a ZIP archive) to extract:
 * - Title and author from the OPF metadata
 * - Chapter hrefs in spine order from the OPF spine/manifest
 */
object EpubParser {

    /**
     * Parse metadata and spine from the EPUB at the given [uri].
     * Uses the system [ContentResolver] to open the stream.
     */
    fun parse(contentResolver: ContentResolver, uri: Uri): EpubMetadata {
        contentResolver.openInputStream(uri)?.use { stream ->
            return parseFromStream(stream)
        }
        return EpubMetadata("Unknown Title", "Unknown Author", emptyList(), null)
    }

    /**
     * Parse directly from an [InputStream] (useful in unit tests).
     */
    fun parseFromStream(stream: InputStream): EpubMetadata {
        // Buffer the entire zip in memory so we can do two passes:
        // first to find container.xml, second to find the OPF.
        val zipBytes = stream.readBytes()

        // --- Pass 1: find OPF path from META-INF/container.xml ---
        val opfPath = findOpfPath(zipBytes) ?: return EpubMetadata(
            "Unknown Title", "Unknown Author", emptyList(), null
        )

        // --- Pass 2: parse the OPF file ---
        return parseOpf(zipBytes, opfPath)
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun findOpfPath(zipBytes: ByteArray): String? {
        ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals("META-INF/container.xml", ignoreCase = true)) {
                    return parseContainerXml(zis)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return null
    }

    private fun parseContainerXml(stream: InputStream): String? {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(stream, null)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "rootfile") {
                return parser.getAttributeValue(null, "full-path")
            }
            event = parser.next()
        }
        return null
    }

    private fun parseOpf(zipBytes: ByteArray, opfPath: String): EpubMetadata {
        // The OPF may be in a subdirectory; chapter hrefs are relative to that dir.
        val opfDir = opfPath.substringBeforeLast('/', "")

        ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals(opfPath, ignoreCase = true)) {
                    return parseOpfXml(zis, opfDir)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return EpubMetadata("Unknown Title", "Unknown Author", emptyList(), null)
    }

    /**
     * Parse the OPF XML to extract title, author, cover href and the ordered
     * list of chapter hrefs from the spine.
     */
    private fun parseOpfXml(stream: InputStream, opfDir: String): EpubMetadata {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(stream, null)

        // manifest: id -> href
        val manifest = mutableMapOf<String, String>()
        // spine: ordered list of idrefs
        val spineIdrefs = mutableListOf<String>()
        var title = "Unknown Title"
        var author = "Unknown Author"
        var coverItemId: String? = null
        var coverMetaId: String? = null

        var inMetadata = false
        var inManifest = false
        var inSpine = false
        var captureTitle = false
        var captureAuthor = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name ?: ""
                    when {
                        tag == "metadata" -> inMetadata = true
                        tag == "manifest" -> { inManifest = true; inMetadata = false }
                        tag == "spine"    -> { inSpine = true; inManifest = false }

                        inMetadata && tag.endsWith("title") -> captureTitle = true
                        inMetadata && tag.endsWith("creator") -> captureAuthor = true
                        inMetadata && tag == "meta" -> {
                            val name = parser.getAttributeValue(null, "name")
                            if (name == "cover") {
                                coverMetaId = parser.getAttributeValue(null, "content")
                            }
                        }

                        inManifest && tag == "item" -> {
                            val id   = parser.getAttributeValue(null, "id") ?: ""
                            val href = parser.getAttributeValue(null, "href") ?: ""
                            val props = parser.getAttributeValue(null, "properties") ?: ""
                            val fullHref = if (opfDir.isNotEmpty()) "$opfDir/$href" else href
                            manifest[id] = fullHref
                            if (props.contains("cover-image")) coverItemId = id
                        }

                        inSpine && tag == "itemref" -> {
                            val idref = parser.getAttributeValue(null, "idref")
                            if (idref != null) spineIdrefs.add(idref)
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim() ?: ""
                    when {
                        captureTitle  && text.isNotEmpty() -> title  = text
                        captureAuthor && text.isNotEmpty() -> author = text
                    }
                }

                XmlPullParser.END_TAG -> {
                    val tag = parser.name ?: ""
                    when {
                        tag == "metadata" -> inMetadata = false
                        tag == "manifest" -> inManifest = false
                        tag == "spine"    -> inSpine    = false
                        tag.endsWith("title")   -> captureTitle  = false
                        tag.endsWith("creator") -> captureAuthor = false
                    }
                }
            }
            event = parser.next()
        }

        val spineHrefs = spineIdrefs.mapNotNull { manifest[it] }
        val coverHref  = manifest[coverItemId] ?: manifest[coverMetaId]

        return EpubMetadata(
            title      = title,
            author     = author,
            spineItems = spineHrefs,
            coverHref  = coverHref
        )
    }
}
