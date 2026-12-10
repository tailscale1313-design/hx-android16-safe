package com.hx.safe

import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL

/** Safe finding: no credential is sent and no session is opened. */
data class Finding(
    val title: String,
    val severity: String,
    val detail: String,
    val score: Int,
    val hook: String,
    val remediation: String
)

data class Assessment(val target: String, val kind: String, val posture: String, val findings: List<Finding>, val errors: List<String>)

/** Optional integrations can implement this without changing the core analyzer. */
interface Connector { val id: String; suspend fun inspect(target: String): List<Finding> }
/** Optional local, non-destructive assessment capability. */
interface Skill { val id: String; suspend fun inspect(target: String, intent: String): List<Finding> }

object HxExtensions {
    val connectors = mutableMapOf<String, Connector>()
    val skills = mutableMapOf<String, Skill>()
}

object HxEngine {
    private val safeHooks = setOf("dump_file", "lfi_probe", "sqli_probe", "cmdi_probe")
    private val errorMarkers = listOf("sql syntax", "odbc", "stack trace", "include(", "command not found")

    suspend fun assess(target: String, intent: String, authorized: Boolean): Assessment {
        val kind = classify(target)
        if (!authorized) return Assessment(target, kind, "PASSIVE", listOf(
            Finding("Authorization required for active checks", "info", "Enable the local authorization toggle before network checks.", 0, "", "Use only on systems you own or are explicitly authorized to assess.")
        ), emptyList())
        val findings = mutableListOf<Finding>()
        val errors = mutableListOf<String>()
        try {
            val uri = normalize(target)
            val response = request(uri)
            if (response.status in 200..399) {
                val headers = response.headers
                if (headers.keys.none { it.equals("Content-Security-Policy", true) }) findings += Finding("Missing Content-Security-Policy", "medium", "The response does not advertise a CSP header.", 3, "", "Define a restrictive CSP appropriate to the application.")
                if (headers.keys.none { it.equals("Strict-Transport-Security", true) } && uri.startsWith("https://")) findings += Finding("Missing HSTS", "low", "HTTPS response lacks Strict-Transport-Security.", -1, "", "Enable HSTS after confirming all subdomains support HTTPS.")
                if (headers.keys.none { it.equals("X-Content-Type-Options", true) }) findings += Finding("Missing nosniff protection", "low", "The response lacks X-Content-Type-Options.", -1, "", "Send X-Content-Type-Options: nosniff.")
                val body = response.body.lowercase()
                if (errorMarkers.any { body.contains(it) }) findings += Finding("Verbose error signal", "medium", "The bounded response contains a framework or interpreter error marker.", 3, "sqli_probe", "Disable detailed production errors and review the relevant handler.")
                for (path in listOf("/.git/HEAD", "/.env", "/wp-login.php")) {
                    val probe = request(uri.trimEnd('/') + path)
                    if (probe.status in 200..299 && path != "/wp-login.php") findings += Finding("Potentially exposed $path", "high", "A bounded request returned HTTP ${probe.status}; no content was downloaded beyond the response cap.", 11, "dump_file", "Deny access to deployment metadata and secrets at the web server.")
                }
            } else errors += "HTTP ${response.status} from $uri"
        } catch (e: Exception) { errors += "${e::class.simpleName}: ${e.message ?: "request failed"}" }
        HxExtensions.connectors.values.forEach { connector -> try { findings += connector.inspect(target) } catch (e: Exception) { errors += "connector ${connector.id}: ${e.message}" } }
        HxExtensions.skills.values.forEach { skill -> try { findings += skill.inspect(target, intent) } catch (e: Exception) { errors += "skill ${skill.id}: ${e.message}" } }
        return Assessment(target, kind, "AUTHORIZED SAFE PROBES", findings.sortedByDescending { it.score }.take(50), errors)
    }

    private data class Response(val status: Int, val headers: Map<String, List<String>>, val body: String)
    private fun request(raw: String): Response {
        val conn = URL(raw).openConnection() as HttpURLConnection
        conn.connectTimeout = 5000; conn.readTimeout = 5000; conn.instanceFollowRedirects = false; conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", "HX-safe/1.0")
        return try { Response(conn.responseCode, conn.headerFields, conn.inputStream.bufferedReader().use { it.readText().take(65536) }) } finally { conn.disconnect() }
    }
    private fun normalize(raw: String): String = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
    private fun classify(raw: String): String = when { raw.contains("@") -> "email"; raw.startsWith("+") -> "phone"; Uri.parse(normalize(raw)).host?.matches(Regex("\\d+(\\.\\d+){3}")) == true -> "ip"; raw.contains("/") -> "url"; else -> "domain" }
}
