package com.example.util

import android.Manifest
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.mesh.SharedBarcodePayload
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.arabicPlural
import com.example.ui.i18n.isolateLtr
import java.util.concurrent.atomic.AtomicBoolean

object BeamNotificationHelper {

    private const val CHANNEL_ID = "pos_incoming_beam_channel_v2"
    private const val CHANNEL_NAME = "Incoming Barcode Beams"
    private const val NOTIFICATION_ID_BASE = 4100
    private const val NOTIFICATION_ID_JOIN = 4101

    private val isAppResumed = AtomicBoolean(true)
    private val hasPostedNotification = AtomicBoolean(false)

    private fun isArabicEnabled(context: Context): Boolean = try {
        val prefs = context.getSharedPreferences("pos_prefs", Context.MODE_PRIVATE)
        AppLanguage.fromCode(prefs.getString("app_language_v1", AppLanguage.ENGLISH.code)) == AppLanguage.ARABIC
    } catch (_: Throwable) {
        false
    }

    fun setAppForegroundState(inForeground: Boolean, context: Context? = null) {
        isAppResumed.set(inForeground)
        if (inForeground && context != null && hasPostedNotification.compareAndSet(true, false)) {
            cancelAllBeamNotifications(context)
        }
    }

    fun shouldShowBackgroundOrLockScreenNotification(context: Context): Boolean {
        return try {
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val isDeviceLocked = keyguardManager?.isKeyguardLocked == true
            !isAppResumed.get() || isDeviceLocked
        } catch (_: Throwable) {
            !isAppResumed.get()
        }
    }

    private fun ensureChannelCreated(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val beamChannel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Lock-screen and background alerts when another register beams a barcode or message."
                    enableVibration(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(beamChannel)
            }
        }
    }

    fun showIncomingBeamNotification(
        context: Context,
        payload: SharedBarcodePayload,
        queuedCount: Int
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            ensureChannelCreated(context, manager)

            val isArabic = isArabicEnabled(context)
            val sender = payload.senderDeviceName.ifBlank { if (isArabic) "جهاز كاشير" else "Peer Register" }
            val hasBarcode = payload.barcode.isNotBlank()
            val hasText = payload.name.isNotBlank()

            val title = if (isArabic) {
                when {
                    queuedCount > 1 -> {
                        val n = isolateLtr(queuedCount.toString())
                        val beamsText = arabicPlural(
                            count = queuedCount,
                            zero = "0 رسائل بيم",
                            one = "رسالة بيم واحدة",
                            two = "رسالتا بيم",
                            few = "$n رسائل بيم",
                            many = "$n رسالة بيم",
                            other = "$n رسالة بيم"
                        )
                        "$beamsText بانتظارك (الأحدث من $sender)"
                    }
                    hasBarcode && hasText -> "باركود وملاحظة من $sender"
                    hasBarcode -> "باركود مستلم بـ بيم من $sender"
                    else -> "رسالة من $sender"
                }
            } else {
                when {
                    queuedCount > 1 -> "$queuedCount Beams Waiting (Latest from $sender)"
                    hasBarcode && hasText -> "Barcode & Note from $sender"
                    hasBarcode -> "Barcode Beamed from $sender"
                    else -> "Message from $sender"
                }
            }

            val bodyText = if (isArabic) {
                when {
                    hasText && hasBarcode -> "${payload.name} • [${isolateLtr(payload.barcode)}] — اضغط للفتح والمسح"
                    hasBarcode -> "الباركود: ${isolateLtr(payload.barcode)} — اضغط للعرض والمسح"
                    else -> "${payload.name} — اضغط للعرض"
                }
            } else {
                when {
                    hasText && hasBarcode -> "${payload.name} • [${payload.barcode}] — Tap to open & scan"
                    hasBarcode -> "Barcode: ${payload.barcode} — Tap to view & scan"
                    else -> "${payload.name} — Tap to view"
                }
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("from_beam_notification", true)
            }

            val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_BASE,
                launchIntent,
                pendingIntentFlags
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_mesh_beam)
                .setContentTitle(title)
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            hasPostedNotification.set(true)
            manager.notify(NOTIFICATION_ID_BASE, notification)
        } catch (_: Throwable) {
            // Ignored if notification service is unavailable
        }
    }

    fun showRegisterJoinedNotification(
        context: Context,
        registerName: String
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            ensureChannelCreated(context, manager)

            val isArabic = isArabicEnabled(context)
            val safeName = registerName.trim().ifBlank { if (isArabic) "جهاز كاشير" else "Register" }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_JOIN,
                launchIntent,
                pendingIntentFlags
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_mesh_beam)
                .setContentTitle(if (isArabic) "انضم جهاز كاشير جديد للمتجر" else "New Register Joined Store")
                .setContentText(if (isArabic) "$safeName انضم إلى شبكة متجرك." else "$safeName joined your store network.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            manager.notify(NOTIFICATION_ID_JOIN, notification)
        } catch (_: Throwable) {
            // Ignored if notification service is unavailable
        }
    }

    fun cancelAllBeamNotifications(context: Context) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(NOTIFICATION_ID_BASE)
        } catch (_: Throwable) {
        }
    }
}
