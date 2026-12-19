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

/**
 * Pure-Kotlin email format check (no Android Patterns stub needed for JVM unit tests).
 */
fun isValidEmailFormat(rawEmail: String): Boolean {
    val trimmed = rawEmail.trim()
    return trimmed.isNotEmpty() && trimmed.length <= 200 && EMAIL_REGEX.matches(trimmed)
}

/**
 * Validates trimmed email and password inputs before calling Firebase Auth.
 * Returns a user-facing error message, or null when valid.
 */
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

/**
 * Validates email input before triggering a password reset email.
 */
fun validatePasswordResetEmail(email: String): String? {
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty()) return "Enter your email address first to reset your password."
    if (!isValidEmailFormat(trimmedEmail)) return "Please enter a valid email address."
    return null
}

/**
 * Maps Firebase Auth error codes and exception classes to calm, actionable user messages.
 */
fun mapEmailAuthErrorCode(errorCode: String?, fallbackMessage: String? = null): String {
    return when (errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email & Password sign-in isn't enabled yet in Firebase Console. Enable it under Authentication → Sign-in method, or use Continue with Google."
        "ERROR_INVALID_EMAIL" ->
            "That email address doesn't look valid. Please check and try again."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
            "Incorrect email or password. Please check your details or tap Forgot Password?"
        "ERROR_USER_NOT_FOUND" ->
            "No SpeakX account found with this email. Switch to Create Account to get started."
        "ERROR_USER_DISABLED" ->
            "This account has been disabled. Please contact support or use another sign-in method."
        "ERROR_EMAIL_ALREADY_IN_USE" ->
            "An account already exists with this email. Switch to Sign In instead."
        "ERROR_WEAK_PASSWORD" ->
            "Please choose a stronger password (at least 6 characters)."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts right now. Please wait a moment and try again."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error. Please check your internet connection and try again."
        else -> fallbackMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to complete authentication. Please try again."
    }
}

fun mapEmailAuthError(error: Throwable): String {
    return when (error) {
        is FirebaseNetworkException ->
            "Network error. Please check your internet connection and try again."
        is FirebaseAuthWeakPasswordException ->
            "Please choose a stronger password (at least 6 characters)."
        is FirebaseAuthUserCollisionException ->
            mapEmailAuthErrorCode(error.errorCode)
        is FirebaseAuthInvalidUserException ->
            mapEmailAuthErrorCode(error.errorCode)
        is FirebaseAuthInvalidCredentialsException ->
            mapEmailAuthErrorCode(error.errorCode)
        is FirebaseAuthException ->
            mapEmailAuthErrorCode(error.errorCode, error.localizedMessage)
        else -> error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to sign in right now. Please try again."
    }
}

fun signInWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val validationError = validateEmailAuthInput(email, password, isSignUp = false)
    if (validationError != null) {
        onAuthError(validationError)
        return
    }
    val trimmedEmail = email.trim()
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(trimmedEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Email sign-in failed (${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName})")
            onAuthError(mapEmailAuthError(e))
        }
    }
}

fun signUpWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val validationError = validateEmailAuthInput(email, password, isSignUp = true)
    if (validationError != null) {
        onAuthError(validationError)
        return
    }
    val trimmedEmail = email.trim()
    scope.launch {
        try {
            val result = Firebase.auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            runCatching { result.user?.sendEmailVerification() }
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Email sign-up failed (${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName})")
            onAuthError(mapEmailAuthError(e))
        }
    }
}

fun sendPasswordReset(
    email: String,
    scope: CoroutineScope,
    onResetSent: (String) -> Unit,
    onResetError: (String) -> Unit
) {
    val validationError = validatePasswordResetEmail(email)
    if (validationError != null) {
        onResetError(validationError)
        return
    }
    val trimmedEmail = email.trim()
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(trimmedEmail).await()
            onResetSent("Password reset email sent to $trimmedEmail. Check your inbox.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Password reset failed (${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName})")
            onResetError(mapEmailAuthError(e))
        }
    }
}
