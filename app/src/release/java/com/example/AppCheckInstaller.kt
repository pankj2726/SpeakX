package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Configures Firebase App Check for release builds:
 * - `play` flavor uses Play Integrity directly (zero blank-site-key gap).
 * - `sideload` flavor prefers reCAPTCHA Enterprise when `recaptcha_site_key` is populated,
 *   and otherwise falls back to Play Integrity.
 */
fun configureAppCheck(context: Context, @Suppress("UNUSED_PARAMETER") intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(TAG, "FirebaseApp is not configured; skipping App Check setup.")
            return
        }
        val appCheck = FirebaseAppCheck.getInstance()
        val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
        val siteKey = if (resId != 0) context.getString(resId).trim() else ""
        if (!BuildConfig.SELF_UPDATE_ENABLED) {
            appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
            Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed for Play flavor.")
        } else if (siteKey.isNotBlank()) {
            appCheck.installAppCheckProviderFactory(RecaptchaAppCheckProviderFactory.getInstance(siteKey))
            Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for sideload flavor.")
        } else {
            appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
            Log.d(TAG, "PlayIntegrityAppCheckProviderFactory fallback installed for sideload flavor.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
