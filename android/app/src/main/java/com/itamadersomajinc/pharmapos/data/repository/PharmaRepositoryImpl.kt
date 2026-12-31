package com.itamadersomajinc.pharmapos.data.repository

import androidx.room.withTransaction
import com.itamadersomajinc.pharmapos.data.local.BackupHistoryEntity
import com.itamadersomajinc.pharmapos.data.local.BatchEntity
import com.itamadersomajinc.pharmapos.data.local.CashierClosingEntity
import com.itamadersomajinc.pharmapos.data.local.CrdtLogEntity
import com.itamadersomajinc.pharmapos.data.local.CustomerDueEntity
import com.itamadersomajinc.pharmapos.data.local.ExpenseEntity
import com.itamadersomajinc.pharmapos.data.local.MetaEntity
import com.itamadersomajinc.pharmapos.data.local.PharmaDao
import com.itamadersomajinc.pharmapos.data.local.PharmaPosDatabase
import com.itamadersomajinc.pharmapos.data.local.ProductEntity
import com.itamadersomajinc.pharmapos.data.local.SaleEntity
import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.data.local.SettingEntity
import com.itamadersomajinc.pharmapos.data.local.SmsLogEntity
import com.itamadersomajinc.pharmapos.data.local.SupplierBillEntity
import com.itamadersomajinc.pharmapos.data.local.UserEntity
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import com.itamadersomajinc.pharmapos.domain.model.BackupSnapshot
import com.itamadersomajinc.pharmapos.domain.model.CRDTLogEntry
import com.itamadersomajinc.pharmapos.domain.model.CashierClosing
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.OnboardingSetupPayload
import com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.SmsGatewayConfig
import com.itamadersomajinc.pharmapos.domain.model.SmsLogEntry
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.model.SupplierBill
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong

class PharmaRepositoryImpl(
    private val db: PharmaPosDatabase,
    private val dao: PharmaDao,
    private val json: Json,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val today: () -> String = { LocalDate.now().toString() }
) : PharmaRepository {

    private val tick = AtomicLong(0)

    /** Strictly increasing write stamp so newest rows stay first, as in the old SQLite store. */
    private fun stamp(): Long = synchronized(tick) {
        val base = now()
        val last = tick.get()
        val next = if (base > last) base else last + 1
        tick.set(next)
        next
    }

    private fun <T> decode(raw: String, serializer: KSerializer<T>): T? =
        try { json.decodeFromString(serializer, raw) } catch (_: Exception) { null }

    private fun <T> encode(serializer: KSerializer<T>, value: T): String = json.encodeToString(serializer, value)

    // --- Seed / bootstrap ---

    override suspend fun ensureSeeded() {
        if (dao.productCount() == 0) {
            val base = now()
            db.withTransaction {
                SeedData.initialProducts.reversed().forEachIndexed { index, product ->
                    dao.putProduct(ProductEntity(product.id, encode(Product.serializer(), product), base - index))
                }
            }
        }
        if (dao.batchCount() == 0) {
            val base = now()
            db.withTransaction {
                SeedData.initialBatches.reversed().forEachIndexed { index, batch ->
                    dao.putBatch(BatchEntity(batch.id, encode(StockBatch.serializer(), batch), base - index))
                }
            }
        }
        if (dao.settingOnce(KEY_PROFILE) == null) {
            dao.putSetting(SettingEntity(KEY_PROFILE, encode(PharmacyProfile.serializer(), SeedData.initialPharmacyProfile), now()))
        }
        if (dao.settingOnce(KEY_SMS) == null) {
            dao.putSetting(SettingEntity(KEY_SMS, encode(SmsGatewayConfig.serializer(), SeedData.initialSmsConfig), now()))
        }
        if (dao.settingOnce(KEY_BACKUP) == null) {
            dao.putSetting(SettingEntity(KEY_BACKUP, encode(BackupConfig.serializer(), SeedData.initialBackupConfig), now()))
        }
    }

    override suspend fun isSetupCompleted(): Boolean = dao.getMeta(KEY_SETUP_COMPLETED) == "true"

    override suspend fun setSetupCompleted(completed: Boolean) {
        dao.putMeta(MetaEntity(KEY_SETUP_COMPLETED, completed.toString()))
    }

    override suspend fun getUserById(id: String): AppUser? =
        dao.users().first().firstOrNull { it.id == id }?.let { decode(it.data, AppUser.serializer()) }

    override suspend fun bootstrapFirstTimeSetup(payload: OnboardingSetupPayload): AppUser {
        ensureSettings()
        val currentProfile = profileOnce()
        val profile = currentProfile.copy(
            pharmacy_name = payload.pharmacy.pharmacy_name,
            owner_name = payload.pharmacy.owner_name,
            drug_license_no = payload.pharmacy.drug_license_no,
            address = payload.pharmacy.address,
            phone = payload.pharmacy.phone,
            printer_paper_width = payload.pharmacy.printer_paper_width,
            logo_url = payload.pharmacy.logo_url ?: currentProfile.logo_url
        )
        val admin = AppUser(
            id = "usr-admin-${now()}",
            name = payload.admin.name,
            username = payload.admin.username.lowercase(),
            role = "SUPER_ADMIN",
            phone = payload.admin.phone,
            pin = com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.hashIfNeeded(payload.admin.pin),
            status = "ACTIVE",
            created_at = today()
        )
        db.withTransaction {
            dao.putSetting(SettingEntity(KEY_PROFILE, encode(PharmacyProfile.serializer(), profile), stamp()))
            dao.putUser(UserEntity(admin.id, encode(AppUser.serializer(), admin), stamp()))
            dao.putMeta(MetaEntity(KEY_SETUP_COMPLETED, "true"))
        }
        return admin
    }

    override suspend fun ensureDemoMode(): Pair<AppUser, PharmacyProfile> {
        ensureSeeded()
        val existingUsers = dao.users().first().mapNotNull { decode(it.data, AppUser.serializer()) }
        val demoUser: AppUser
        if (existingUsers.isEmpty()) {
            demoUser = SeedData.demoAdminUser.copy(
                created_at = today(),
                pin = com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.hashIfNeeded(SeedData.demoAdminUser.pin)
            )
            dao.putUser(UserEntity(demoUser.id, encode(AppUser.serializer(), demoUser), stamp()))
        } else {
            demoUser = existingUsers.first()
        }
        val currentProfile = profileOnce()
        val profile = if (currentProfile.pharmacy_name.isBlank()) {
            val demo = SeedData.demoPharmacyProfile
            saveProfile(demo)
            demo
        } else currentProfile
        dao.putMeta(MetaEntity(KEY_SETUP_COMPLETED, "true"))
        return demoUser to profile
    }

    private suspend fun ensureSettings() {
        if (dao.settingOnce(KEY_PROFILE) == null) {
            dao.putSetting(SettingEntity(KEY_PROFILE, encode(PharmacyProfile.serializer(), SeedData.initialPharmacyProfile), now()))
        }
        if (dao.settingOnce(KEY_SMS) == null) {
            dao.putSetting(SettingEntity(KEY_SMS, encode(SmsGatewayConfig.serializer(), SeedData.initialSmsConfig), now()))
        }
        if (dao.settingOnce(KEY_BACKUP) == null) {
            dao.putSetting(SettingEntity(KEY_BACKUP, encode(BackupConfig.serializer(), SeedData.initialBackupConfig), now()))
        }
    }

    // --- Products ---
    override fun products(): Flow<List<Product>> =
        dao.products().map { rows -> rows.mapNotNull { decode(it.data, Product.serializer()) } }

    override suspend fun saveProduct(product: Product) {
        dao.putProduct(ProductEntity(product.id, encode(Product.serializer(), product), stamp()))
    }

    override suspend fun deleteProduct(id: String) = dao.deleteProduct(id)

    // --- Batches ---
    override fun batches(): Flow<List<StockBatch>> =
        dao.batches().map { rows -> rows.mapNotNull { decode(it.data, StockBatch.serializer()) } }

    override suspend fun saveBatch(batch: StockBatch) {
        dao.putBatch(BatchEntity(batch.id, encode(StockBatch.serializer(), batch), stamp()))
    }

    override suspend fun toggleBatchRecall(batchId: String) {
        db.withTransaction {
            val rows = dao.batches().first()
            val row = rows.firstOrNull { it.id == batchId } ?: return@withTransaction
            val batch = decode(row.data, StockBatch.serializer()) ?: return@withTransaction
            val updated = batch.copy(is_recalled = !batch.is_recalled)
            dao.putBatch(BatchEntity(row.id, encode(StockBatch.serializer(), updated), stamp()))
        }
    }

    // --- Sales ---
    override fun sales(): Flow<List<SaleTransaction>> =
        dao.sales().map { rows -> rows.mapNotNull { decode(it.data, SaleTransaction.serializer()) } }

    override suspend fun createSale(sale: SaleTransaction) {
        db.withTransaction {
            dao.putSale(SaleEntity(sale.id, encode(SaleTransaction.serializer(), sale), stamp()))

            // Deduct sold pieces from each allocated stock batch (FEFO audit trail).
            val batchRows = dao.batches().first()
            val batches = batchRows.mapNotNull { row ->
                decode(row.data, StockBatch.serializer())?.let { row to it }
            }.toMutableList()
            val changed = mutableSetOf<String>()
            for (item in sale.items) {
                for (alloc in item.allocated_batches) {
                    val idx = batches.indexOfFirst { (_, b) ->
                        b.batch_number == alloc.batch_number && b.product_id == item.product.id
                    }
                    if (idx >= 0) {
                        val (row, batch) = batches[idx]
                        val updated = batch.copy(available_pieces = maxOf(0, batch.available_pieces - alloc.pieces_deducted))
                        batches[idx] = row to updated
                        changed.add(row.id)
                    }
                }
            }
            for ((row, batch) in batches) {
                if (row.id in changed) {
                    dao.putBatch(BatchEntity(row.id, encode(StockBatch.serializer(), batch), row.updated_at))
                }
            }

            // Credit sale with unpaid balance creates a customer due record.
            val dueAmount = maxOf(0.0, sale.net_payable - sale.paid_amount)
            if (dueAmount > 0) {
                val due = CustomerDue(
                    id = "due-${now()}",
                    customer_name = sale.customer_name?.takeIf { it.isNotBlank() } ?: "সাধারণ গ্রাহক",
                    customer_phone = sale.customer_phone ?: "",
                    invoice_number = sale.invoice_number,
                    invoice_date = sale.timestamp.take(10).ifBlank { today() },
                    total_bill = sale.net_payable,
                    paid_amount = sale.paid_amount,
                    due_amount = dueAmount,
                    status = if (sale.paid_amount > 0) "PARTIAL" else "DUE"
                )
                dao.putCustomerDue(CustomerDueEntity(due.id, encode(CustomerDue.serializer(), due), stamp()))
            }

            dao.putCrdtLog(
                CrdtLogEntity(
                    id = "crdt-${sale.id}",
                    data = encode(
                        CRDTLogEntry.serializer(),
                        CRDTLogEntry(
                            id = "crdt-${sale.id}",
                            table_name = "sales",
                            record_id = sale.id,
                            operation = "INSERT",
                            hlc_timestamp = sale.crdt_hlc,
                            node_id = "DESKTOP_MAIN",
                            payload = encode(SaleTransaction.serializer(), sale)
                        )
                    ),
                    updated_at = stamp()
                )
            )
        }
    }

    // --- Expenses ---
    override fun expenses(): Flow<List<PharmacyExpense>> =
        dao.expenses().map { rows -> rows.mapNotNull { decode(it.data, PharmacyExpense.serializer()) } }

    override suspend fun addExpense(expense: PharmacyExpense) {
        dao.putExpense(ExpenseEntity(expense.id, encode(PharmacyExpense.serializer(), expense), stamp()))
    }

    // --- Supplier bills ---
    override fun supplierBills(): Flow<List<SupplierBill>> =
        dao.supplierBills().map { rows -> rows.mapNotNull { decode(it.data, SupplierBill.serializer()) } }

    override suspend fun updateSupplierBill(bill: SupplierBill) {
        dao.putSupplierBill(SupplierBillEntity(bill.id, encode(SupplierBill.serializer(), bill), stamp()))
    }

    // --- Customer dues ---
    override fun customerDues(): Flow<List<CustomerDue>> =
        dao.customerDues().map { rows -> rows.mapNotNull { decode(it.data, CustomerDue.serializer()) } }

    override suspend fun updateCustomerDue(due: CustomerDue) {
        dao.putCustomerDue(CustomerDueEntity(due.id, encode(CustomerDue.serializer(), due), stamp()))
    }

    // --- Cashier closings ---
    override fun cashierClosings(): Flow<List<CashierClosing>> =
        dao.cashierClosings().map { rows -> rows.mapNotNull { decode(it.data, CashierClosing.serializer()) } }

    override suspend fun saveCashierClosing(closing: CashierClosing) {
        dao.putCashierClosing(CashierClosingEntity(closing.id, encode(CashierClosing.serializer(), closing), stamp()))
    }

    // --- Users ---
    override fun users(): Flow<List<AppUser>> =
        dao.users().map { rows -> rows.mapNotNull { decode(it.data, AppUser.serializer()) } }

    override suspend fun saveUser(user: AppUser) {
        dao.putUser(UserEntity(user.id, encode(AppUser.serializer(), user), stamp()))
    }

    // --- Profile ---
    override fun profile(): Flow<PharmacyProfile> =
        dao.setting(KEY_PROFILE).map { row ->
            row?.let { decode(it.data, PharmacyProfile.serializer()) } ?: SeedData.initialPharmacyProfile
        }

    override suspend fun saveProfile(profile: PharmacyProfile) {
        dao.putSetting(SettingEntity(KEY_PROFILE, encode(PharmacyProfile.serializer(), profile), stamp()))
    }

    override suspend fun profileOnce(): PharmacyProfile =
        dao.settingOnce(KEY_PROFILE)?.let { decode(it.data, PharmacyProfile.serializer()) }
            ?: SeedData.initialPharmacyProfile

    // --- SMS ---
    override fun smsConfig(): Flow<SmsGatewayConfig> =
        dao.setting(KEY_SMS).map { row ->
            row?.let { decode(it.data, SmsGatewayConfig.serializer()) } ?: SeedData.initialSmsConfig
        }

    override suspend fun saveSmsConfig(config: SmsGatewayConfig) {
        dao.putSetting(SettingEntity(KEY_SMS, encode(SmsGatewayConfig.serializer(), config), stamp()))
    }

    override fun smsLogs(): Flow<List<SmsLogEntry>> =
        dao.smsLogs().map { rows -> rows.mapNotNull { decode(it.data, SmsLogEntry.serializer()) } }

    override suspend fun addSmsLog(log: SmsLogEntry) {
        dao.putSmsLog(SmsLogEntity(log.id, encode(SmsLogEntry.serializer(), log), stamp()))
    }

    // --- Backup ---
    override fun backupConfig(): Flow<BackupConfig> =
        dao.setting(KEY_BACKUP).map { row ->
            row?.let { decode(it.data, BackupConfig.serializer()) } ?: SeedData.initialBackupConfig
        }

    override suspend fun saveBackupConfig(config: BackupConfig) {
        dao.putSetting(SettingEntity(KEY_BACKUP, encode(BackupConfig.serializer(), config), stamp()))
    }

    override fun backupHistory(): Flow<List<BackupSnapshot>> =
        dao.backupHistory().map { rows -> rows.mapNotNull { decode(it.data, BackupSnapshot.serializer()) } }

    override suspend fun addBackupSnapshot(snapshot: BackupSnapshot) {
        dao.putBackupHistory(BackupHistoryEntity(snapshot.id, encode(BackupSnapshot.serializer(), snapshot), stamp()))
    }

    // --- CRDT ---
    override fun crdtLog(): Flow<List<CRDTLogEntry>> =
        dao.crdtLog().map { rows -> rows.mapNotNull { decode(it.data, CRDTLogEntry.serializer()) } }

    override suspend fun addCrdtLog(entry: CRDTLogEntry) {
        dao.putCrdtLog(CrdtLogEntity(entry.id, encode(CRDTLogEntry.serializer(), entry), stamp()))
    }

    // --- Snapshot export ---
    override suspend fun exportSnapshotJson(): String {
        val products = dao.productsOnce().mapNotNull { decode(it.data, Product.serializer()) }
        val batches = dao.batchesOnce().mapNotNull { decode(it.data, StockBatch.serializer()) }
        val sales = dao.sales().first().mapNotNull { decode(it.data, SaleTransaction.serializer()) }
        val expenses = dao.expenses().first().mapNotNull { decode(it.data, PharmacyExpense.serializer()) }
        val bills = dao.supplierBills().first().mapNotNull { decode(it.data, SupplierBill.serializer()) }
        val dues = dao.customerDues().first().mapNotNull { decode(it.data, CustomerDue.serializer()) }
        val closings = dao.cashierClosings().first().mapNotNull { decode(it.data, CashierClosing.serializer()) }
        val users = dao.users().first().mapNotNull { decode(it.data, AppUser.serializer()) }
        val smsLogs = dao.smsLogs().first().mapNotNull { decode(it.data, SmsLogEntry.serializer()) }
        val profile = profileOnce()
        return buildString {
            append("{")
            append("\"app\":\"PharmaPOS Pharmacy Management\",")
            append("\"version\":\"${SeedData.APP_VERSION}\",")
            append("\"exported_at\":\"${Instant.now()}\",")
            append("\"pharmacy_profile\":${encode(PharmacyProfile.serializer(), profile)},")
            append("\"database\":{")
            append("\"products\":${encode(kotlinx.serialization.builtins.ListSerializer(Product.serializer()), products)},")
            append("\"batches\":${encode(kotlinx.serialization.builtins.ListSerializer(StockBatch.serializer()), batches)},")
            append("\"sales\":${encode(kotlinx.serialization.builtins.ListSerializer(SaleTransaction.serializer()), sales)},")
            append("\"expenses\":${encode(kotlinx.serialization.builtins.ListSerializer(PharmacyExpense.serializer()), expenses)},")
            append("\"supplier_bills\":${encode(kotlinx.serialization.builtins.ListSerializer(SupplierBill.serializer()), bills)},")
            append("\"customer_dues\":${encode(kotlinx.serialization.builtins.ListSerializer(CustomerDue.serializer()), dues)},")
            append("\"cashier_closings\":${encode(kotlinx.serialization.builtins.ListSerializer(CashierClosing.serializer()), closings)},")
            append("\"users\":${encode(kotlinx.serialization.builtins.ListSerializer(AppUser.serializer()), users)},")
            append("\"sms_logs\":${encode(kotlinx.serialization.builtins.ListSerializer(SmsLogEntry.serializer()), smsLogs)}")
            append("}")
            append("}")
        }
    }

    companion object {
        const val KEY_PROFILE = "shop_profile"
        const val KEY_SMS = "sms_config"
        const val KEY_BACKUP = "backup_config"
        const val KEY_SETUP_COMPLETED = "setup_completed"
    }
}
