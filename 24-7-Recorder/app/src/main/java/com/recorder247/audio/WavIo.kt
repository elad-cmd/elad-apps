package com.recorder247.audio

import java.io.File
import java.io.RandomAccessFile

/** Minimal 16-bit PCM mono WAV writer/reader. Reliable, no codecs (Encoder impl for phase 1). */
object WavIo {
    const val SAMPLE_RATE = 16000
    const val CHANNELS = 1
    const val BITS = 16

    fun writeWav(target: File, pcm: ByteArray) {
        target.outputStream().use { out ->
            out.write(header(pcm.size))
            out.write(pcm)
        }
    }

    /** Concatenate raw PCM byte arrays into one WAV. */
    fun writeWavFromChunks(target: File, chunks: List<ByteArray>) {
        val total = chunks.sumOf { it.size }
        target.outputStream().use { out ->
            out.write(header(total))
            for (c in chunks) out.write(c)
        }
    }

    /** Read the PCM data chunk (skips the 44-byte canonical header). */
    fun readPcm(src: File): ByteArray {
        val all = src.readBytes()
        return if (all.size > 44) all.copyOfRange(44, all.size) else ByteArray(0)
    }

    fun durationMs(pcmBytes: Int): Long {
        val bytesPerSec = SAMPLE_RATE * CHANNELS * (BITS / 8)
        return (pcmBytes.toLong() * 1000L) / bytesPerSec
    }

    private fun header(dataLen: Int): ByteArray {
        val byteRate = SAMPLE_RATE * CHANNELS * (BITS / 8)
        val blockAlign = CHANNELS * (BITS / 8)
        val totalLen = dataLen + 36
        val h = ByteArray(44)
        fun putStr(off: Int, s: String) { for (i in s.indices) h[off + i] = s[i].code.toByte() }
        fun putIntLE(off: Int, v: Int) {
            h[off] = (v and 0xff).toByte()
            h[off + 1] = ((v shr 8) and 0xff).toByte()
            h[off + 2] = ((v shr 16) and 0xff).toByte()
            h[off + 3] = ((v shr 24) and 0xff).toByte()
        }
        fun putShortLE(off: Int, v: Int) {
            h[off] = (v and 0xff).toByte()
            h[off + 1] = ((v shr 8) and 0xff).toByte()
        }
        putStr(0, "RIFF"); putIntLE(4, totalLen); putStr(8, "WAVE")
        putStr(12, "fmt "); putIntLE(16, 16); putShortLE(20, 1); putShortLE(22, CHANNELS)
        putIntLE(24, SAMPLE_RATE); putIntLE(28, byteRate); putShortLE(32, blockAlign); putShortLE(34, BITS)
        putStr(36, "data"); putIntLE(40, dataLen)
        return h
    }
}
