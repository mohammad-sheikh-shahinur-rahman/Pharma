package com.itamadersomajinc.pharmapos.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.domain.engine.Analytics
import com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus
import com.itamadersomajinc.pharmapos.domain.engine.FefoEngine
import com.itamadersomajinc.pharmapos.domain.engine.InventoryStats
import com.itamadersomajinc.pharmapos.domain.engine.ProductStockRow
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.EmptyState
import com.itamadersomajinc.pharmapos.ui.components.ExpiryBadge
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.MetricCard
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.statusPalette
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.theme.Amber50
import com.itamadersomajinc.pharmapos.ui.theme.Amber700
import com.itamadersomajinc.pharmapos.ui.theme.Rose50
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import java.time.LocalDate

@Composable
fun InventoryScreen(onMessage: (String) -> Unit, viewModel: InventoryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddProduct by remember { mutableStateOf(false) }
    var addBatchFor by remember { mutableStateOf<String?>(null) }
    var showAddBatch by remember { mutableStateOf(false) }
    var detailsProductId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("inventory_screen"),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "stats") { InventoryStatsGrid(state.stats, wide) }
            item(key = "actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppButton(
                        "নতুন ওষুধ", { showAddProduct = true }, icon = Icons.Default.Add,
                        modifier = Modifier.weight(1f), minHeight = 48.dp
                    )
                    AppButton(
                        "নতুন ব্যাচ / স্টক", { showAddBatch = true }, icon = Icons.Default.Add,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f), minHeight = 48.dp
                    )
                }
            }
            item(key = "tabs") { InventoryTabs(state.tab, state.alertCount, viewModel::setTab) }
            item(key = "filters") { FiltersCard(state, viewModel) }

            when (state.tab) {
                InventoryTab.PRODUCTS -> {
                    if (state.displayProducts.isEmpty()) {
                        item(key = "empty-products") { EmptyState("কোনো ওষুধ পাওয়া যায়নি। ফিল্টার বদলে দেখুন বা নতুন ওষুধ যোগ করুন।") }
                    }
                    items(state.displayProducts, key = { it.product.id }) { row ->
                        ProductCard(
                            row = row,
                            onAddBatch = { addBatchFor = row.product.id; showAddBatch = true },
                            onOpenBatches = { detailsProductId = row.product.id }
                        )
                    }
                }
                InventoryTab.BATCHES -> {
                    if (state.displayBatches.isEmpty()) {
                        item(key = "empty-batches") { EmptyState("কোনো ব্যাচ পাওয়া যায়নি।") }
                    }
                    items(state.displayBatches, key = { it.batch.id }) { row ->
                        val index = state.displayBatches.indexOf(row)
                        BatchCard(row = row, fefoIndex = index)
                    }
                }
                InventoryTab.ALERTS -> {
                    if (state.displayProducts.isEmpty()) {
                        item(key = "empty-alerts") {
                            InfoBanner(
                                "এই মুহূর্তে কোনো সতর্কতা নেই। সব ওষুধের স্টক ও মেয়াদ স্বাভাবিক আছে।",
                                BadgePalette(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                            )
                        }
                    } else {
                        item(key = "alert-summary") {
                            InfoBanner(
                                "${bn(state.displayProducts.size)} টি ওষুধে মেয়াদ বা স্টকের সতর্কতা রয়েছে — অগ্রাধিকার অনুযায়ী সাজানো হয়েছে।",
                                BadgePalette(Amber50, Amber700)
                            )
                        }
                    }
                    items(state.displayProducts, key = { "alert-${it.product.id}" }) { row ->
                        ProductCard(
                            row = row,
                            onAddBatch = { addBatchFor = row.product.id; showAddBatch = true },
                            onOpenBatches = { detailsProductId = row.product.id }
                        )
                    }
                }
            }
        }
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onSave = { product, initialBatch ->
                viewModel.addProduct(product)
                if (initialBatch != null) viewModel.addBatch(initialBatch)
                showAddProduct = false
                onMessage("নতুন ওষুধ সংরক্ষিত হয়েছে: ${product.brand_name}")
            },
            existingManufacturers = state.products.map { it.manufacturer },
            existingGenerics = state.products.map { it.generic_name },
            existingDosageForms = state.products.map { it.dosage_form },
            existingCategories = state.products.map { it.category },
            existingStorage = state.products.map { it.storage_temp }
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

private data class StatSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: BadgePalette,
    val valueColor: Color
)

@Composable
private fun InventoryStatsGrid(stats: InventoryStats, wide: Boolean) {
    val specs = listOf(
        StatSpec(
            "মোট ওষুধ", bn(stats.totalProducts), "মোট ব্যাচ: ${bn(stats.totalBatches)}",
            Icons.Default.Inventory2,
            BadgePalette(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer),
            MaterialTheme.colorScheme.onSurface
        ),
        StatSpec(
            "মোট স্টক মূল্য", taka(stats.totalInventoryValue, 0), "ক্রয়মূল্য অনুযায়ী হিসাবকৃত",
            Icons.Default.Inventory2,
            BadgePalette(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer),
            MaterialTheme.colorScheme.onSurface
        ),
        StatSpec(
            "ঝুঁকিপূর্ণ মেয়াদ", bn(stats.criticalExpiringBatches), "মেয়াদ শেষ বা ৩০ দিনের মধ্যে",
            Icons.Default.Warning, BadgePalette(Amber50, Amber700), MaterialTheme.colorScheme.onSurface
        ),
        StatSpec(
            "কম স্টক / স্টক আউট", bn(stats.lowStockMedicines), "পুনরায় অর্ডার প্রয়োজন",
            Icons.Default.Warning, BadgePalette(Rose50, Rose700), MaterialTheme.colorScheme.onSurface
        )
    )
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            specs.forEach { spec -> StatCard(spec) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            specs.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { spec -> StatCard(spec) }
                }
            }
        }
    }
}

@Composable
private fun RowScope.StatCard(spec: StatSpec) {
    MetricCard(
        spec.title, spec.value, spec.subtitle, spec.icon, spec.accent,
        valueColor = spec.valueColor, modifier = Modifier.weight(1f)
    )
}

@Composable
private fun InventoryTabs(selected: InventoryTab, alertCount: Int, onSelect: (InventoryTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        InventoryTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val label = if (tab == InventoryTab.ALERTS) "${tab.label} (${bn(alertCount)})" else tab.label
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FiltersCard(state: InventoryUiState, viewModel: InventoryViewModel) {
    PharmaCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppTextField(
                value = state.searchTerm,
                onValueChange = viewModel::setSearch,
                label = "ওষুধ / ব্যাচ / ডিজিডিএ DAR / র‍্যাক খুঁজুন",
                placeholder = "নাম, জেনেরিক, DAR নম্বর বা র‍্যাক...",
                required = false,
                trailingIcon = {
                    if (state.searchTerm.isNotBlank()) {
                        TextButton(onClick = { viewModel.setSearch("") }) { Text("মুছুন", fontSize = 12.sp) }
                    }
                }
            )
            if (state.tab != InventoryTab.BATCHES) {
                FilterRow(
                    label = "স্টক",
                    options = listOf("ALL" to "সব", "IN_STOCK" to "স্টকে আছে", "LOW" to "কম স্টক", "OUT_OF_STOCK" to "স্টক আউট"),
                    selected = state.stockLevelFilter,
                    onSelect = viewModel::setStockLevelFilter
                )
            }
            FilterRow(
                label = "মেয়াদ",
                options = listOf(
                    "ALL" to "সব", "EXPIRED" to "মেয়াদ শেষ", "CRITICAL" to "জরুরি (≤৩০ দিন)",
                    "WARNING" to "সতর্কতা (≤৯০ দিন)", "HEALTHY" to "স্বাভাবিক"
                ),
                selected = state.expiryFilter,
                onSelect = viewModel::setExpiryFilter
            )
            FilterRow(
                label = "DGDA",
                options = listOf("ALL" to "সব", "ANTIBIOTIC" to "অ্যান্টিবায়োটিক", "PRESCRIPTION" to "প্রেসক্রিপশন", "OTC" to "OTC"),
                selected = state.dgdaFilter,
                onSelect = viewModel::setDgdaFilter
            )
            if (state.hasActiveFilters) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = viewModel::resetFilters) {
                        Text("ফিল্টার রিসেট করুন", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(label: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(46.dp)
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (id, text) -> SelectChip(text, selected == id, { onSelect(id) }) }
        }
    }
}

@Composable
private fun ProductCard(row: ProductStockRow, onAddBatch: () -> Unit, onOpenBatches: () -> Unit) {
    val p = row.product
    PharmaCard(contentPadding = PaddingValues(14.dp), onClick = onOpenBatches) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    p.brand_name, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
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
            Text(
                listOf(p.generic_name, p.strength, p.dosage_form, p.manufacturer).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Badge("DGDA DAR: ${p.dgda_dar_number}", BadgePalette(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer))
                Badge(p.schedule, BadgePalette(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "স্টক: ${row.breakdown.formattedBengali}", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                Text("${bn(row.batchCount)} টি ব্যাচ · ${row.rackLocations}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (row.earliestBatch != null && row.expiryAnalysis != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExpiryBadge(row.expiryAnalysis)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "নিকটতম FEFO ব্যাচ: ${row.earliestBatch.batch_number} (${bn(row.earliestBatch.expiry_date)})",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                "১ বক্স = ${bn(p.strips_per_box)} পাতা (${bn(p.pieces_per_box)} পিস) · MRP: ${taka(p.mrp_per_strip)}/পাতা · ${taka(p.mrp_per_box)}/বক্স",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SelectChip("+ স্টক (নতুন ব্যাচ)", false, onAddBatch, leadingIcon = Icons.Default.Add)
                SelectChip("ব্যাচ দেখুন (${bn(row.batchCount)})", false, onOpenBatches, leadingIcon = Icons.Default.ListAlt)
            }
        }
    }
}

@Composable
private fun BatchCard(row: com.itamadersomajinc.pharmapos.domain.engine.BatchRow, fefoIndex: Int) {
    PharmaCard(contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge("FEFO #${bn(fefoIndex + 1)}", BadgePalette(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer))
                Spacer(Modifier.width(6.dp))
                Text(row.batch.batch_number, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.weight(1f))
                val statusLabel = if (row.batch.is_recalled) "প্রত্যাহারকৃত" else if (row.batch.available_pieces == 0) "স্টক শেষ" else "সক্রিয়"
                Badge(
                    statusLabel,
                    when {
                        row.batch.is_recalled -> statusPalette("critical")
                        row.batch.available_pieces == 0 -> BadgePalette(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> BadgePalette(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                )
            }
            Text(row.product.brand_name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                "${row.product.generic_name} · ${row.product.manufacturer}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(
                "মেয়াদ: ${UnitCalculator.toBengaliNumber(row.batch.expiry_date)} · র‍্যাক: ${row.batch.rack_location} · ক্রয়: ${taka(row.batch.cost_per_piece)}/পিস" +
                    (row.batch.supplier_invoice_no?.let { " · ইনভয়েস: $it" } ?: ""),
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExpiryBadge(row.expiry)
                Spacer(Modifier.width(6.dp))
                Badge(
                    "মজুদ: ${UnitCalculator.breakdownPieces(row.batch.available_pieces, row.product).formattedBengali}",
                    BadgePalette(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${UnitCalculator.toBengaliNumber(row.batch.created_at)} তারিখে যোগ",
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(product.brand_name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("${product.generic_name} · FEFO ব্যাচ তালিকা", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (batches.isEmpty()) {
                    Text("এই ওষুধের কোনো ব্যাচ নেই।", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                batches.sortedBy { FefoEngine.parseDate(it.expiry_date)?.toEpochDay() ?: Long.MAX_VALUE }
                    .forEachIndexed { index, batch ->
                        val expiry = FefoEngine.analyzeExpiry(batch.expiry_date, today)
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("FEFO #${bn(index + 1)} · ${batch.batch_number}", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Spacer(Modifier.weight(1f))
                                if (batch.is_recalled) Badge("প্রত্যাহারকৃত", statusPalette("critical"))
                                else if (batch.available_pieces == 0) Badge("স্টক শেষ", BadgePalette(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant))
                                else Badge("সক্রিয়", BadgePalette(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer))
                            }
                            Text("মেয়াদ: ${bn(batch.expiry_date)} · ${expiry.labelBengali}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "র‍্যাক: ${batch.rack_location} · মজুদ: ${UnitCalculator.breakdownPieces(batch.available_pieces, product).formattedBengali} · ক্রয়: ${taka(batch.cost_per_piece)}/পিস",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (batch.supplier_invoice_no != null) {
                                Text("সাপ্লায়ার ইনভয়েস: ${batch.supplier_invoice_no} · যোগদান: ${bn(batch.created_at)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onToggleRecall(batch.id) }) {
                                Text(
                                    if (batch.is_recalled) "রিকল বাতিল করুন" else "রিকল (বিক্রয় থেকে বাদ)",
                                    fontSize = 12.sp,
                                    color = if (batch.is_recalled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
            }
        },
        confirmButton = {
            TextButton(onClick = onAddBatch) { Text("নতুন ব্যাচ যোগ করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
