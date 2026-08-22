package com.recorder247.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFmt {
    private val hm = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val hms = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    fun clock(epochMs: Long): String = hms.format(Date(epochMs))
    fun clockShort(epochMs: Long): String = hm.format(Date(epochMs))
    fun stamp(epochMs: Long): String = stamp.format(Date(epochMs))

    fun duration(ms: Long): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    fun humanSpan(ms: Long): String {
        val minutes = ms / 60000
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 -> "${h} שעות ${if (m > 0) "ו-$m דק'" else ""}".trim()
            else -> "${m} דקות"
        }
    }
}
