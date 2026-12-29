package com.example.data

import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal fun Throwable.aiCauseText(): String =
    generateSequence(this) { it.cause }.take(6)
        .joinToString(" ") { "${it.javaClass.simpleName} ${it.message.orEmpty()}" }.lowercase()

internal fun String.isAttestationError() =
    "app check" in this || "appcheck" in this || "app_check" in this

// Only fixed labels reach the screen. Provider messages can contain request URLs.
internal enum class CheckFailure(val code: String, val advice: String) {
    PROVIDER("AC-02", "SpeakX could not start its verification provider."),
    KEY("AC-03", "Verification rejected the app package or site key."),
    BLOCKED("AC-04", "The verification API denied access for this app."),
    LIMITED("AC-05", "Verification is temporarily rate limited. Wait before retrying."),
    DENIED("AC-06", "Firebase rejected app verification."),
    NETWORK("AC-07", "The verification service could not be reached. Try again later."),
    TIMEOUT("AC-08", "App verification timed out. Try again later."),
    SDK("AC-09", "The device verification service failed."),
    UNKNOWN("AC-01", "Firebase could not verify SpeakX.")
}

internal fun String.checkFailure(): CheckFailure = when {
    "no appcheckprovider" in this || "no app check provider" in this -> CheckFailure.PROVIDER
    "too many" in this || "429" in this || "throttl" in this -> CheckFailure.LIMITED
    "api_key" in this || "api key" in this || "requests from this android" in this ||
        "service_disabled" in this || "has not been used in project" in this -> CheckFailure.BLOCKED
    "invalid_key" in this || "invalid key" in this || "site key" in this ||
        "package_name_not_allowed" in this || "invalid_package" in this ||
        "invalid package" in this || "key type" in this -> CheckFailure.KEY
    "403" in this || "attestation failed" in this || "permission denied" in this -> CheckFailure.DENIED
    "timeout" in this || "timed out" in this -> CheckFailure.TIMEOUT
    "unknownhostexception" in this || "connectexception" in this || "network_error" in this ||
        "network error" in this || "firebasenetworkexception" in this -> CheckFailure.NETWORK
    "recaptcha" in this -> CheckFailure.SDK
    else -> CheckFailure.UNKNOWN
}

private suspend fun checkToken(refresh: Boolean) {
    val token = withTimeoutOrNull(20_000L) {
        FirebaseAppCheck.getInstance().getAppCheckToken(refresh).await().token
    } ?: error("App Check timeout")
    check(token.isNotBlank()) { "App Check empty token" }
}

private suspend fun verifyOnce(verify: suspend (Boolean) -> Unit, refresh: Boolean) {
    try {
        verify(refresh)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IllegalStateException("App Check token unavailable", e)
    }
}

internal suspend fun <T> verifiedAi(
    verify: suspend (Boolean) -> Unit = ::checkToken,
    retryOnHandshake: Boolean = false,
    request: suspend () -> T
): T {
    try {
        verifyOnce(verify, false)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalStateException) {
        when (e.aiCauseText().checkFailure()) {
            CheckFailure.NETWORK, CheckFailure.TIMEOUT -> {
                delay(800)
                verifyOnce(verify, false)
            }
            else -> throw e
        }
    }
    return try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val reason = e.aiCauseText()
        val shouldRetry = reason.isAttestationError() || (retryOnHandshake && "handshake" in reason)
        if ("billing" in reason || !shouldRetry) throw e
        verifyOnce(verify, true)
        request()
    }
}
