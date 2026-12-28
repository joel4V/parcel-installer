package dev.parcel.installer.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class VirusTotalReport(
    val sha256: String,
    val malicious: Int,
    val suspicious: Int,
    val harmless: Int,
    val undetected: Int,
    val timeout: Int,
    val reputation: Int,
    val permalink: String,
    val typeDescription: String?
) {
    val totalEngines: Int
        get() = malicious + suspicious + harmless + undetected + timeout

    val flaggedCount: Int
        get() = malicious + suspicious

    val isClean: Boolean
        get() = flaggedCount == 0
}

sealed interface VirusTotalState {
    data object Idle : VirusTotalState
    data object Scanning : VirusTotalState
    data class Report(val report: VirusTotalReport) : VirusTotalState
    data class NotFound(val sha256: String, val permalink: String) : VirusTotalState
    data class Error(val message: String, val recoverable: Boolean = true) : VirusTotalState
}

/**
 * Zero-dependency VirusTotal API v3 client using HttpURLConnection.
 * Only sends the file's SHA-256 hash — the APK itself is never uploaded.
 */
object VirusTotalClient {

    private const val BASE_URL = "https://www.virustotal.com/api/v3/files/"
    private const val GUI_BASE_URL = "https://www.virustotal.com/gui/file/"

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            var read = input.read(buffer)
            while (read >= 0) {
                if (read > 0) digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    suspend fun lookupHash(sha256: String, apiKey: String): VirusTotalState = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            return@withContext VirusTotalState.Error(
                message = "Add your VirusTotal API key in Settings first.",
                recoverable = false
            )
        }
        val cleanHash = sha256.trim().lowercase(Locale.US)
        if (!Regex("^[0-9a-f]{64}$").matches(cleanHash)) {
            return@withContext VirusTotalState.Error("Invalid SHA-256 hash.")
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL("$BASE_URL$cleanHash")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("x-apikey", trimmedKey)
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val report = parseFileReportJson(cleanHash, body)
                    VirusTotalState.Report(report)
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    VirusTotalState.NotFound(
                        sha256 = cleanHash,
                        permalink = "$GUI_BASE_URL$cleanHash"
                    )
                }
                HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN -> {
                    VirusTotalState.Error("Invalid VirusTotal API key (HTTP $code). Check your key in Settings.")
                }
                429 -> {
                    VirusTotalState.Error("VirusTotal rate limit reached (HTTP 429). Wait a moment and retry.")
                }
                else -> {
                    VirusTotalState.Error("VirusTotal returned HTTP $code.")
                }
            }
        } catch (t: Throwable) {
            VirusTotalState.Error(
                message = t.message?.takeIf { it.isNotBlank() } ?: "Unable to reach VirusTotal."
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun parseFileReportJson(sha256: String, rawJson: String): VirusTotalReport {
        val root = JSONObject(rawJson)
        val data = root.getJSONObject("data")
        val attrs = data.getJSONObject("attributes")
        val stats = attrs.optJSONObject("last_analysis_stats") ?: JSONObject()

        return VirusTotalReport(
            sha256 = sha256.lowercase(Locale.US),
            malicious = stats.optInt("malicious", 0),
            suspicious = stats.optInt("suspicious", 0),
            harmless = stats.optInt("harmless", 0),
            undetected = stats.optInt("undetected", 0),
            timeout = stats.optInt("timeout", 0),
            reputation = attrs.optInt("reputation", 0),
            permalink = "$GUI_BASE_URL${sha256.lowercase(Locale.US)}",
            typeDescription = attrs.optString("type_description").takeIf { it.isNotBlank() }
        )
    }
}
