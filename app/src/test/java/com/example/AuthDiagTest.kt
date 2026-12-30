package com.example

import com.example.auth.safeAuthReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AuthDiagTest {
    @Test fun classifiesFixedReasonsWithoutLeakingRawText() {
        val secretUrl = "https://example.invalid/token=secret-value"
        val cases = listOf(
            "Firebase App Check token is invalid $secretUrl" to "app_check",
            "An internal error has occurred. [ API_KEY_INVALID ] $secretUrl" to "api_key",
            "DEVELOPER_ERROR: 10 $secretUrl" to "sha_mismatch_10",
            "Error code 28444 $secretUrl" to "sha_mismatch_28444",
            "HTTP 401 UNAUTHENTICATED $secretUrl" to "invalid_idp",
            "HTTP 403 PERMISSION_DENIED $secretUrl" to "denied",
            "Too many requests 429 $secretUrl" to "quota",
            "Unable to resolve host network $secretUrl" to "network",
            "An internal error has occurred. $secretUrl" to "internal",
            "Completely unexpected $secretUrl" to "unknown"
        )
        for ((message, expected) in cases) {
            val actual = safeAuthReason(RuntimeException(message))
            assertEquals(message, expected, actual)
            assertFalse(actual.contains("secret-value"))
            assertFalse(actual.contains("http"))
        }
    }
}
