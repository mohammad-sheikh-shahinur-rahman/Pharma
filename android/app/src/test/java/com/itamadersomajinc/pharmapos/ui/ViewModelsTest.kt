package com.itamadersomajinc.pharmapos.ui

import com.itamadersomajinc.pharmapos.data.session.CartStore
import com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory repository double for ViewModel unit tests. */
class FakePharmaRepository : PharmaRepository {
    val productFlow = MutableStateFlow<List<Product>>(emptyList())
    val batchFlow = MutableStateFlow<List<StockBatch>>(emptyList())
    val saleFlow = MutableStateFlow<List<SaleTransaction>>(emptyList())
    val expenseFlow = MutableStateFlow<List<PharmacyExpense>>(emptyList())
    val billFlow = MutableStateFlow<List<SupplierBill>>(emptyList())
    val dueFlow = MutableStateFlow<List<CustomerDue>>(emptyList())
    val closingFlow = MutableStateFlow<List<CashierClosing>>(emptyList())
    val userFlow = MutableStateFlow<List<AppUser>>(emptyList())
    val profileFlow = MutableStateFlow(PharmacyProfile())
    val smsConfigFlow = MutableStateFlow(SmsGatewayConfig())
    val smsLogFlow = MutableStateFlow<List<SmsLogEntry>>(emptyList())
    val backupConfigFlow = MutableStateFlow(BackupConfig())
    val backupHistoryFlow = MutableStateFlow<List<BackupSnapshot>>(emptyList())
    val crdtFlow = MutableStateFlow<List<CRDTLogEntry>>(emptyList())
    var setupCompleted = false
    val createdSales = mutableListOf<SaleTransaction>()

    override fun products(): Flow<List<Product>> = productFlow
    override suspend fun saveProduct(product: Product) { productFlow.value = productFlow.value + product }
    override suspend fun deleteProduct(id: String) { productFlow.value = productFlow.value.filter { it.id != id } }
    override fun batches(): Flow<List<StockBatch>> = batchFlow
    override suspend fun saveBatch(batch: StockBatch) { batchFlow.value = batchFlow.value + batch }
    override suspend fun toggleBatchRecall(batchId: String) {
        batchFlow.value = batchFlow.value.map { if (it.id == batchId) it.copy(is_recalled = !it.is_recalled) else it }
    }
    override fun sales(): Flow<List<SaleTransaction>> = saleFlow
    override suspend fun createSale(sale: SaleTransaction) {
        createdSales += sale
        saleFlow.value = saleFlow.value + sale
    }
    override fun expenses(): Flow<List<PharmacyExpense>> = expenseFlow
    override suspend fun addExpense(expense: PharmacyExpense) { expenseFlow.value = expenseFlow.value + expense }
    override fun supplierBills(): Flow<List<SupplierBill>> = billFlow
    override suspend fun updateSupplierBill(bill: SupplierBill) {
        billFlow.value = billFlow.value.filter { it.id != bill.id } + bill
    }
    override fun customerDues(): Flow<List<CustomerDue>> = dueFlow
    override suspend fun updateCustomerDue(due: CustomerDue) {
        dueFlow.value = dueFlow.value.filter { it.id != due.id } + due
    }
    override fun cashierClosings(): Flow<List<CashierClosing>> = closingFlow
    override suspend fun saveCashierClosing(closing: CashierClosing) { closingFlow.value = closingFlow.value + closing }
    override fun users(): Flow<List<AppUser>> = userFlow
    override suspend fun saveUser(user: AppUser) {
        userFlow.value = userFlow.value.filter { it.id != user.id } + user
    }
    override fun profile(): Flow<PharmacyProfile> = profileFlow
    override suspend fun saveProfile(profile: PharmacyProfile) { profileFlow.value = profile }
    override suspend fun profileOnce(): PharmacyProfile = profileFlow.value
    override fun smsConfig(): Flow<SmsGatewayConfig> = smsConfigFlow
    override suspend fun saveSmsConfig(config: SmsGatewayConfig) { smsConfigFlow.value = config }
    override fun smsLogs(): Flow<List<SmsLogEntry>> = smsLogFlow
    override suspend fun addSmsLog(log: SmsLogEntry) { smsLogFlow.value = smsLogFlow.value + log }
    override fun backupConfig(): Flow<BackupConfig> = backupConfigFlow
    override suspend fun saveBackupConfig(config: BackupConfig) { backupConfigFlow.value = config }
    override fun backupHistory(): Flow<List<BackupSnapshot>> = backupHistoryFlow
    override suspend fun addBackupSnapshot(snapshot: BackupSnapshot) { backupHistoryFlow.value = backupHistoryFlow.value + snapshot }
    override fun crdtLog(): Flow<List<CRDTLogEntry>> = crdtFlow
    override suspend fun addCrdtLog(entry: CRDTLogEntry) { crdtFlow.value = crdtFlow.value + entry }
    override suspend fun isSetupCompleted(): Boolean = setupCompleted
    override suspend fun setSetupCompleted(completed: Boolean) { setupCompleted = completed }
    override suspend fun getUserById(id: String): AppUser? = userFlow.value.firstOrNull { it.id == id }
    override suspend fun bootstrapFirstTimeSetup(payload: OnboardingSetupPayload): AppUser {
        val admin = AppUser(
            id = "usr-admin-1", name = payload.admin.name, username = payload.admin.username,
            role = "SUPER_ADMIN", phone = payload.admin.phone, pin = payload.admin.pin, created_at = "2026-12-31"
        )
        userFlow.value = userFlow.value + admin
        setupCompleted = true
        return admin
    }
    override suspend fun ensureDemoMode(): Pair<AppUser, PharmacyProfile> {
        val user = AppUser("usr-demo-admin", "ডেমো", "admin", "SUPER_ADMIN", pin = "1234", created_at = "2026-12-31")
        userFlow.value = listOf(user)
        return user to profileFlow.value
    }
    override suspend fun ensureSeeded() {}
    override suspend fun exportSnapshotJson(): String = "{}"
}

@Suppress("unused")
private fun unusedMap(): Flow<Int> = MutableStateFlow(0).map { it }
