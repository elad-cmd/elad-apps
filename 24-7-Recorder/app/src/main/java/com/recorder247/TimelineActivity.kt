package com.recorder247

import android.media.MediaPlayer
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.recorder247.audio.Archiver
import com.recorder247.audio.RingBufferManager
import com.recorder247.util.TimeFmt
import java.io.File

class TimelineActivity : AppCompatActivity() {

    private lateinit var ring: RingBufferManager
    private lateinit var archiver: Archiver
    private lateinit var rangeText: TextView
    private lateinit var posText: TextView
    private lateinit var seek: SeekBar
    private lateinit var saveResult: TextView

    private var oldest = 0L
    private var newest = 0L
    private var selectedMs = 0L
    private var player: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_timeline)
        ring = RingBufferManager(File(filesDir, "buffer"))
        archiver = Archiver(ring)

        rangeText = findViewById(R.id.rangeText)
        posText = findViewById(R.id.posText)
        seek = findViewById(R.id.seek)
        saveResult = findViewById(R.id.saveResult)

        loadBounds()

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (newest > oldest) {
                    selectedMs = oldest + ((newest - oldest) * progress / 1000)
                    updatePos()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        findViewById<Button>(R.id.back5m).setOnClickListener { nudge(-5 * 60_000L) }
        findViewById<Button>(R.id.back1m).setOnClickListener { nudge(-60_000L) }
        findViewById<Button>(R.id.back15s).setOnClickListener { nudge(-15_000L) }
        findViewById<Button>(R.id.playBtn).setOnClickListener { playFromSelected() }
        findViewById<Button>(R.id.save1m).setOnClickListener { saveLast(60_000L) }
        findViewById<Button>(R.id.save5m).setOnClickListener { saveLast(5 * 60_000L) }
        findViewById<Button>(R.id.save30m).setOnClickListener { saveLast(30 * 60_000L) }
    }

    private fun loadBounds() {
        oldest = ring.oldestEpochMs()
        newest = ring.newestEndEpochMs()
        if (newest <= oldest) {
            rangeText.text = "אין עדיין הקלטה ב-buffer"
            posText.text = "—"
            seek.isEnabled = false
        } else {
            rangeText.text = "מ-${TimeFmt.clockShort(oldest)} עד ${TimeFmt.clockShort(newest)}"
            selectedMs = newest
            seek.progress = 1000
            updatePos()
        }
    }

    private fun nudge(deltaMs: Long) {
        if (newest <= oldest) return
        selectedMs = (selectedMs + deltaMs).coerceIn(oldest, newest)
        seek.progress = (((selectedMs - oldest) * 1000) / (newest - oldest)).toInt()
        updatePos()
    }

    private fun updatePos() {
        posText.text = TimeFmt.clock(selectedMs)
    }

    private fun playFromSelected() {
        if (newest <= oldest) return
        val to = minOf(selectedMs + 10 * 60_000L, newest)
        val tmp = File(cacheDir, "play_preview.wav")
        val ok = archiver.buildRangeWav(selectedMs, to, tmp)
        if (!ok) { Toast.makeText(this, "אין אודיו בקטע הזה (שקט)", Toast.LENGTH_SHORT).show(); return }
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(tmp.absolutePath)
                prepare()
                start()
            }
            Toast.makeText(this, "מנגן מ-${TimeFmt.clock(selectedMs)}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "שגיאת נגן", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveLast(spanMs: Long) {
        if (newest <= oldest) return
        val from = (newest - spanMs).coerceAtLeast(oldest)
        val archiveDir = File(filesDir, "archive").apply { mkdirs() }
        val target = File(archiveDir, "${TimeFmt.stamp(newest)}_${spanMs / 60000}min.wav")
        val ok = archiver.buildRangeWav(from, newest, target)
        saveResult.text = if (ok)
            "נשמר לארכיון: ${target.name} (${TimeFmt.duration(spanMs)})"
        else "אין אודיו לשמור (שקט)"
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }
}
