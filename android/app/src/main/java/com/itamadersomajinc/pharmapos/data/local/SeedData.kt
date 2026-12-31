package com.itamadersomajinc.pharmapos.data.local

import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.SmsGatewayConfig
import com.itamadersomajinc.pharmapos.domain.model.StockBatch

/** Seed catalogue and defaults ported from the original mockDatabase.ts. */
object SeedData {
    const val APP_VERSION = "2.1.0"

    val initialProducts: List<Product> = listOf(
        Product(
            id = "prod-001", barcode_gtin = "8941100101012", brand_name = "Seclo 20mg",
            generic_name = "Omeprazole 20mg", manufacturer = "Square Pharmaceuticals PLC",
            category = "Anti-ulcerant", dosage_form = "Capsule", strength = "20 mg",
            dgda_dar_number = "DAR-024-118", schedule = "OTC", is_antibiotic = false,
            is_prescription_required = false, storage_temp = "Below 30°C",
            pieces_per_strip = 10, strips_per_box = 10, pieces_per_box = 100,
            mrp_per_piece = 6.00, mrp_per_strip = 60.00, mrp_per_box = 600.00, cost_per_piece = 4.95
        ),
        Product(
            id = "prod-002", barcode_gtin = "8941100202025", brand_name = "Cef-3 200mg",
            generic_name = "Cefixime Trihydrate 200mg", manufacturer = "Square Pharmaceuticals PLC",
            category = "3rd Gen Cephalosporin", dosage_form = "Capsule", strength = "200 mg",
            dgda_dar_number = "DAR-024-192", schedule = "ANTIBIOTIC", is_antibiotic = true,
            is_prescription_required = true, storage_temp = "Below 25°C",
            pieces_per_strip = 7, strips_per_box = 2, pieces_per_box = 14,
            mrp_per_piece = 52.00, mrp_per_strip = 364.00, mrp_per_box = 728.00, cost_per_piece = 43.50
        ),
        Product(
            id = "prod-003", barcode_gtin = "8941100303038", brand_name = "Napa Extra",
            generic_name = "Paracetamol 500mg + Caffeine 65mg", manufacturer = "Beximco Pharmaceuticals Ltd.",
            category = "Analgesic & Antipyretic", dosage_form = "Tablet", strength = "500 mg + 65 mg",
            dgda_dar_number = "DAR-012-045", schedule = "OTC", is_antibiotic = false,
            is_prescription_required = false, storage_temp = "Below 30°C",
            pieces_per_strip = 12, strips_per_box = 20, pieces_per_box = 240,
            mrp_per_piece = 3.00, mrp_per_strip = 36.00, mrp_per_box = 720.00, cost_per_piece = 2.45
        ),
        Product(
            id = "prod-004", barcode_gtin = "8941100404041", brand_name = "Azithrocin 500mg",
            generic_name = "Azithromycin 500mg", manufacturer = "Beacon Pharmaceuticals PLC",
            category = "Macrolide Antibiotic", dosage_form = "Tablet", strength = "500 mg",
            dgda_dar_number = "DAR-112-230", schedule = "ANTIBIOTIC", is_antibiotic = true,
            is_prescription_required = true, storage_temp = "Below 30°C",
            pieces_per_strip = 3, strips_per_box = 4, pieces_per_box = 12,
            mrp_per_piece = 40.00, mrp_per_strip = 120.00, mrp_per_box = 480.00, cost_per_piece = 33.20
        ),
        Product(
            id = "prod-005", barcode_gtin = "8941100505054", brand_name = "Sergel 20mg",
            generic_name = "Esomeprazole 20mg", manufacturer = "Healthcare Pharmaceuticals Ltd.",
            category = "Anti-ulcerant", dosage_form = "Capsule", strength = "20 mg",
            dgda_dar_number = "DAR-048-091", schedule = "OTC", is_antibiotic = false,
            is_prescription_required = false, storage_temp = "Below 30°C",
            pieces_per_strip = 10, strips_per_box = 10, pieces_per_box = 100,
            mrp_per_piece = 7.00, mrp_per_strip = 70.00, mrp_per_box = 700.00, cost_per_piece = 5.80
        ),
        Product(
            id = "prod-006", barcode_gtin = "8941100606067", brand_name = "Monas 10mg",
            generic_name = "Montelukast Sodium 10mg", manufacturer = "The Acme Laboratories Ltd.",
            category = "Leukotriene Receptor Antagonist", dosage_form = "Tablet", strength = "10 mg",
            dgda_dar_number = "DAR-004-320", schedule = "PRESCRIPTION_ONLY", is_antibiotic = false,
            is_prescription_required = true, storage_temp = "Below 30°C",
            pieces_per_strip = 10, strips_per_box = 3, pieces_per_box = 30,
            mrp_per_piece = 17.50, mrp_per_strip = 175.00, mrp_per_box = 525.00, cost_per_piece = 14.70
        ),
        Product(
            id = "prod-007", barcode_gtin = "8941100707070", brand_name = "Fexo 120mg",
            generic_name = "Fexofenadine HCl 120mg", manufacturer = "Square Pharmaceuticals PLC",
            category = "Antihistamine", dosage_form = "Tablet", strength = "120 mg",
            dgda_dar_number = "DAR-024-211", schedule = "OTC", is_antibiotic = false,
            is_prescription_required = false, storage_temp = "Below 30°C",
            pieces_per_strip = 10, strips_per_box = 5, pieces_per_box = 50,
            mrp_per_piece = 9.00, mrp_per_strip = 90.00, mrp_per_box = 450.00, cost_per_piece = 7.45
        ),
        Product(
            id = "prod-008", barcode_gtin = "8941100808083", brand_name = "Ciprocin 500mg",
            generic_name = "Ciprofloxacin 500mg", manufacturer = "Square Pharmaceuticals PLC",
            category = "Fluoroquinolone Antibiotic", dosage_form = "Tablet", strength = "500 mg",
            dgda_dar_number = "DAR-024-045", schedule = "ANTIBIOTIC", is_antibiotic = true,
            is_prescription_required = true, storage_temp = "Below 30°C",
            pieces_per_strip = 10, strips_per_box = 3, pieces_per_box = 30,
            mrp_per_piece = 15.00, mrp_per_strip = 150.00, mrp_per_box = 450.00, cost_per_piece = 12.30
        ),
        Product(
            id = "prod-009", barcode_gtin = "8941100909096", brand_name = "Sedil 5mg",
            generic_name = "Diazepam 5mg", manufacturer = "Square Pharmaceuticals PLC",
            category = "Anxiolytic / Sedative", dosage_form = "Tablet", strength = "5 mg",
            dgda_dar_number = "DAR-024-089", schedule = "NARCOTIC", is_antibiotic = false,
            is_prescription_required = true, storage_temp = "Below 30°C",
            pieces_per_strip = 10, strips_per_box = 10, pieces_per_box = 100,
            mrp_per_piece = 1.50, mrp_per_strip = 15.00, mrp_per_box = 150.00, cost_per_piece = 1.15
        ),
        Product(
            id = "prod-010", barcode_gtin = "8941101010109", brand_name = "Insulatard 100 IU/ml",
            generic_name = "Isophane Insulin Human 100 IU/ml", manufacturer = "Novo Nordisk A/S",
            category = "Antidiabetic Insulin", dosage_form = "Injection Penfill", strength = "100 IU/ml (3 ml)",
            dgda_dar_number = "DAR-301-012", schedule = "PRESCRIPTION_ONLY", is_antibiotic = false,
            is_prescription_required = true, storage_temp = "2°C - 8°C (Cold Chain)",
            pieces_per_strip = 1, strips_per_box = 5, pieces_per_box = 5,
            mrp_per_piece = 440.00, mrp_per_strip = 440.00, mrp_per_box = 2200.00, cost_per_piece = 395.00
        )
    )

    val initialBatches: List<StockBatch> = listOf(
        StockBatch("batch-sec-01", "prod-001", "SEC-2401", "2026-11-08", "Rack A-02", 45, 4.90, "2025-01-10"),
        StockBatch("batch-sec-02", "prod-001", "SEC-2509", "2027-08-30", "Rack A-02", 350, 4.95, "2025-09-15"),
        StockBatch("batch-cef-01", "prod-002", "CEF-2410", "2026-12-15", "Rack B-01", 28, 43.50, "2025-02-01"),
        StockBatch("batch-cef-02", "prod-002", "CEF-2503", "2027-05-20", "Rack B-01", 84, 43.50, "2025-08-10"),
        StockBatch("batch-nap-01", "prod-003", "NAP-8812", "2027-03-31", "Rack A-01", 480, 2.45, "2025-05-12"),
        StockBatch("batch-azi-01", "prod-004", "AZI-9921", "2026-11-20", "Rack B-02", 36, 33.20, "2025-03-15"),
        StockBatch("batch-ser-01", "prod-005", "SER-4432", "2027-09-15", "Rack A-03", 250, 5.80, "2025-06-20"),
        StockBatch("batch-mon-01", "prod-006", "MON-1092", "2027-11-05", "Rack C-01", 90, 14.70, "2025-07-01"),
        StockBatch("batch-fex-01", "prod-007", "FEX-3041", "2027-07-25", "Rack C-02", 150, 7.45, "2025-07-15"),
        StockBatch("batch-cip-01", "prod-008", "CIP-7721", "2026-11-12", "Rack B-03", 60, 12.30, "2025-04-10"),
        StockBatch("batch-sed-01", "prod-009", "SED-0043", "2027-10-18", "Locked Cabinet 1", 80, 1.15, "2025-05-18"),
        StockBatch("batch-ins-01", "prod-010", "INS-8022", "2027-02-14", "Refrigerator Top Shelf", 15, 395.00, "2025-08-01")
    )

    val demoAdminUser = AppUser(
        id = "usr-demo-admin",
        name = "ফার্মাসিস্ট সাব্বির হোসেন",
        username = "admin",
        role = "SUPER_ADMIN",
        phone = "01711223344",
        pin = "1234",
        status = "ACTIVE",
        created_at = "2026-01-01"
    )

    val initialPharmacyProfile = PharmacyProfile()

    val demoPharmacyProfile = PharmacyProfile(
        pharmacy_name = "জনতা মডেল ফার্মেসি",
        owner_name = "মো. সাব্বির হোসেন",
        drug_license_no = "DL-DHK-2026-8819",
        address = "হাউস #১২, রোড #৪, ধানমন্ডি, ঢাকা-১২০৫",
        phone = "01711223344",
        printer_paper_width = "80mm"
    )

    val initialSmsConfig = SmsGatewayConfig()

    val initialBackupConfig = BackupConfig()
}
