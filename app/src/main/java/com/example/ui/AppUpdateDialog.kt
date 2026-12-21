package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.Chip
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun AppUpdateDialog(
    update: AppUpdateInfo,
    currentVersion: String,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sizeLabel = AppUpdateChecker.formatApkSize(update.apkSizeBytes)
    val notes = AppUpdateChecker.cleanReleaseNotes(update.notes)

    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(update.apkSizeBytes) }
    var downloadedApk by remember(update.tagName) {
        mutableStateOf(AppUpdateChecker.cachedApkIfReady(context, update))
    }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var awaitingInstallPermission by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, awaitingInstallPermission, downloadedApk) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && awaitingInstallPermission) {
                awaitingInstallPermission = false
                val ready = downloadedApk
                if (ready != null && (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O ||
                        context.packageManager.canRequestPackageInstalls())) {
                    AppUpdateChecker.installApk(context, ready)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AlertDialog(
        onDismissRequest = { if (!downloading) onLater() },
        containerColor = Sx.White,
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Chip(
                        if (update.isPrerelease) "Test update" else "New update",
                        background = Sx.BlueWash,
                        foreground = Sx.BlueInk
                    )
                    if (sizeLabel.isNotEmpty()) {
                        Chip(sizeLabel, background = Sx.WellSoft, foreground = Sx.Ink)
                    }
                }
                Text(update.title, style = SxType.Title)
                MonoLabel("v$currentVersion → ${update.tagName}", color = Sx.Muted)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoteBox("What's new", color = Sx.WellSoft) {
                    Text(notes, style = SxType.BodySmall, color = Sx.Ink)
                }
                when {
                    downloading -> {
                        val pct = (progress * 100f).toInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = Sx.Blue
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MonoLabel("Downloading in app…", color = Sx.BlueInk)
                                MonoLabel(
                                    if (totalBytes > 0L) "$pct% · ${AppUpdateChecker.formatApkSize(downloadedBytes)} / ${AppUpdateChecker.formatApkSize(totalBytes)}"
                                    else AppUpdateChecker.formatApkSize(downloadedBytes),
                                    color = Sx.Muted
                                )
                            }
                        }
                    }
                    downloadedApk != null -> {
                        NoteBox("Ready to install", labelColor = Sx.Green, color = Sx.GreenSoft) {
                            Text(
                                "Download complete! Tap Install Now to update SpeakX in place.",
                                style = SxType.BodySmall,
                                color = Sx.Ink
                            )
                        }
                    }
                    downloadError != null -> {
                        Text(downloadError.orEmpty(), style = SxType.BodySmall, color = Sx.Red)
                    }
                    else -> {
                        Text(
                            "Downloads directly inside SpeakX — no browser required.",
                            style = SxType.BodySmall,
                            color = Sx.Muted
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val readyFile = downloadedApk
                when {
                    downloading -> {
                        PrimaryButton("Downloading…", enabled = false, onClick = {})
                    }
                    readyFile != null -> {
                        PrimaryButton(text = "Install Now", onClick = {
                            val started = AppUpdateChecker.installApk(context, readyFile)
                            if (!started) {
                                awaitingInstallPermission = true
                                Toast.makeText(
                                    context,
                                    "Allow 'Install unknown apps' for SpeakX, then return to auto-install.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        })
                    }
                    else -> {
                        PrimaryButton(text = "Download & Install", onClick = {
                            if (update.apkDownloadUrl.isNullOrBlank()) {
                                onUpdateNow()
                                return@PrimaryButton
                            }
                            downloading = true
                            downloadError = null
                            progress = 0f
                            scope.launch {
                                val res = AppUpdateChecker.downloadApkInApp(context, update) { frac, done, total ->
                                    progress = frac
                                    downloadedBytes = done
                                    if (total > 0L) totalBytes = total
                                }
                                downloading = false
                                res.onSuccess { file ->
                                    downloadedApk = file
                                    val launched = AppUpdateChecker.installApk(context, file)
                                    if (!launched) {
                                        awaitingInstallPermission = true
                                        Toast.makeText(
                                            context,
                                            "Allow 'Install unknown apps' for SpeakX, then return to auto-install.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }.onFailure { err ->
                                    downloadError = err.message ?: "In-app download failed. Try opening in browser."
                                }
                            }
                        })
                    }
                }
                if (downloadError != null) {
                    OutlineButton("Open in browser instead", onClick = onUpdateNow, borderColor = Sx.Ink)
                }
                OutlineButton("Remind me later", enabled = !downloading, onClick = onLater, borderColor = Sx.Line)
                TextButton(
                    onClick = onSkipVersion,
                    enabled = !downloading,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Skip ${update.tagName}", style = SxType.ButtonSmall, color = Sx.Muted)
                }
            }
        },
        dismissButton = null
    )
}
