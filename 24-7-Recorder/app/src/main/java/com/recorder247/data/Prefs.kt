package com.recorder247.data

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("recorder247", Context.MODE_PRIVATE)

    var retentionHours: Int
        get() = sp.getInt("retention_hours", 24)
        set(v) = sp.edit().putInt("retention_hours", v).apply()

    var vadSensitivity: Int   // 0..100, higher = more sensitive (lower threshold)
        get() = sp.getInt("vad_sensitivity", 55)
        set(v) = sp.edit().putInt("vad_sensitivity", v).apply()

    var autoStart: Boolean
        get() = sp.getBoolean("auto_start", true)
        set(v) = sp.edit().putBoolean("auto_start", v).apply()

    var proxyBase: String
        get() = sp.getString("proxy_base", "") ?: ""
        set(v) = sp.edit().putString("proxy_base", v).apply()
}
