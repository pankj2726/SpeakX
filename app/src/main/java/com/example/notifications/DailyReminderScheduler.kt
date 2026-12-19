package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.ReminderPreferences
import java.util.Calendar

/**
 * Schedules respectful daily habit reminders (max 1/day, pause up to 14 days) using AlarmManager.setInexactRepeating
 * without requesting exact-alarm permission (Google Play policy compliant).
 */
object DailyReminderScheduler {
    const val CHANNEL_ID = "speakx_daily_habit"
    const val CHANNEL_NAME = "Daily practice reminders"
    const val EXTRA_NEXT_STEP = "next_step_text"
    const val MAX_PAUSE_DAYS = 14
    private const val REQUEST_CODE = 4201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Optional daily English practice nudge (at most once per day)."
        }
        manager.createNotificationChannel(channel)
    }

    fun applySchedule(
        context: Context,
        prefs: ReminderPreferences,
        nextSmallStep: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            putExtra(EXTRA_NEXT_STEP, nextSmallStep)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        if (!prefs.enabled) return

        ensureChannel(context)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, prefs.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, prefs.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowEpochMs) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val firstTriggerMs = maxOf(cal.timeInMillis, prefs.pausedUntilEpochMs)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            firstTriggerMs,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun pauseUntilEpochMs(days: Int, nowEpochMs: Long = System.currentTimeMillis()): Long {
        val boundedDays = days.coerceIn(1, MAX_PAUSE_DAYS)
        return nowEpochMs + boundedDays.toLong() * 24L * 60L * 60L * 1000L
    }

    fun shouldDeliverToday(
        prefs: ReminderPreferences,
        todayDateKey: String,
        nowEpochMs: Long
    ): Boolean {
        if (!prefs.enabled) return false
        if (prefs.pausedUntilEpochMs > nowEpochMs) return false
        if (prefs.lastSentDateKey == todayDateKey) return false
        return true
    }
}
