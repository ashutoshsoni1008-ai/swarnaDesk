package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.FormatUtils
import com.example.data.model.ShopSettings

object SwarnaNotificationManager {
    private const val CHANNEL_RATES = "swarna_live_rates"
    private const val CHANNEL_GIRVI = "swarna_girvi_alerts"
    private const val CHANNEL_BACKUP = "swarna_cloud_backup"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_RATES,
                    "Live Gold & Silver Rates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Notifications when live bullion rates are synced or updated." },
                NotificationChannel(
                    CHANNEL_GIRVI,
                    "Girvi Due & Overdue Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Reminders for Girvi pledge loans due soon or overdue." },
                NotificationChannel(
                    CHANNEL_BACKUP,
                    "Automatic Cloud Backup",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Confirmations when shop ledger syncs to cloud backup." }
            )
            channels.forEach { nm.createNotificationChannel(it) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postRateSyncNotification(context: Context, settings: ShopSettings) {
        if (!settings.notifyRateReminders || !hasNotificationPermission(context)) return
        ensureChannels(context)
        val body = "24K: ${FormatUtils.inr(settings.gold24kPer10g)}/10g • " +
            "22K: ${FormatUtils.inr(settings.gold22kPer10g())}/10g • " +
            "Silver: ${FormatUtils.inr(settings.silver999PerKg)}/kg"
        post(
            context = context,
            channelId = CHANNEL_RATES,
            notificationId = 1001,
            title = "${settings.shopName} — Live Rates Updated",
            body = body
        )
    }

    fun postGirviAlertNotification(
        context: Context,
        overdueCount: Int,
        dueSoonCount: Int
    ) {
        if (!hasNotificationPermission(context)) return
        if (overdueCount == 0 && dueSoonCount == 0) return
        ensureChannels(context)
        val summary = buildString {
            if (overdueCount > 0) append("$overdueCount Girvi loan(s) overdue")
            if (overdueCount > 0 && dueSoonCount > 0) append(" • ")
            if (dueSoonCount > 0) append("$dueSoonCount due within 3 days")
        }
        post(
            context = context,
            channelId = CHANNEL_GIRVI,
            notificationId = 2001,
            title = "Girvi Pledge Reminder",
            body = "$summary. Open Girvi Book to collect interest or follow up."
        )
    }

    fun postBackupNotification(context: Context, summary: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        post(
            context = context,
            channelId = CHANNEL_BACKUP,
            notificationId = 3001,
            title = "SwarnaDesk Cloud Backup Synced",
            body = summary
        )
    }

    private fun post(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        try {
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }
}
