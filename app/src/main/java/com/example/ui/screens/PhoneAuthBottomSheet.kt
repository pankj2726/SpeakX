package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.startPhoneVerification
import com.example.auth.verifyPhoneOtp
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

/**
 * Warm Cream (#FAF5EC) modal bottom sheet for Firebase Phone (SMS OTP) Authentication.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAuthBottomSheet(
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val c = MaterialTheme.speakX
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phoneInput by remember { mutableStateOf("+91 ") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var sentToNumber by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var resendSecondsLeft by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val busyState = rememberUpdatedState(isBusy)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !busyState.value }
    )

    val awaitingCode = verificationId != null

    LaunchedEffect(awaitingCode, resendSecondsLeft) {
        if (awaitingCode && resendSecondsLeft > 0) {
            delay(1_000L)
            resendSecondsLeft -= 1
        }
    }

    val sendOtp: (Boolean) -> Unit = { isResend ->
        if (!isBusy) {
            errorMessage = null
            infoMessage = null
            isBusy = true
            startPhoneVerification(
                context = context,
                rawPhoneNumber = if (isResend && sentToNumber.isNotBlank()) sentToNumber else phoneInput,
                resendToken = if (isResend) resendToken else null,
                scope = scope,
                onCodeSent = { vId, token, e164 ->
                    isBusy = false
                    verificationId = vId
                    resendToken = token
                    sentToNumber = e164
                    resendSecondsLeft = 30
                    infoMessage = "Verification code sent to $e164."
                },
                onInstantAuthSuccess = {
                    isBusy = false
                    otpInput = ""
                    onAuthSuccess()
                },
                onError = { msg ->
                    isBusy = false
                    errorMessage = msg
                }
            )
        }
    }

    val submitOtp = {
        val vId = verificationId
        if (!isBusy && vId != null) {
            errorMessage = null
            infoMessage = null
            isBusy = true
            verifyPhoneOtp(
                verificationId = vId,
                otpCode = otpInput,
                scope = scope,
                onAuthSuccess = {
                    isBusy = false
                    otpInput = ""
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isBusy = false
                    errorMessage = msg
                }
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
        sheetState = sheetState,
        containerColor = c.canvas,
        contentColor = c.ink,
        shape = SpeakXShape.panel,
        modifier = Modifier.testTag("phone_auth_sheet")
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
                    text = if (awaitingCode) "Enter verification code" else "Sign in with Phone",
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (awaitingCode) "Sent to $sentToNumber" else "We'll text you a 6-digit code.",
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkMuted,
                    textAlign = TextAlign.Center
                )
            }

            if (!awaitingCode) {
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it
                        errorMessage = null
                    },
                    label = { Text("Phone number", style = MaterialTheme.typography.bodySmall) },
                    placeholder = { Text("+91 9876543210", color = c.inkSubtle) },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = SpeakXShape.field,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { sendOtp(false) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = c.card,
                        unfocusedContainerColor = c.card,
                        disabledContainerColor = c.inset,
                        focusedBorderColor = c.primaryActionBg,
                        unfocusedBorderColor = c.controlBorder,
                        focusedLabelColor = c.ink,
                        unfocusedLabelColor = c.inkMuted,
                        cursorColor = c.primaryActionBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_auth_number_input")
                )
            } else {
                OutlinedTextField(
                    value = otpInput,
                    onValueChange = { next ->
                        otpInput = next.filter { it.isDigit() }.take(6)
                        errorMessage = null
                    },
                    label = { Text("6-digit SMS code", style = MaterialTheme.typography.bodySmall) },
                    placeholder = { Text("123456", color = c.inkSubtle) },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = SpeakXShape.field,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitOtp() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = c.card,
                        unfocusedContainerColor = c.card,
                        disabledContainerColor = c.inset,
                        focusedBorderColor = c.primaryActionBg,
                        unfocusedBorderColor = c.controlBorder,
                        focusedLabelColor = c.ink,
                        unfocusedLabelColor = c.inkMuted,
                        cursorColor = c.primaryActionBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_auth_otp_input")
                )
            }

            if (errorMessage != null) {
                Surface(
                    shape = SpeakXShape.card,
                    color = c.roseSoft,
                    border = BorderStroke(1.dp, c.roseInk.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.roseInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (infoMessage != null) {
                Surface(
                    shape = SpeakXShape.card,
                    color = c.emeraldSoft,
                    border = BorderStroke(1.dp, c.emeraldInk.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = infoMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.emeraldInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Surface(
                onClick = { if (awaitingCode) submitOtp() else sendOtp(false) },
                enabled = !isBusy,
                shape = SpeakXShape.pill,
                color = c.primaryActionBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("phone_auth_submit_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = c.primaryActionFg
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = when {
                            isBusy && awaitingCode -> "Verifying…"
                            isBusy -> "Sending code…"
                            awaitingCode -> "Verify & Continue"
                            else -> "Send Code"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = c.primaryActionFg
                    )
                }
            }

            if (awaitingCode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            verificationId = null
                            otpInput = ""
                            errorMessage = null
                            infoMessage = null
                        },
                        enabled = !isBusy
                    ) {
                        Text("Change number", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                    }
                    TextButton(
                        onClick = { sendOtp(true) },
                        enabled = !isBusy && resendSecondsLeft == 0
                    ) {
                        Text(
                            text = if (resendSecondsLeft > 0) "Resend in ${resendSecondsLeft}s" else "Resend code",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (resendSecondsLeft == 0) c.accentInk else c.inkMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
        }
    }
}
