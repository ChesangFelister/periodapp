package com.example.cyclea.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.cyclea.MainActivity

object Notifier {
    private const val CHANNEL = "reminders"

    fun ensureChannel(ctx: Context) {
        val channel = NotificationChannel(CHANNEL, "Gentle reminders", NotificationManager.IMPORTANCE_DEFAULT)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(ctx: Context, type: Int, discreet: Boolean) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val (title, text) = if (discreet) {
            "A gentle reminder" to "Open the app when you have a moment."
        } else when (type) {
            ReminderScheduler.TYPE_SOON -> "Your period may start soon" to "Keep supplies close, and be kind to yourself."
            ReminderScheduler.TYPE_LATE -> "Your period may be a little late" to "Cycles vary. Log it when it arrives."
            else -> "How are you feeling today?" to "Take a moment to log how your day is going."
        }

        // Looks up res/drawable/ic_notification by name, so this file doesn't depend on the generated R class.
        val icon = ctx.resources.getIdentifier("ic_notification", "drawable", ctx.packageName)
            .takeIf { it != 0 } ?: android.R.drawable.ic_popup_reminder

        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(text)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(ctx).notify(type, n)
    }
}