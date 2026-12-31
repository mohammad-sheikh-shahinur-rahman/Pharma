package com.itamadersomajinc.pharmapos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmaDao {
    // Products
    @Query("SELECT * FROM products ORDER BY updated_at DESC")
    fun products(): Flow<List<ProductEntity>>
    @Query("SELECT * FROM products ORDER BY updated_at DESC")
    suspend fun productsOnce(): List<ProductEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putProduct(entity: ProductEntity)
    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: String)

    // Batches
    @Query("SELECT * FROM batches ORDER BY updated_at DESC")
    fun batches(): Flow<List<BatchEntity>>
    @Query("SELECT * FROM batches ORDER BY updated_at DESC")
    suspend fun batchesOnce(): List<BatchEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putBatch(entity: BatchEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putBatches(entities: List<BatchEntity>)

    // Sales
    @Query("SELECT * FROM sales ORDER BY updated_at DESC")
    fun sales(): Flow<List<SaleEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSale(entity: SaleEntity)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY updated_at DESC")
    fun expenses(): Flow<List<ExpenseEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putExpense(entity: ExpenseEntity)

    // Supplier bills
    @Query("SELECT * FROM supplier_bills ORDER BY updated_at DESC")
    fun supplierBills(): Flow<List<SupplierBillEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSupplierBill(entity: SupplierBillEntity)

    // Customer dues
    @Query("SELECT * FROM customer_dues ORDER BY updated_at DESC")
    fun customerDues(): Flow<List<CustomerDueEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCustomerDue(entity: CustomerDueEntity)

    // Cashier closings
    @Query("SELECT * FROM cashier_closings ORDER BY updated_at DESC")
    fun cashierClosings(): Flow<List<CashierClosingEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCashierClosing(entity: CashierClosingEntity)

    // Users
    @Query("SELECT * FROM users ORDER BY updated_at DESC")
    fun users(): Flow<List<UserEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putUser(entity: UserEntity)

    // SMS logs
    @Query("SELECT * FROM sms_logs ORDER BY updated_at DESC")
    fun smsLogs(): Flow<List<SmsLogEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSmsLog(entity: SmsLogEntity)

    // Backup history
    @Query("SELECT * FROM backup_history ORDER BY updated_at DESC")
    fun backupHistory(): Flow<List<BackupHistoryEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putBackupHistory(entity: BackupHistoryEntity)

    // CRDT log
    @Query("SELECT * FROM crdt_log ORDER BY updated_at DESC LIMIT 100")
    fun crdtLog(): Flow<List<CrdtLogEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCrdtLog(entity: CrdtLogEntity)

    // Settings singletons
    @Query("SELECT * FROM settings WHERE `key` = :key LIMIT 1")
    fun setting(key: String): Flow<SettingEntity?>
    @Query("SELECT * FROM settings WHERE `key` = :key LIMIT 1")
    suspend fun settingOnce(key: String): SettingEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(entity: SettingEntity)

    // Meta
    @Query("SELECT value FROM meta WHERE `key` = :key LIMIT 1")
    suspend fun getMeta(key: String): String?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(entity: MetaEntity)

    // Counts for seeding / migration
    @Query("SELECT COUNT(*) FROM products")
    suspend fun productCount(): Int
    @Query("SELECT COUNT(*) FROM batches")
    suspend fun batchCount(): Int
    @Query("SELECT COUNT(*) FROM users")
    suspend fun userCount(): Int
    @Query("SELECT COUNT(*) FROM settings")
    suspend fun settingCount(): Int

    @Transaction
    suspend fun putSettingWithCascadeNoop(entity: SettingEntity) {
        putSetting(entity)
    }
}
