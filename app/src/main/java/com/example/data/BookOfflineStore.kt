package com.example.data

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline Book Download Manager & Safe HTML/Illustration Extractor (v2.3.0):
 *  - Saves full public-domain books + embedded illustrations under `noBackupFilesDir/books/{safeId}/`
 *  - Enforces strict SSRF allowlist via [PublicDomainGuard.sanitizeHttpsUrl] + 500 MB LRU cap
 *  - Extracts typed [BookBlock]s (headings, editorial paragraphs, AND real inline `<img>` plates!)
 *  - Supports airplane-mode page-by-page reading with instant offline badge & Delete!
 */
object BookOfflineStore {
    private const val DIR_NAME = "offline_books"
    private const val MAX_BOOKS_BYTES = 500L * 1024 * 1024
    private const val MAX_SINGLE_HTML_BYTES = 2_500_000
    private const val MAX_SINGLE_IMG_BYTES = 1_500_000
    private const val MAX_EMBEDDED_IMAGES = 16
    private const val TIMEOUT_MS = 14_000

    private fun rootDir(context: Context): File = File(context.noBackupFilesDir, DIR_NAME).apply { mkdirs() }

    fun safeBookDirName(bookId: String): String =
        bookId.lowercase().replace(Regex("[^a-z0-9_-]"), "_").take(48).ifBlank { "book" }

    private fun bookDir(context: Context, bookId: String): File = File(rootDir(context), safeBookDirName(bookId))

    fun downloadedBookIds(context: Context): Set<String> = runCatching {
        rootDir(context).listFiles()
            ?.filter { it.isDirectory && File(it, "blocks.json").exists() }
            ?.map { it.name }
            ?.toSet()
            .orEmpty()
    }.getOrDefault(emptySet())

    fun isDownloaded(context: Context, bookId: String): Boolean =
        File(bookDir(context, bookId), "blocks.json").exists()

    fun deleteDownloadedBook(context: Context, bookId: String) {
        runCatching { bookDir(context, bookId).deleteRecursively() }
    }

    fun loadOfflineBlocks(context: Context, bookId: String): List<BookBlock>? = runCatching {
        val f = File(bookDir(context, bookId), "blocks.json")
        if (!f.exists()) return@runCatching null
        val arr = JSONArray(f.readText(Charsets.UTF_8))
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            when (o.optString("type")) {
                "heading" -> BookBlock.Paragraph(o.optString("text"), isHeading = true)
                "paragraph" -> BookBlock.Paragraph(o.optString("text"), isHeading = false)
                "image" -> BookBlock.Illustration(
                    imageUrl = o.optString("url"),
                    caption = o.optString("caption"),
                    altText = o.optString("alt", "Book illustration")
                )
                else -> null
            }
        }.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun saveBlocksJson(dir: File, blocks: List<BookBlock>) {
        dir.mkdirs()
        val arr = JSONArray()
        blocks.forEach { b ->
            when (b) {
                is BookBlock.Paragraph -> arr.put(
                    JSONObject()
                        .put("type", if (b.isHeading) "heading" else "paragraph")
                        .put("text", b.text)
                )
                is BookBlock.Illustration -> arr.put(
                    JSONObject()
                        .put("type", "image")
                        .put("url", b.imageUrl)
                        .put("caption", b.caption)
                        .put("alt", b.altText)
                )
            }
        }
        File(dir, "blocks.json").writeText(arr.toString(), Charsets.UTF_8)
    }

    /** Downloads entire book (HTML with embedded illustrations preferred, else full plain text). */
    suspend fun downloadFullBook(
        context: Context,
        book: Story,
        onProgress: (Float) -> Unit = {}
    ): Result<List<BookBlock>> = withContext(Dispatchers.IO) {
        runCatching {
            enforceLruStorageCap(context)
            val dir = bookDir(context, book.id).apply { mkdirs() }
            onProgress(0.15f)
            val gutenbergHtmlUrl = when {
                book.htmlUrl.isNotBlank() -> book.htmlUrl
                book.gutenbergId > 0 -> "https://www.gutenberg.org/cache/epub/${book.gutenbergId}/pg${book.gutenbergId}-images.html"
                else -> ""
            }
            var parsed: List<BookBlock> = emptyList()
            if (gutenbergHtmlUrl.isNotBlank()) {
                val safeHtml = PublicDomainGuard.sanitizeHttpsUrl(gutenbergHtmlUrl)
                if (safeHtml.isNotEmpty()) {
                    val basePrefix = safeHtml.substringBeforeLast('/') + "/"
                    val htmlRaw = runCatching { httpGetBytes(safeHtml, MAX_SINGLE_HTML_BYTES).toString(Charsets.UTF_8) }.getOrNull()
                    if (!htmlRaw.isNullOrBlank()) {
                        parsed = parseGutenbergHtmlBlocks(htmlRaw, basePrefix)
                    }
                }
            }
            onProgress(0.55f)
            if (parsed.isEmpty()) {
                val txtUrl = PublicDomainGuard.sanitizeHttpsUrl(
                    book.readerUrl.takeIf { it.endsWith(".txt") || it.contains("charset") }
                        ?: if (book.gutenbergId > 0) "https://www.gutenberg.org/cache/epub/${book.gutenbergId}/pg${book.gutenbergId}.txt" else ""
                )
                if (txtUrl.isNotEmpty()) {
                    val rawTxt = runCatching { httpGetBytes(txtUrl, MAX_SINGLE_HTML_BYTES).toString(Charsets.UTF_8) }.getOrNull()
                    if (!rawTxt.isNullOrBlank()) {
                        val paras = StoryFeedRepository.extractReadableParagraphs(rawTxt, maxParagraphs = 400)
                        parsed = buildList {
                            if (book.coverUrl.isNotBlank()) add(BookBlock.Illustration(book.coverUrl, book.title, "Book cover"))
                            paras.forEach { add(BookBlock.Paragraph(it)) }
                        }
                    }
                }
            }
            if (parsed.isEmpty()) {
                parsed = buildList {
                    if (book.coverUrl.isNotBlank()) add(BookBlock.Illustration(book.coverUrl, book.title, "Book cover"))
                    book.paragraphs.forEach { add(BookBlock.Paragraph(it)) }
                }
            }

            // Cache embedded book images locally for true airplane-mode reading!
            val imgDir = File(dir, "images").apply { mkdirs() }
            var savedImgCount = 0
            val localized = parsed.map { block ->
                if (block is BookBlock.Illustration && savedImgCount < MAX_EMBEDDED_IMAGES) {
                    val safeImg = PublicDomainGuard.sanitizeHttpsUrl(block.imageUrl)
                    if (safeImg.isNotEmpty()) {
                        val ext = if (safeImg.lowercase().contains(".png")) "png" else "jpg"
                        val outFile = File(imgDir, "img_${savedImgCount}.$ext")
                        val ok = runCatching {
                            val bytes = httpGetBytes(safeImg, MAX_SINGLE_IMG_BYTES)
                            if (bytes.size > 512) { outFile.writeBytes(bytes); true } else false
                        }.getOrDefault(false)
                        if (ok) {
                            savedImgCount++
                            return@map block.copy(imageUrl = "file://${outFile.absolutePath}")
                        }
                    }
                }
                block
            }
            onProgress(0.92f)
            saveBlocksJson(dir, localized)
            onProgress(1f)
            localized
        }
    }

    /**
     * Pure-Kotlin Gutenberg HTML -> typed [BookBlock] parser (unit-testable!).
     * Extracts headings (`h1/h2/h3`), paragraphs (`p`), AND real inline `<img>` illustrations!
     */
    fun parseGutenbergHtmlBlocks(html: String, baseUrlPrefix: String, maxBlocks: Int = 450): List<BookBlock> {
        val cleaned = html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
        val startIdx = Regex("\\*\\*\\*\\s*START OF (?:THE|THIS) PROJECT GUTENBERG", RegexOption.IGNORE_CASE)
            .find(cleaned)?.range?.last ?: 0
        val endIdx = cleaned.indexOf("*** END OF", startIdx, ignoreCase = true).takeIf { it > startIdx } ?: cleaned.length
        val body = cleaned.substring(startIdx, endIdx)

        val tokenRegex = Regex(
            "<(h[1-3])[^>]*>(.*?)</\\1>|<p[^>]*>(.*?)</p>|(<img\\b[^>]*>)",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val srcAttrRegex = Regex("\\bsrc\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        val altAttrRegex = Regex("\\balt\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
        val out = mutableListOf<BookBlock>()
        for (m in tokenRegex.findAll(body)) {
            if (out.size >= maxBlocks) break
            val hTag = m.groupValues[1]
            val hText = m.groupValues[2]
            val pText = m.groupValues[3]
            val imgTag = m.groupValues[4]
            val imgSrc = if (imgTag.isNotEmpty()) srcAttrRegex.find(imgTag)?.groupValues?.get(1).orEmpty() else ""
            val imgAlt = if (imgTag.isNotEmpty()) altAttrRegex.find(imgTag)?.groupValues?.get(1).orEmpty() else ""
            when {
                hTag.isNotEmpty() -> {
                    val t = cleanHtmlEntities(hText)
                    if (t.length in 3..120 && !t.contains("Project Gutenberg", true)) {
                        out.add(BookBlock.Paragraph(t, isHeading = true))
                    }
                }
                pText.isNotEmpty() -> {
                    val t = cleanHtmlEntities(pText)
                    if (t.length in 35..1200 &&
                        !t.startsWith("Produced by", true) &&
                        !t.startsWith("Transcriber", true)
                    ) {
                        out.add(BookBlock.Paragraph(t))
                    }
                }
                imgSrc.isNotEmpty() -> {
                    val resolved = when {
                        imgSrc.startsWith("https://", true) -> imgSrc
                        imgSrc.startsWith("http://", true) -> "https://" + imgSrc.substring(7)
                        imgSrc.startsWith("//") -> "https:$imgSrc"
                        else -> baseUrlPrefix + imgSrc.trimStart('/')
                    }
                    val safe = PublicDomainGuard.sanitizeHttpsUrl(resolved)
                    if (safe.isNotEmpty() && !safe.contains("icon", true)) {
                        out.add(BookBlock.Illustration(imageUrl = safe, caption = cleanHtmlEntities(imgAlt).take(90)))
                    }
                }
            }
        }
        return out
    }

    /** Deterministic page splitter for Page-by-Page editorial BookReaderScreen (~170 words/page). */
    fun paginateBlocks(blocks: List<BookBlock>, targetWordsPerPage: Int = 165): List<List<BookBlock>> {
        if (blocks.isEmpty()) return emptyList()
        val pages = mutableListOf<List<BookBlock>>()
        var current = mutableListOf<BookBlock>()
        var wordsOnPage = 0
        for (block in blocks) {
            when (block) {
                is BookBlock.Illustration -> {
                    current.add(block)
                    wordsOnPage += 50
                }
                is BookBlock.Paragraph -> {
                    val wc = block.text.split(Regex("\\s+")).size
                    if (block.isHeading && current.isNotEmpty() && wordsOnPage >= 60) {
                        pages.add(current)
                        current = mutableListOf()
                        wordsOnPage = 0
                    }
                    current.add(block)
                    wordsOnPage += wc
                }
            }
            if (wordsOnPage >= targetWordsPerPage) {
                pages.add(current)
                current = mutableListOf()
                wordsOnPage = 0
            }
        }
        if (current.isNotEmpty()) pages.add(current)
        return pages
    }

    private fun cleanHtmlEntities(raw: String): String =
        raw.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun enforceLruStorageCap(context: Context) {
        val dirs = rootDir(context).listFiles()?.filter { it.isDirectory }?.sortedBy { it.lastModified() }.orEmpty()
        var total = dirs.sumOf { d -> d.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }
        for (d in dirs) {
            if (total <= MAX_BOOKS_BYTES) break
            val sz = d.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
            runCatching { d.deleteRecursively() }
            total -= sz
        }
    }

    private fun httpGetBytes(urlString: String, maxBytes: Int): ByteArray {
        val safe = PublicDomainGuard.sanitizeHttpsUrl(urlString)
        if (safe.isEmpty()) throw IllegalArgumentException("Blocked host: $urlString")
        val conn = (URL(safe).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SpeakX-Android/2.3")
        }
        return try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            conn.inputStream.use { input ->
                val buf = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }
}
