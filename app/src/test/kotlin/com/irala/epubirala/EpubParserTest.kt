package com.irala.epubirala

import com.irala.epubirala.epub.EpubParser
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Unit tests for [EpubParser] using in-memory ZIP streams – no Android SDK required.
 */
class EpubParserTest {

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Build a minimal in-memory EPUB (ZIP) with the given file entries. */
    private fun buildEpub(vararg entries: Pair<String, String>): ByteArrayInputStream {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            for ((name, content) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return ByteArrayInputStream(baos.toByteArray())
    }

    private val containerXml = """
        <?xml version="1.0"?>
        <container version="1.0"
            xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
          <rootfiles>
            <rootfile full-path="OEBPS/content.opf"
                      media-type="application/oebps-package+xml"/>
          </rootfiles>
        </container>
    """.trimIndent()

    private val opfXml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <package xmlns="http://www.idpf.org/2007/opf" version="3.0">
          <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
            <dc:title>Test Book</dc:title>
            <dc:creator>Jane Doe</dc:creator>
          </metadata>
          <manifest>
            <item id="ch1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
            <item id="ch2" href="chapter2.xhtml" media-type="application/xhtml+xml"/>
            <item id="ncx" href="toc.ncx"        media-type="application/x-dtbncx+xml"/>
          </manifest>
          <spine toc="ncx">
            <itemref idref="ch1"/>
            <itemref idref="ch2"/>
          </spine>
        </package>
    """.trimIndent()

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    fun `parse extracts title and author`() {
        val epub = buildEpub(
            "META-INF/container.xml" to containerXml,
            "OEBPS/content.opf"      to opfXml
        )
        val metadata = EpubParser.parseFromStream(epub)
        assertEquals("Test Book", metadata.title)
        assertEquals("Jane Doe",  metadata.author)
    }

    @Test
    fun `parse extracts spine items in order`() {
        val epub = buildEpub(
            "META-INF/container.xml" to containerXml,
            "OEBPS/content.opf"      to opfXml
        )
        val metadata = EpubParser.parseFromStream(epub)
        // Spine hrefs are resolved relative to OPF directory (OEBPS/)
        assertEquals(2, metadata.spineItems.size)
        assertTrue(metadata.spineItems[0].endsWith("chapter1.xhtml"))
        assertTrue(metadata.spineItems[1].endsWith("chapter2.xhtml"))
    }

    @Test
    fun `parse returns unknown title when container missing`() {
        val epub = buildEpub("OEBPS/content.opf" to opfXml)
        val metadata = EpubParser.parseFromStream(epub)
        assertEquals("Unknown Title",  metadata.title)
        assertEquals("Unknown Author", metadata.author)
        assertTrue(metadata.spineItems.isEmpty())
    }

    @Test
    fun `parse returns unknown title when opf missing`() {
        val epub = buildEpub("META-INF/container.xml" to containerXml)
        val metadata = EpubParser.parseFromStream(epub)
        assertEquals("Unknown Title",  metadata.title)
        assertEquals("Unknown Author", metadata.author)
    }

    @Test
    fun `parse handles opf in root directory`() {
        val rootContainerXml = containerXml.replace("OEBPS/content.opf", "content.opf")
        val epub = buildEpub(
            "META-INF/container.xml" to rootContainerXml,
            "content.opf"            to opfXml
        )
        val metadata = EpubParser.parseFromStream(epub)
        assertEquals("Test Book", metadata.title)
        // Spine hrefs should have no extra directory prefix
        assertTrue(metadata.spineItems[0].contains("chapter1.xhtml"))
    }

    @Test
    fun `parse spine items skips non-spine manifest items`() {
        val epub = buildEpub(
            "META-INF/container.xml" to containerXml,
            "OEBPS/content.opf"      to opfXml
        )
        val metadata = EpubParser.parseFromStream(epub)
        // The NCX item (id="ncx") is not in the spine, so only 2 items expected
        assertEquals(2, metadata.spineItems.size)
    }
}
