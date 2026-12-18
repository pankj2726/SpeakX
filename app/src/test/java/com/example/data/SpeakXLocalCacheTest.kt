package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakXLocalCacheTest {

    @Test
    fun sessionCaching_limitsTo20AndSupportsLocalTranscriptSearchAndDeletion() {
        val cache = SpeakXLocalCache(InMemoryKeyValueStore())
        for (i in 1..25) {
            cache.cacheSessionSummary(
                CachedSessionSummary(
                    id = "s$i",
                    title = "Session $i",
                    register = "BUSINESS",
                    durationSeconds = 300,
                    overallScore = 80,
                    updatedAtEpochMs = i.toLong()
                )
            )
        }
        assertEquals(20, cache.getCachedSessionSummaries().size)
        assertEquals("s25", cache.getCachedSessionSummaries().first().id)

        cache.saveLocalTranscript(
            CachedTranscriptEntry(
                sessionId = "s25",
                title = "Standup update",
                register = "BUSINESS",
                combinedText = "We shipped the quarterly API patch yesterday.",
                savedAtEpochMs = 100L
            )
        )
        val found = cache.searchLocalTranscripts("quarterly API")
        assertEquals(1, found.size)
        assertEquals("s25", found.first().sessionId)

        cache.deleteSessionLocal("s25")
        assertTrue(cache.searchLocalTranscripts("quarterly").isEmpty())
        assertEquals(19, cache.getCachedSessionSummaries().size)
    }

    @Test
    fun pendingWritesAndSignOutClear_preserveOfflineToggleWhileWipingPersonalData() {
        val cache = SpeakXLocalCache(InMemoryKeyValueStore())
        cache.setOfflineLessonsReady(true, "1.0.0")
        cache.enqueuePendingWrite(PendingSyncOperation("op1", "session", "{\"id\":\"s1\"}", 10L))
        cache.addVoiceUsedSecondsToday("2026-06-15", 120)

        assertEquals(1, cache.getPendingWrites().size)
        assertEquals(120, cache.getVoiceUsedSecondsToday("2026-06-15"))

        cache.clearPersonalDataOnSignOut()
        assertTrue(cache.getPendingWrites().isEmpty())
        assertEquals(0, cache.getVoiceUsedSecondsToday("2026-06-15"))
        assertTrue(cache.isOfflineLessonsReady())
        assertFalse(cache.isLowDataMode())
    }
}
