package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ProgressRulesEngine
import com.example.data.SpeakXLocalCache

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val cache = SpeakXLocalCache.fromContext(context)
        val prefs = cache.getReminderPreferences()
        val todayKey = ProgressRulesEngine.todayDateKey()
        val now = System.currentTimeMillis()
        if (!DailyReminderScheduler.shouldDeliverToday(prefs, todayKey, now)) return

        DailyReminderScheduler.ensureChannel(context)
        val nextStep = intent.getStringExtra(DailyReminderScheduler.EXTRA_NEXT_STEP)
            ?.takeIf { it.isNotBlank() }
            ?: "5 minutes of English speaking practice is ready when you are."

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, DailyReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Your 5-minute SpeakX practice")
            .setContentText(nextStep)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(4201, notification)
        cache.saveReminderPreferences(prefs.copy(lastSentDateKey = todayKey))
    }
}
