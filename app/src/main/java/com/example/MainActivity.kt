package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.ui.AppUpdateDialog
import com.example.ui.EmailAuthSheet
import com.example.ui.Journal
import com.example.ui.PhoneAuthSheet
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
import com.google.firebase.auth.auth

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
        enableEdgeToEdge()
        val cloud = FirebaseApp.getApps(this).isNotEmpty()
        val prefs = getSharedPreferences("journal_v1", Context.MODE_PRIVATE)
        val manager = CredentialManager.create(this)
        setContent {
            var signedIn by remember { mutableStateOf(
                (cloud && Firebase.auth.currentUser != null) || prefs.getBoolean("local", false)
            ) }
            val scope = rememberCoroutineScope()
            fun enter(local: Boolean) {
                prefs.edit().putBoolean("local", local).apply()
                signedIn = true
            }
            fun exit() {
                active?.stopAudio()
                val remote = active?.cloud == true
                active = null
                owner.viewModelStore.clear()
                prefs.edit().putBoolean("local", false).apply()
                if (remote) signOutUser(manager, scope) { signedIn = false }
                else signedIn = false
            }
            SpeakXTheme {
                val currentVersion = BuildConfig.VERSION_NAME.substringBefore('-')
                var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
                LaunchedEffect(Unit) {
                    val result = AppUpdateChecker.checkForUpdate(currentVersion)
                    if (result is AppUpdateCheckResult.UpdateAvailable) {
                        val skipped = AppUpdateChecker.getSkippedVersion(this@MainActivity)
                        if (skipped != result.info.tagName) {
                            availableUpdate = result.info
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
                    if (!signedIn) {
                        var dialog by remember { mutableStateOf(false) }
                        var showEmailSheet by remember { mutableStateOf(false) }
                        var showPhoneSheet by remember { mutableStateOf(false) }
                        var busy by remember { mutableStateOf(false) }
                        var error by remember { mutableStateOf("") }
                        Welcome { dialog = true }
                        if (dialog) AlertDialog(
                            onDismissRequest = { if (!busy) dialog = false },
                            containerColor = Sx.White,
                            title = { Text("Your journal", style = SxType.Title) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Sign in to sync your progress and use live AI coaching, or continue on this device.")
                                    if (cloud) {
                                        PrimaryButton("Continue with Google", {
                                            busy = true
                                            error = ""
                                            onGoogleSignInClicked(this@MainActivity, manager,
                                                { enter(false) }, { error = it; busy = false }, scope,
                                                { busy = false })
                                        }, enabled = !busy)
                                        OutlineButton("Continue with Email", {
                                            dialog = false
                                            error = ""
                                            showEmailSheet = true
                                        }, enabled = !busy, borderColor = Sx.Line)
                                        OutlineButton("Continue with Phone", {
                                            dialog = false
                                            error = ""
                                            showPhoneSheet = true
                                        }, enabled = !busy, borderColor = Sx.Line)
                                    } else {
                                        Text(
                                            "Cloud sign-in is unavailable in this build. You can practice offline as a guest.",
                                            style = SxType.BodySmall,
                                            color = Sx.Muted
                                        )
                                    }
                                    OutlineButton("Continue as guest", { enter(true) }, enabled = !busy, tag = "guest")
                                    Text("Guest progress stays on this device. You can return to it after signing out.", style = SxType.BodySmall, color = Sx.Muted)
                                    if (error.isNotEmpty()) Text(error, color = Sx.Red, style = SxType.BodySmall)
                                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                                }
                            },
                            confirmButton = { TextButton({ dialog = false }, enabled = !busy) { Text("Cancel") } }
                        )
                        if (showEmailSheet) EmailAuthSheet(
                            onDismiss = { showEmailSheet = false; dialog = true },
                            onSuccess = { showEmailSheet = false; enter(false) }
                        )
                        if (showPhoneSheet) PhoneAuthSheet(
                            onDismiss = { showPhoneSheet = false; dialog = true },
                            onSuccess = { showPhoneSheet = false; enter(false) }
                        )
                    } else {
                        val vm = remember {
                            ViewModelProvider(owner, ViewModelProvider.AndroidViewModelFactory.getInstance(application))[SpeakXViewModel::class.java].also { active = it }
                        }
                        val state by vm.profileState.collectAsStateWithLifecycle()
                        val toast by vm.toast.collectAsStateWithLifecycle()
                        LaunchedEffect(toast) {
                            toast?.let { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show(); vm.clearToast() }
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

    override fun onStop() {
        if (!isChangingConfigurations) active?.stopAudio()
        super.onStop()
    }
}
