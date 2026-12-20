package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.EditorialReveal
import com.example.ui.components.SplashSpeechHillArt
import com.example.ui.components.StudioErrorBanner
import com.example.ui.theme.InstrumentSerifFontFamily
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX

/**
 * Screen 01: Splash Screen ("English, naturally.")
 * Matches the Warm Parchment / Night Studio showcase composition with Google Sign-In and Email auth.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAuto by remember { mutableStateOf(true) }
    var showEmailSheet by remember { mutableStateOf(false) }
    var showPhoneSheet by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (showEmailSheet) {
        EmailAuthBottomSheet(
            onDismiss = { showEmailSheet = false },
            onAuthSuccess = {
                showEmailSheet = false
                onAuthSuccess()
            }
        )
    }

    if (showPhoneSheet) {
        PhoneAuthBottomSheet(
            onDismiss = { showPhoneSheet = false },
            onAuthSuccess = {
                showPhoneSheet = false
                onAuthSuccess()
            }
        )
    }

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
            .background(c.canvas)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered SpeakX Wordmark
            EditorialReveal {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "SpeakX",
                        fontFamily = InstrumentSerifFontFamily,
                        fontSize = 40.sp,
                        lineHeight = 44.sp,
                        color = c.ink
                    )
                }
            }

            // Centerpiece Artwork (full-bleed edge-to-edge) + Editorial Tagline
            EditorialReveal {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    SplashSpeechHillArt(modifier = Modifier.fillMaxWidth())

                    Text(
                        text = "English,\nnaturally.",
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Center,
                        color = c.ink,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }

            // Bottom Primary Action: Google Sign-In Only
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                errorMessage?.let { msg ->
                    StudioErrorBanner(message = msg)
                }

                val triggerGoogleSignIn = {
                    if (!isLoading && !isCheckingAuto) {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { err ->
                                isLoading = false
                                errorMessage = err
                            },
                            onAuthCancelled = {
                                isLoading = false
                            },
                            scope = scope
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("google_signin_button")
                        .clip(SpeakXShape.pill)
                        .clickable(
                            enabled = !isLoading && !isCheckingAuto,
                            role = Role.Button,
                            onClickLabel = "Continue with Google",
                            onClick = triggerGoogleSignIn
                        ),
                    shape = SpeakXShape.pill,
                    color = c.primaryActionBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isLoading || isCheckingAuto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = c.primaryActionFg
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = if (isCheckingAuto) "Checking account..." else "Signing in...",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.primaryActionFg
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(24.dp),
                                shape = CircleShape,
                                color = c.card,
                                border = BorderStroke(1.dp, c.hairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "G",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = c.ink
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Continue with Google",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.primaryActionFg
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            errorMessage = null
                            showEmailSheet = true
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("email_signin_button")
                    ) {
                        Text(
                            text = "Continue with Email",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.ink
                        )
                    }
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkMuted
                    )
                    TextButton(
                        onClick = {
                            errorMessage = null
                            showPhoneSheet = true
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("phone_signin_button")
                    ) {
                        Text(
                            text = "Phone",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.ink
                        )
                    }
                }
            }
        }
    }
}
