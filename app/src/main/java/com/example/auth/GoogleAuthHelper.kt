package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

data class GoogleAccountExtras(
    val displayName: String = "",
    val phoneNumber: String = "",
    val gender: com.example.data.UserGender? = null
)

private fun resolveWebClientId(context: Context): String = try {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId != 0) context.getString(resId).trim() else ""
} catch (_: Exception) {
    ""
}

/**
 * Silent startup Google credential check using `GetGoogleIdOption` in its own
 * single-option `GetCredentialRequest` so API 36 Credential Manager stays responsive.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (GoogleAccountExtras) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
    onAuthError: (String) -> Unit = {}
) {
    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existing != null) {
        onAuthSuccess(
            GoogleAccountExtras(
                displayName = existing.displayName.orEmpty(),
                phoneNumber = existing.phoneNumber.orEmpty()
            )
        )
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(googleCred.idToken, null))
                    .await()
                val user = authResult.user
                onAuthSuccess(
                    GoogleAccountExtras(
                        displayName = googleCred.displayName ?: user?.displayName.orEmpty(),
                        phoneNumber = googleCred.phoneNumber ?: user?.phoneNumber.orEmpty()
                    )
                )
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.w(TAG, "Auto sign-in auth error: ${e.errorCode}")
            if (e.errorCode == "ERROR_USER_DISABLED") {
                onAuthError("This Google account has been disabled for SpeakX. Contact support or use another account.")
            } else {
                onUnauthenticated()
            }
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Auto sign-in skipped: network unavailable")
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (GoogleAccountExtras) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId.isBlank()) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    // One credential option per GetCredentialRequest keeps the API 36 bottom sheet responsive
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val token = googleCred.idToken
                val authResult = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = authResult.user
                onAuthSuccess(
                    GoogleAccountExtras(
                        displayName = googleCred.displayName ?: user?.displayName.orEmpty(),
                        phoneNumber = googleCred.phoneNumber ?: user?.phoneNumber.orEmpty(),
                        gender = null
                    )
                )
            } else {
                onAuthError("Unexpected Google credential type.")
            }
        } catch (_: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed")
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            Log.w(TAG, "No Google credential available on device")
            onAuthError("No Google account found on this device. Add one in Settings and try again.")
        } catch (_: FirebaseNetworkException) {
            Log.w(TAG, "Google Sign-In network error")
            onAuthError("No internet connection. Connect to Wi-Fi or mobile data and try signing in again.")
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Google FirebaseAuth failed: ${e.errorCode}")
            val message = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Google Sign-In is disabled in Firebase Console. Enable it under Authentication → Sign-in method."
                "ERROR_INVALID_CREDENTIAL" ->
                    "Google token was rejected. Confirm SHA-1/SHA-256 fingerprint is registered for com.speakx.tutor."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled and cannot sign in to SpeakX."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "No internet connection. Check your network and try again."
                else -> "Google Sign-In failed (${e.errorCode}). Please try again."
            }
            onAuthError(message)
        } catch (e: ApiException) {
            Log.e(TAG, "Google Sign-In ApiException: ${e.statusCode}")
            val message = when (e.statusCode) {
                CommonStatusCodes.DEVELOPER_ERROR ->
                    "Google Sign-In configuration error (code 10). Register this build's SHA-1/SHA-256 in Firebase Console."
                CommonStatusCodes.NETWORK_ERROR ->
                    "No internet connection. Check your network and try again."
                CommonStatusCodes.SIGN_IN_REQUIRED ->
                    "Please pick a Google account to continue."
                else -> "Google Sign-In failed (code ${e.statusCode}). Please try again."
            }
            onAuthError(message)
        } catch (e: GetCredentialException) {
            val typeName = e.type
            val msg = e.message.orEmpty()
            val safeReason = when {
                msg.contains("28444", ignoreCase = true) -> "code=28444"
                msg.contains("DEVELOPER_ERROR", ignoreCase = true) || msg.contains(": 10", ignoreCase = true) -> "code=10"
                msg.contains("reauth", ignoreCase = true) -> "reauth"
                msg.contains("network", ignoreCase = true) -> "network"
                msg.contains("cancel", ignoreCase = true) -> "cancelled"
                else -> "other"
            }
            Log.e(TAG, "Google Sign-In failed: ${e.javaClass.simpleName} type=$typeName ($safeReason)")
            val friendly = when {
                safeReason == "code=28444" || safeReason == "code=10" ->
                    "Google Sign-In rejected this app signature ($safeReason). Confirm com.speakx.tutor SHA-1/SHA-256 is registered in Firebase."
                safeReason == "network" ->
                    "No internet connection. Check your network and try again."
                else -> "Google Sign-In failed ($typeName). Confirm com.speakx.tutor SHA-1/SHA-256 is registered in Firebase."
            }
            onAuthError(friendly)
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed: ${e.javaClass.simpleName}")
            val reason = safeAuthReason(e)
            val friendly = when (reason) {
                "sha_mismatch_10" ->
                    "Google Sign-In SHA-1 mismatch (code 10). Register this build's fingerprint in Firebase Console."
                "sha_mismatch_28444" ->
                    "Google Sign-In rejected this app signature (code 28444). Add SHA-1/SHA-256 in Firebase Console."
                "app_check" ->
                    "App verification rejected sign-in (reason=app_check). Try clearing app storage or retry shortly."
                "network" ->
                    "No internet connection. Check your network and try again."
                "unknown" ->
                    "Sign in failed (${e.javaClass.simpleName}). Please try again."
                else ->
                    "Sign in failed (${e.javaClass.simpleName}, reason=$reason). Please try again."
            }
            onAuthError(friendly)
        }
    }
}

// Fixed non-PII labels only; never surface raw exception text, URLs, emails, or tokens.
internal fun safeAuthReason(e: Throwable): String {
    val raw = generateSequence(e) { it.cause }.take(6)
        .joinToString(" ") { it.message.orEmpty() }.lowercase()
    return when {
        "developer_error" in raw || ": 10" in raw -> "sha_mismatch_10"
        "28444" in raw -> "sha_mismatch_28444"
        "app check" in raw || "appcheck" in raw || "app_check" in raw ||
            "attestation" in raw || "recaptcha" in raw -> "app_check"
        "api_key" in raw || "api key" in raw -> "api_key"
        "invalid_idp" in raw || "invalid credential" in raw || "401" in raw -> "invalid_idp"
        "user_disabled" in raw || "disabled" in raw -> "disabled"
        "quota" in raw || "429" in raw || "too many" in raw -> "quota"
        "network" in raw || "unknownhost" in raw || "timeout" in raw -> "network"
        "403" in raw || "permission_denied" in raw || "forbidden" in raw -> "denied"
        "internal error" in raw || "400" in raw -> "internal"
        else -> "unknown"
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
