package com.recorder247.net

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Talks to the existing transcribe-proxy. The shared secret is injected at build time
 * (workflow replaces __APP_SECRET__). Endpoints:
 *   POST {base}/transcribe        (multipart audio) -> { text }
 *   POST {base}/parse-command     (json {text})     -> { action }   [to be added server-side]
 *   POST {base}/summarize-range   (json {text})     -> { summary }  [to be added server-side]
 */
class ProxyClient(private val base: String) {
    private val secret = "__APP_SECRET__"
    private val http = OkHttpClient.Builder()
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    fun transcribe(wav: File, language: String = "he"): String {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", wav.name, wav.asRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("language", language)
            .build()
        val req = Request.Builder()
            .url("$base/transcribe")
            .addHeader("x-app-secret", secret)
            .post(body).build()
        http.newCall(req).execute().use { resp ->
            val txt = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw RuntimeException("transcribe ${resp.code}")
            return JSONObject(txt).optString("text", "")
        }
    }

    fun summarizeRange(text: String): String = postJson("summarize-range", text, "summary")
    fun parseCommand(text: String): String = postJson("parse-command", text, "action")

    private fun postJson(path: String, text: String, field: String): String {
        val payload = JSONObject().put("text", text).toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("$base/$path")
            .addHeader("x-app-secret", secret)
            .post(payload).build()
        http.newCall(req).execute().use { resp ->
            val txt = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw RuntimeException("$path ${resp.code}")
            return JSONObject(txt).optString(field, "")
        }
    }
}
