package com.elmoshy.etijah

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Date

/** بيجدول اقرب أذان بـ setAlarmClock (معفي من Doze ومش محتاج اذن منبهات دقيقة) */
object AdhanScheduler {
    private fun alarmIntent(ctx: Context, prayer: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, 1001, Intent(ctx, AdhanReceiver::class.java).putExtra("prayer", prayer),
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
            am.setAlarmClock(AlarmManager.AlarmClockInfo(next.time.time, show), alarmIntent(ctx, next.index))
        } catch (e: SecurityException) {
            // الإذن اتسحب بين الفحص والجدولة — التطبيق يفتح عادي والأذان يتجدول لما الإذن يرجع
        }
    }
}
