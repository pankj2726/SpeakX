package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

private const val PHONE_AUTH_TAG = "PhoneAuth"
private const val OTP_LENGTH = 6
private val E164_REGEX = Regex("^\\+[1-9][0-9]{7,14}$")

tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Normalizes user input into E.164 format (defaulting 10-digit Indian numbers to `+91`).
 */
fun normalizePhoneNumberE164(rawInput: String, defaultCountryCode: String = "+91"): String {
    val compact = rawInput.trim().replace(Regex("[\\s\\-().]"), "")
    if (compact.isEmpty()) return ""
    if (compact.startsWith("+")) return compact
    val digitsOnly = compact.filter { it.isDigit() }
    val normalizedCode = if (defaultCountryCode.startsWith("+")) defaultCountryCode else "+$defaultCountryCode"
    return if (digitsOnly.length == 10 && normalizedCode == "+91") {
        "+91$digitsOnly"
    } else {
        "$normalizedCode$digitsOnly"
    }
}

fun validatePhoneNumber(rawInput: String, defaultCountryCode: String = "+91"): Pair<String?, String?> {
    val normalized = normalizePhoneNumberE164(rawInput, defaultCountryCode)
    if (normalized.isEmpty()) return null to "Please enter your phone number."
    if (!E164_REGEX.matches(normalized)) {
        return null to "Enter a valid phone number with country code (e.g. +91 9876543210)."
    }
    return normalized to null
}

fun validateOtpCode(rawCode: String): String? {
    val clean = rawCode.trim()
    if (clean.isEmpty()) return "Please enter the 6-digit verification code."
    if (clean.length != OTP_LENGTH || !clean.all { it.isDigit() }) {
        return "Verification code must be 6 digits."
    }
    return null
}

fun mapPhoneAuthErrorCode(errorCode: String?, fallbackMessage: String? = null): String {
    return when (errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Phone sign-in isn't enabled yet in Firebase Console. Enable it under Authentication → Sign-in method → Phone."
        "ERROR_INVALID_PHONE_NUMBER" ->
            "That phone number doesn't look valid. Include your country code (e.g. +91 9876543210)."
        "ERROR_INVALID_VERIFICATION_CODE" ->
            "That code doesn't match. Double-check the SMS and try again."
        "ERROR_SESSION_EXPIRED" ->
            "Your verification code expired. Tap Resend code to get a new one."
        "ERROR_QUOTA_EXCEEDED" ->
            "SMS quota reached for now. Please try again later or sign in with Google/Email."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts right now. Please wait a moment and try again."
        "ERROR_CAPTCHA_CHECK_FAILED" ->
            "Verification check failed. Please retry or check your connection."
        "ERROR_APP_NOT_AUTHORIZED" ->
            "This app signing key (SHA-1/SHA-256) isn't registered in Firebase Console yet for com.speakx.tutor."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error. Please check your internet connection and try again."
        "ERROR_USER_DISABLED" ->
            "This account has been disabled. Please contact support."
        else -> fallbackMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to verify phone number right now. Please try again."
    }
}

fun mapPhoneAuthError(error: Throwable): String {
    return when (error) {
        is FirebaseNetworkException ->
            "Network error. Please check your internet connection and try again."
        is FirebaseAuthInvalidCredentialsException ->
            mapPhoneAuthErrorCode(error.errorCode, error.localizedMessage)
        is FirebaseAuthException ->
            mapPhoneAuthErrorCode(error.errorCode, error.localizedMessage)
        else -> error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to complete phone verification. Please try again."
    }
}

fun startPhoneVerification(
    context: Context,
    rawPhoneNumber: String,
    defaultCountryCode: String = "+91",
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken, e164Phone: String) -> Unit,
    onInstantAuthSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val (e164, validationError) = validatePhoneNumber(rawPhoneNumber, defaultCountryCode)
    if (validationError != null || e164 == null) {
        onError(validationError ?: "Please enter a valid phone number.")
        return
    }
    val activity = context.findHostActivity()
    if (activity == null) {
        onError("Unable to open phone verification screen right now.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onInstantAuthSuccess()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(PHONE_AUTH_TAG, "Instant phone verification failed (${e.javaClass.simpleName})")
                    onError(mapPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            val code = (e as? FirebaseAuthException)?.errorCode
            Log.w(PHONE_AUTH_TAG, "Phone verification failed (${code ?: e.javaClass.simpleName})")
            onError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token, e164)
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.w(PHONE_AUTH_TAG, "verifyPhoneNumber launch failed (${e.javaClass.simpleName})")
        onError(mapPhoneAuthError(e))
    }
}

fun verifyPhoneOtp(
    verificationId: String,
    otpCode: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val validationError = validateOtpCode(otpCode)
    if (validationError != null) {
        onAuthError(validationError)
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, otpCode.trim())
            Firebase.auth.signInWithCredential(credential).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(PHONE_AUTH_TAG, "OTP verification failed (${(e as? FirebaseAuthException)?.errorCode ?: e.javaClass.simpleName})")
            onAuthError(mapPhoneAuthError(e))
        }
    }
}
