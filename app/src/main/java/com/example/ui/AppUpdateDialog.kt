package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.Chip
import com.example.ui.components.MonoLabel
import com.example.ui.components.NoteBox
import com.example.ui.components.OutlineButton
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo

@Composable
fun AppUpdateDialog(
    update: AppUpdateInfo,
    currentVersion: String,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit
) {
    val sizeLabel = AppUpdateChecker.formatApkSize(update.apkSizeBytes)
    val notes = AppUpdateChecker.cleanReleaseNotes(update.notes)

    AlertDialog(
        onDismissRequest = onLater,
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
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoteBox("What's new", color = Sx.WellSoft) {
                    Text(notes, style = SxType.BodySmall, color = Sx.Ink)
                }
                Text(
                    "Downloads the signed APK directly from GitHub Releases.",
                    style = SxType.BodySmall,
                    color = Sx.Muted
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryButton("Update Now", onClick = onUpdateNow)
                OutlineButton("Remind me later", onClick = onLater, borderColor = Sx.Line)
                TextButton(
                    onClick = onSkipVersion,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Skip ${update.tagName}", style = SxType.ButtonSmall, color = Sx.Muted)
                }
            }
        },
        dismissButton = null
    )
}
