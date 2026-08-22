package com.recorder247.audio

import java.io.File

/** Owns the rolling on-disk buffer: enumerate, prune by retention, query ranges. */
class RingBufferManager(private val bufferDir: File) {

    init { if (!bufferDir.exists()) bufferDir.mkdirs() }

    fun dir(): File = bufferDir

    fun segments(): List<Segment> =
        (bufferDir.listFiles() ?: emptyArray())
            .mapNotNull { Segment.parse(it) }
            .sortedBy { it.startEpochMs }

    fun totalBytes(): Long =
        (bufferDir.listFiles() ?: emptyArray()).sumOf { it.length() }

    fun oldestEpochMs(): Long = segments().firstOrNull()?.startEpochMs ?: 0L
    fun newestEndEpochMs(): Long = segments().lastOrNull()?.endEpochMs ?: 0L

    /** Delete segments older than retention. */
    fun prune(retentionMs: Long, nowMs: Long) {
        val cutoff = nowMs - retentionMs
        for (s in segments()) {
            if (s.endEpochMs < cutoff) s.file.delete()
        }
    }

    /** Segments overlapping [fromMs, toMs], ordered. */
    fun segmentsInRange(fromMs: Long, toMs: Long): List<Segment> =
        segments().filter { it.endEpochMs > fromMs && it.startEpochMs < toMs }
}
