package com.itamadersomajinc.pharmapos.domain

import com.itamadersomajinc.pharmapos.domain.engine.DriveResponse
import com.itamadersomajinc.pharmapos.domain.engine.DriveTransport
import com.itamadersomajinc.pharmapos.domain.engine.GoogleDriveBackup
import com.itamadersomajinc.pharmapos.domain.engine.HttpDriveTransport
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class GoogleDriveBackupTest {
    private val configured = BackupConfig(
        is_google_connected = true,
        google_account_email = "Google Apps Script",
        drive_web_app_url = "https://script.google.com/macros/s/TEST/exec",
        drive_shared_secret = "s3cret",
        drive_folder_name = "PharmaPOS_Backups"
    )

    @Test fun isConfiguredNeedsConnectionFlagAndHttpsUrl() {
        assertTrue(GoogleDriveBackup.isConfigured(configured))
        assertFalse(GoogleDriveBackup.isConfigured(configured.copy(is_google_connected = false)))
        assertFalse(GoogleDriveBackup.isConfigured(configured.copy(drive_web_app_url = "")))
        assertFalse(GoogleDriveBackup.isConfigured(configured.copy(drive_web_app_url = "http://insecure.example")))
        assertTrue(GoogleDriveBackup.hasEndpoint(configured.copy(is_google_connected = false)))
    }

    @Test fun uploadBodyCarriesBase64FileFolderAndSecret() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5, 127, -1)
        val json = JSONObject(GoogleDriveBackup.buildUploadBody(configured, "backup.sqlite.enc", bytes))
        assertEquals("upload", json.getString("action"))
        assertEquals("s3cret", json.getString("secret"))
        assertEquals("backup.sqlite.enc", json.getString("fileName"))
        assertEquals("PharmaPOS_Backups", json.getString("folder"))
        assertEquals("application/octet-stream", json.getString("mimeType"))
        assertTrue(bytes.contentEquals(Base64.getDecoder().decode(json.getString("contentBase64"))))

        val ping = JSONObject(GoogleDriveBackup.buildPingBody(configured))
        assertEquals("ping", ping.getString("action"))
        assertEquals("s3cret", ping.getString("secret"))
    }

    @Test fun parseResponseHandlesSuccessAndEveryFailureShape() {
        val ok = GoogleDriveBackup.parseResponse(200, """{"ok":true,"fileId":"abc123","url":"https://drive.google.com/file/d/abc123","message":"আপলোড হয়েছে"}""")
        assertTrue(ok.success)
        assertEquals("abc123", ok.fileId)
        assertEquals("https://drive.google.com/file/d/abc123", ok.url)

        val minimalOk = GoogleDriveBackup.parseResponse(200, """{"ok":true}""")
        assertTrue(minimalOk.success)
        assertNull(minimalOk.fileId)

        val denied = GoogleDriveBackup.parseResponse(200, """{"ok":false,"error":"ভুল সিক্রেট"}""")
        assertFalse(denied.success)
        assertEquals("ভুল সিক্রেট", denied.error)

        val notOk = GoogleDriveBackup.parseResponse(200, """{"ok":false}""")
        assertFalse(notOk.success)
        assertTrue(notOk.error!!.isNotBlank())

        val httpError = GoogleDriveBackup.parseResponse(500, "oops")
        assertFalse(httpError.success)
        assertTrue(httpError.error!!.contains("500"))

        val html = GoogleDriveBackup.parseResponse(200, "<html>Sign in</html>")
        assertFalse(html.success)
        assertTrue(html.error!!.isNotBlank())
    }

    @Test fun uploadPostsBodyToConfiguredUrlAndParsesReply() = runBlocking {
        var capturedUrl = ""
        var capturedBody = ""
        val transport = DriveTransport { url, body ->
            capturedUrl = url
            capturedBody = body
            DriveResponse(200, """{"ok":true,"fileId":"file-42"}""")
        }
        val result = GoogleDriveBackup.upload(configured, "db.enc", byteArrayOf(9, 8, 7), transport)
        assertTrue(result.success)
        assertEquals("file-42", result.fileId)
        assertEquals("https://script.google.com/macros/s/TEST/exec", capturedUrl)
        assertEquals("upload", JSONObject(capturedBody).getString("action"))

        val failed = GoogleDriveBackup.upload(configured, "db.enc", byteArrayOf(1), DriveTransport { _, _ -> DriveResponse(502, "") })
        assertFalse(failed.success)
    }

    @Test fun uploadAndPingRefuseWhenNotConnectedAndCatchNetworkErrors() = runBlocking {
        var called = false
        val spy = DriveTransport { _, _ -> called = true; DriveResponse(200, """{"ok":true}""") }

        val notConnected = GoogleDriveBackup.upload(configured.copy(is_google_connected = false), "db.enc", byteArrayOf(1), spy)
        assertFalse(notConnected.success)
        assertFalse(called)

        val noPingUrl = GoogleDriveBackup.ping(configured.copy(drive_web_app_url = ""), spy)
        assertFalse(noPingUrl.success)
        assertFalse(called)

        val pingOk = GoogleDriveBackup.ping(configured, spy)
        assertTrue(pingOk.success)
        assertTrue(called)

        val throwing = DriveTransport { _, _ -> throw java.io.IOException("offline") }
        val network = GoogleDriveBackup.upload(configured, "db.enc", byteArrayOf(1), throwing)
        assertFalse(network.success)
        assertTrue(network.error!!.isNotBlank())
        val pingNetwork = GoogleDriveBackup.ping(configured, throwing)
        assertFalse(pingNetwork.success)
    }

    @Test fun httpTransportIsAnInstantiableDefault() {
        assertTrue(HttpDriveTransport() is DriveTransport)
    }
}
