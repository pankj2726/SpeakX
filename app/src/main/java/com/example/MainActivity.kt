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
import com.example.ui.Journal
import com.example.ui.Welcome
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.ProfileState
import com.example.viewmodel.SpeakXViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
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
        enableEdgeToEdge()
        val cloud = FirebaseApp.getApps(this).isNotEmpty()
        if (cloud) {
            val key = getString(R.string.recaptcha_site_key)
            if (key.isNotBlank()) FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(key)
            )
        }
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
                Surface(Modifier.fillMaxSize(), color = Sx.White) {
                    if (!signedIn) {
                        var dialog by remember { mutableStateOf(false) }
                        var busy by remember { mutableStateOf(false) }
                        var error by remember { mutableStateOf("") }
                        Welcome { dialog = true }
                        if (dialog) AlertDialog(
                            onDismissRequest = { if (!busy) dialog = false },
                            containerColor = Sx.White,
                            title = { Text("Your journal", style = SxType.Title) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Sign in to use live coaching, or keep your practice on this device.")
                                    if (cloud) {
                                        PrimaryButton("Continue with Google", {
                                            busy = true
                                            onGoogleSignInClicked(this@MainActivity, manager,
                                                { enter(false) }, { error = it; busy = false }, scope,
                                                { busy = false })
                                        }, enabled = !busy)
                                        OutlineButton("Anonymous sign-in", {
                                            busy = true
                                            scope.launch {
                                                try {
                                                    Firebase.auth.signInAnonymously().await()
                                                    enter(false)
                                                } catch (_: Exception) {
                                                    error = "Could not connect. Use the device-only journal to practice offline."
                                                    busy = false
                                                }
                                            }
                                        }, enabled = !busy)
                                    }
                                    OutlineButton("Continue as guest", { enter(true) }, enabled = !busy, tag = "guest")
                                    Text("Guest progress stays on this device. You can return to it after signing out.", style = SxType.BodySmall)
                                    if (error.isNotEmpty()) Text(error, color = Sx.Red)
                                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                                }
                            },
                            confirmButton = { TextButton({ dialog = false }, enabled = !busy) { Text("Cancel") } }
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
