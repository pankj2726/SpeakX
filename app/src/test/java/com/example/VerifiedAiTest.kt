package com.example

import com.example.data.SpeakXTutorService
import com.example.data.TutorError
import com.example.data.verifiedAi
import com.example.data.translateInOrder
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

    @Test fun transientVerificationRecoversBeforeRequest() = runTest {
        var checks = 0
        var requests = 0
        verifiedAi({ if (++checks == 1) throw java.net.UnknownHostException() }) { requests++ }
        assertEquals(2, checks)
        assertEquals(1, requests)
    }

    @Test fun verificationRejectionsStopAndRedact() = runTest {
        for ((message, reason) in listOf(
            "INVALID_KEYTYPE" to "key", "Code: 403 App attestation failed" to "denied",
            "Too many attempts" to "limited", "API_KEY_SERVICE_BLOCKED" to "blocked",
            "No AppCheckProvider installed" to "provider"
        )) {
            var checks = 0
            val error = runCatching {
                verifiedAi({ checks++; error("$message private-url") }) { fail() }
            }.exceptionOrNull() as Exception
            assertEquals(1, checks)
            val hint = SpeakXTutorService.safeErrorHint(error)
            assertTrue(hint, hint.endsWith("reason=app_check_$reason"))
            assertFalse(hint.contains("private-url"))
            assertEquals(TutorError.AppCheckFailed, SpeakXTutorService.mapExceptionToTutorError(error))
        }
    }

    @Test fun readerKeepsOriginalIndicesAndPartialProgress() = runTest {
        val seen = mutableMapOf<Int, String>()
        val ok = translateInOrder(listOf(2, 4, 6), { "line $it" },
            { if (it == "line 6") null else "translated $it" }) { index, value -> seen[index] = value }
        assertFalse(ok)
        assertEquals(mapOf(2 to "translated line 2", 4 to "translated line 4"), seen)
    }

    @Test fun cancellationDoesNotRetry() = runTest {
        var checks = 0
        val failure = kotlinx.coroutines.CancellationException("timeout")
        var requests = 0
        val result = runCatching { verifiedAi({ checks++; throw failure }) { requests++ } }
        assertTrue(result.exceptionOrNull() is kotlinx.coroutines.CancellationException)
        assertEquals(failure.message, result.exceptionOrNull()?.message)
        assertEquals(0, requests)
        assertEquals(1, checks)
    }

    @Test fun chatPreflightHasNoModelAndKeepsItsOwnDiagnostic() {
        val chat = SpeakXTutorService.requestFailure(
            TutorError.AppCheckFailed, null, IllegalStateException("App Check INVALID_PACKAGE_NAME")
        )
        val other = SpeakXTutorService.requestFailure(
            TutorError.AccessDenied, "another-model", IllegalStateException("403")
        )
        assertTrue(other.diagnostic.contains("model=another-model"))
        assertFalse(chat.diagnostic.contains("model="))
        assertTrue(chat.diagnostic.contains("reason=app_check_key"))
        assertTrue(chat.message.contains("AC-03"))
    }

    @Test fun handshakeFailureDoesNotForceTokenRefreshByDefault() = runTest {
        val checks = mutableListOf<Boolean>()
        val outcome = runCatching {
            verifiedAi<Unit>({ checks.add(it) }, retryOnHandshake = false) {
                throw IllegalStateException("ServiceConnectionHandshakeFailedException")
            }
        }
        assertTrue(outcome.isFailure)
        assertEquals(listOf(false), checks)
    }

    @Test fun retryOnHandshakeRefreshesTokenOnceOnlyWhenRequested() = runTest {
        val checks = mutableListOf<Boolean>()
        var attempts = 0
        val result = verifiedAi({ checks.add(it) }, retryOnHandshake = true) {
            if (++attempts == 1) throw IllegalStateException("ServiceConnectionHandshakeFailedException")
            "recovered"
        }
        assertEquals("recovered", result)
        assertEquals(listOf(false, true), checks)
        assertEquals(2, attempts)
    }

    @Test fun quota429MessageWithBillingWordMapsToQuotaNotBilling() {
        val err = IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED: quota exceeded, check your plan and billing details")
        assertEquals(TutorError.QuotaExceeded, SpeakXTutorService.mapExceptionToTutorError(err))
        assertTrue(SpeakXTutorService.safeErrorHint(err).endsWith("reason=quota"))
    }
}
