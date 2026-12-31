package com.itamadersomajinc.pharmapos.data.backup

import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.itamadersomajinc.pharmapos.data.repository.PharmaRepositoryImpl
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import com.itamadersomajinc.pharmapos.domain.model.BackupSnapshot
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.security.KeyStore
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local encrypted backup manager. Snapshots are real JSON exports of the Room
 * database, encrypted with AES-256-GCM (Android Keystore key) when enabled,
 * stored in the app backup folder and recorded in the backup history table.
 */
class BackupManager(
    private val context: Context,
    private val repository: PharmaRepository
) {
    private val stamp: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    suspend fun createLocalSnapshot(alsoSaveToDownloads: Boolean = true): BackupSnapshot =
        withContext(Dispatchers.IO) {
            val config = repository.backupConfig().first()
            val json = repository.exportSnapshotJson()
            val now = LocalDateTime.now()
            val fileName = "pharmapos_db_${if (config.encryption_enabled) "encrypted_" else ""}${now.format(stamp)}.sqlite${if (config.encryption_enabled) ".enc" else ""}"
            val payload: ByteArray = if (config.encryption_enabled) encrypt(json.toByteArray(Charsets.UTF_8)) else json.toByteArray(Charsets.UTF_8)

            val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
            val file = File(backupDir, fileName)
            file.writeBytes(payload)

            if (alsoSaveToDownloads) {
                runCatching { saveToDownloads(fileName, payload, "application/octet-stream") }
            }

            val displayTime = formatDisplay(now)
            val snapshot = BackupSnapshot(
                id = "bk-local-${System.currentTimeMillis()}",
                filename = fileName,
                size_kb = maxOf(1, (payload.size / 1024)),
                created_at = displayTime,
                storage_type = "LOCAL",
                is_encrypted = config.encryption_enabled,
                status = "SUCCESS"
            )
            repository.addBackupSnapshot(snapshot)
            repository.saveBackupConfig(config.copy(last_backup_time = displayTime))

            // Cloud copy: upload the same (encrypted) file to the user's Google Drive via Apps Script.
            if (com.itamadersomajinc.pharmapos.domain.engine.GoogleDriveBackup.isConfigured(config)) {
                val uploaded = com.itamadersomajinc.pharmapos.domain.engine.GoogleDriveBackup.upload(config, fileName, payload)
                repository.addBackupSnapshot(
                    BackupSnapshot(
                        id = "bk-drive-${System.currentTimeMillis()}",
                        filename = fileName,
                        size_kb = maxOf(1, payload.size / 1024),
                        created_at = displayTime,
                        storage_type = "GOOGLE_DRIVE",
                        is_encrypted = config.encryption_enabled,
                        status = if (uploaded.success) "SUCCESS" else "FAILED",
                        drive_file_id = uploaded.fileId
                    )
                )
            }
            snapshot
        }

    private fun formatDisplay(now: LocalDateTime): String {
        val bengali = com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
        val date = "${now.year}-${now.monthValue.toString().padStart(2, '0')}-${now.dayOfMonth.toString().padStart(2, '0')}"
        val time = "${now.hour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
        return "${bengali.toBengaliNumber(date)} ${bengali.toBengaliNumber(time)}"
    }

    /** Writes a file into the public Downloads collection (API 29+) or app documents (older). */
    fun saveToDownloads(fileName: String, bytes: ByteArray, mimeType: String): String =
        FileExporter.saveToDownloads(context, fileName, bytes, mimeType)

    private fun encrypt(plain: ByteArray): ByteArray {
        val key = getOrCreateKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        return byteArrayOf(1) + byteArrayOf(iv.size.toByte()) + iv + encrypted
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        const val KEY_ALIAS = "pharmapos_backup_key"
    }
}
