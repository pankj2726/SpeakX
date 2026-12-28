package com.example.data

import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

internal fun Throwable.aiCauseText(): String =
    generateSequence(this) { it.cause }.take(6)
        .joinToString(" ") { "${it.javaClass.simpleName} ${it.message.orEmpty()}" }.lowercase()

internal fun String.isAttestationError() =
    "app check" in this || "appcheck" in this || "app_check" in this

// Never let a failed attestation turn into a request carrying a placeholder token.
// Firebase AI attaches the token itself. Retry an explicit rejection at most once.
internal suspend fun <T> verifiedAi(
    verify: suspend (Boolean) -> Unit = { refresh ->
        try {
            withTimeout(10_000L) {
                val result = FirebaseAppCheck.getInstance().getAppCheckToken(refresh).await()
                check(result.token.isNotBlank())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("App Check token unavailable", e)
        }
    },
    retryOnHandshake: Boolean = false,
    request: suspend () -> T
): T {
    verify(false)
    return try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val reason = e.aiCauseText()
        val shouldRetry = reason.isAttestationError() || (retryOnHandshake && "handshake" in reason)
        if ("billing" in reason || !shouldRetry) throw e
        verify(true)
        request()
    }
}
