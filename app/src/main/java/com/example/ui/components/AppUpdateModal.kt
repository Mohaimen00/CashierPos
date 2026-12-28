package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.mesh.NearbyMeshManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.AppUpdatePhase
import com.example.util.AppUpdateUiState
import com.example.util.GitHubAppUpdater
import com.example.util.ReleaseNoteCategory
import com.example.util.ReleaseNoteSection

@Composable
fun AppUpdateModal(
    updateState: AppUpdateUiState,
    isArabic: Boolean = false,
    onSetArabic: (Boolean) -> Unit = {},
    onStartDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val release = updateState.release
    val canDismiss = updateState.phase != AppUpdatePhase.DOWNLOADING

    val openGitHubPage: (String) -> Unit = { url ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    InWindowModalOverlay(
        onDismiss = { if (canDismiss) onDismiss() },
        handleBackPress = canDismiss,
        dismissOnScrimClick = canDismiss,
        horizontalPadding = 12.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.Center
    ) {
        val maxCardHeight = (maxHeight * 0.88f).coerceAtLeast(320.dp).coerceAtMost(maxHeight)
        val minCardHeight = (maxHeight * 0.50f).coerceAtMost(maxCardHeight)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(min = minCardHeight, max = maxCardHeight)
                .animateModalSurfaceEntrance(onDragDismiss = { if (canDismiss) onDismiss() })
                .testTag("app_update_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // --- Pinned Visual Header ---
                    val headerIcon = when (updateState.phase) {
                        AppUpdatePhase.DOWNLOADING -> Icons.Default.Download
                        AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> Icons.Default.Security
                        AppUpdatePhase.READY_TO_INSTALL,
                        AppUpdatePhase.UP_TO_DATE -> Icons.Default.CheckCircle
                        AppUpdatePhase.ERROR -> Icons.Default.ErrorOutline
                        else -> Icons.Default.SystemUpdate
                    }
                    val headerAccent = when (updateState.phase) {
                        AppUpdatePhase.ERROR -> MaterialTheme.colorScheme.error
                        AppUpdatePhase.READY_TO_INSTALL,
                        AppUpdatePhase.UP_TO_DATE -> Color(0xFF10B981)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val headerTitle = when (updateState.phase) {
                        AppUpdatePhase.DOWNLOADING -> if (isArabic) "جاري تحميل التحديث…" else "Downloading Update…"
                        AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> if (isArabic) "السماح بتثبيت التطبيقات" else "Allow App Installs"
                        AppUpdatePhase.READY_TO_INSTALL -> if (isArabic) "التحديث جاهز للتثبيت" else "Update Ready"
                        AppUpdatePhase.UP_TO_DATE -> if (isArabic) "أنت على أحدث إصدار" else "Up to Date"
                        AppUpdatePhase.ERROR -> if (isArabic) "تعذر إكمال التحديث" else "Update Error"
                        else -> if (isArabic) "تحديث متوفر" else "Update Available"
                    }
                    val headerSubtitle = when (updateState.phase) {
                        AppUpdatePhase.DOWNLOADING -> if (isArabic) "يرجى الانتظار حتى يكتمل التحميل" else "Please wait while the APK downloads"
                        AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> if (isArabic) "إذن لمرة واحدة للتثبيت المباشر" else "One-time permission for direct updates"
                        AppUpdatePhase.READY_TO_INSTALL -> if (isArabic) "جاهز للفتح عبر مثبت أندرويد" else "Ready to open in Android installer"
                        AppUpdatePhase.UP_TO_DATE -> when {
                            updateState.isCheckingInDialog && isArabic -> "جاري التحقق من التحديثات…"
                            updateState.isCheckingInDialog -> "Checking for updates…"
                            isArabic -> "ملاحظات هذا الإصدار"
                            else -> "Release notes for this version"
                        }
                        AppUpdatePhase.ERROR -> if (isArabic) "تحقق من الاتصال ثم أعد المحاولة" else "Check connection and try again"
                        else -> if (isArabic) "ما الجديد في هذا الإصدار" else "What's new in this release"
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isUpToDateHeader = updateState.phase == AppUpdatePhase.UP_TO_DATE
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .then(
                                            if (isUpToDateHeader) {
                                                Modifier
                                                    .clickable(enabled = !updateState.isCheckingInDialog) {
                                                        onRetry()
                                                    }
                                                    .testTag("app_update_up_to_date_quick_check")
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(headerAccent.copy(alpha = 0.14f))
                                            .border(1.dp, headerAccent.copy(alpha = 0.35f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isUpToDateHeader && updateState.isCheckingInDialog) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = headerAccent
                                            )
                                        } else {
                                            Icon(
                                                imageVector = headerIcon,
                                                contentDescription = null,
                                                tint = headerAccent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = headerTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = headerSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Compact EN | عربي toggle pill matching AppGuideModal
                                UpdateLanguageTogglePill(
                                    isArabic = isArabic,
                                    onToggle = { onSetArabic(!isArabic) },
                                    modifier = Modifier.testTag("app_update_lang_toggle")
                                )

                                if (canDismiss) {
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isArabic) "إغلاق" else "Close",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (release != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (updateState.phase == AppUpdatePhase.UP_TO_DATE) {
                                                release.tagName.ifBlank { "v${BuildConfig.VERSION_NAME}" }
                                            } else {
                                                "v${BuildConfig.VERSION_NAME}  →  ${release.tagName}"
                                            },
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = if (updateState.phase == AppUpdatePhase.UP_TO_DATE) {
                                                Color(0xFF10B981)
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (updateState.phase != AppUpdatePhase.UP_TO_DATE && release.apkSizeBytes > 0L) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Text(
                                                        text = NearbyMeshManager.formatTransferBytes(release.apkSizeBytes),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            textDirection = TextDirection.Ltr
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { openGitHubPage(release.htmlUrl) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                    contentDescription = "GitHub",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // --- Scrollable Body ---
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (updateState.phase) {
                            AppUpdatePhase.AVAILABLE,
                            AppUpdatePhase.UP_TO_DATE -> {
                                val isUpToDate = updateState.phase == AppUpdatePhase.UP_TO_DATE
                                ReleaseNotesBody(
                                    releaseNotes = release?.releaseNotes.orEmpty(),
                                    isArabic = isArabic,
                                    emptyFallbackText = when {
                                        isUpToDate && isArabic -> "أنت تستخدم أحدث إصدار من Cashier POS (v${BuildConfig.VERSION_NAME})."
                                        isUpToDate -> "You are on the latest version of Cashier POS (v${BuildConfig.VERSION_NAME})."
                                        isArabic -> "يتوفر إصدار أحدث من Cashier POS على GitHub."
                                        else -> "A newer version of Cashier POS is available on GitHub."
                                    }
                                )

                                if (!isUpToDate && release?.apkDownloadUrl.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isArabic) {
                                                "لم يتم إرفاق ملف APK لهذا الإصدار بعد. افتح صفحة GitHub للتحقق."
                                            } else {
                                                "No APK file was attached to this release yet. Open GitHub to check the release page."
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            AppUpdatePhase.DOWNLOADING -> {
                                val total = updateState.totalBytes
                                val done = updateState.downloadedBytes
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (total > 0L) {
                                            val fraction = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isArabic) "جاري التنزيل" else "Downloading",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${(fraction * 100).toInt()}%",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        textDirection = TextDirection.Ltr
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { fraction },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                            )
                                            Text(
                                                text = "${NearbyMeshManager.formatTransferBytes(done)} / ${NearbyMeshManager.formatTransferBytes(total)}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    textDirection = TextDirection.Ltr
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            LinearProgressIndicator(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                            )
                                            Text(
                                                text = if (isArabic) {
                                                    "تم تحميل ${NearbyMeshManager.formatTransferBytes(done)}…"
                                                } else {
                                                    "Downloaded ${NearbyMeshManager.formatTransferBytes(done)}…"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> {
                                UpdateStatusCard(
                                    icon = Icons.Default.Security,
                                    accent = MaterialTheme.colorScheme.primary,
                                    message = if (isArabic) {
                                        "يتطلب نظام أندرويد تفعيل خيار \"تثبيت التطبيقات غير المعروفة\" مرة واحدة لـ Cashier POS لتثبيت التحديثات مباشرة."
                                    } else {
                                        "Android requires enabling \"Install unknown apps\" once for Cashier POS so updates can install directly."
                                    }
                                )
                            }

                            AppUpdatePhase.READY_TO_INSTALL -> {
                                UpdateStatusCard(
                                    icon = Icons.Default.CheckCircle,
                                    accent = Color(0xFF10B981),
                                    message = if (isArabic) {
                                        "اكتمل التحميل بنجاح. اضغط على تثبيت التحديث لفتح مثبت أندرويد."
                                    } else {
                                        "Download complete. Tap Install Update to open Android's installer."
                                    }
                                )
                            }

                            AppUpdatePhase.ERROR -> {
                                UpdateStatusCard(
                                    icon = Icons.Default.ErrorOutline,
                                    accent = MaterialTheme.colorScheme.error,
                                    message = updateState.statusMessage ?: if (isArabic) {
                                        "تعذر التحقق من التحديث أو تحميله."
                                    } else {
                                        "Could not check or download the update."
                                    }
                                )
                            }

                            else -> Unit
                        }
                    }

                    // --- Pinned Bottom Action Bar ---
                    if (updateState.phase != AppUpdatePhase.DOWNLOADING) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (updateState.phase) {
                                AppUpdatePhase.AVAILABLE -> {
                                    TextButton(onClick = onDismiss) {
                                        Text(if (isArabic) "لاحقاً" else "Later")
                                    }
                                    if (!release?.apkDownloadUrl.isNullOrBlank()) {
                                        Button(
                                            onClick = onStartDownload,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("app_update_download_button")
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isArabic) "تحميل وتحديث" else "Download & Update",
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = { openGitHubPage(release?.htmlUrl ?: GitHubAppUpdater.RELEASES_PAGE_URL) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isArabic) "فتح على GitHub" else "Open on GitHub",
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> {
                                    TextButton(onClick = onDismiss) {
                                        Text(if (isArabic) "إغلاق" else "Close")
                                    }
                                    Button(
                                        onClick = onInstallNow,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("app_update_allow_install_button")
                                    ) {
                                        Text(
                                            text = if (isArabic) "السماح والتثبيت" else "Allow & Install",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                AppUpdatePhase.READY_TO_INSTALL -> {
                                    TextButton(onClick = onDismiss) {
                                        Text(if (isArabic) "إغلاق" else "Close")
                                    }
                                    Button(
                                        onClick = onInstallNow,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("app_update_install_button")
                                    ) {
                                        Text(
                                            text = if (isArabic) "تثبيت التحديث" else "Install Update",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                AppUpdatePhase.UP_TO_DATE -> {
                                    OutlinedButton(
                                        onClick = onRetry,
                                        enabled = !updateState.isCheckingInDialog
                                    ) {
                                        Text(
                                            when {
                                                updateState.isCheckingInDialog && isArabic -> "جاري التحقق…"
                                                updateState.isCheckingInDialog -> "Checking…"
                                                isArabic -> "التحقق مجدداً"
                                                else -> "Check Again"
                                            }
                                        )
                                    }
                                    Button(
                                        onClick = onDismiss,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (isArabic) "إغلاق" else "Close",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                AppUpdatePhase.ERROR -> {
                                    OutlinedButton(onClick = onDismiss) {
                                        Text(if (isArabic) "إغلاق" else "Close")
                                    }
                                    Button(
                                        onClick = onRetry,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (isArabic) "إعادة المحاولة" else "Retry",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                else -> {
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = onDismiss) {
                                        Text(if (isArabic) "إغلاق" else "Close")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseNotesBody(
    releaseNotes: String,
    isArabic: Boolean,
    emptyFallbackText: String
) {
    val bilingual = remember(releaseNotes) {
        GitHubAppUpdater.splitBilingualReleaseNotes(releaseNotes)
    }
    val showFallbackEnglishInArabicMode = isArabic && !bilingual.hasArabicSection && bilingual.english.isNotBlank()
    val activeNotes = when {
        isArabic && bilingual.hasArabicSection -> bilingual.arabic
        isArabic -> bilingual.english
        else -> bilingual.english.ifBlank { bilingual.arabic }
    }
    val sections = remember(activeNotes) {
        GitHubAppUpdater.parseReleaseNoteSections(activeNotes)
    }

    if (showFallbackEnglishInArabicMode) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ملاحظات هذا الإصدار متوفرة بالإنجليزية فقط",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    if (sections.isNotEmpty()) {
        val notesLayoutDir = if (isArabic && bilingual.hasArabicSection) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
        CompositionLocalProvider(LocalLayoutDirection provides notesLayoutDir) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sections.forEach { section ->
                    ReleaseNoteSectionCard(
                        section = section,
                        isArabic = notesLayoutDir == LayoutDirection.Rtl
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = emptyFallbackText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}

@Composable
private fun UpdateLanguageTogglePill(
    isArabic: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onToggle)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (!isArabic) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "EN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (!isArabic) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isArabic) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "عربي",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isArabic) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseNoteSectionCard(
    section: ReleaseNoteSection,
    isArabic: Boolean
) {
    val (icon, accent) = when (section.category) {
        ReleaseNoteCategory.NEW_FEATURES -> Icons.Default.AutoAwesome to Color(0xFF10B981)
        ReleaseNoteCategory.IMPROVEMENTS -> Icons.Default.Bolt to Color(0xFFF59E0B)
        ReleaseNoteCategory.BUG_FIXES -> Icons.Default.Build to Color(0xFF3B82F6)
        ReleaseNoteCategory.SECURITY -> Icons.Default.VerifiedUser to Color(0xFF8B5CF6)
        ReleaseNoteCategory.GENERAL -> Icons.Default.NewReleases to MaterialTheme.colorScheme.primary
    }
    val displayTitle = section.title.ifBlank {
        if (isArabic) "ما الجديد" else "What's New"
    }
    val codeBackground = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                section.items.forEach { rawItem ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = remember(rawItem, codeBackground) {
                                buildFormattedReleaseText(rawItem, codeBackground)
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 20.sp,
                                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    icon: ImageVector,
    accent: Color,
    message: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private val INLINE_MARKDOWN_REGEX = Regex("\\*\\*(.+?)\\*\\*|`([^`]+)`")

private fun buildFormattedReleaseText(raw: String, codeBg: Color): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in INLINE_MARKDOWN_REGEX.findAll(raw)) {
        if (match.range.first > cursor) {
            append(raw.substring(cursor, match.range.first))
        }
        val boldGroup = match.groups[1]?.value
        val codeGroup = match.groups[2]?.value
        when {
            boldGroup != null -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(boldGroup)
                pop()
            }
            codeGroup != null -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        background = codeBg,
                        fontSize = 12.sp
                    )
                )
                append(" $codeGroup ")
                pop()
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        append(raw.substring(cursor))
    }
}
