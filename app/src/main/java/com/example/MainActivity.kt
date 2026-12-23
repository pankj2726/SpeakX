package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
                active?.voice?.clearProvisionedToken()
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
                        var busy by remember { mutableStateOf(false) }
                        var error by remember { mutableStateOf("") }
                        Welcome { dialog = true }
                        if (dialog) AlertDialog(
                            onDismissRequest = { if (!busy) dialog = false },
                            containerColor = Sx.White,
                            title = { Text("Connect to SpeakX", style = SxType.Title) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (cloud) {
                                        Button(
                                            onClick = {
                                                busy = true
                                                error = ""
                                                onGoogleSignInClicked(
                                                    this@MainActivity,
                                                    manager,
                                                    { extras ->
                                                        val uid = Firebase.auth.currentUser?.uid
                                                        if (uid != null && (extras.displayName.isNotBlank() || extras.phoneNumber.isNotBlank() || extras.gender != null)) {
                                                            UserRepository(this@MainActivity).saveMeta(
                                                                uid = uid,
                                                                gender = extras.gender,
                                                                nickname = extras.displayName.substringBefore(' ').takeIf { it.isNotBlank() },
                                                                phoneNumber = extras.phoneNumber.takeIf { it.isNotBlank() }
                                                            )
                                                        }
                                                        enter(false)
                                                    },
                                                    { error = it; busy = false },
                                                    scope,
                                                    { busy = false }
                                                )
                                            },
                                            enabled = !busy,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF141413),
                                                contentColor = Color(0xFFFAF9F5)
                                            ),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
                                                val stroke = 3.2.dp.toPx()
                                                drawArc(Color(0xFFEA4335), -150f, 100f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                                                drawArc(Color(0xFFFBBC05), 140f, 70f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                                                drawArc(Color(0xFF34A853), 50f, 90f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                                                drawArc(Color(0xFF4285F4), -40f, 95f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                                                drawLine(Color(0xFF4285F4), center, androidx.compose.ui.geometry.Offset(size.width * 0.92f, center.y), strokeWidth = stroke)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text("Continue with Google", style = SxType.Button.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFFFAF9F5))
                                        }
                                    }
                                    OutlineButton("Continue as guest", { enter(true) }, enabled = !busy, tag = "guest")
                                    if (error.isNotEmpty()) Text(error, color = Sx.Red, style = SxType.BodySmall)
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
