package com.hx.safe

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Optional release endpoint. Keep blank for a fully offline build. */
object ReleaseConfig {
    const val manifestUrl = ""
    const val currentVersion = "1.0"
}

data class ReleaseInfo(val version: String, val apkUrl: String, val notes: String = "")

object ReleaseClient {
    fun check(): Result<ReleaseInfo?> = runCatching {
        if (ReleaseConfig.manifestUrl.isBlank()) return@runCatching null
        val connection = URL(ReleaseConfig.manifestUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        connection.requestMethod = "GET"
        return@runCatching try {
            val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            ReleaseInfo(json.optString("version"), json.optString("apkUrl"), json.optString("notes"))
        } finally { connection.disconnect() }
    }
}
