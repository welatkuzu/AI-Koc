package com.wlt.ai_koc.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.wlt.ai_koc.MainActivity

class StudyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Çalışma ve Tekrar Hatırlatıcıları",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "AI-Koç günlük çalışma ve hatalı soru tekrar bildirimleri"
            }
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "AI-Koç Çalışma Zamanı"
        val message = intent.getStringExtra(EXTRA_MESSAGE)
            ?: "Günlük hedeflerini tamamlamak ve hatalı sorularını tekrar etmek için kısa bir odak seansı başlat!"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)

        val prefs = context.getSharedPreferences(StudyReminderManager.PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(StudyReminderManager.KEY_ENABLED, false)) {
            val hour = prefs.getInt(StudyReminderManager.KEY_HOUR, 20)
            val minute = prefs.getInt(StudyReminderManager.KEY_MINUTE, 0)
            StudyReminderManager.scheduleDailyReminder(context, hour, minute)
        }
    }

    companion object {
        const val CHANNEL_ID = "ai_koc_study_reminder_channel"
        const val NOTIFICATION_ID = 2026
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_MESSAGE = "extra_reminder_message"
    }
}