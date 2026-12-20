package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.createAccountWithEmail
import com.example.auth.sendPasswordReset
import com.example.auth.signInWithEmail
import com.example.auth.startPhoneVerification
import com.example.auth.verifyPhoneOtp
import com.example.ui.components.MonoLabel
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SxCard
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailAuthSheet(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isSignUp by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Sx.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonoLabel(if (isSignUp) "Create account" else "Sign in with email", color = Sx.BlueInk)
            Text(
                if (isSignUp) "Start your synced journal" else "Welcome back",
                style = SxType.Title
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Sx.WellSoft)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to "Sign In", true to "Create Account").forEach { (signUpTab, label) ->
                    val selected = isSignUp == signUpTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Sx.White else Sx.WellSoft)
                            .clickable(enabled = !busy) {
                                isSignUp = signUpTab
                                error = ""
                                notice = ""
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = SxType.Button,
                            color = if (selected) Sx.Ink else Sx.Muted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; error = ""; notice = "" },
                label = { Text("Email address") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = ""; notice = "" },
                label = { Text(if (isSignUp) "Password (min 6 chars)" else "Password") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    TextButton(onClick = { showPassword = !showPassword }) {
                        Text(if (showPassword) "Hide" else "Show", style = SxType.ButtonSmall, color = Sx.BlueInk)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )
            if (!isSignUp) {
                Text(
                    "Forgot password?",
                    style = SxType.BodySmall,
                    color = Sx.BlueInk,
                    modifier = Modifier
                        .align(Alignment.End)
                        .clickable(enabled = !busy) {
                            busy = true
                            error = ""
                            notice = ""
                            sendPasswordReset(
                                email = email,
                                scope = scope,
                                onSuccess = { msg -> busy = false; notice = msg },
                                onError = { msg -> busy = false; error = msg }
                            )
                        }
                        .padding(vertical = 4.dp)
                )
            }
            if (error.isNotEmpty()) {
                SxCard(Modifier.fillMaxWidth(), Sx.NightEndSurface.copy(alpha = 0.06f), Sx.Red.copy(alpha = 0.35f)) {
                    Text(error, color = Sx.Red, style = SxType.BodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            if (notice.isNotEmpty()) {
                SxCard(Modifier.fillMaxWidth(), Sx.GreenSoft, Sx.Green.copy(alpha = 0.35f)) {
                    Text(notice, color = Sx.Green, style = SxType.BodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            PrimaryButton(
                text = when {
                    busy && isSignUp -> "Creating account…"
                    busy -> "Signing in…"
                    isSignUp -> "Create Account"
                    else -> "Sign In"
                },
                enabled = !busy,
                onClick = {
                    busy = true
                    error = ""
                    notice = ""
                    val done = { busy = false; onSuccess() }
                    val fail: (String) -> Unit = { msg -> busy = false; error = msg }
                    if (isSignUp) {
                        createAccountWithEmail(email, password, scope, done, fail)
                    } else {
                        signInWithEmail(email, password, scope, done, fail)
                    }
                }
            )
            OutlineButton("Cancel", onClick = onDismiss, enabled = !busy, borderColor = Sx.Line)
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAuthSheet(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phone by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var sentPhone by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var countdown by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1_000L)
            countdown--
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Sx.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonoLabel("Phone verification · SMS OTP", color = Sx.BlueInk)
            Text(
                if (verificationId == null) "Sign in with your phone" else "Enter the 6-digit code",
                style = SxType.Title
            )
            if (verificationId == null) {
                Text(
                    "We'll send a one-time SMS code. Indian numbers (+91) work without typing the country code.",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; error = "" },
                    label = { Text("Mobile number (e.g. +91 9876543210)") },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            } else {
                Text(
                    "Code sent to $sentPhone",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
                OutlinedTextField(
                    value = otp,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { otp = it; error = "" } },
                    label = { Text("6-digit SMS code") },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Change number",
                        style = SxType.BodySmall,
                        color = Sx.Muted,
                        modifier = Modifier.clickable(enabled = !busy) {
                            verificationId = null
                            otp = ""
                            error = ""
                        }
                    )
                    Text(
                        if (countdown > 0) "Resend in ${countdown}s" else "Resend code",
                        style = SxType.BodySmall,
                        color = if (countdown > 0) Sx.Muted else Sx.BlueInk,
                        modifier = Modifier.clickable(enabled = !busy && countdown == 0) {
                            busy = true
                            error = ""
                            startPhoneVerification(
                                context = context,
                                rawPhoneNumber = sentPhone,
                                resendToken = resendToken,
                                scope = scope,
                                onCodeSent = { vid, token, e164 ->
                                    verificationId = vid
                                    resendToken = token
                                    sentPhone = e164
                                    countdown = 60
                                    busy = false
                                },
                                onInstantAuthSuccess = { busy = false; onSuccess() },
                                onError = { msg -> busy = false; error = msg }
                            )
                        }
                    )
                }
            }
            if (error.isNotEmpty()) {
                SxCard(Modifier.fillMaxWidth(), Sx.NightEndSurface.copy(alpha = 0.06f), Sx.Red.copy(alpha = 0.35f)) {
                    Text(error, color = Sx.Red, style = SxType.BodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            PrimaryButton(
                text = when {
                    busy && verificationId == null -> "Sending code…"
                    busy -> "Verifying…"
                    verificationId == null -> "Send OTP"
                    else -> "Verify & Sign In"
                },
                enabled = !busy,
                onClick = {
                    busy = true
                    error = ""
                    val vid = verificationId
                    if (vid == null) {
                        startPhoneVerification(
                            context = context,
                            rawPhoneNumber = phone,
                            scope = scope,
                            onCodeSent = { id, token, e164 ->
                                verificationId = id
                                resendToken = token
                                sentPhone = e164
                                countdown = 60
                                busy = false
                            },
                            onInstantAuthSuccess = { busy = false; onSuccess() },
                            onError = { msg -> busy = false; error = msg }
                        )
                    } else {
                        verifyPhoneOtp(
                            verificationId = vid,
                            otpCode = otp,
                            scope = scope,
                            onAuthSuccess = { busy = false; onSuccess() },
                            onAuthError = { msg -> busy = false; error = msg }
                        )
                    }
                }
            )
            OutlineButton("Cancel", onClick = onDismiss, enabled = !busy, borderColor = Sx.Line)
            Spacer(Modifier.height(10.dp))
        }
    }
}
