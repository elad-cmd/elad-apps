package com.recorder247.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.recorder247.audio.Archiver
import com.recorder247.audio.AudioCaptureEngine
import com.recorder247.audio.RingBufferManager
import com.recorder247.data.Prefs
import com.recorder247.data.RecorderState
import com.recorder247.speaker.TalkRatioMeter
import com.recorder247.util.Notifications
import com.recorder247.util.TimeFmt
import com.recorder247.vad.EnergyVad
import java.io.File

class RecorderService : Service() {

    private lateinit var ring: RingBufferManager
    private lateinit var talk: TalkRatioMeter
    private lateinit var engine: AudioCaptureEngine
    private lateinit var prefs: Prefs
    private lateinit var archiver: Archiver
    private var wakeLock: PowerManager.WakeLock? = null
    private var paused = false

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        ring = RingBufferManager(File(filesDir, "buffer"))
        talk = TalkRatioMeter()
        archiver = Archiver(ring)
        engine = AudioCaptureEngine(
            ring = ring,
            vad = EnergyVad(prefs.vadSensitivity),
            talk = talk,
            retentionMsProvider = { prefs.retentionHours * 3600_000L }
        )
        Notifications.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_MARK -> markMoment()
            ACTION_STOP -> { stopEverything(); return START_NOT_STICKY }
            else -> resume() // ACTION_START / null
        }
        return START_STICKY
    }

    private fun goForeground() {
        val notif = Notifications.build(this, paused)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        ServiceCompat.startForeground(this, Notifications.NOTIF_ID, notif, type)
    }

    private fun resume() {
        paused = false
        RecorderState.running = true
        RecorderState.paused = false
        goForeground()
        acquireWake()
        engine.start()
    }

    private fun pause() {
        paused = true
        RecorderState.paused = true
        engine.stop()
        releaseWake()
        goForeground() // refresh notification actions
    }

    private fun markMoment() {
        // Quick capture: save the most recent ~2 minutes of buffered audio to archive.
        val newest = ring.newestEndEpochMs()
        if (newest <= 0) return
        val from = newest - 120_000L
        val archiveDir = File(filesDir, "archive").apply { mkdirs() }
        val target = File(archiveDir, "${TimeFmt.stamp(newest)}_mark.wav")
        try { archiver.buildRangeWav(from, newest, target) } catch (_: Exception) {}
    }

    private fun stopEverything() {
        engine.stop()
        releaseWake()
        RecorderState.running = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWake() {
        if (wakeLock == null) {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "recorder247:capture")
        }
        if (wakeLock?.isHeld != true) wakeLock?.acquire()
    }

    private fun releaseWake() {
        if (wakeLock?.isHeld == true) wakeLock?.release()
    }

    override fun onDestroy() {
        engine.stop()
        releaseWake()
        RecorderState.running = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.recorder247.START"
        const val ACTION_PAUSE = "com.recorder247.PAUSE"
        const val ACTION_RESUME = "com.recorder247.RESUME"
        const val ACTION_MARK = "com.recorder247.MARK"
        const val ACTION_STOP = "com.recorder247.STOP"
    }
}
