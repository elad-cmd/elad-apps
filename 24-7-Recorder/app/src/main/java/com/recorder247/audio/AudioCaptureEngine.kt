package com.recorder247.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.recorder247.data.RecorderState
import com.recorder247.speaker.TalkRatioMeter
import com.recorder247.vad.VadGate
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * The heart: continuous AudioRecord capture -> VAD gate -> 60s wall-clock segments -> ring buffer.
 * Fully silent segments are dropped. Runs on its own thread; start()/stop() are the control surface.
 */
class AudioCaptureEngine(
    private val ring: RingBufferManager,
    private val vad: VadGate,
    private val talk: TalkRatioMeter,
    private val retentionMsProvider: () -> Long
) {
    @Volatile private var running = false
    private var thread: Thread? = null

    private val sampleRate = WavIo.SAMPLE_RATE
    private val segmentMs = 60_000L
    private val bytesPerMs = (sampleRate * 2) / 1000 // 32 for 16k mono 16-bit

    fun isRunning() = running

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "capture-engine").also { it.start() }
    }

    fun stop() {
        running = false
        thread?.join(1500)
        thread = null
        RecorderState.level = 0
    }

    @SuppressLint("MissingPermission")
    private fun loop() {
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val recBufSize = maxOf(minBuf, sampleRate * 2) // ~1s

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                recBufSize
            )
        } catch (e: Exception) {
            running = false
            return
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release(); running = false; return
        }

        val frame = ByteArray(bytesPerMs.toInt() * 20) // 20ms frames
        val segBuf = ByteArrayOutputStream(sampleRate * 2 * 65)
        var segStartEpoch = System.currentTimeMillis()
        var segSpeechBytes = 0L
        var lastPrune = 0L

        try {
            recorder.startRecording()
            while (running) {
                val read = recorder.read(frame, 0, frame.size)
                if (read <= 0) continue

                val speech = vad.isSpeech(frame, read)
                RecorderState.level = vad.lastLevel()

                val frameMs = read.toLong() / bytesPerMs
                if (speech) {
                    segSpeechBytes += read
                    talk.addSpeech(frameMs, null) // classifier unknown until enrollment
                }
                segBuf.write(frame, 0, read)

                val elapsed = System.currentTimeMillis() - segStartEpoch
                if (elapsed >= segmentMs) {
                    flushSegment(segBuf, segStartEpoch, segSpeechBytes)
                    segBuf.reset()
                    segStartEpoch = System.currentTimeMillis()
                    segSpeechBytes = 0

                    val now = System.currentTimeMillis()
                    if (now - lastPrune > 30_000) {
                        ring.prune(retentionMsProvider(), now)
                        lastPrune = now
                        publishBufferStats()
                    }
                }
            }
            // final flush on stop
            flushSegment(segBuf, segStartEpoch, segSpeechBytes)
            publishBufferStats()
        } catch (_: Exception) {
        } finally {
            try { recorder.stop() } catch (_: Exception) {}
            recorder.release()
            RecorderState.level = 0
        }
    }

    private fun flushSegment(buf: ByteArrayOutputStream, startEpoch: Long, speechBytes: Long) {
        if (speechBytes <= 0) return          // drop fully-silent segment (battery/space saving)
        val pcm = buf.toByteArray()
        if (pcm.isEmpty()) return
        val durMs = WavIo.durationMs(pcm.size)
        val f = File(ring.dir(), Segment.nameFor(startEpoch, durMs))
        try { WavIo.writeWav(f, pcm) } catch (_: Exception) {}
    }

    private fun publishBufferStats() {
        RecorderState.bufferOldestEpochMs = ring.oldestEpochMs()
        RecorderState.bufferNewestEpochMs = ring.newestEndEpochMs()
        RecorderState.bufferBytes = ring.totalBytes()
        RecorderState.selfRatio = talk.ratio()
    }
}
