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
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

data class GoogleAccountExtras(
    val displayName: String = "",
    val phoneNumber: String = "",
    val gender: com.example.data.UserGender? = null
)

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (GoogleAccountExtras) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId != 0) context.getString(resId) else ""
    } catch (_: Exception) {
        ""
    }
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
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed")
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available on device")
            onAuthError("No Google account found on this device. Add one in Settings, sign in with Email/Phone, or continue as guest.")
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Google Sign-In network error")
            onAuthError("Network error while connecting to Firebase. Check your internet and try again.")
        } catch (e: FirebaseAuthException) {
            Log.e(TAG, "Google FirebaseAuth failed: ${e.errorCode}")
            val message = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Google Sign-In is disabled in Firebase Console. Enable it under Authentication → Sign-in method."
                "ERROR_INVALID_CREDENTIAL" ->
                    "Google token was rejected. Confirm SHA-1/SHA-256 fingerprint is registered for com.speakx.tutor."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled."
                else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Google Sign-In failed (${e.errorCode})."
            }
            onAuthError(message)
        } catch (e: ApiException) {
            Log.e(TAG, "Google Sign-In ApiException: ${e.statusCode}")
            val message = when (e.statusCode) {
                CommonStatusCodes.DEVELOPER_ERROR ->
                    "Google Sign-In configuration error (code 10). Register this build's SHA-1/SHA-256 in Firebase Console."
                CommonStatusCodes.NETWORK_ERROR ->
                    "Network error. Check your internet connection and try again."
                CommonStatusCodes.SIGN_IN_REQUIRED ->
                    "Please pick a Google account to continue."
                else -> "Google Sign-In failed (code ${e.statusCode}). Try Email/Phone or guest."
            }
            onAuthError(message)
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed: ${e.javaClass.simpleName}: ${e.message}")
            val msg = e.message.orEmpty()
            val friendly = when {
                msg.contains("DEVELOPER_ERROR", ignoreCase = true) || msg.contains(": 10", ignoreCase = true) ->
                    "Google Sign-In SHA-1 mismatch (code 10). Register this build's fingerprint in Firebase Console."
                msg.contains("28444", ignoreCase = true) ->
                    "Google Sign-In rejected this app signature (code 28444). Add SHA-1/SHA-256 in Firebase Console."
                else -> "Sign in failed (${e.javaClass.simpleName}). Try Email, Phone, or continue as guest."
            }
            onAuthError(friendly)
        }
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
