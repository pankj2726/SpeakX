package com.example.ui

import androidx.compose.ui.graphics.Color
import com.example.data.GeminiVoiceId
import com.example.data.TutorLook
import com.example.ui.theme.Sx

/**
 * Each locked tutor permanently owns one signature 3D ChatGPT-Dots-style character avatar.
 * Users cannot swap or customize tutor avatars.
 */
internal fun fixedLookForCoach(voiceId: String): TutorLook =
    when (GeminiVoiceId.fromRawOrNull(voiceId) ?: GeminiVoiceId.KODA) {
        GeminiVoiceId.KODA -> TutorLook.CLASSIC_DOT
        GeminiVoiceId.POLARIS -> TutorLook.GENTLEMAN
        GeminiVoiceId.ERIS -> TutorLook.HEART
        GeminiVoiceId.EQUINOX -> TutorLook.MUSIC_LOVER
    }

/** Single source of truth for tutor 3D avatar & glassmorphism tint palettes. */
internal fun tutorLookAccent(look: TutorLook, voiceId: String): Sx.TutorAccent = when (look) {
    TutorLook.HEART -> Sx.TutorAccent(Color(0xFFFF7E96), Color(0xFFFFE4EA), Color(0xFFD63656))
    TutorLook.GENTLEMAN -> Sx.TutorAccent(Color(0xFFB9A1FF), Color(0xFFEEE7FF), Color(0xFF704BC9))
    TutorLook.FROG -> Sx.TutorAccent(Color(0xFF88DA83), Color(0xFFDEF7C8), Color(0xFF46B081))
    TutorLook.MUSIC_LOVER -> Sx.TutorAccent(Color(0xFF5AB6FF), Color(0xFFD9F1FF), Color(0xFF2A69DC))
    else -> Sx.tutorAccent(voiceId)
}

/** Convenience overload returning the locked tutor's signature accent palette. */
internal fun tutorAccentForCoach(voiceId: String): Sx.TutorAccent =
    tutorLookAccent(fixedLookForCoach(voiceId), voiceId)
