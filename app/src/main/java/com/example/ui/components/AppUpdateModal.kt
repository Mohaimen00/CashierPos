package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.mesh.NearbyMeshManager
import com.example.util.AppUpdatePhase
import com.example.util.AppUpdateUiState
import com.example.util.GitHubAppUpdater

@Composable
fun AppUpdateModal(
    updateState: AppUpdateUiState,
    onStartDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val release = updateState.release

    val openGitHubPage: (String) -> Unit = { url ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (updateState.phase != AppUpdatePhase.DOWNLOADING) {
                onDismiss()
            }
        },
        modifier = Modifier.testTag("app_update_modal"),
        icon = {
            Icon(
                imageVector = if (updateState.phase == AppUpdatePhase.NEEDS_INSTALL_PERMISSION) {
                    Icons.Default.Security
                } else {
                    Icons.Default.SystemUpdate
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = when (updateState.phase) {
                    AppUpdatePhase.DOWNLOADING -> "Downloading Update…"
                    AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> "Allow App Installs"
                    AppUpdatePhase.READY_TO_INSTALL -> "Update Ready"
                    AppUpdatePhase.ERROR -> "Update Error"
                    else -> "Update Available"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (release != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}  →  ${release.tagName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (release.apkSizeBytes > 0L) {
                                Text(
                                    text = NearbyMeshManager.formatTransferBytes(release.apkSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                when (updateState.phase) {
                    AppUpdatePhase.AVAILABLE -> {
                        val notes = release?.releaseNotes.orEmpty()
                        if (notes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                            ) {
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "A newer version of Cashier POS is available on GitHub.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (release?.apkDownloadUrl.isNullOrBlank()) {
                            Text(
                                text = "No APK file was attached to this release yet. Open GitHub to check the release page.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    AppUpdatePhase.DOWNLOADING -> {
                        val total = updateState.totalBytes
                        val done = updateState.downloadedBytes
                        if (total > 0L) {
                            val fraction = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${NearbyMeshManager.formatTransferBytes(done)} / ${NearbyMeshManager.formatTransferBytes(total)} (${(fraction * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Downloaded ${NearbyMeshManager.formatTransferBytes(done)}…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> {
                        Text(
                            text = "Android requires enabling \"Install unknown apps\" once for Cashier POS so updates can install directly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AppUpdatePhase.READY_TO_INSTALL -> {
                        Text(
                            text = "Download complete. Tap Install Update to open Android's installer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AppUpdatePhase.ERROR -> {
                        Text(
                            text = updateState.statusMessage ?: "Could not check or download the update.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (updateState.phase) {
                AppUpdatePhase.AVAILABLE -> {
                    if (!release?.apkDownloadUrl.isNullOrBlank()) {
                        Button(
                            onClick = onStartDownload,
                            modifier = Modifier.testTag("app_update_download_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download & Update")
                        }
                    } else {
                        Button(
                            onClick = { openGitHubPage(release?.htmlUrl ?: GitHubAppUpdater.RELEASES_PAGE_URL) }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open on GitHub")
                        }
                    }
                }
                AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> {
                    Button(
                        onClick = onInstallNow,
                        modifier = Modifier.testTag("app_update_allow_install_button")
                    ) {
                        Text("Allow & Install")
                    }
                }
                AppUpdatePhase.READY_TO_INSTALL -> {
                    Button(
                        onClick = onInstallNow,
                        modifier = Modifier.testTag("app_update_install_button")
                    ) {
                        Text("Install Update")
                    }
                }
                AppUpdatePhase.ERROR -> {
                    Button(onClick = onRetry) {
                        Text("Retry")
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            when (updateState.phase) {
                AppUpdatePhase.DOWNLOADING -> Unit
                AppUpdatePhase.AVAILABLE -> {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                }
                AppUpdatePhase.ERROR -> {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
                else -> {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    )
}
