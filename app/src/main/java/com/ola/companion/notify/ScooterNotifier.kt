package com.ola.companion.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ola.companion.R

/** Builds charging/battery/security alerts and Android 16 Live Update charging notifications. */
object ScooterNotifier {

    const val CHANNEL_ALERTS = "ola_alerts"
    const val CHANNEL_LIVE = "ola_live_charging"
    private const val ID_LIVE_CHARGING = 2100

    private const val COLOR_MINT = 0xFF3BE39E.toInt()
    private const val COLOR_AMBER = 0xFFF8C257.toInt()
    private const val COLOR_BLUE = 0xFF5B8CFF.toInt()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, "Scooter alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Charging, battery and security alerts"
            },
        )
        // Android 16 Live Updates require IMPORTANCE_DEFAULT or higher to qualify for promotion.
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_LIVE, "Live charging status", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Ongoing charging progress pill on lock screen and status bar"
                setSound(null, null)
                enableVibration(false)
            },
        )
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun canPostPromoted(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 36) {
            context.getSystemService(NotificationManager::class.java).canPostPromotedNotifications()
        } else {
            false
        }

    fun alert(context: Context, id: Int, title: String, text: String) {
        if (!canPost(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_charge)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp(context))
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun updateChargingLive(
        context: Context,
        vehicleName: String,
        soc: Int,
        chargeLimit: Int,
        eta: String? = null,
        rangeKm: Int? = null,
    ) {
        if (!canPost(context)) return
        ensureChannels(context)
        val clampedSoc = soc.coerceIn(0, 100)
        val clampedCap = chargeLimit.coerceIn(50, 100)
        val title = "$vehicleName · Charging"
        val details = buildList {
            add("$clampedSoc% → $clampedCap%")
            if (!eta.isNullOrBlank()) add(eta)
            if (rangeKm != null && rangeKm > 0) add("$rangeKm km range")
        }.joinToString(" · ")

        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 36) {
            val style = Notification.ProgressStyle()
                .setProgress(clampedSoc)
                .setStyledByProgress(true)
                .addProgressSegment(Notification.ProgressStyle.Segment(clampedCap).setColor(COLOR_MINT))
                .apply {
                    if (clampedCap < 100) {
                        addProgressSegment(Notification.ProgressStyle.Segment(100 - clampedCap).setColor(COLOR_AMBER))
                    }
                }
                .addProgressPoint(Notification.ProgressStyle.Point(clampedCap).setColor(COLOR_BLUE))
                .setProgressTrackerIcon(Icon.createWithResource(context, R.drawable.ic_stat_charge))

            val liveExtras = Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
            }
            val chipText = if (!eta.isNullOrBlank() && eta.length <= 5) "$clampedSoc% · $eta" else "$clampedSoc%"

            val notification = Notification.Builder(context, CHANNEL_LIVE)
                .setSmallIcon(R.drawable.ic_stat_charge)
                .setContentTitle(title)
                .setContentText(details)
                .setSubText("Cap $clampedCap%")
                .setShortCriticalText(chipText)
                .setColor(COLOR_MINT)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setStyle(style)
                .addExtras(liveExtras)
                .setContentIntent(openApp(context))
                .build()
            manager.notify(ID_LIVE_CHARGING, notification)
        } else {
            val notification = NotificationCompat.Builder(context, CHANNEL_LIVE)
                .setSmallIcon(R.drawable.ic_stat_charge)
                .setContentTitle(title)
                .setContentText(details)
                .setSubText("Cap $clampedCap%")
                .setColor(COLOR_MINT)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setProgress(100, clampedSoc, false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(context))
                .build()
            NotificationManagerCompat.from(context).notify(ID_LIVE_CHARGING, notification)
        }
    }

    fun cancelChargingLive(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_LIVE_CHARGING)
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
