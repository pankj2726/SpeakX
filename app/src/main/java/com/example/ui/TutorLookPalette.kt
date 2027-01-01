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

/** Single source of truth for tutor 3D Dot avatar & glassmorphism tint palettes. */
internal fun tutorLookAccent(look: TutorLook, voiceId: String): Sx.TutorAccent = when (look) {
    TutorLook.HEART -> Sx.TutorAccent(Color(0xFFDF4CE0), Color(0xFFFAE2FF), Color(0xFF9E22AD))
    TutorLook.GENTLEMAN -> Sx.TutorAccent(Color(0xFF9B7BFF), Color(0xFFECE5FF), Color(0xFF6238CC))
    TutorLook.FROG -> Sx.TutorAccent(Color(0xFF69D37B), Color(0xFFDEF7C8), Color(0xFF2E9A57))
    TutorLook.MUSIC_LOVER -> Sx.TutorAccent(Color(0xFF4A9EFF), Color(0xFFD9EEFF), Color(0xFF1D5FD4))
    else -> Sx.TutorAccent(Color(0xFFFFC94A), Color(0xFFFFF0C2), Color(0xFFE08B1A))
}

/** Convenience overload returning the locked tutor's signature accent palette. */
internal fun tutorAccentForCoach(voiceId: String): Sx.TutorAccent =
    tutorLookAccent(fixedLookForCoach(voiceId), voiceId)
