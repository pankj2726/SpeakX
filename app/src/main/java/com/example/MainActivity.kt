package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.UserRepository
import com.example.ui.AppUpdateDialog
import com.example.ui.Journal
import com.example.ui.Welcome
import com.example.updates.AppUpdateCheckResult
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.ProfileState
import com.example.viewmodel.SpeakXViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class JournalOwner : ViewModel(), ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
    override fun onCleared() = viewModelStore.clear()
}

class MainActivity : ComponentActivity() {
    private val owner by viewModels<JournalOwner>()
    private var active: SpeakXViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        Sx.initDarkMode(this)
        enableEdgeToEdge()
        val cloud = FirebaseApp.getApps(this).isNotEmpty()
        val prefs = getSharedPreferences("journal_v1", Context.MODE_PRIVATE)
        val manager = CredentialManager.create(this)
        setContent {
            var currentUser by remember {
                mutableStateOf(if (cloud) runCatching { Firebase.auth.currentUser }.getOrNull() else null)
            }
            var localGuest by remember { mutableStateOf(prefs.getBoolean("local", false)) }
            val signedIn = (cloud && currentUser != null) || localGuest
            val scope = rememberCoroutineScope()

            DisposableEffect(cloud) {
                if (!cloud) return@DisposableEffect onDispose {}
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    val next = auth.currentUser
                    if (next == null && currentUser != null) {
                        active?.voice?.disconnectLive()
                        active?.stopAudio()
                        active?.voice?.clearProvisionedToken()
                    }
                    currentUser = next
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            fun enter(local: Boolean) {
                prefs.edit().putBoolean("local", local).apply()
                localGuest = local
                if (cloud) currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            }

            var authBannerError by remember { mutableStateOf("") }

            LaunchedEffect(cloud) {
                if (cloud && currentUser == null && !localGuest) {
                    attemptAutoSignIn(
                        context = this@MainActivity,
                        credentialManager = manager,
                        onAuthSuccess = {
                            authBannerError = ""
                            enter(false)
                        },
                        onUnauthenticated = {},
                        scope = scope,
                        onAuthError = { authBannerError = it }
                    )
                }
            }

            fun exit() {
                active?.voice?.disconnectLive()
                active?.stopAudio()
                active?.voice?.clearProvisionedToken()
                val remote = cloud && (active?.cloud == true || currentUser != null)
                active = null
                owner.viewModelStore.clear()
                prefs.edit().putBoolean("local", false).apply()
                localGuest = false
                authBannerError = ""
                com.example.data.SpeakXStore(this@MainActivity).clearPersonalData()
                if (remote) {
                    signOutUser(manager, scope) {
                        currentUser = null
                    }
                }
            }
            SpeakXTheme {
                val currentVersion = BuildConfig.VERSION_NAME
                var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
                if (BuildConfig.SELF_UPDATE_ENABLED) {
                    LaunchedEffect(Unit) {
                        var nextCheckAt = 0L
                        this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (availableUpdate == null && now >= nextCheckAt) {
                                val result = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                                nextCheckAt = now + if (result is AppUpdateCheckResult.Failed) 30_000L else 300_000L
                                if (result is AppUpdateCheckResult.UpdateAvailable &&
                                    AppUpdateChecker.getSkippedVersion(this@MainActivity) != result.info.tagName
                                ) {
                                    availableUpdate = result.info
                                }
                            }
                        }
                    }
                }
                availableUpdate?.let { update ->
                    AppUpdateDialog(
                        update = update,
                        currentVersion = currentVersion,
                        onUpdateNow = {
                            if (!AppUpdateChecker.openUpdateLink(this@MainActivity, update)) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Could not open update link. Visit GitHub Releases manually.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            availableUpdate = null
                        },
                        onLater = { availableUpdate = null },
                        onSkipVersion = {
                            AppUpdateChecker.skipVersion(this@MainActivity, update.tagName)
                            availableUpdate = null
                        }
                    )
                }
                Surface(Modifier.fillMaxSize(), color = Sx.White) {
                    val reduced = LocalReducedMotion.current
                    AnimatedContent(
                        targetState = signedIn,
                        transitionSpec = {
                            if (reduced) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                            } else {
                                (fadeIn(tween(280, easing = com.example.ui.EaseOutStrong)) +
                                    scaleIn(tween(300, easing = com.example.ui.EaseOutStrong), initialScale = 0.98f)) togetherWith
                                    fadeOut(tween(180, easing = com.example.ui.EaseOutStrong))
                            }
                        },
                        label = "AuthGateTransition"
                    ) { isSignedIn ->
                    if (!isSignedIn) {
                        var busy by remember { mutableStateOf(false) }
                        var error by remember(authBannerError) { mutableStateOf(authBannerError) }
                        Welcome(
                            showGoogleButton = cloud,
                            busy = busy,
                            error = error,
                            onGoogleSignIn = {
                                busy = true
                                error = ""
                                authBannerError = ""
                                onGoogleSignInClicked(
                                    this@MainActivity,
                                    manager,
                                    {
                                        busy = false
                                        enter(false)
                                    },
                                    { error = it; busy = false },
                                    scope,
                                    {
                                        error = "Sign-in was cancelled. Tap Continue with Google to try again."
                                        busy = false
                                    }
                                )
                            },
                            onContinueGuest = { enter(true) }
                        )
                    } else {
                        val sessionKey = currentUser?.uid ?: "local-only-guest"
                        key(sessionKey) {
                            val vm = remember(sessionKey) {
                                ViewModelProvider(
                                    owner,
                                    ViewModelProvider.AndroidViewModelFactory.getInstance(application)
                                ).get(sessionKey, SpeakXViewModel::class.java).also { active = it }
                            }
                            val state by vm.profileState.collectAsStateWithLifecycle()
                            val toast by vm.toast.collectAsStateWithLifecycle()
                            LaunchedEffect(toast, state) {
                                if (state !is ProfileState.Ready) {
                                    toast?.let { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show(); vm.clearToast() }
                                }
                            }
                            when (val s = state) {
                                is ProfileState.Ready -> Journal(vm, s.profile, ::exit)
                                else -> Column(
                                    Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
                                ) {
                                    if (s is ProfileState.Failed) {
                                        Text("Could not open your cloud journal. Check your connection and account access.")
                                        PrimaryButton("Try again", vm::retryProfile)
                                    } else {
                                        CircularProgressIndicator()
                                        Text("Opening your journal…")
                                    }
                                    OutlineButton("Sign Out", ::exit)
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations) active?.stopAudio()
        super.onStop()
    }
}
