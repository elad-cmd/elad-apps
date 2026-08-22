package com.recorder247.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.recorder247.data.Prefs
import com.recorder247.util.Perms

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = Prefs(context)
        if (!prefs.autoStart || !Perms.hasMic(context)) return
        val svc = Intent(context, RecorderService::class.java).setAction(RecorderService.ACTION_START)
        ContextCompat.startForegroundService(context, svc)
    }
}
