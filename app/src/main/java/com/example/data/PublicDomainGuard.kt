package com.example.data

import java.net.URI

/**
 * Dual-jurisdiction public-domain safety guard (Master Plan v4 — Phase 3):
 *  - US threshold: published <= 1930 (public domain as of 2026)
 *  - India threshold (Copyright Act 1957, life + 60 years): author died <= 1965
 *  - Google Books: only allow explicit full public-domain / ALL_PAGES free ebooks
 *  - Network safety: only allow HTTPS URLs on curated open-book domains
 */
object PublicDomainGuard {
    const val US_MAX_PUBLISH_YEAR = 1930
    const val INDIA_MAX_AUTHOR_DEATH_YEAR = 1965

    private val allowedHttpsHosts = setOf(
        "www.googleapis.com",
        "books.google.com",
        "books.googleusercontent.com",
        "lh3.googleusercontent.com",
        "gutendex.com",
        "www.gutenberg.org",
        "gutenberg.org",
        "standardebooks.org",
        "www.standardebooks.org",
        "openlibrary.org",
        "covers.openlibrary.org",
        "librivox.org",
        "www.librivox.org",
        "archive.org",
        "www.archive.org",
        "upload.wikimedia.org",
        "en.wikisource.org",
        "en.wikibooks.org",
        "www.dbooks.org",
        "dbooks.org"
    )

    fun isVerifiedPublicDomain(
        publishYear: Int = 0,
        authorDeathYear: Int = 0,
        explicitPublicDomainFlag: Boolean = false
    ): Boolean {
        // Explicit author death check always wins if provided (prevents post-1965 India copyright).
        if (authorDeathYear > 0 && authorDeathYear > INDIA_MAX_AUTHOR_DEATH_YEAR) return false
        if (authorDeathYear in 1..INDIA_MAX_AUTHOR_DEATH_YEAR && publishYear in 1..US_MAX_PUBLISH_YEAR) return true
        if (explicitPublicDomainFlag && (publishYear == 0 || publishYear <= US_MAX_PUBLISH_YEAR)) return true
        if (publishYear in 1..US_MAX_PUBLISH_YEAR) return true
        if (authorDeathYear in 1..INDIA_MAX_AUTHOR_DEATH_YEAR) return true
        return false
    }

    fun isGoogleBookAllowed(
        publicDomain: Boolean,
        viewability: String,
        publishYear: Int
    ): Boolean {
        val fullView = viewability.equals("ALL_PAGES", ignoreCase = true)
        if (!publicDomain || !fullView) return false
        return publishYear == 0 || publishYear <= US_MAX_PUBLISH_YEAR
    }

    fun sanitizeHttpsUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val upgraded = if (trimmed.startsWith("http://", ignoreCase = true)) {
            "https://" + trimmed.substring(7)
        } else {
            trimmed
        }
        if (!upgraded.startsWith("https://", ignoreCase = true)) return ""
        val host = runCatching { URI(upgraded).host?.lowercase().orEmpty() }.getOrDefault("")
        if (host.isEmpty()) return ""
        val allowed = host in allowedHttpsHosts ||
            host.endsWith(".gutenberg.org") ||
            host.endsWith(".archive.org") ||
            host.endsWith(".openlibrary.org") ||
            host.endsWith(".googleusercontent.com")
        return if (allowed) upgraded else ""
    }

    fun parseYear(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val match = Regex("\\b(1[0-9]{3}|20[0-2][0-9])\\b").find(raw) ?: return 0
        return match.value.toIntOrNull() ?: 0
    }

    fun badgeLabel(publishYear: Int, authorDeathYear: Int): String = when {
        publishYear in 1..US_MAX_PUBLISH_YEAR && authorDeathYear in 1..INDIA_MAX_AUTHOR_DEATH_YEAR ->
            "PD · $publishYear · US/IN"
        publishYear in 1..US_MAX_PUBLISH_YEAR -> "PD · $publishYear"
        authorDeathYear in 1..INDIA_MAX_AUTHOR_DEATH_YEAR -> "PD · d.$authorDeathYear"
        else -> "Public Domain"
    }

    /** Distinct label for modern open-licensed/free ebooks (e.g., dBooks) so they are never confused with PD. */
    fun openEbookBadgeLabel(publishYear: Int): String =
        if (publishYear in 1900..2030) "Open eBook · $publishYear" else "Open eBook"
}
