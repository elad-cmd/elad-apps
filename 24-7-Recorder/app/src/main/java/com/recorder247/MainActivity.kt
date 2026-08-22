package com.recorder247

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.recorder247.data.RecorderState
import com.recorder247.service.RecorderService
import com.recorder247.util.Perms
import com.recorder247.util.TimeFmt

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var bufferText: TextView
    private lateinit var levelBar: ProgressBar
    private lateinit var pauseBtn: Button
    private lateinit var markBtn: Button
    private lateinit var timelineBtn: Button

    private val ui = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { refresh(); ui.postDelayed(this, 300) }
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { startRecordingService() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.statusText)
        bufferText = findViewById(R.id.bufferText)
        levelBar = findViewById(R.id.levelBar)
        pauseBtn = findViewById(R.id.pauseBtn)
        markBtn = findViewById(R.id.markBtn)
        timelineBtn = findViewById(R.id.timelineBtn)

        pauseBtn.setOnClickListener { togglePause() }
        markBtn.setOnClickListener {
            send(RecorderService.ACTION_MARK)
            markBtn.text = "נשמר ✓"
            ui.postDelayed({ markBtn.text = getString(R.string.action_mark) }, 1200)
        }
        timelineBtn.setOnClickListener {
            startActivity(Intent(this, TimelineActivity::class.java))
        }

        if (Perms.allGranted(this)) startRecordingService()
        else permLauncher.launch(Perms.required())
    }

    private fun startRecordingService() {
        if (!Perms.hasMic(this)) return
        val i = Intent(this, RecorderService::class.java).setAction(RecorderService.ACTION_START)
        ContextCompat.startForegroundService(this, i)
    }

    private fun togglePause() {
        if (RecorderState.paused) send(RecorderService.ACTION_RESUME)
        else send(RecorderService.ACTION_PAUSE)
    }

    private fun send(action: String) {
        val i = Intent(this, RecorderService::class.java).setAction(action)
        ContextCompat.startForegroundService(this, i)
    }

    private fun refresh() {
        val paused = RecorderState.paused
        val running = RecorderState.running
        statusText.text = when {
            !running -> "לא פעיל"
            paused -> "מושהה"
            else -> "מקליט"
        }
        statusText.setTextColor(
            ContextCompat.getColor(this, if (paused || !running) R.color.paused else R.color.accent)
        )
        pauseBtn.text = if (paused) getString(R.string.action_resume) else getString(R.string.action_pause)
        levelBar.progress = if (paused) 0 else RecorderState.level

        val oldest = RecorderState.bufferOldestEpochMs
        val newest = RecorderState.bufferNewestEpochMs
        val span = if (oldest > 0 && newest > oldest) newest - oldest else 0L
        val mb = RecorderState.bufferBytes / (1024 * 1024)
        val ratio = RecorderState.selfRatio
        val ratioStr = if (ratio in 0..100) " · אתה מדבר ${ratio}%" else ""
        bufferText.text = if (span > 0)
            "יש ${TimeFmt.humanSpan(span)} אחורה · ${mb}MB$ratioStr"
        else "אוסף buffer…$ratioStr"
    }

    override fun onResume() { super.onResume(); ui.post(tick) }
    override fun onPause() { super.onPause(); ui.removeCallbacks(tick) }
}
