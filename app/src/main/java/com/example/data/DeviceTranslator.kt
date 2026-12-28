package com.example.data

import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

internal object DeviceTranslator {
    val languages = linkedMapOf(
        "Hindi" to "hi", "Tamil" to "ta", "Bengali" to "bn",
        "Marathi" to "mr", "Telugu" to "te", "Spanish" to "es"
    )

    suspend fun translate(text: String, source: String, target: String): String? {
        if (text.isBlank() || source == target) return null
        return try {
            withTimeoutOrNull(90_000L) {
                val client = Translation.getClient(
                    TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
                )
                try {
                    client.downloadModelIfNeeded().await()
                    client.translate(text.trim()).await().trim().ifBlank { null }
                } finally {
                    client.close()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
