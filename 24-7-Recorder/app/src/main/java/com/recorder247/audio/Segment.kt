package com.recorder247.audio

import java.io.File

/** A wall-clock-aligned chunk of buffered audio on disk. */
data class Segment(
    val file: File,
    val startEpochMs: Long,
    val durationMs: Long
) {
    val endEpochMs: Long get() = startEpochMs + durationMs

    companion object {
        // seg_<startEpochMs>_<durMs>.wav
        fun parse(f: File): Segment? {
            val name = f.name
            if (!name.startsWith("seg_") || !name.endsWith(".wav")) return null
            val core = name.removePrefix("seg_").removeSuffix(".wav")
            val parts = core.split("_")
            if (parts.size != 2) return null
            val start = parts[0].toLongOrNull() ?: return null
            val dur = parts[1].toLongOrNull() ?: return null
            return Segment(f, start, dur)
        }
        fun nameFor(startEpochMs: Long, durationMs: Long) = "seg_${startEpochMs}_${durationMs}.wav"
    }
}
