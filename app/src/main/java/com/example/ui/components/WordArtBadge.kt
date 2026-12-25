package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Word-matching editorial visual badge library (#24 in UI_FEEDBACK_LOCK.md).
 * Maps every pronunciation word, dictionary item, and idiom `artKey` to a distinct
 * cohesive pastel color block + clear visual symbol so no word renders blank.
 */
@Composable
fun WordArtBadge(
    artKey: String,
    wordFallback: String = "",
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val key = artKey.lowercase().trim().ifBlank { wordFallback.lowercase().trim() }
    val (glyph, bg) = when (key) {
        "flower", "beautiful", "polite", "peaceful", "admire", "grateful", "empathy" -> "🌸" to Color(0xFFFCE7EC)
        "sofa", "comfortable" -> "🛋️" to Color(0xFFEDE7F6)
        "carrot", "vegetable", "vegetables" -> "🥕" to Color(0xFFFFEFE0)
        "calendar", "schedule", "appointment", "deadline", "reschedule", "postpone" -> "📅" to Color(0xFFE3F2FD)
        "sprout", "development", "habit", "progress", "patience" -> "🌱" to Color(0xFFE8F5E9)
        "target", "particularly", "confident", "priority", "essential", "accurate" -> "🎯" to Color(0xFFFFEBEE)
        "receipt", "compare" -> "🧾" to Color(0xFFF4F0EB)
        "wrench", "plumber", "solution" -> "🔧" to Color(0xFFE0F2F1)
        "clock", "wednesday", "routine", "consistent", "brief" -> "⏰" to Color(0xFFFFF8E1)
        "coffee" -> "☕" to Color(0xFFEFEBE9)
        "sun_cloud", "weather", "anxious" -> "⛅" to Color(0xFFE1F5FE)
        "eye", "vision", "honest", "clarify" -> "👁️" to Color(0xFFEDE7F6)
        "books", "library", "recommend", "borrow", "summarize" -> "📚" to Color(0xFFF3E5F5)
        "mountain", "accomplish", "resilient", "ambitious" -> "🏔️" to Color(0xFFE3F2FD)
        "dining", "restaurant" -> "🍽️" to Color(0xFFFFF3E0)
        "breakfast" -> "🥞" to Color(0xFFFFF8E1)
        "chocolate" -> "🍫" to Color(0xFFEFEBE9)
        "camera", "photography" -> "📷" to Color(0xFFECEFF1)
        "island" -> "🏝️" to Color(0xFFE0F7FA)
        "scissors", "concise" -> "✂️" to Color(0xFFFCE4EC)
        "guitar" -> "🎸" to Color(0xFFFFF3E0)
        "umbrella" -> "☂️" to Color(0xFFE8EAF6)
        "balloon", "relieved" -> "🎈" to Color(0xFFFFEBEE)
        "bicycle", "journey", "flexible" -> "🚲" to Color(0xFFE8F5E9)
        "envelope", "lend" -> "✉️" to Color(0xFFE3F2FD)
        "suitcase", "luggage" -> "🧳" to Color(0xFFFFEFE0)
        "sandwich" -> "🥪" to Color(0xFFF9FBE7)
        "headphones" -> "🎧" to Color(0xFFEDE7F6)
        "compass", "reliable", "curious", "negotiate", "approach", "diplomatic" -> "🧭" to Color(0xFFE0F2F1)
        "microphone", "feedback", "fluent", "articulate", "hesitate" -> "🎙️" to Color(0xFFE3F2FD)
        "sparkle", "introduce", "question", "opportunity", "collaborate", "enthusiastic" -> "✨" to Color(0xFFFFF8E1)
        else -> "💬" to Color(0xFFF4F0EB)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .border(2.dp, Color(0xFF141413), RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            fontSize = (size.value * 0.48f).sp
        )
    }
}
