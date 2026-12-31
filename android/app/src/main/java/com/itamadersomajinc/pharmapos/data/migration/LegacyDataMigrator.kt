package com.itamadersomajinc.pharmapos.data.migration

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.itamadersomajinc.pharmapos.data.local.BackupHistoryEntity
import com.itamadersomajinc.pharmapos.data.local.BatchEntity
import com.itamadersomajinc.pharmapos.data.local.CashierClosingEntity
import com.itamadersomajinc.pharmapos.data.local.CustomerDueEntity
import com.itamadersomajinc.pharmapos.data.local.ExpenseEntity
import com.itamadersomajinc.pharmapos.data.local.PharmaDao
import com.itamadersomajinc.pharmapos.data.local.ProductEntity
import com.itamadersomajinc.pharmapos.data.local.SaleEntity
import com.itamadersomajinc.pharmapos.data.local.SettingEntity
import com.itamadersomajinc.pharmapos.data.local.SmsLogEntity
import com.itamadersomajinc.pharmapos.data.local.SupplierBillEntity
import com.itamadersomajinc.pharmapos.data.local.UserEntity
import com.itamadersomajinc.pharmapos.data.session.SessionStore
import java.io.File

/**
 * Safely imports an existing PharmaPOS (Tauri) SQLite database when the app is
 * upgraded in place. The legacy store kept every collection as JSON rows in
 * `records(collection, id, data)` plus a `meta` table. Those rows are copied
 * into the Room database once; the legacy file is never modified or deleted.
 */
class LegacyDataMigrator(
    private val context: Context,
    private val dao: PharmaDao,
    private val sessionStore: SessionStore
) {
    data class MigrationReport(
        val sourceFound: Boolean = false,
        val importedRecords: Int = 0,
        val setupCompleted: Boolean? = null
    )

    suspend fun migrateIfNeeded(): MigrationReport {
        if (sessionStore.snapshot().legacyMigrated) return MigrationReport()
        val candidate = findLegacyDatabase() ?: run {
            sessionStore.setLegacyMigrated(true)
            return MigrationReport()
        }
        var imported = 0
        var setupCompleted: Boolean? = null
        val db = try {
            SQLiteDatabase.openDatabase(candidate.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (_: Exception) {
            sessionStore.setLegacyMigrated(true)
            return MigrationReport()
        }
        try {
            if (!tableExists(db, "records")) {
                return MigrationReport()
            }
            val stamp = System.currentTimeMillis()
            db.rawQuery("SELECT collection, id, data FROM records ORDER BY rowid ASC", null).use { cursor ->
                var index = 0
                while (cursor.moveToNext()) {
                    val collection = cursor.getString(0)
                    val id = cursor.getString(1)
                    val data = cursor.getString(2) ?: continue
                    val ts = stamp + index
                    when (collection) {
                        "products" -> dao.putProduct(ProductEntity(id, normalizeProductJson(data), ts))
                        "batches" -> dao.putBatch(BatchEntity(id, normalizeBatchJson(data), ts))
                        "sales" -> dao.putSale(SaleEntity(id, data, ts))
                        "expenses" -> dao.putExpense(ExpenseEntity(id, data, ts))
                        "supplier_bills" -> dao.putSupplierBill(SupplierBillEntity(id, data, ts))
                        "customer_dues" -> dao.putCustomerDue(CustomerDueEntity(id, data, ts))
                        "cashier_closings" -> dao.putCashierClosing(CashierClosingEntity(id, data, ts))
                        "users" -> dao.putUser(UserEntity(id, data, ts))
                        "sms_logs" -> dao.putSmsLog(SmsLogEntity(id, data, ts))
                        "backup_history" -> dao.putBackupHistory(BackupHistoryEntity(id, data, ts))
                        "shop_profile" -> dao.putSetting(SettingEntity("shop_profile", data, ts))
                        "sms_config" -> dao.putSetting(SettingEntity("sms_config", data, ts))
                        "backup_config" -> dao.putSetting(SettingEntity("backup_config", data, ts))
                        else -> null
                    }?.let { imported++ }
                    index++
                }
            }
            if (tableExists(db, "meta")) {
                db.rawQuery("SELECT value FROM meta WHERE key = 'setup_completed'", null).use { cursor ->
                    if (cursor.moveToFirst()) {
                        setupCompleted = cursor.getString(0) == "true"
                    }
                }
            }
        } finally {
            db.close()
        }
        if (setupCompleted == true) {
            sessionStore.setSetupCompleted(true)
        }
        sessionStore.setLegacyMigrated(true)
        return MigrationReport(sourceFound = true, importedRecords = imported, setupCompleted = setupCompleted)
    }

    /** Old Tauri builds wrote pharmapos.db next to (or inside) the app files folder. */
    private fun findLegacyDatabase(): File? {
        val candidates = listOf(
            File(context.filesDir.parentFile, "pharmapos.db"),
            File(context.filesDir, "pharmapos.db"),
            File(context.filesDir, "pharmapos_legacy.db"),
            File(context.getExternalFilesDir(null), "pharmapos.db")
        )
        return candidates.firstOrNull { it.isFile && it.length() > 0 && it.name != "pharmapos_room.db" }
    }

    private fun tableExists(db: SQLiteDatabase, table: String): Boolean {
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use {
            return it.moveToFirst()
        }
    }

    // The JS Product type is unchanged; these helpers only guarantee defaults for old rows.
    private fun normalizeProductJson(raw: String): String {
        val obj = org.json.JSONObject(raw)
        if (!obj.has("pieces_per_box")) {
            obj.put("pieces_per_box", obj.optInt("pieces_per_strip", 10) * obj.optInt("strips_per_box", 10))
        }
        if (!obj.has("base_unit_name")) obj.put("base_unit_name", "Piece")
        return obj.toString()
    }

    private fun normalizeBatchJson(raw: String): String {
        val obj = org.json.JSONObject(raw)
        if (!obj.has("is_recalled")) obj.put("is_recalled", false)
        return obj.toString()
    }
}
