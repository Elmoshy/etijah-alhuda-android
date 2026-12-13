package com.elmoshy.etijah

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Date

/** بيجدول اقرب أذان بـ setAlarmClock (معفي من Doze ومش محتاج اذن منبهات دقيقة) */
object AdhanScheduler {
    private fun alarmIntent(ctx: Context, prayer: Int, reminder: Boolean = false): PendingIntent = PendingIntent.getBroadcast(
        ctx, 1001, Intent(ctx, AdhanReceiver::class.java).putExtra("prayer", prayer).putExtra("reminder", reminder),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** هل إذن المنبهات الدقيقة متاح؟ (قبل أندرويد 12 مش محتاجينه) */
    fun canSchedule(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    fun scheduleNext(ctx: Context) {
        try {
            if (!canSchedule(ctx)) return // من غير الإذن نعدّي بهدوء بدل ما التطبيق يكرش
            val prefs = Prefs(ctx)
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val next = PrayerEngine.next(Cities.all[prefs.cityIndex], Date()) { prefs.enabled(it) }
            if (next == null) { am.cancel(alarmIntent(ctx, 0)); return }
            val show = PendingIntent.getActivity(
                ctx, 1002, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // لو التذكير متفعّل: أول منبّه بيبقى قبل الأذان بالدقايق المختارة وبعده منبّه الأذان نفسه
            val remind = prefs.remindMin
            val reminderAt = next.time.time - remind * 60_000L
            val useReminder = remind > 0 && reminderAt > System.currentTimeMillis()
            val trigger = if (useReminder) reminderAt else next.time.time
            am.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, show), alarmIntent(ctx, next.index, useReminder))
        } catch (e: SecurityException) {
            // الإذن اتسحب بين الفحص والجدولة — التطبيق يفتح عادي والأذان يتجدول لما الإذن يرجع
        }
    }
}
