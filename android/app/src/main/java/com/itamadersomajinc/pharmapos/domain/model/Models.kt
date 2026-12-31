package com.itamadersomajinc.pharmapos.domain.model

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Core domain models. Field names follow the existing PharmaPOS TypeScript
// implementation so old JSON/SQLite data can be read without conversion.
// ---------------------------------------------------------------------------

@Serializable
data class Product(
    val id: String,
    val barcode_gtin: String,
    val brand_name: String,
    val generic_name: String,
    val manufacturer: String,
    val category: String,
    val dosage_form: String,
    val strength: String,
    val dgda_dar_number: String,
    val schedule: String = "OTC",
    val is_antibiotic: Boolean = false,
    val is_prescription_required: Boolean = false,
    val storage_temp: String = "Below 30°C",
    val base_unit_name: String = "Piece",
    val pieces_per_strip: Int = 10,
    val strips_per_box: Int = 10,
    val pieces_per_box: Int = pieces_per_strip * strips_per_box,
    val mrp_per_piece: Double = 0.0,
    val mrp_per_strip: Double = 0.0,
    val mrp_per_box: Double = 0.0,
    val cost_per_piece: Double = 0.0
)

@Serializable
data class StockBatch(
    val id: String,
    val product_id: String,
    val batch_number: String,
    val expiry_date: String,
    val rack_location: String,
    val available_pieces: Int,
    val cost_per_piece: Double,
    val created_at: String,
    val supplier_invoice_no: String? = null,
    val is_recalled: Boolean = false
)

@Serializable
data class BatchAllocation(
    val batch_number: String,
    val expiry_date: String,
    val pieces_deducted: Int,
    val rack_location: String
)

@Serializable
data class CartItem(
    val id: String,
    val product: Product,
    val selected_unit: String,
    val quantity: Int,
    val total_pieces: Int,
    val unit_price: Double,
    val total_price: Double,
    val discount_percent: Double = 0.0,
    val final_price: Double,
    val allocated_batches: List<BatchAllocation> = emptyList()
)

@Serializable
data class PrescriptionDetails(
    val patient_name: String = "",
    val patient_phone: String = "",
    val patient_age: Int = 0,
    val patient_gender: String = "Male",
    val doctor_name: String = "",
    val doctor_bmdc_reg: String = "",
    val hospital_clinic: String = "",
    val prescription_date: String = "",
    val indication: String = ""
)

@Serializable
data class SaleTransaction(
    val id: String,
    val invoice_number: String,
    val timestamp: String,
    val items: List<CartItem>,
    val subtotal: Double,
    val discount_amount: Double,
    val tax_amount: Double = 0.0,
    val net_payable: Double,
    val paid_amount: Double,
    val change_returned: Double,
    val payment_method: String,
    val customer_name: String? = null,
    val customer_phone: String? = null,
    val has_antibiotic: Boolean = false,
    val prescription: PrescriptionDetails? = null,
    val cashier_name: String,
    val crdt_hlc: String
)

@Serializable
data class CRDTLogEntry(
    val id: String,
    val table_name: String,
    val record_id: String,
    val operation: String,
    val hlc_timestamp: String,
    val node_id: String,
    val payload: String,
    val synced: Boolean = false
)

@Serializable
data class PharmacyExpense(
    val id: String,
    val date: String,
    val category: String,
    val title: String,
    val amount: Double,
    val payment_method: String,
    val is_paid_from_drawer: Boolean,
    val note: String? = null,
    val recorded_by: String
)

@Serializable
data class SupplierBill(
    val id: String,
    val supplier_name: String,
    val company: String,
    val invoice_no: String,
    val invoice_date: String,
    val total_amount: Double,
    val paid_amount: Double,
    val due_amount: Double,
    val status: String,
    val last_payment_date: String? = null
)

@Serializable
data class CustomerDue(
    val id: String,
    val customer_name: String,
    val customer_phone: String,
    val invoice_number: String,
    val invoice_date: String,
    val total_bill: Double,
    val paid_amount: Double,
    val due_amount: Double,
    val status: String,
    val last_payment_date: String? = null,
    val notes: String? = null
)

@Serializable
data class CashierClosing(
    val id: String,
    val date: String,
    val shift_name: String,
    val cashier_name: String,
    val opening_cash: Double,
    val cash_sales: Double,
    val digital_sales: Double,
    val card_sales: Double,
    val total_sales: Double,
    val total_discounts: Double,
    val drawer_expenses: Double,
    val expected_cash: Double,
    val actual_cash: Double,
    val variance: Double,
    val status: String,
    val closed_at: String? = null,
    val notes: String? = null
)

@Serializable
data class AppUser(
    val id: String,
    val name: String,
    val username: String,
    val role: String,
    val phone: String = "",
    val pin: String = "",
    val status: String = "ACTIVE",
    val created_at: String
) {
    val isSuperAdmin: Boolean get() = role == "SUPER_ADMIN"
}

@Serializable
data class SmsGatewayConfig(
    val provider: String = "GREENWEB",
    val api_token: String = "",
    val sender_id: String = "",
    val endpoint_url: String = "https://api.greenweb.com.bd/api.php?json",
    val balance: Double = 0.0,
    val is_enabled: Boolean = false,
    val due_reminder_template: String = "প্রিয় {গ্রাহকের_নাম}, {ফার্মেসির_নাম} এ আপনার {বকেয়ার_পরিমাণ} টাকা বকেয়া রয়েছে। অনুগ্রহ করে দ্রুত পরিশোধের অনুরোধ রইল। ধন্যবাদ।",
    val low_stock_alert_template: String = "{ফার্মেসির_নাম}: সতর্কবার্তা! কিছু গুরুত্বপূর্ণ ওষুধের স্টক দ্রুত শেষ হয়ে আসছে।",
    val sale_receipt_sms: Boolean = false
)

@Serializable
data class SmsLogEntry(
    val id: String,
    val recipient_phone: String,
    val recipient_name: String,
    val message: String,
    val provider: String,
    val status: String,
    val sent_at: String,
    val response_code: String? = null
)

@Serializable
data class BackupConfig(
    val is_google_connected: Boolean = false,
    val google_account_email: String = "",
    val auto_backup_frequency: String = "DAILY",
    val last_backup_time: String = "",
    val encryption_enabled: Boolean = true,
    val encryption_algorithm: String = "AES-256-GCM",
    val drive_folder_name: String = "PharmaPOS_Pharmacy_Backups",
    val drive_web_app_url: String = "",
    val drive_shared_secret: String = ""
)

@Serializable
data class BackupSnapshot(
    val id: String,
    val filename: String,
    val size_kb: Int,
    val created_at: String,
    val storage_type: String,
    val is_encrypted: Boolean,
    val status: String,
    val drive_file_id: String? = null
)

@Serializable
data class PharmacyProfile(
    val pharmacy_name: String = "",
    val owner_name: String = "",
    val drug_license_no: String = "",
    val trade_license_no: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val vat_percentage: Double = 0.0,
    val default_discount: Double = 0.0,
    val printer_paper_width: String = "80mm",
    val logo_url: String? = null
)

@Serializable
data class OnboardingSetupPayload(
    val pharmacy: PharmacySetup,
    val admin: AdminSetup
)

@Serializable
data class PharmacySetup(
    val pharmacy_name: String,
    val owner_name: String,
    val drug_license_no: String,
    val address: String,
    val phone: String,
    val printer_paper_width: String,
    val logo_url: String? = null
)

@Serializable
data class AdminSetup(
    val name: String,
    val username: String,
    val password: String,
    val pin: String,
    val phone: String
)

@Serializable
data class SyncNodeState(
    val nodeId: String,
    val nodeName: String,
    val deviceType: String,
    val ipAddress: String,
    val isOnline: Boolean,
    val lastSyncTime: String,
    val pendingDeltaCount: Int
)

data class BackupStatus(
    val isConfigured: Boolean = true,
    val provider: String = "Google Drive API (AES-256 Encrypted)",
    val lastBackupTimestamp: String = "",
    val backupSizeKb: Int = 0,
    val checksumSha256: String = "",
    val autoDailyEnabled: Boolean = true,
    val statusMessage: String = "দৈনিক স্বয়ংক্রিয় ব্যাকআপ সচল (রাত ১২:০০ টা)"
)
