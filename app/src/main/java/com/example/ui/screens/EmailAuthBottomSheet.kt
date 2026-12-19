package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.sendPasswordReset
import com.example.auth.signInWithEmail
import com.example.auth.signUpWithEmail
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.StudioSegmentedBar
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX

/**
 * Warm Cream (#FAF5EC) modal bottom sheet for Firebase Email & Password Sign In / Create Account.
 * Matches the SpeakX editorial system (Lora serif headings, DM Sans inputs, deep plum pill CTA).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailAuthBottomSheet(
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val c = MaterialTheme.speakX
    val scope = rememberCoroutineScope()
    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    // Password is intentionally held only in memory (not rememberSaveable) so it never hits instance state bundles.
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var isSendingReset by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val isSubmittingState = rememberUpdatedState(isSubmitting)
    val isSendingResetState = rememberUpdatedState(isSendingReset)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !(isSubmittingState.value || isSendingResetState.value) }
    )

    val busy = isSubmitting || isSendingReset

    val submitAction = {
        if (!busy) {
            errorMessage = null
            infoMessage = null
            isSubmitting = true
            val onDone = {
                isSubmitting = false
                password = ""
                onAuthSuccess()
            }
            val onFail: (String) -> Unit = { msg ->
                isSubmitting = false
                errorMessage = msg
            }
            if (isSignUpMode) {
                signUpWithEmail(
                    email = email,
                    password = password,
                    scope = scope,
                    onAuthSuccess = onDone,
                    onAuthError = onFail
                )
            } else {
                signInWithEmail(
                    email = email,
                    password = password,
                    scope = scope,
                    onAuthSuccess = onDone,
                    onAuthError = onFail
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = sheetState,
        containerColor = c.canvas,
        contentColor = c.ink,
        shape = SpeakXShape.panel,
        modifier = Modifier.testTag("email_auth_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isSignUpMode) "Create your account" else "Welcome back",
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    color = c.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isSignUpMode) {
                        "Start learning English, naturally."
                    } else {
                        "Sign in with your SpeakX email."
                    },
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = c.inkMuted,
                    textAlign = TextAlign.Center
                )
            }

            StudioSegmentedBar(
                options = listOf("Sign In", "Create Account"),
                selectedIndex = if (isSignUpMode) 1 else 0,
                onSelect = { idx ->
                    if (!busy) {
                        isSignUpMode = idx == 1
                        errorMessage = null
                        infoMessage = null
                    }
                },
                testTagPrefix = "email_auth_mode"
            )

            errorMessage?.let { msg ->
                StudioErrorBanner(
                    message = msg,
                    modifier = Modifier.testTag("email_auth_error")
                )
            }

            infoMessage?.let { msg ->
                Surface(
                    shape = SpeakXShape.field,
                    color = c.emeraldSoft,
                    border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("email_auth_info")
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.emeraldInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                label = { Text("Email address", style = MaterialTheme.typography.bodySmall) },
                placeholder = { Text("you@example.com", color = c.inkSubtle) },
                singleLine = true,
                enabled = !busy,
                shape = SpeakXShape.field,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = c.card,
                    unfocusedContainerColor = c.card,
                    disabledContainerColor = c.inset,
                    focusedBorderColor = c.ink,
                    unfocusedBorderColor = c.controlBorder.copy(alpha = 0.55f),
                    focusedLabelColor = c.ink,
                    unfocusedLabelColor = c.inkMuted,
                    cursorColor = c.ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_auth_email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                label = {
                    Text(
                        if (isSignUpMode) "Password (min 6 characters)" else "Password",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                placeholder = { Text("Enter password", color = c.inkSubtle) },
                singleLine = true,
                enabled = !busy,
                shape = SpeakXShape.field,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { showPassword = !showPassword },
                        enabled = !busy,
                        modifier = Modifier.testTag("email_auth_password_toggle")
                    ) {
                        Icon(
                            imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                            tint = c.inkMuted
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(onDone = { submitAction() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = c.card,
                    unfocusedContainerColor = c.card,
                    disabledContainerColor = c.inset,
                    focusedBorderColor = c.ink,
                    unfocusedBorderColor = c.controlBorder.copy(alpha = 0.55f),
                    focusedLabelColor = c.ink,
                    unfocusedLabelColor = c.inkMuted,
                    cursorColor = c.ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_auth_password_input")
            )

            if (!isSignUpMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isSendingReset = true
                            sendPasswordReset(
                                email = email,
                                scope = scope,
                                onResetSent = { msg ->
                                    isSendingReset = false
                                    infoMessage = msg
                                },
                                onResetError = { msg ->
                                    isSendingReset = false
                                    errorMessage = msg
                                }
                            )
                        },
                        modifier = Modifier.testTag("email_auth_forgot_button")
                    ) {
                        Text(
                            text = if (isSendingReset) "Sending reset..." else "Forgot Password?",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accentInk
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(2.dp))
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("email_auth_submit_button")
                    .clip(SpeakXShape.pill)
                    .clickable(
                        enabled = !busy,
                        role = Role.Button,
                        onClickLabel = if (isSignUpMode) "Create Account" else "Sign In",
                        onClick = submitAction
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
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = c.primaryActionFg
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (isSignUpMode) "Creating account..." else "Signing in...",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.primaryActionFg
                        )
                    } else {
                        Text(
                            text = if (isSignUpMode) "Create Account" else "Sign In",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.primaryActionFg
                        )
                    }
                }
            }
        }
    }
}
