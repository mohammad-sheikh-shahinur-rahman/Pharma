package com.itamadersomajinc.pharmapos.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.domain.engine.Analytics
import com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus
import com.itamadersomajinc.pharmapos.domain.engine.FefoEngine
import com.itamadersomajinc.pharmapos.domain.engine.ProductStockRow
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.ErrorBanner
import com.itamadersomajinc.pharmapos.ui.components.ExpiryBadge
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.MetricCard
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.statusPalette
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.theme.Amber50
import com.itamadersomajinc.pharmapos.ui.theme.Amber700
import com.itamadersomajinc.pharmapos.ui.theme.Green50
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Indigo50
import com.itamadersomajinc.pharmapos.ui.theme.Indigo700
import com.itamadersomajinc.pharmapos.ui.theme.Navy50
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Rose50
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate400
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import java.time.LocalDate
import kotlin.random.Random

@Composable
fun InventoryScreen(onMessage: (String) -> Unit, viewModel: InventoryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddProduct by remember { mutableStateOf(false) }
    var addBatchFor by remember { mutableStateOf<String?>(null) }
    var showAddBatch by remember { mutableStateOf(false) }
    var detailsProductId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp).testTag("inventory_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stats
        val stats = state.stats
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                "মোট ওষুধ", bn(stats.totalProducts), "মোট ব্যাচ: ${bn(stats.totalBatches)}",
                Icons.Default.Inventory2, BadgePalette(Navy50, Navy700), modifier = Modifier.weight(1f)
            )
            MetricCard(
                "মোট স্টক মূল্য", taka(stats.totalInventoryValue, 0),
                "ক্রয়মূল্য অনুযায়ী হিসাবকৃত", Icons.Default.Inventory2, BadgePalette(Green50, Green700),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                "ঝুঁকিপূর্ণ মেয়াদ", bn(stats.criticalExpiringBatches), "মেয়াদ শেষ বা ৩০ দিনের মধ্যে",
                Icons.Default.Warning, BadgePalette(Amber50, Amber700), valueColor = Amber700, modifier = Modifier.weight(1f)
            )
            MetricCard(
                "কম স্টক / স্টক আউট", bn(stats.lowStockMedicines), "পুনরায় অর্ডার প্রয়োজন",
                Icons.Default.Warning, BadgePalette(Rose50, Rose700), valueColor = Rose700, modifier = Modifier.weight(1f)
            )
        }

        // Action buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton("নতুন ওষুধ যোগ করুন", { showAddProduct = true }, icon = Icons.Default.Add, modifier = Modifier.weight(1f), minHeight = 44.dp)
            AppButton(
                "নতুন ব্যাচ / স্টক", { showAddBatch = true }, icon = Icons.Default.Add,
                containerColor = Green50, contentColor = Green700, modifier = Modifier.weight(1f), minHeight = 44.dp
            )
        }

        // Tabs
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            InventoryTab.entries.forEach { tab ->
                val label = if (tab == InventoryTab.ALERTS) "${tab.label} (${bn(state.alertCount)})" else tab.label
                SelectChip(label, state.tab == tab, { viewModel.setTab(tab) })
            }
        }

        // Search + filters
        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(
                    value = state.searchTerm,
                    onValueChange = viewModel::setSearch,
                    label = "ওষুধ / ব্যাচ / ডিজিডিএ DAR / র‍্যাক খুঁজুন",
                    placeholder = "নাম, জেনেরিক, DAR নম্বর বা র‍্যাক...",
                    required = false
                )
                if (state.hasActiveFilters) {
                    TextButton(onClick = viewModel::resetFilters, modifier = Modifier.align(Alignment.End)) {
                        Text("ফিল্টার রিসেট করুন", fontSize = 11.sp, color = Navy700, fontWeight = FontWeight.Bold)
                    }
                }
                if (state.tab != InventoryTab.BATCHES) {
                    FilterRow(
                        label = "স্টক লেভেল:",
                        options = listOf("ALL" to "সব", "IN_STOCK" to "স্টকে আছে", "LOW" to "কম স্টক", "OUT_OF_STOCK" to "স্টক আউট"),
                        selected = state.stockLevelFilter,
                        onSelect = viewModel::setStockLevelFilter
                    )
                }
                FilterRow(
                    label = "মেয়াদ:",
                    options = listOf(
                        "ALL" to "সব", "EXPIRED" to "মেয়াদ শেষ", "CRITICAL" to "জরুরি (≤৩০ দিন)",
                        "WARNING" to "সতর্কতা (≤৯০ দিন)", "HEALTHY" to "স্বাভাবিক"
                    ),
                    selected = state.expiryFilter,
                    onSelect = viewModel::setExpiryFilter
                )
                FilterRow(
                    label = "DGDA:",
                    options = listOf("ALL" to "সব", "ANTIBIOTIC" to "অ্যান্টিবায়োটিক", "PRESCRIPTION" to "প্রেসক্রিপশন", "OTC" to "OTC"),
                    selected = state.dgdaFilter,
                    onSelect = viewModel::setDgdaFilter
                )
            }
        }

        // Content per tab
        when (state.tab) {
            InventoryTab.PRODUCTS -> {
                if (state.displayProducts.isEmpty()) {
                    Text("কোনো ওষুধ পাওয়া যায়নি।", fontSize = 12.sp, color = Slate500, modifier = Modifier.fillMaxWidth().padding(24.dp))
                }
                state.displayProducts.forEach { row ->
                    ProductCard(
                        row = row,
                        onAddBatch = { addBatchFor = row.product.id; showAddBatch = true },
                        onOpenBatches = { detailsProductId = row.product.id }
                    )
                }
            }
            InventoryTab.BATCHES -> {
                if (state.displayBatches.isEmpty()) {
                    Text("কোনো ব্যাচ পাওয়া যায়নি।", fontSize = 12.sp, color = Slate500, modifier = Modifier.fillMaxWidth().padding(24.dp))
                }
                state.displayBatches.forEachIndexed { index, row ->
                    PharmaCard(contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Badge("FEFO #${bn(index + 1)}", BadgePalette(Navy50, Navy700))
                                Spacer(Modifier.width(6.dp))
                                Text(row.batch.batch_number, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Spacer(Modifier.weight(1f))
                                val statusLabel = if (row.batch.is_recalled) "প্রত্যাহারকৃত" else if (row.batch.available_pieces == 0) "স্টক শেষ" else "সক্রিয়"
                                Badge(
                                    statusLabel,
                                    when {
                                        row.batch.is_recalled -> statusPalette("critical")
                                        row.batch.available_pieces == 0 -> BadgePalette(Slate100, Slate500)
                                        else -> BadgePalette(Green50, Green700)
                                    }
                                )
                            }
                            Text(row.product.brand_name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("${row.product.generic_name} · ${row.product.manufacturer}", fontSize = 11.sp, color = Slate500)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "মেয়াদ: ${UnitCalculator.toBengaliNumber(row.batch.expiry_date)} · র‍্যাক: ${row.batch.rack_location} · ক্রয়: ${taka(row.batch.cost_per_piece)}/পিস" +
                                        (row.batch.supplier_invoice_no?.let { " · ইনভয়েস: $it" } ?: ""),
                                    fontSize = 11.sp, color = Slate500, modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ExpiryBadge(row.expiry)
                                Spacer(Modifier.width(6.dp))
                                Badge("মজুদ: ${UnitCalculator.breakdownPieces(row.batch.available_pieces, row.product).formattedBengali}", BadgePalette(Slate100, Navy700))
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "${UnitCalculator.toBengaliNumber(row.batch.created_at)} তারিখে যোগ",
                                    fontSize = 10.sp, color = Slate400
                                )
                            }
                        }
                    }
                }
            }
            InventoryTab.ALERTS -> {
                if (state.displayProducts.isEmpty()) {
                    Text("এই মুহূর্তে কোনো সতর্কতা নেই। সব ওষুধের স্টক ও মেয়াদ স্বাভাবিক আছে।", fontSize = 12.sp, color = Slate500, modifier = Modifier.fillMaxWidth().padding(24.dp))
                } else {
                    InfoBanner("${bn(state.displayProducts.size)} টি ওষুধে মেয়াদ বা স্টকের সতর্কতা রয়েছে — অগ্রাধিকার অনুযায়ী সাজানো হয়েছে।", BadgePalette(Amber50, Amber700))
                }
                state.displayProducts.forEach { row ->
                    ProductCard(
                        row = row,
                        onAddBatch = { addBatchFor = row.product.id; showAddBatch = true },
                        onOpenBatches = { detailsProductId = row.product.id }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onSave = { product, initialBatch ->
                viewModel.addProduct(product)
                if (initialBatch != null) viewModel.addBatch(initialBatch)
                showAddProduct = false
                onMessage("নতুন ওষুধ সংরক্ষিত হয়েছে: ${product.brand_name}")
            }
        )
    }
    if (showAddBatch) {
        AddBatchDialog(
            products = state.products,
            preselectedProductId = addBatchFor,
            onDismiss = { showAddBatch = false; addBatchFor = null },
            onSubmit = { batch ->
                viewModel.addBatch(batch)
                showAddBatch = false
                addBatchFor = null
                onMessage("স্টক ব্যাচ যোগ হয়েছে: ${batch.batch_number}")
            }
        )
    }
    val detailId = detailsProductId
    if (detailId != null) {
        val product = state.products.firstOrNull { it.id == detailId }
        if (product != null) {
            BatchDetailsDialog(
                product = product,
                batches = state.batches.filter { it.product_id == product.id },
                today = state.today,
                onDismiss = { detailsProductId = null },
                onAddBatch = { detailsProductId = null; addBatchFor = product.id; showAddBatch = true },
                onToggleRecall = viewModel::toggleRecall
            )
        }
    }
}

@Composable
private fun FilterRow(label: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500, modifier = Modifier.width(74.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (id, text) -> SelectChip(text, selected == id, { onSelect(id) }) }
        }
    }
}

@Composable
private fun ProductCard(row: ProductStockRow, onAddBatch: () -> Unit, onOpenBatches: () -> Unit) {
    val p = row.product
    PharmaCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.brand_name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (p.is_antibiotic) {
                    Spacer(Modifier.width(6.dp))
                    Badge("অ্যান্টিবায়োটিক", statusPalette("critical"))
                } else if (p.is_prescription_required) {
                    Spacer(Modifier.width(6.dp))
                    Badge("প্রেসক্রিপশন", statusPalette("warning"))
                }
                Spacer(Modifier.weight(1f))
                if (row.isOutOfStock) Badge("স্টক আউট", BadgePalette(Rose50, Rose700))
                else if (row.isLowStock) Badge("কম স্টক", BadgePalette(Amber50, Amber700))
            }
            Text("${p.generic_name} · ${p.strength} · ${p.manufacturer}", fontSize = 11.sp, color = Slate500, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge("DGDA DAR: ${p.dgda_dar_number}", BadgePalette(Indigo50, Indigo700))
                Spacer(Modifier.width(6.dp))
                Badge(p.schedule, BadgePalette(Slate100, Slate500))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("স্টক: ${row.breakdown.formattedBengali}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy700)
                Spacer(Modifier.weight(1f))
                Text("${bn(row.batchCount)} টি ব্যাচ · ${row.rackLocations}", fontSize = 10.sp, color = Slate400)
            }
            if (row.earliestBatch != null && row.expiryAnalysis != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExpiryBadge(row.expiryAnalysis)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "নিকটতম FEFO ব্যাচ: ${row.earliestBatch.batch_number} (${bn(row.earliestBatch.expiry_date)})",
                        fontSize = 11.sp, color = Slate500
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "১ বক্স = ${bn(p.strips_per_box)} পাতা (${bn(p.pieces_per_box)} পিস) · MRP: ${taka(p.mrp_per_strip)}/পাতা · ${taka(p.mrp_per_box)}/বক্স",
                    fontSize = 10.sp, color = Slate500, modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectChip("+ স্টক (নতুন ব্যাচ)", false, onAddBatch)
                SelectChip("ব্যাচ দেখুন (${bn(row.batchCount)})", false, onOpenBatches)
            }
        }
    }
}

@Composable
fun BatchDetailsDialog(
    product: Product,
    batches: List<StockBatch>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onAddBatch: () -> Unit,
    onToggleRecall: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(product.brand_name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${product.generic_name} · FEFO ব্যাচ তালিকা", fontSize = 11.sp, color = Slate500)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (batches.isEmpty()) {
                    Text("এই ওষুধের কোনো ব্যাচ নেই।", fontSize = 12.sp, color = Slate500)
                }
                batches.sortedBy { FefoEngine.parseDate(it.expiry_date)?.toEpochDay() ?: Long.MAX_VALUE }
                    .forEachIndexed { index, batch ->
                        val expiry = FefoEngine.analyzeExpiry(batch.expiry_date, today)
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("FEFO #${bn(index + 1)} · ${batch.batch_number}", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Spacer(Modifier.weight(1f))
                                if (batch.is_recalled) Badge("প্রত্যাহারকৃত", statusPalette("critical"))
                                else if (batch.available_pieces == 0) Badge("স্টক শেষ", BadgePalette(Slate100, Slate500))
                                else Badge("সক্রিয়", BadgePalette(Green50, Green700))
                            }
                            Text("মেয়াদ: ${bn(batch.expiry_date)} · ${expiry.labelBengali}", fontSize = 11.sp, color = Slate500)
                            Text(
                                "র‍্যাক: ${batch.rack_location} · মজুদ: ${UnitCalculator.breakdownPieces(batch.available_pieces, product).formattedBengali} · ক্রয়: ${taka(batch.cost_per_piece)}/পিস",
                                fontSize = 11.sp, color = Slate500
                            )
                            if (batch.supplier_invoice_no != null) {
                                Text("সাপ্লায়ার ইনভয়েস: ${batch.supplier_invoice_no} · যোগদান: ${bn(batch.created_at)}", fontSize = 10.sp, color = Slate400)
                            }
                            TextButton(onClick = { onToggleRecall(batch.id) }) {
                                Text(
                                    if (batch.is_recalled) "রিকল বাতিল করুন" else "রিকল (বিক্রয় থেকে বাদ)",
                                    fontSize = 11.sp, color = if (batch.is_recalled) Green700 else Rose700, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
            }
        },
        confirmButton = {
            TextButton(onClick = onAddBatch) { Text("নতুন ব্যাচ যোগ করুন", color = Navy700, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বন্ধ", color = Slate500) } }
    )
}

@Composable
fun AddBatchDialog(
    products: List<Product>,
    preselectedProductId: String?,
    onDismiss: () -> Unit,
    onSubmit: (StockBatch) -> Unit
) {
    var productQuery by remember { mutableStateOf("") }
    var selectedProductId by remember {
        mutableStateOf(preselectedProductId ?: products.firstOrNull()?.id ?: "")
    }
    val selectedProduct = products.firstOrNull { it.id == selectedProductId }
    var batchNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf(LocalDate.now().plusMonths(18).toString()) }
    var inputUnit by remember { mutableStateOf("box") }
    var quantityText by remember { mutableStateOf("5") }
    var rack by remember { mutableStateOf("র্যাক A-01") }
    var invoiceNo by remember { mutableStateOf("") }
    var costText by remember(selectedProductId) { mutableStateOf(fmtAmount(selectedProduct?.cost_per_piece ?: 0.0)) }
    var error by remember { mutableStateOf<String?>(null) }

    val qty = quantityText.toIntOrNull() ?: 0
    val totalPieces = selectedProduct?.let { UnitCalculator.convertToPieces(qty, inputUnit, it) } ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("add_batch_dialog"),
        title = { Text("নতুন ব্যাচ / স্টক যোগ করুন", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                AppTextField(productQuery, { productQuery = it }, "ওষুধ খুঁজুন", placeholder = "নাম বা জেনেরিক...", required = false)
                val filtered = if (productQuery.isBlank()) products else products.filter {
                    it.brand_name.lowercase().contains(productQuery.lowercase()) || it.generic_name.lowercase().contains(productQuery.lowercase())
                }
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 150.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    filtered.forEach { p ->
                        SelectChip(
                            "${p.brand_name} · ${p.generic_name}",
                            p.id == selectedProductId,
                            { selectedProductId = p.id; error = null }
                        )
                    }
                }
                Text("নির্বাচিত ওষুধ: ${selectedProduct?.brand_name ?: "নির্বাচন করুন"}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy700)
                AppTextField(batchNumber, { batchNumber = it }, "ব্যাচ নম্বর (FEFO ট্র্যাকিং)", placeholder = "যেমন: B-2026-01", required = true)
                AppTextField(expiryDate, { expiryDate = it.filter { c -> c.isDigit() || c == '-' }.take(10) }, "মেয়াদোত্তীর্ণের তারিখ (YYYY-MM-DD)", required = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("box" to "বক্স", "strip" to "পাতা", "piece" to "পিস").forEach { (u, label) ->
                        SelectChip(label, inputUnit == u, { inputUnit = u })
                    }
                }
                AppTextField(quantityText, { quantityText = it.filter { c -> c.isDigit() }.take(6) }, "স্টকের পরিমাণ", keyboardType = KeyboardType.Number, required = true)
                Text(
                    selectedProduct?.let {
                        "মোট পিস: ${bn(totalPieces)} (${UnitCalculator.breakdownPieces(totalPieces, it).formattedBengali})"
                    } ?: "",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Green700
                )
                AppTextField(rack, { rack = it }, "র‍্যাক অবস্থান", placeholder = "র্যাক A-01")
                AppTextField(costText, { costText = it.filter { c -> c.isDigit() || c == '.' }.take(8) }, "ক্রয়মূল্য (প্রতি পিস)", keyboardType = KeyboardType.Decimal)
                AppTextField(invoiceNo, { invoiceNo = it }, "সাপ্লায়ার ইনভয়েস নম্বর (ঐচ্ছিক)", required = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val product = selectedProduct
                val parsedExpiry = FefoEngine.parseDate(expiryDate.trim())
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
            }) { Text("সিলেক্ট করুন", color = Navy700, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = Slate500) } }
    )
}

private val MANUFACTURERS = listOf("Square Pharmaceuticals Ltd.", "Incepta Pharmaceuticals Ltd.", "Beximco Pharmaceuticals Ltd.", "Renata Ltd.", "ACI Limited", "Healthcare Pharmaceuticals Ltd.", "Eskayef Pharmaceuticals Ltd.", "Opsonin Pharma Ltd.")
private val DOSAGE_FORMS = listOf("Tablet", "Capsule", "Syrup", "Injection", "Inhaler", "Cream", "Drops")
private val CATEGORIES = listOf("Analgesic", "Antibiotic", "Cardiovascular", "Gastrointestinal", "Respiratory", "Antidiabetic", "Antihistamine")
private val SCHEDULES = listOf("OTC", "PRESCRIPTION_ONLY", "ANTIBIOTIC", "NARCOTIC")
private val STORAGE_OPTIONS = listOf("Below 30°C", "Below 25°C", "2-8°C (Cold Chain)")

@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onSave: (Product, StockBatch?) -> Unit
) {
    var brand by remember { mutableStateOf("") }
    var generic by remember { mutableStateOf("") }
    var manufacturerChoice by remember { mutableStateOf(MANUFACTURERS.first()) }
    var dosageForm by remember { mutableStateOf("Tablet") }
    var strength by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Analgesic") }
    var barcode by remember { mutableStateOf("894" + (1000000000L + Random.nextLong(9000000000L)).toString().take(10)) }
    var dar by remember { mutableStateOf("DAR-") }
    var schedule by remember { mutableStateOf("OTC") }
    var storage by remember { mutableStateOf(STORAGE_OPTIONS.first()) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("add_product_dialog"),
        title = { Text("নতুন ওষুধ যোগ করুন", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                AppTextField(brand, { brand = it }, "ওষুধের ব্র্যান্ড নাম", placeholder = "যেমন: Napa Extra", required = true)
                AppTextField(generic, { generic = it }, "জেনেরিক নাম", placeholder = "যেমন: Paracetamol", required = true)
                ChipField(label = "প্রস্তুতকারক কোম্পানি", options = MANUFACTURERS.map { it to it }, selected = manufacturerChoice, onSelect = { manufacturerChoice = it })
                ChipField(label = "ডোজ ফর্ম", options = DOSAGE_FORMS.map { it to it }, selected = dosageForm, onSelect = { dosageForm = it })
                AppTextField(strength, { strength = it }, "শক্তি / মাত্রা", placeholder = "যেমন: 500mg")
                ChipField(label = "ক্যাটাগরি", options = CATEGORIES.map { it to it }, selected = category, onSelect = { category = it })
                AppTextField(barcode, { barcode = it.filter { c -> c.isDigit() }.take(14) }, "বারকোড (GTIN/EAN)", required = true)
                AppTextField(dar, { dar = it }, "ডিজিডিএ DAR নম্বর", placeholder = "DAR-XXXXXXXX", required = true)
                ChipField(label = "ঔষধ শ্রেণি (Schedule)", options = SCHEDULES.map { it to scheduleLabel(it) }, selected = schedule, onSelect = { schedule = it })
                if (isAntibiotic || isPrescriptionRequired) {
                    InfoBanner(
                        "নির্বাচিত শ্রেণি অনুযায়ী: অ্যান্টিবায়োটিক=${if (isAntibiotic) "হ্যাঁ" else "না"}, প্রেসক্রিপশন আবশ্যক=${if (isPrescriptionRequired) "হ্যাঁ" else "না"} (স্বয়ংক্রিয়ভাবে নির্ধারিত)",
                        BadgePalette(Indigo50, Indigo700)
                    )
                }
                ChipField(label = "সংরক্ষণ তাপমাত্রা", options = STORAGE_OPTIONS.map { it to it }, selected = storage, onSelect = { storage = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(piecesPerStripText, { piecesPerStripText = it.filter { c -> c.isDigit() }.take(3) }, "পিস/পাতা", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(stripsPerBoxText, { stripsPerBoxText = it.filter { c -> c.isDigit() }.take(3) }, "পাতা/বক্স", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                }
                Text("১ বক্স = ${bn(piecesPerBox)} পিস (${bn(stripsPerBox)} পাতা × ${bn(piecesPerStrip)} পিস)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Navy700)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(costPerPieceText, { costPerPieceText = it.filter { c -> c.isDigit() || c == '.' } }, "ক্রয়মূল্য/পিস", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f), required = true)
                    AppTextField(mrpPerPieceText, { mrpPerPieceText = it.filter { c -> c.isDigit() || c == '.' } }, "MRP/পিস", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f), required = true)
                }
                Text(
                    "MRP প্রতি পাতা: ${taka(mrpPerPiece * piecesPerStrip)} · প্রতি বক্স: ${taka(mrpPerPiece * piecesPerBox)} (স্বয়ংক্রিয়)",
                    fontSize = 11.sp, color = Slate500
                )
                SelectChip(
                    if (includeInitialBatch) "✓ প্রাথমিক স্টক ব্যাচ যোগ করুন (FEFO)" else "প্রাথমিক স্টক ব্যাচ ছাড়া সংরক্ষণ",
                    includeInitialBatch,
                    { includeInitialBatch = !includeInitialBatch }
                )
                if (includeInitialBatch) {
                    AppTextField(initBatchNumber, { initBatchNumber = it }, "ব্যাচ নম্বর", required = true)
                    AppTextField(initExpiry, { initExpiry = it.filter { c -> c.isDigit() || c == '-' }.take(10) }, "মেয়াদোত্তীর্ণের তারিখ (YYYY-MM-DD)", required = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(initQtyText, { initQtyText = it.filter { c -> c.isDigit() }.take(5) }, "বক্স সংখ্যা", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        AppTextField(initRack, { initRack = it }, "র‍্যাক", modifier = Modifier.weight(1f))
                    }
                    val initPieces = (initQtyText.toIntOrNull() ?: 0) * piecesPerBox
                    Text("প্রাথমিক স্টক: ${bn(initPieces)} পিস", fontSize = 11.sp, color = Green700, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val err = Validators.validateProduct(brand, generic, dar, includeInitialBatch, initBatchNumber, initExpiry)
                    ?: when {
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
                        manufacturer = manufacturerChoice,
                        category = category,
                        dosage_form = dosageForm,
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
            }) { Text("সংরক্ষণ করুন", color = Navy700, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = Slate500) } }
    )
}

private fun scheduleLabel(s: String): String = when (s) {
    "OTC" -> "OTC (ওভার দ্য কাউন্টার)"
    "PRESCRIPTION_ONLY" -> "প্রেসক্রিপশন আবশ্যক"
    "ANTIBIOTIC" -> "অ্যান্টিবায়োটিক"
    "NARCOTIC" -> "নারকোটিক"
    else -> s
}

@Composable
private fun ChipField(label: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    rowItems.forEach { (id, text) ->
                        SelectChip(text, selected == id, { onSelect(id) }, modifier = Modifier.weight(1f))
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
