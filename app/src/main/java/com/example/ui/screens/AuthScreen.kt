package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.AnthropicSparkMark
import com.example.ui.components.EditorialHeroArtwork
import com.example.ui.components.EditorialReveal
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioErrorBanner
import com.example.ui.theme.Page
import com.example.ui.theme.Ink
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.LavenderFill
import com.example.ui.theme.Hairline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.Inset
import com.example.ui.theme.Panel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAuto by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAuto = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Page)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(6.dp))

            // Minimalist Anthropic-inspired editorial wordmark & terracotta spark
            EditorialReveal() {
                AnthropicSparkMark(
                    sizeDp = 42.dp,
                    tint = LavenderFill,
                    animate = isLoading || isCheckingAuto
                )
            }

            // Custom Warm Editorial Ink & Risograph Hero Illustration
            EditorialReveal() {
                EditorialHeroArtwork(
                    drawableRes = R.drawable.img_auth_hero,
                    contentDescription = "Editorial illustration of two people speaking with quiet confidence",
                    aspectRatio = 16f / 9f,
                    cornerRadius = 18.dp,
                    borderColor = Hairline
                )
            }

            EditorialReveal() {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Speak English with\nquiet confidence.",
                        style = MaterialTheme.typography.displayLarge,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Thoughtful, chapter-by-chapter mastery, interactive stories, spaced repetition, and live voice practice—explained in 9 Indian & global languages.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Calm archival paper summary card
            EditorialReveal() {
                StudioCard(
                    containerColor = Panel,
                    borderColor = Hairline,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "Built for clarity, never accent shaming",
                        style = MaterialTheme.typography.labelSmall,
                        color = LavenderFill
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioBadge("5-Step SuperFluency", backgroundColor = LavenderSoft, contentColor = LavenderFill)
                        StudioBadge("Live Voice Studio", backgroundColor = Inset, contentColor = Ink)
                        StudioBadge("9 Vernacular Modes", backgroundColor = Inset, contentColor = Ink)
                        StudioBadge("Smart Review Deck", backgroundColor = Inset, contentColor = Ink)
                        StudioBadge("Stories & AI Coach", backgroundColor = Inset, contentColor = Ink)
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Hairline)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Modern Indian English is a respected global variety. SpeakX focuses on clear phrasing, natural register, and hesitation-free confidence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            if (errorMessage != null) {
                StudioErrorBanner(
                    message = errorMessage!!,
                    onRetry = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    }
                )
            }

            StudioButton(
                text = if (isCheckingAuto) "Checking account..." else "Continue with Google",
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                containerColor = Ink,
                contentColor = InkOnFill,
                icon = Icons.Default.Login,
                enabled = !isLoading && !isCheckingAuto,
                loading = isLoading || isCheckingAuto,
                testTagName = "google_sign_in_button"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = InkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AI voices and coaching are powered by Google Gemini. You control privacy and transcript storage on the next screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
    }
}
