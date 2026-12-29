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
        var result: String? = null
        translatePassages(listOf(0), { text }, source, target) { _, value -> result = value }
        return result
    }

    suspend fun translatePassages(
        indices: List<Int>,
        text: (Int) -> String,
        source: String = "en",
        target: String = "hi",
        deliver: (Int, String) -> Unit
    ): Boolean {
        if (indices.isEmpty()) return true
        return try {
            val client = Translation.getClient(
                TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
            )
            try {
                withTimeoutOrNull(90_000L) {
                    client.downloadModelIfNeeded().await()
                    true
                } ?: return false
                translateInOrder(indices, text, { passage ->
                    withTimeoutOrNull(15_000L) { client.translate(passage).await() }
                }, deliver)
            } finally {
                client.close()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}

internal suspend fun translateInOrder(
    indices: List<Int>,
    text: (Int) -> String,
    translate: suspend (String) -> String?,
    deliver: (Int, String) -> Unit
): Boolean {
    for (index in indices) {
        val passage = text(index).trim()
        if (passage.isEmpty()) continue
        val result = translate(passage)?.trim().orEmpty()
        if (result.isEmpty()) return false
        deliver(index, result)
    }
    return true
}
