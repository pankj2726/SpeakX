package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.Sx
import com.example.ui.theme.SxType
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo

/**
 * Editorial in-app update popup styled with the current journal design system.
 * Shown when a newer GitHub release is published so users can grab the APK directly.
 */
@Composable
fun AppUpdateDialog(
    update: AppUpdateInfo,
    currentVersion: String,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit
) {
    val sizeLabel = AppUpdateChecker.formatApkSize(update.apkSizeBytes)
    val summary = AppUpdateChecker.cleanReleaseNotes(update.notes)

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(Sx.CardRadius),
            color = Sx.White,
            border = BorderStroke(1.dp, Sx.Line),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("app_update_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Chip(
                        text = if (update.isPrerelease) "New test update" else "New update",
                        background = Sx.BlueSoft,
                        foreground = Sx.BlueInk
                    )
                    if (sizeLabel.isNotBlank()) {
                        Chip(
                            text = sizeLabel,
                            background = Sx.Well,
                            foreground = Sx.InkSoft
                        )
                    }
                }

                Text(
                    text = "Update available",
                    style = SxType.Title,
                    color = Sx.Ink,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "${update.tagName} is ready (you have v$currentVersion)",
                    style = SxType.BodySmall,
                    color = Sx.Muted,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(Sx.CardRadius),
                    color = Sx.WellSoft,
                    border = BorderStroke(1.dp, Sx.Line),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                ) {
                    Text(
                        text = summary,
                        style = SxType.BodySmall,
                        color = Sx.Ink,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                Spacer(Modifier.height(2.dp))

                PrimaryButton(
                    text = if (update.apkDownloadUrl != null) "Update Now" else "View Release",
                    onClick = onUpdateNow,
                    tag = "app_update_now_button"
                )

                OutlineButton(
                    text = "Later",
                    onClick = onLater,
                    borderColor = Sx.Line,
                    tag = "app_update_later_button"
                )

                TextButton(
                    onClick = onSkipVersion,
                    modifier = Modifier.testTag("app_update_skip_button")
                ) {
                    Text(
                        text = "Skip this version",
                        style = SxType.ButtonSmall,
                        color = Sx.Muted
                    )
                }
            }
        }
    }
}
