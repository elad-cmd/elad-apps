package com.recorder247.audio

import java.io.File

/** Builds a single trimmed WAV from the buffer over [fromMs,toMs]. Used for playback + archive. */
class Archiver(private val ring: RingBufferManager) {

    private val bytesPerMs = (WavIo.SAMPLE_RATE * WavIo.CHANNELS * (WavIo.BITS / 8)) / 1000 // 32

    /** @return true if any audio was written. */
    fun buildRangeWav(fromMs: Long, toMs: Long, target: File): Boolean {
        val segs = ring.segmentsInRange(fromMs, toMs)
        if (segs.isEmpty()) return false
        val chunks = ArrayList<ByteArray>()
        for (s in segs) {
            val pcm = WavIo.readPcm(s.file)
            if (pcm.isEmpty()) continue
            // portion of this segment that intersects the requested window
            val segFrom = maxOf(fromMs, s.startEpochMs)
            val segTo = minOf(toMs, s.endEpochMs)
            if (segTo <= segFrom) continue
            var startByte = ((segFrom - s.startEpochMs) * bytesPerMs).toInt().coerceIn(0, pcm.size)
            var endByte = ((segTo - s.startEpochMs) * bytesPerMs).toInt().coerceIn(0, pcm.size)
            // keep 2-byte sample alignment
            startByte -= startByte % 2
            endByte -= endByte % 2
            if (endByte > startByte) chunks.add(pcm.copyOfRange(startByte, endByte))
        }
        if (chunks.isEmpty()) return false
        WavIo.writeWavFromChunks(target, chunks)
        return true
    }
}
