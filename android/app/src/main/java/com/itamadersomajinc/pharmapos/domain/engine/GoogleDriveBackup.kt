package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

data class DriveUploadResult(
    val success: Boolean,
    val fileId: String? = null,
    val url: String? = null,
    val message: String? = null,
    val error: String? = null
)

data class DriveResponse(val statusCode: Int, val body: String)

/** HTTP transport abstraction so Drive backup logic can be unit tested without a network. */
fun interface DriveTransport {
    fun postJson(url: String, jsonBody: String): DriveResponse
}

/**
 * Talks to a Google Apps Script Web App deployed in the user's own Google Drive.
 * The script saves the uploaded backup file into the Drive folder and returns its file id.
 * Using the user's own script means no Google Cloud OAuth client or signing fingerprint is needed.
 */
class HttpDriveTransport : DriveTransport {
    override fun postJson(url: String, jsonBody: String): DriveResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 30_000
            doOutput = true
            instanceFollowRedirects = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            } ?: ""
            return DriveResponse(code, body)
        } finally {
            connection.disconnect()
        }
    }
}

object GoogleDriveBackup {
    const val ACTION_UPLOAD = "upload"
    const val ACTION_PING = "ping"

    fun hasEndpoint(config: BackupConfig): Boolean =
        config.drive_web_app_url.trim().startsWith("https://")

    fun isConfigured(config: BackupConfig): Boolean =
        config.is_google_connected && hasEndpoint(config)

    fun buildPingBody(config: BackupConfig): String {
        val json = JSONObject()
        json.put("action", ACTION_PING)
        json.put("secret", config.drive_shared_secret)
        return json.toString()
    }

    fun buildUploadBody(config: BackupConfig, fileName: String, bytes: ByteArray): String {
        val json = JSONObject()
        json.put("action", ACTION_UPLOAD)
        json.put("secret", config.drive_shared_secret)
        json.put("fileName", fileName)
        json.put("folder", config.drive_folder_name.ifBlank { "PharmaPOS_Pharmacy_Backups" })
        json.put("mimeType", "application/octet-stream")
        json.put("contentBase64", Base64.getEncoder().encodeToString(bytes))
        return json.toString()
    }

    /** Parses the script response. Any non-2xx status, invalid JSON or `ok != true` becomes a failure. */
    fun parseResponse(statusCode: Int, body: String): DriveUploadResult {
        if (statusCode !in 200..299) {
            return DriveUploadResult(false, error = "Google Drive সার্ভার উত্তর দেয়নি (HTTP $statusCode)")
        }
        return try {
            val json = JSONObject(body)
            if (!json.optBoolean("ok", false)) {
                DriveUploadResult(false, error = json.optString("error").ifBlank { "Google Drive আপলোড ব্যর্থ হয়েছে" })
            } else {
                val fileId = json.optString("fileId").ifBlank { null }
                DriveUploadResult(
                    success = true,
                    fileId = fileId,
                    url = json.optString("url").ifBlank { null },
                    message = json.optString("message").ifBlank { "Google Drive-এ আপলোড সম্পন্ন" }
                )
            }
        } catch (_: Exception) {
            DriveUploadResult(false, error = "Google Drive থেকে ভুল উত্তর পাওয়া গেছে")
        }
    }

    suspend fun ping(config: BackupConfig, transport: DriveTransport = HttpDriveTransport()): DriveUploadResult =
        withContext(Dispatchers.IO) {
            if (!hasEndpoint(config)) {
                return@withContext DriveUploadResult(false, error = "Google Drive সংযোগ কনফিগার করা নেই (URL ও সিক্রেট দিন)")
            }
            try {
                val response = transport.postJson(config.drive_web_app_url.trim(), buildPingBody(config))
                parseResponse(response.statusCode, response.body)
            } catch (e: Exception) {
                DriveUploadResult(false, error = "ইন্টারনেট সংযোগ নেই বা সার্ভারে পৌঁছানো যায়নি: ${e.message ?: e.javaClass.simpleName}")
            }
        }

    suspend fun upload(
        config: BackupConfig,
        fileName: String,
        bytes: ByteArray,
        transport: DriveTransport = HttpDriveTransport()
    ): DriveUploadResult = withContext(Dispatchers.IO) {
        if (!isConfigured(config)) {
            return@withContext DriveUploadResult(false, error = "Google Drive সংযোগ কনফিগার করা নেই")
        }
        try {
            val response = transport.postJson(
                config.drive_web_app_url.trim(),
                buildUploadBody(config, fileName, bytes)
            )
            parseResponse(response.statusCode, response.body)
        } catch (e: Exception) {
            DriveUploadResult(false, error = "Google Drive আপলোড ব্যর্থ (নেটওয়ার্ক): ${e.message ?: e.javaClass.simpleName}")
        }
    }
}
