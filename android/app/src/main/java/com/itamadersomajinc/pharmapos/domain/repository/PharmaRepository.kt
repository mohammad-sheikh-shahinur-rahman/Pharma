package com.itamadersomajinc.pharmapos.domain.repository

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
import kotlinx.coroutines.flow.Flow

/** Domain contract for the offline-first PharmaPOS data store. */
interface PharmaRepository {
    fun products(): Flow<List<Product>>
    suspend fun saveProduct(product: Product)
    suspend fun deleteProduct(id: String)

    fun batches(): Flow<List<StockBatch>>
    suspend fun saveBatch(batch: StockBatch)
    suspend fun toggleBatchRecall(batchId: String)

    fun sales(): Flow<List<SaleTransaction>>
    suspend fun createSale(sale: SaleTransaction)

    fun expenses(): Flow<List<PharmacyExpense>>
    suspend fun addExpense(expense: PharmacyExpense)

    fun supplierBills(): Flow<List<SupplierBill>>
    suspend fun updateSupplierBill(bill: SupplierBill)

    fun customerDues(): Flow<List<CustomerDue>>
    suspend fun updateCustomerDue(due: CustomerDue)

    fun cashierClosings(): Flow<List<CashierClosing>>
    suspend fun saveCashierClosing(closing: CashierClosing)

    fun users(): Flow<List<AppUser>>
    suspend fun saveUser(user: AppUser)

    fun profile(): Flow<PharmacyProfile>
    suspend fun saveProfile(profile: PharmacyProfile)
    suspend fun profileOnce(): PharmacyProfile

    fun smsConfig(): Flow<SmsGatewayConfig>
    suspend fun saveSmsConfig(config: SmsGatewayConfig)

    fun smsLogs(): Flow<List<SmsLogEntry>>
    suspend fun addSmsLog(log: SmsLogEntry)

    fun backupConfig(): Flow<BackupConfig>
    suspend fun saveBackupConfig(config: BackupConfig)

    fun backupHistory(): Flow<List<BackupSnapshot>>
    suspend fun addBackupSnapshot(snapshot: BackupSnapshot)

    fun crdtLog(): Flow<List<CRDTLogEntry>>
    suspend fun addCrdtLog(entry: CRDTLogEntry)

    suspend fun isSetupCompleted(): Boolean
    suspend fun setSetupCompleted(completed: Boolean)
    suspend fun getUserById(id: String): AppUser?

    suspend fun bootstrapFirstTimeSetup(payload: OnboardingSetupPayload): AppUser
    suspend fun ensureDemoMode(): Pair<AppUser, PharmacyProfile>
    suspend fun ensureSeeded()

    /** Full database snapshot as JSON (used for backups/exports). */
    suspend fun exportSnapshotJson(): String
}
