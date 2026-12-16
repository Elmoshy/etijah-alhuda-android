package com.elmoshy.etijah

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.util.Date

object AdhanScheduler {
    private fun alarmIntent(ctx: Context, prayer: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, 1001, Intent(ctx, AdhanReceiver::class.java).putExtra("prayer", prayer),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun reminderIntent(ctx: Context, prayer: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, 1003, Intent(ctx, ReminderReceiver::class.java).putExtra("prayer", prayer),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun canSchedule(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    fun scheduleNext(ctx: Context) {
        try {
            if (!canSchedule(ctx)) return
            val prefs = Prefs(ctx)
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val city = prefs.resolveCity(ctx)
            val offsets = prefs.offsets()
            val next = PrayerEngine.next(city, Date(), offsets) { prefs.enabled(it) }
            if (next == null) {
                am.cancel(alarmIntent(ctx, 0))
                am.cancel(reminderIntent(ctx, 0))
                return
            }
            val show = PendingIntent.getActivity(
                ctx, 1002, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(next.time.time, show), alarmIntent(ctx, next.index))

            val rem = prefs.reminderMinutes
            val remIntent = reminderIntent(ctx, next.index)
            if (rem > 0) {
                val at = next.time.time - rem * 60_000L
                if (at > System.currentTimeMillis()) {
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), remIntent)
                } else am.cancel(remIntent)
            } else am.cancel(remIntent)
        } catch (_: SecurityException) { }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val prayer = intent.getIntExtra("prayer", -1)
        val name = if (prayer in 0..4) PrayerEngine.prayerNames[prayer] else "الصلاة"
        val prefs = Prefs(ctx)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("reminder", "تذكير الصلاة", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(ctx, 1004, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, "reminder")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("قرب وقت صلاة $name")
            .setContentText("باقي ${prefs.reminderMinutes.arabized()} دقيقة")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(2000 + prayer.coerceAtLeast(0), n) } catch (_: SecurityException) { }
        AdhanScheduler.scheduleNext(ctx)
    }
}
