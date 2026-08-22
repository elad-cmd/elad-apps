package com.recorder247.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.recorder247.MainActivity
import com.recorder247.R
import com.recorder247.service.RecorderService

object Notifications {
    const val CHANNEL_ID = "recorder_fgs"
    const val NOTIF_ID = 2471

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    ctx.getString(R.string.notif_channel),
                    NotificationManager.IMPORTANCE_LOW
                ).apply { setShowBadge(false) }
                mgr.createNotificationChannel(ch)
            }
        }
    }

    private fun pi(ctx: Context, action: String, req: Int): PendingIntent {
        val i = Intent(ctx, RecorderService::class.java).setAction(action)
        return PendingIntent.getService(
            ctx, req, i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun build(ctx: Context, paused: Boolean): Notification {
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_rec)
            .setContentTitle(ctx.getString(if (paused) R.string.notif_paused else R.string.notif_recording))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (paused) {
            b.addAction(0, ctx.getString(R.string.action_resume), pi(ctx, RecorderService.ACTION_RESUME, 1))
        } else {
            b.addAction(0, ctx.getString(R.string.action_pause), pi(ctx, RecorderService.ACTION_PAUSE, 2))
            b.addAction(0, ctx.getString(R.string.action_mark), pi(ctx, RecorderService.ACTION_MARK, 3))
        }
        b.addAction(0, ctx.getString(R.string.action_open), PendingIntent.getActivity(
            ctx, 4, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        ))
        return b.build()
    }
}
