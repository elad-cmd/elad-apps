package com.recorder247.data

/** Lightweight shared state polled by the UI. No heavy deps. */
object RecorderState {
    @Volatile var running: Boolean = false
    @Volatile var paused: Boolean = false
    @Volatile var level: Int = 0            // 0..100 live mic level
    @Volatile var selfRatio: Int = -1       // 0..100, -1 = unknown (no enrollment yet)
    @Volatile var bufferOldestEpochMs: Long = 0L
    @Volatile var bufferNewestEpochMs: Long = 0L
    @Volatile var bufferBytes: Long = 0L
}
