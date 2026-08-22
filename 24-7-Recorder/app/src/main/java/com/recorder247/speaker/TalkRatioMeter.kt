package com.recorder247.speaker

/**
 * Phase 1 placeholder for talk-time ratio. Until enrollment + speaker embedding
 * (sherpa-onnx) exist, self vs others cannot be told apart, so ratio stays unknown (-1).
 * The plumbing (per-segment accounting, live update) is here so the real SpeakerEngine
 * only needs to fill in classify().
 */
class TalkRatioMeter {
    private var selfMs = 0L
    private var othersMs = 0L
    var enrolled = false

    /** @param isSelf null = unknown speaker (no enrollment). */
    fun addSpeech(frameMs: Long, isSelf: Boolean?) {
        when (isSelf) {
            true -> selfMs += frameMs
            false -> othersMs += frameMs
            null -> {}
        }
    }

    /** 0..100 or -1 if unknown. */
    fun ratio(): Int {
        if (!enrolled) return -1
        val total = selfMs + othersMs
        if (total == 0L) return -1
        return ((selfMs * 100) / total).toInt()
    }

    fun reset() { selfMs = 0; othersMs = 0 }
}
