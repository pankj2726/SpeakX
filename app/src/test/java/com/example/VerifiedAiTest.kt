package com.example

import com.example.data.SpeakXTutorService
import com.example.data.TutorError
import com.example.data.verifiedAi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class VerifiedAiTest {
    @Test fun rejectedTokenRefreshesOnlyOnce() = runTest {
        val checks = mutableListOf<Boolean>()
        var calls = 0
        val result = verifiedAi({ checks.add(it) }) {
            if (++calls == 1) error("Invalid App Check token")
            "connected"
        }
        assertEquals("connected", result)
        assertEquals(listOf(false, true), checks)
        assertEquals(2, calls)
    }

    @Test fun repeatedRejectionDoesNotLoop() = runTest {
        var calls = 0
        val outcome = runCatching {
            verifiedAi<Unit>({}) {
                calls++
                error("App Check rejected")
            }
        }
        assertTrue(outcome.isFailure)
        assertEquals(2, calls)
    }

    @Test fun failedVerificationStopsRequest() = runTest {
        var calls = 0
        val failure = runCatching { verifiedAi({ error("App Check unavailable") }) { calls++ } }
        assertTrue(failure.isFailure)
        assertEquals(0, calls)
    }

    @Test fun billingAndPermissionDoNotRefresh() = runTest {
        for ((reason, expected) in listOf(
            "403 billing disabled" to TutorError.Billing,
            "403 forbidden" to TutorError.AccessDenied,
            "ServiceConnectionHandshakeFailedException" to TutorError.HandshakeFailed,
            "429 quota exhausted" to TutorError.QuotaExceeded
        )) {
            val failure = RuntimeException("outer", IllegalStateException("inner", Exception(reason)))
            var checks = 0
            val outcome = runCatching { verifiedAi<Unit>({ checks++ }) { throw failure } }
            assertSame(failure, outcome.exceptionOrNull())
            assertEquals(1, checks)
            assertEquals(expected, SpeakXTutorService.mapExceptionToTutorError(failure))
        }
    }
}
