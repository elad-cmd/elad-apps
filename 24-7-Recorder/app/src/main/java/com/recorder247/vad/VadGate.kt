package com.recorder247.vad

/**
 * Decides whether a frame of PCM contains speech worth keeping.
 * Phase 1 default: EnergyVad. Future: SherpaVad (silero) behind the same interface.
 */
interface VadGate {
    /** @param pcm 16-bit little-endian mono samples. @return true if speech-like. */
    fun isSpeech(pcm: ByteArray, len: Int): Boolean
    /** Live level 0..100 for the UI meter. */
    fun lastLevel(): Int
}
