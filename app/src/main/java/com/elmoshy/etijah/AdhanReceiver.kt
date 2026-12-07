package com.elmoshy.etijah

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val prayer = intent.getIntExtra("prayer", -1)
        ContextCompat.startForegroundService(ctx, Intent(ctx, AdhanService::class.java).putExtra("prayer", prayer))
        AdhanScheduler.scheduleNext(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = AdhanScheduler.scheduleNext(ctx)
}
