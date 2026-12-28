package com.example.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/**
 * Pure-JVM extractor for Office Open XML documents (.docx, .xlsx, .pptx) and plain text files
 * so SpeakX can analyze office documents safely via Firebase AI Logic without extra dependencies
 * or raw unsupported MIME payloads.
 */
object DocumentTextExtractor {
    const val MAX_FILE_BYTES = 18 * 1024 * 1024 // Stay safely below the 20 MB inline limit
    const val MAX_EXTRACTED_CHARS = 32_000
    private const val MAX_ZIP_ENTRIES = 200
    private const val MAX_ENTRY_UNCOMPRESSED_BYTES = 2 * 1024 * 1024
    private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 8 * 1024 * 1024

    enum class DocKind { PDF, OFFICE_TEXT, PLAIN_TEXT, UNSUPPORTED }

    fun classify(fileName: String, mimeType: String): DocKind {
        val lowerName = fileName.lowercase()
        val lowerMime = mimeType.lowercase()
        return when {
            lowerMime == "application/pdf" || lowerName.endsWith(".pdf") -> DocKind.PDF
            lowerName.endsWith(".docx") ||
                lowerMime.contains("wordprocessingml") ||
                lowerName.endsWith(".xlsx") ||
                lowerMime.contains("spreadsheetml") ||
                lowerName.endsWith(".pptx") ||
                lowerMime.contains("presentationml") -> DocKind.OFFICE_TEXT
            lowerMime.startsWith("text/") ||
                lowerName.endsWith(".txt") ||
                lowerName.endsWith(".md") ||
                lowerName.endsWith(".csv") -> DocKind.PLAIN_TEXT
            else -> DocKind.UNSUPPORTED
        }
    }

    fun extractText(fileName: String, mimeType: String, bytes: ByteArray): String? {
        if (bytes.isEmpty() || bytes.size > MAX_FILE_BYTES) return null
        val lowerName = fileName.lowercase()
        val lowerMime = mimeType.lowercase()
        return when {
            classify(fileName, mimeType) == DocKind.PLAIN_TEXT ->
                bytes.toString(Charsets.UTF_8).trim().take(MAX_EXTRACTED_CHARS).ifBlank { null }
            lowerName.endsWith(".docx") || lowerMime.contains("wordprocessingml") ->
                extractZipXmlText(bytes, entryFilter = { it == "word/document.xml" || it.startsWith("word/header") || it.startsWith("word/footer") })
            lowerName.endsWith(".xlsx") || lowerMime.contains("spreadsheetml") ->
                extractZipXmlText(bytes, entryFilter = { it == "xl/sharedStrings.xml" || it.startsWith("xl/worksheets/sheet") })
            lowerName.endsWith(".pptx") || lowerMime.contains("presentationml") ->
                extractZipXmlText(bytes, entryFilter = { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }, sorted = true)
            else -> null
        }
    }

    private fun extractZipXmlText(
        bytes: ByteArray,
        entryFilter: (String) -> Boolean,
        sorted: Boolean = false
    ): String? = runCatching {
        val parts = mutableListOf<Pair<String, String>>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            var entryCount = 0
            var totalRead = 0
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw IllegalStateException("Archive exceeds maximum entry limit.")
                }
                if (!entry.isDirectory && entryFilter(entry.name)) {
                    val xmlBytes = readBounded(zis, MAX_ENTRY_UNCOMPRESSED_BYTES)
                    totalRead += xmlBytes.size
                    if (totalRead > MAX_TOTAL_UNCOMPRESSED_BYTES) {
                        throw IllegalStateException("Archive exceeds maximum decompressed size.")
                    }
                    val text = parseXmlTextNodes(xmlBytes)
                    if (text.isNotBlank()) parts.add(entry.name to text)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val ordered = if (sorted) parts.sortedBy { it.first } else parts
        val joined = ordered.joinToString("\n\n") { (name, text) ->
            if (name.startsWith("ppt/slides/")) {
                "Slide ${name.substringAfter("slide").substringBefore(".xml")}:\n$text"
            } else {
                text
            }
        }.trim()
        joined.take(MAX_EXTRACTED_CHARS).ifBlank { null }
    }.getOrNull()

    private fun parseXmlTextNodes(xmlBytes: ByteArray): String {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        val sb = StringBuilder()
        var event = parser.eventType
        var insideParagraphBreak = false
        while (event != XmlPullParser.END_DOCUMENT && sb.length < MAX_EXTRACTED_CHARS) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    if (name == "w:p" || name == "a:p" || name == "row" || name == "w:br") {
                        insideParagraphBreak = true
                    }
                }
                XmlPullParser.TEXT -> {
                    val t = parser.text?.trim().orEmpty()
                    if (t.isNotEmpty()) {
                        if (sb.isNotEmpty()) {
                            sb.append(if (insideParagraphBreak) "\n" else " ")
                        }
                        sb.append(t)
                        insideParagraphBreak = false
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name
                    if (name == "w:p" || name == "a:p" || name == "row") {
                        insideParagraphBreak = true
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString().trim()
    }

    private fun readBounded(input: ZipInputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) {
                throw IllegalStateException("Zip entry exceeds uncompressed byte limit.")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
}
