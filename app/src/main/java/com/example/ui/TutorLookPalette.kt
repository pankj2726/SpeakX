package com.example.ui

import androidx.compose.ui.graphics.Color
import com.example.data.TutorLook
import com.example.ui.theme.Sx

// A costume only affects presentation. Both classic looks keep the voice palette.
internal fun tutorLookAccent(look: TutorLook, voiceId: String): Sx.TutorAccent = when (look) {
    TutorLook.HEART -> Sx.TutorAccent(Color(0xFFFF7C91), Color(0xFFFFE3E9), Color(0xFFDF465E))
    TutorLook.GENTLEMAN -> Sx.TutorAccent(Color(0xFFBAA3FF), Color(0xFFEEE6FF), Color(0xFF8661D3))
    TutorLook.FROG -> Sx.TutorAccent(Color(0xFF88DA83), Color(0xFFDEF7C8), Color(0xFF46B081))
    TutorLook.MUSIC_LOVER -> Sx.TutorAccent(Color(0xFF60BAFF), Color(0xFFD8F1FF), Color(0xFF4577E5))
    else -> Sx.tutorAccent(voiceId)
}
