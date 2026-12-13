package com.elmoshy.etijah

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat

/** إشعار "بعد كذا دقيقة أذان ..." (بدون صوت أذان) */
object ReminderNotifier {
    private const val CHANNEL = "reminder"

    fun show(ctx: Context, prayer: Int, minutes: Int) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "تذكير قبل الصلاة", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 4, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val name = if (prayer in 0..4) PrayerEngine.names[prayer] else "الصلاة"
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("بعد $minutes دقيقة أذان $name")
            .setContentText("استعد للصلاة")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { nm.notify(300 + prayer.coerceIn(0, 4), n) } catch (e: SecurityException) { }
    }
}

@Composable
fun ReminderCard(state: AppState) {
    val ctx = LocalContext.current
    Surface(shape = RoundedCornerShape(20.dp), color = C.S1, border = BorderStroke(1.dp, C.Edge), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("تذكير قبل الصلاة", color = C.Tx, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "بدون", 5 to "5", 10 to "10", 15 to "15", 30 to "30").forEach { (m, label) ->
                    val on = state.remindMin == m
                    Button(
                        onClick = { state.setRemind(m); AdhanScheduler.scheduleNext(ctx) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp), contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (on) C.Gold else C.S1, contentColor = if (on) C.OnGold else C.Dim)
                    ) { Text(label, fontSize = 14.sp) }
                }
            }
            Text("بالدقايق قبل موعد الأذان", color = C.Dim, fontSize = 12.sp)
        }
    }
}
