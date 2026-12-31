package com.itamadersomajinc.pharmapos.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.domain.engine.Analytics
import com.itamadersomajinc.pharmapos.domain.engine.BatchRow
import com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus
import com.itamadersomajinc.pharmapos.domain.engine.InventoryStats
import com.itamadersomajinc.pharmapos.domain.engine.ProductStockRow
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class InventoryTab(val label: String) { PRODUCTS("ওষুধ"), BATCHES("ব্যাচ"), ALERTS("সতর্কতা") }

data class InventoryUiState(
    val products: List<Product> = emptyList(),
    val batches: List<StockBatch> = emptyList(),
    val tab: InventoryTab = InventoryTab.PRODUCTS,
    val searchTerm: String = "",
    val expiryFilter: String = "ALL",
    val stockLevelFilter: String = "ALL",
    val dgdaFilter: String = "ALL",
    val today: LocalDate = LocalDate.now()
) {
    private val stockRows: List<ProductStockRow> get() = Analytics.buildProductStockRows(products, batches, today)
    private val batchRows: List<BatchRow> get() = Analytics.buildBatchRows(batches, products, today)

    val stats: InventoryStats get() = Analytics.inventoryStats(products, batches, today)

    val filteredProductRows: List<ProductStockRow>
        get() = stockRows.filter { item ->
            val p = item.product
            val q = searchTerm.trim().lowercase()
            if (q.isNotEmpty()) {
                val matches = p.brand_name.lowercase().contains(q) ||
                    p.generic_name.lowercase().contains(q) ||
                    p.manufacturer.lowercase().contains(q) ||
                    p.dgda_dar_number.lowercase().contains(q) ||
                    item.rackLocations.lowercase().contains(q) ||
                    (item.earliestBatch?.batch_number?.lowercase()?.contains(q) == true)
                if (!matches) return@filter false
            }
            if (dgdaFilter == "ANTIBIOTIC" && !p.is_antibiotic) return@filter false
            if (dgdaFilter == "PRESCRIPTION" && !p.is_prescription_required) return@filter false
            if (dgdaFilter == "OTC" && (p.is_antibiotic || p.is_prescription_required)) return@filter false
            if (stockLevelFilter == "LOW" && (!item.isLowStock || item.isOutOfStock)) return@filter false
            if (stockLevelFilter == "OUT_OF_STOCK" && !item.isOutOfStock) return@filter false
            if (stockLevelFilter == "IN_STOCK" && item.isOutOfStock) return@filter false
            if (expiryFilter != "ALL" && item.expiryAnalysis?.status?.name != expiryFilter) return@filter false
            if (tab == InventoryTab.ALERTS) {
                val hasExpiryIssue = item.expiryAnalysis?.let {
                    it.status == ExpiryStatus.CRITICAL || it.status == ExpiryStatus.WARNING || it.status == ExpiryStatus.EXPIRED
                } == true
                val hasStockIssue = item.isLowStock || item.isOutOfStock
                if (!hasExpiryIssue && !hasStockIssue) return@filter false
            }
            true
        }

    val displayProducts: List<ProductStockRow> get() = Analytics.sortProductRows(filteredProductRows)

    val displayBatches: List<BatchRow>
        get() = Analytics.sortBatchRows(batchRows.filter { row ->
            val q = searchTerm.trim().lowercase()
            if (q.isNotEmpty()) {
                val matches = row.product.brand_name.lowercase().contains(q) ||
                    row.product.generic_name.lowercase().contains(q) ||
                    row.batch.batch_number.lowercase().contains(q) ||
                    row.batch.rack_location.lowercase().contains(q) ||
                    (row.batch.supplier_invoice_no?.lowercase()?.contains(q) == true)
                if (!matches) return@filter false
            }
            if (expiryFilter != "ALL" && row.expiry.status.name != expiryFilter) return@filter false
            if (dgdaFilter == "ANTIBIOTIC" && !row.product.is_antibiotic) return@filter false
            true
        })

    val alertCount: Int get() = stats.lowStockMedicines + stats.criticalExpiringBatches
    val hasActiveFilters: Boolean get() = searchTerm.isNotBlank() || expiryFilter != "ALL" || stockLevelFilter != "ALL" || dgdaFilter != "ALL"
}

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val repository: PharmaRepository
) : ViewModel() {
    private val _state = MutableStateFlow(InventoryUiState())
    val state: StateFlow<InventoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            launch { repository.products().collect { list -> _state.value = _state.value.copy(products = list) } }
            launch { repository.batches().collect { list -> _state.value = _state.value.copy(batches = list) } }
        }
    }

    fun setTab(tab: InventoryTab) { _state.value = _state.value.copy(tab = tab) }
    fun setSearch(term: String) { _state.value = _state.value.copy(searchTerm = term) }
    fun setExpiryFilter(v: String) { _state.value = _state.value.copy(expiryFilter = v) }
    fun setStockLevelFilter(v: String) { _state.value = _state.value.copy(stockLevelFilter = v) }
    fun setDgdaFilter(v: String) { _state.value = _state.value.copy(dgdaFilter = v) }
    fun resetFilters() { _state.value = _state.value.copy(searchTerm = "", expiryFilter = "ALL", stockLevelFilter = "ALL", dgdaFilter = "ALL") }

    fun addProduct(product: Product) {
        viewModelScope.launch { repository.saveProduct(product) }
    }

    fun addBatch(batch: StockBatch) {
        viewModelScope.launch { repository.saveBatch(batch) }
    }

    fun toggleRecall(batchId: String) {
        viewModelScope.launch { repository.toggleBatchRecall(batchId) }
    }
}
