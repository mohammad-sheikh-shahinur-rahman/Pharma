package com.itamadersomajinc.pharmapos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room storage for every PharmaPOS collection.
 *
 * Each row keeps the collection id plus the JSON document. This mirrors the
 * old shipped SQLite store (`records` table with collection + id + JSON data)
 * so an existing database can be imported 1:1 without losing any field.
 */
@Entity(tableName = "products")
data class ProductEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "batches")
data class BatchEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "sales")
data class SaleEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "expenses")
data class ExpenseEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "supplier_bills")
data class SupplierBillEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "customer_dues")
data class CustomerDueEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "cashier_closings")
data class CashierClosingEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "users")
data class UserEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "sms_logs")
data class SmsLogEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "backup_history")
data class BackupHistoryEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

@Entity(tableName = "crdt_log")
data class CrdtLogEntity(@PrimaryKey val id: String, val data: String, val updated_at: Long = System.currentTimeMillis())

/** JSON singletons: shop_profile, sms_config, backup_config. */
@Entity(tableName = "settings")
data class SettingEntity(@PrimaryKey val key: String, val data: String, val updated_at: Long = System.currentTimeMillis())

/** Plain key/value flags (for example `setup_completed`). */
@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val key: String, val value: String)
