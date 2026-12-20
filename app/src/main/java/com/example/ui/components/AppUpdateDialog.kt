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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SpeakXShape
import com.example.ui.theme.speakX
import com.example.updates.AppUpdateChecker
import com.example.updates.AppUpdateInfo

/**
 * Editorial in-app update popup styled on the Warm Cream paper palette.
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
    val c = MaterialTheme.speakX
    val sizeLabel = AppUpdateChecker.formatApkSize(update.apkSizeBytes)
    val summary = AppUpdateChecker.cleanReleaseNotes(update.notes)

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = SpeakXShape.panel,
            color = c.card,
            border = BorderStroke(1.dp, c.hairline),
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
                    StudioBadge(
                        text = if (update.isPrerelease) "New test update" else "New update",
                        backgroundColor = c.accentSoft,
                        contentColor = c.accentInk
                    )
                    if (sizeLabel.isNotBlank()) {
                        StudioBadge(
                            text = sizeLabel,
                            backgroundColor = c.goldSoft,
                            contentColor = c.goldInk
                        )
                    }
                }

                Text(
                    text = "Update available",
                    fontFamily = LoraFontFamily,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.ink,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "${update.tagName} is ready (you have v$currentVersion)",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = SpeakXShape.card,
                    color = c.inset,
                    border = BorderStroke(1.dp, c.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                ) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.ink,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                Spacer(Modifier.height(2.dp))

                StudioButton(
                    text = if (update.apkDownloadUrl != null) "Update Now" else "View Release",
                    onClick = onUpdateNow,
                    containerColor = c.primaryActionBg,
                    contentColor = c.primaryActionFg,
                    testTagName = "app_update_now_button"
                )

                StudioButton(
                    text = "Later",
                    onClick = onLater,
                    containerColor = c.card,
                    contentColor = c.ink,
                    borderColor = c.controlBorder,
                    testTagName = "app_update_later_button"
                )

                TextButton(
                    onClick = onSkipVersion,
                    modifier = Modifier.testTag("app_update_skip_button")
                ) {
                    Text(
                        text = "Skip this version",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.inkMuted
                    )
                }
            }
        }
    }
}
