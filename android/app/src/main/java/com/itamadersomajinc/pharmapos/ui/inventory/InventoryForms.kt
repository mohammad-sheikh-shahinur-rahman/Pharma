package com.itamadersomajinc.pharmapos.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itamadersomajinc.pharmapos.domain.model.CatalogData
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.DatePickerField
import com.itamadersomajinc.pharmapos.ui.components.ErrorBanner
import com.itamadersomajinc.pharmapos.ui.components.FormSection
import com.itamadersomajinc.pharmapos.ui.components.FullScreenFormDialog
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.PickerField
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.taka
import java.time.LocalDate
import kotlin.random.Random

/**
 * Add-medicine form. Every reference list (company, generic, dosage form, category, storage) is a
 * searchable picker that also accepts a custom name, so the user is never limited to built-in data.
 */
@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onSave: (Product, StockBatch?) -> Unit,
    existingManufacturers: List<String> = emptyList(),
    existingGenerics: List<String> = emptyList(),
    existingDosageForms: List<String> = emptyList(),
    existingCategories: List<String> = emptyList(),
    existingStorage: List<String> = emptyList()
) {
    val manufacturerOptions = remember(existingManufacturers) {
        CatalogData.merged(CatalogData.manufacturers, existingManufacturers)
    }
    val genericOptions = remember(existingGenerics) {
        CatalogData.merged(CatalogData.genericNames, existingGenerics)
    }
    val dosageFormOptions = remember(existingDosageForms) {
        CatalogData.merged(CatalogData.dosageForms, existingDosageForms)
    }
    val categoryOptions = remember(existingCategories) {
        CatalogData.merged(CatalogData.categories, existingCategories)
    }
    val storageOptions = remember(existingStorage) {
        CatalogData.merged(CatalogData.storageOptions, existingStorage)
    }

    var brand by remember { mutableStateOf("") }
    var generic by remember { mutableStateOf("") }
    var manufacturer by remember { mutableStateOf(manufacturerOptions.firstOrNull() ?: "") }
    var dosageForm by remember { mutableStateOf(dosageFormOptions.firstOrNull() ?: "Tablet") }
    var strength by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categoryOptions.firstOrNull() ?: "Analgesic") }
    var barcode by remember { mutableStateOf("894" + (1000000000L + Random.nextLong(9000000000L)).toString().take(10)) }
    var dar by remember { mutableStateOf("DAR-") }
    var schedule by remember { mutableStateOf("OTC") }
    var storage by remember { mutableStateOf(storageOptions.firstOrNull() ?: "Below 30°C") }
    var piecesPerStripText by remember { mutableStateOf("10") }
    var stripsPerBoxText by remember { mutableStateOf("10") }
    var costPerPieceText by remember { mutableStateOf("") }
    var mrpPerPieceText by remember { mutableStateOf("") }
    var includeInitialBatch by remember { mutableStateOf(true) }
    var initBatchNumber by remember { mutableStateOf("B-${LocalDate.now().year}-01") }
    var initExpiry by remember { mutableStateOf(LocalDate.now().plusMonths(18).toString()) }
    var initQtyText by remember { mutableStateOf("5") }
    var initRack by remember { mutableStateOf("র্যাক A-01") }
    var error by remember { mutableStateOf<String?>(null) }

    val piecesPerStrip = piecesPerStripText.toIntOrNull() ?: 0
    val stripsPerBox = stripsPerBoxText.toIntOrNull() ?: 0
    val piecesPerBox = piecesPerStrip * stripsPerBox
    val costPerPiece = costPerPieceText.toDoubleOrNull() ?: 0.0
    val mrpPerPiece = mrpPerPieceText.toDoubleOrNull() ?: 0.0
    val isAntibiotic = schedule == "ANTIBIOTIC"
    val isPrescriptionRequired = schedule != "OTC"

    FullScreenFormDialog(
        title = "নতুন ওষুধ যোগ করুন",
        subtitle = "তালিকা থেকে বাছুন অথবা নিজে লিখুন",
        onDismiss = onDismiss,
        confirmText = "সংরক্ষণ করুন",
        modifier = Modifier.testTag("add_product_dialog"),
        onConfirm = {
            val err = Validators.validateProduct(brand, generic, dar, includeInitialBatch, initBatchNumber, initExpiry)
                ?: when {
                    manufacturer.isBlank() -> "প্রস্তুতকারক কোম্পানির নাম নির্বাচন করুন বা লিখুন।"
                    dosageForm.isBlank() -> "ডোজ ফর্ম নির্বাচন করুন বা লিখুন।"
                    category.isBlank() -> "ক্যাটাগরি নির্বাচন করুন বা লিখুন।"
                    piecesPerStrip <= 0 || stripsPerBox <= 0 -> "প্রতি পাতায় ও প্রতি বক্সে পিসের সংখ্যা সঠিকভাবে দিন।"
                    costPerPiece <= 0 || mrpPerPiece <= 0 -> "ক্রয়মূল্য ও MRP সঠিকভাবে দিন।"
                    barcode.length < 8 -> "সঠিক বারকোড (কমপক্ষে ৮ ডিজিট) দিন।"
                    includeInitialBatch && initExpiry.trim().length != 10 -> "সঠিক মেয়াদোত্তীর্ণের তারিখ (YYYY-MM-DD) দিন।"
                    else -> null
                }
            if (err != null) {
                error = err
            } else {
                val now = System.currentTimeMillis()
                val product = Product(
                    id = "prod-$now",
                    barcode_gtin = barcode,
                    brand_name = brand.trim(),
                    generic_name = generic.trim(),
                    manufacturer = manufacturer.trim(),
                    category = category.trim(),
                    dosage_form = dosageForm.trim(),
                    strength = strength.trim(),
                    dgda_dar_number = dar.trim().uppercase(),
                    schedule = schedule,
                    is_antibiotic = isAntibiotic,
                    is_prescription_required = isPrescriptionRequired,
                    storage_temp = storage,
                    base_unit_name = "Piece",
                    pieces_per_strip = piecesPerStrip,
                    strips_per_box = stripsPerBox,
                    pieces_per_box = piecesPerBox,
                    mrp_per_piece = mrpPerPiece,
                    mrp_per_strip = mrpPerPiece * piecesPerStrip,
                    mrp_per_box = mrpPerPiece * piecesPerBox,
                    cost_per_piece = costPerPiece
                )
                val batch = if (includeInitialBatch) {
                    StockBatch(
                        id = "batch-${now + 1}",
                        product_id = product.id,
                        batch_number = initBatchNumber.trim().uppercase(),
                        expiry_date = initExpiry.trim(),
                        rack_location = initRack.trim().ifBlank { "র্যাক A-01" },
                        available_pieces = (initQtyText.toIntOrNull() ?: 0) * piecesPerBox,
                        cost_per_piece = costPerPiece,
                        created_at = LocalDate.now().toString()
                    )
                } else null
                onSave(product, batch)
            }
        }
    ) {
        error?.let { ErrorBanner(it) }

        FormSection(title = "মৌলিক তথ্য", icon = Icons.Default.Info) {
            AppTextField(brand, { brand = it }, "ওষুধের ব্র্যান্ড নাম", placeholder = "যেমন: Napa Extra", required = true)
            PickerField(
                label = "জেনেরিক নাম",
                value = generic,
                options = genericOptions,
                onValueChange = { generic = it; error = null },
                required = true,
                placeholder = "যেমন: Paracetamol",
                searchHint = "জেনেরিক নাম খুঁজুন...",
                supportingText = "তালিকা থেকে বাছুন, খুঁজে না পেলে নিজে লিখুন",
                testTagValue = "picker_generic"
            )
            PickerField(
                label = "প্রস্তুতকারক কোম্পানি",
                value = manufacturer,
                options = manufacturerOptions,
                onValueChange = { manufacturer = it; error = null },
                required = true,
                placeholder = "কোম্পানি নির্বাচন করুন",
                searchHint = "কোম্পানির নাম খুঁজুন...",
                supportingText = "বাংলাদেশের কোম্পানির তালিকা — তালিকায় নেই? নিজে লিখুন",
                testTagValue = "picker_manufacturer"
            )
            PickerField(
                label = "ডোজ ফর্ম",
                value = dosageForm,
                options = dosageFormOptions,
                onValueChange = { dosageForm = it; error = null },
                required = true,
                placeholder = "যেমন: Tablet",
                searchHint = "ডোজ ফর্ম খুঁজুন...",
                testTagValue = "picker_dosage_form"
            )
            AppTextField(strength, { strength = it }, "শক্তি / মাত্রা", placeholder = "যেমন: 500mg")
        }

        FormSection(title = "শ্রেণি ও নিয়ন্ত্রণ", icon = Icons.Default.Category) {
            PickerField(
                label = "ক্যাটাগরি (ঔষধের ধরন)",
                value = category,
                options = categoryOptions,
                onValueChange = { category = it; error = null },
                required = true,
                placeholder = "যেমন: Analgesic",
                searchHint = "ক্যাটাগরি খুঁজুন...",
                testTagValue = "picker_category"
            )
            PickerField(
                label = "ঔষধ শ্রেণি (Schedule)",
                value = schedule,
                options = CatalogData.schedules,
                onValueChange = { schedule = it },
                required = true,
                allowCustom = false,
                optionLabel = CatalogData::scheduleLabel,
                searchHint = "শ্রেণি খুঁজুন...",
                supportingText = "অ্যান্টিবায়োটিক ও প্রেসক্রিপশন প্রয়োজনীয়তা স্বয়ংক্রিয়ভাবে ঠিক হবে"
            )
            PickerField(
                label = "সংরক্ষণ তাপমাত্রা",
                value = storage,
                options = storageOptions,
                onValueChange = { storage = it },
                placeholder = "সংরক্ষণ পদ্ধতি নির্বাচন করুন",
                searchHint = "সংরক্ষণ পদ্ধতি খুঁজুন..."
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    barcode, { barcode = it.filter { c -> c.isDigit() }.take(14) }, "বারকোড (GTIN/EAN)",
                    required = true, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f)
                )
                AppTextField(
                    dar, { dar = it }, "ডিজিডিএ DAR নম্বর", placeholder = "DAR-XXXXXXXX",
                    required = true, modifier = Modifier.weight(1f)
                )
            }
            if (isAntibiotic || isPrescriptionRequired) {
                InfoBanner(
                    "নির্বাচিত শ্রেণি অনুযায়ী: অ্যান্টিবায়োটিক=${if (isAntibiotic) "হ্যাঁ" else "না"}, প্রেসক্রিপশন আবশ্যক=${if (isPrescriptionRequired) "হ্যাঁ" else "না"} (স্বয়ংক্রিয়ভাবে নির্ধারিত)",
                    BadgePalette(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                )
            }
        }

        FormSection(title = "ইউনিট, দাম ও স্টক", icon = Icons.Default.Inventory2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(piecesPerStripText, { piecesPerStripText = it.filter { c -> c.isDigit() }.take(3) }, "পিস/পাতা", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true)
                AppTextField(stripsPerBoxText, { stripsPerBoxText = it.filter { c -> c.isDigit() }.take(3) }, "পাতা/বক্স", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true)
            }
            InfoBanner("১ বক্স = ${bn(piecesPerBox)} পিস (${bn(stripsPerBox)} পাতা × ${bn(piecesPerStrip)} পিস)")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(costPerPieceText, { costPerPieceText = it.filter { c -> c.isDigit() || c == '.' } }, "ক্রয়মূল্য/পিস", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f), required = true)
                AppTextField(mrpPerPieceText, { mrpPerPieceText = it.filter { c -> c.isDigit() || c == '.' } }, "MRP/পিস", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f), required = true)
            }
            Text(
                "MRP প্রতি পাতা: ${taka(mrpPerPiece * piecesPerStrip)} · প্রতি বক্স: ${taka(mrpPerPiece * piecesPerBox)} (স্বয়ংক্রিয়)",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SelectChip(
                if (includeInitialBatch) "✓ প্রাথমিক স্টক ব্যাচ যোগ করুন (FEFO)" else "প্রাথমিক স্টক ব্যাচ ছাড়া সংরক্ষণ",
                includeInitialBatch,
                { includeInitialBatch = !includeInitialBatch }
            )
            if (includeInitialBatch) {
                AppTextField(initBatchNumber, { initBatchNumber = it }, "ব্যাচ নম্বর", required = true)
                DatePickerField("মেয়াদোত্তীর্ণের তারিখ", initExpiry, { initExpiry = it }, required = true)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(initQtyText, { initQtyText = it.filter { c -> c.isDigit() }.take(5) }, "বক্স সংখ্যা", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(initRack, { initRack = it }, "র‍্যাক", modifier = Modifier.weight(1f))
                }
                val initPieces = (initQtyText.toIntOrNull() ?: 0) * piecesPerBox
                Text("প্রাথমিক স্টক: ${bn(initPieces)} পিস", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun productLabel(p: Product): String = buildString {
    append(p.brand_name)
    if (p.generic_name.isNotBlank()) append(" · ").append(p.generic_name)
    if (p.strength.isNotBlank()) append(" (").append(p.strength).append(")")
}

/** Add stock batch form: searchable medicine picker, unit selector and a calendar date picker. */
@Composable
fun AddBatchDialog(
    products: List<Product>,
    preselectedProductId: String?,
    onDismiss: () -> Unit,
    onSubmit: (StockBatch) -> Unit
) {
    val labels = remember(products) { products.map { productLabel(it) }.distinct() }
    val idByLabel = remember(products) { products.associateBy { productLabel(it) } }
    var selectedProductId by remember {
        mutableStateOf(preselectedProductId ?: products.firstOrNull()?.id ?: "")
    }
    val selectedProduct = products.firstOrNull { it.id == selectedProductId }
    val selectedLabel = selectedProduct?.let { productLabel(it) } ?: ""
    var batchNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf(LocalDate.now().plusMonths(18).toString()) }
    var inputUnit by remember { mutableStateOf("box") }
    var quantityText by remember { mutableStateOf("5") }
    var rack by remember { mutableStateOf("র্যাক A-01") }
    var invoiceNo by remember { mutableStateOf("") }
    var costText by remember(selectedProductId) { mutableStateOf(fmtAmount(selectedProduct?.cost_per_piece ?: 0.0)) }
    var error by remember { mutableStateOf<String?>(null) }

    val qty = quantityText.toIntOrNull() ?: 0
    val totalPieces = selectedProduct?.let { com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator.convertToPieces(qty, inputUnit, it) } ?: 0

    FullScreenFormDialog(
        title = "নতুন ব্যাচ / স্টক যোগ করুন",
        subtitle = "FEFO স্টক ট্র্যাকিং",
        onDismiss = onDismiss,
        confirmText = "সিলেক্ট করুন",
        modifier = Modifier.testTag("add_batch_dialog"),
        onConfirm = {
            val product = selectedProduct
            val parsedExpiry = com.itamadersomajinc.pharmapos.domain.engine.FefoEngine.parseDate(expiryDate.trim())
            val err = when {
                product == null -> "ওষুধ নির্বাচন করুন।"
                parsedExpiry == null -> "সঠিক মেয়াদোত্তীর্ণের তারিখ (YYYY-MM-DD) দিন।"
                else -> Validators.validateBatch(batchNumber, expiryDate, totalPieces)
            }
            if (err != null) {
                error = err
            } else if (product != null) {
                onSubmit(
                    StockBatch(
                        id = "batch-${System.currentTimeMillis()}",
                        product_id = product.id,
                        batch_number = batchNumber.trim().uppercase(),
                        expiry_date = expiryDate.trim(),
                        rack_location = rack.trim().ifBlank { "র্যাক A-01" },
                        available_pieces = totalPieces,
                        cost_per_piece = costText.toDoubleOrNull() ?: product.cost_per_piece,
                        created_at = LocalDate.now().toString(),
                        supplier_invoice_no = invoiceNo.trim().ifBlank { null },
                        is_recalled = false
                    )
                )
            }
        }
    ) {
        error?.let { ErrorBanner(it) }

        FormSection(title = "ওষুধ নির্বাচন", icon = Icons.Default.Inventory2) {
            PickerField(
                label = "ওষুধ খুঁজুন",
                value = selectedLabel,
                options = labels,
                onValueChange = { label ->
                    idByLabel[label]?.let {
                        selectedProductId = it.id
                        error = null
                    }
                },
                allowCustom = false,
                placeholder = "নাম বা জেনেরিক দিয়ে খুঁজুন",
                searchHint = "ওষুধের নাম / জেনেরিক খুঁজুন...",
                required = true
            )
            selectedProduct?.let { p ->
                InfoBanner(
                    "${p.brand_name} · ${p.generic_name.ifBlank { "-" }} · ${p.strength.ifBlank { "-" }}\n" +
                        "১ বক্স = ${bn(p.strips_per_box)} পাতা (${bn(p.pieces_per_box)} পিস) · ক্রয়: ${taka(p.cost_per_piece)}/পিস",
                    BadgePalette(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                )
            }
        }

        FormSection(title = "ব্যাচের তথ্য", icon = Icons.Default.Info) {
            AppTextField(batchNumber, { batchNumber = it }, "ব্যাচ নম্বর (FEFO ট্র্যাকিং)", placeholder = "যেমন: B-2026-01", required = true)
            DatePickerField("মেয়াদোত্তীর্ণের তারিখ", expiryDate, { expiryDate = it }, required = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("box" to "বক্স", "strip" to "পাতা", "piece" to "পিস").forEach { (u, label) ->
                    SelectChip(label, inputUnit == u, { inputUnit = u }, modifier = Modifier.weight(1f))
                }
            }
            AppTextField(quantityText, { quantityText = it.filter { c -> c.isDigit() }.take(6) }, "স্টকের পরিমাণ", keyboardType = KeyboardType.Number, required = true)
            Text(
                selectedProduct?.let {
                    "মোট পিস: ${bn(totalPieces)} (${com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator.breakdownPieces(totalPieces, it).formattedBengali})"
                } ?: "",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary
            )
            AppTextField(rack, { rack = it }, "র‍্যাক অবস্থান", placeholder = "র্যাক A-01")
            AppTextField(costText, { costText = it.filter { c -> c.isDigit() || c == '.' }.take(8) }, "ক্রয়মূল্য (প্রতি পিস)", keyboardType = KeyboardType.Decimal)
            AppTextField(invoiceNo, { invoiceNo = it }, "সাপ্লায়ার ইনভয়েস নম্বর (ঐচ্ছিক)", required = false)
        }
    }
}
