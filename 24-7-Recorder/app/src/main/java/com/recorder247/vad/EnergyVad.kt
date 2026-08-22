package com.recorder247.vad

import kotlin.math.sqrt

/**
 * Simple, reliable RMS energy gate with hysteresis. sensitivity 0..100 (higher = catches quieter).
 * Good enough to drop dead-silence; sherpa-onnx silero VAD replaces it later.
 */
class EnergyVad(sensitivity: Int) : VadGate {
    // Map sensitivity to an RMS threshold. Higher sensitivity -> lower threshold.
    private val threshold: Double = run {
        val s = sensitivity.coerceIn(0, 100)
        // threshold from ~1200 (insensitive) down to ~180 (very sensitive)
        1200.0 - (s / 100.0) * 1020.0
    }
    private var level = 0

    override fun isSpeech(pcm: ByteArray, len: Int): Boolean {
        var sumSq = 0.0
        var count = 0
        var i = 0
        while (i + 1 < len) {
            val sample = (pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)
            val v = sample.toShort().toInt()
            sumSq += (v * v).toDouble()
            count++
            i += 2
        }
        if (count == 0) { level = 0; return false }
        val rms = sqrt(sumSq / count)
        level = ((rms / 3000.0) * 100.0).toInt().coerceIn(0, 100)
        return rms >= threshold
    }

    override fun lastLevel(): Int = level
}
