package com.example.auth

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val EMAIL_AUTH_TAG = "EmailAuth"
private const val MIN_SIGN_UP_PASSWORD_LENGTH = 6

private val EMAIL_REGEX = Regex(
    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$"
)

/** Pure-Kotlin email format check suitable for JVM unit tests. */
fun isValidEmailFormat(rawEmail: String): Boolean {
    val trimmed = rawEmail.trim()
    return trimmed.isNotEmpty() && trimmed.length <= 200 && EMAIL_REGEX.matches(trimmed)
}

fun validateEmailAuthInput(
    email: String,
    password: String,
    isSignUp: Boolean
): String? {
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty()) return "Please enter your email address."
    if (!isValidEmailFormat(trimmedEmail)) return "Please enter a valid email address."
    if (password.isEmpty()) return "Please enter your password."
    if (isSignUp && password.length < MIN_SIGN_UP_PASSWORD_LENGTH) {
        return "Password must be at least $MIN_SIGN_UP_PASSWORD_LENGTH characters."
    }
    return null
}

fun validatePasswordResetEmail(email: String): String? {
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty()) return "Enter your email address first to reset your password."
    if (!isValidEmailFormat(trimmedEmail)) return "Please enter a valid email address."
    return null
}

fun mapEmailAuthErrorCode(errorCode: String?, fallbackMessage: String? = null): String =
    when (errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email & Password sign-in is disabled in Firebase Console. Enable it under Authentication → Sign-in method."
        "ERROR_INVALID_EMAIL" ->
            "That email address doesn't look valid. Please check and try again."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
            "Incorrect email or password. Double-check or tap Forgot password."
        "ERROR_USER_NOT_FOUND" ->
            "No SpeakX account found for this email. Switch to Create Account."
        "ERROR_USER_DISABLED" ->
            "This account has been disabled. Please contact support."
        "ERROR_EMAIL_ALREADY_IN_USE" ->
            "An account already exists with this email. Switch to Sign In."
        "ERROR_WEAK_PASSWORD" ->
            "Choose a stronger password (at least 6 characters)."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts right now. Wait a moment and try again."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error. Check your internet connection and try again."
        else -> fallbackMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to complete authentication. Please try again."
    }

fun mapEmailAuthError(error: Throwable): String = when (error) {
    is FirebaseNetworkException -> "Network error. Check your internet connection and try again."
    is FirebaseAuthWeakPasswordException -> "Choose a stronger password (at least 6 characters)."
    is FirebaseAuthUserCollisionException -> mapEmailAuthErrorCode(error.errorCode)
    is FirebaseAuthInvalidUserException -> mapEmailAuthErrorCode(error.errorCode)
    is FirebaseAuthInvalidCredentialsException -> mapEmailAuthErrorCode(error.errorCode)
    is FirebaseAuthException -> mapEmailAuthErrorCode(error.errorCode, error.localizedMessage)
    else -> error.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Unable to sign in right now. Please try again."
}

fun signInWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    validateEmailAuthInput(email, password, isSignUp = false)?.let {
        onAuthError(it)
        return
    }
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Email sign-in failed: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
            onAuthError(mapEmailAuthError(e))
        }
    }
}

fun createAccountWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    validateEmailAuthInput(email, password, isSignUp = true)?.let {
        onAuthError(it)
        return
    }
    scope.launch {
        try {
            Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Email sign-up failed: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
            onAuthError(mapEmailAuthError(e))
        }
    }
}

fun sendPasswordReset(
    email: String,
    scope: CoroutineScope,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit
) {
    validatePasswordResetEmail(email)?.let {
        onError(it)
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(email.trim()).await()
            onSuccess("Password reset link sent to ${email.trim()}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Password reset failed: ${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName}")
            onError(mapEmailAuthError(e))
        }
    }
}
