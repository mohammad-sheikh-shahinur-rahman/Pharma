package com.itamadersomajinc.pharmapos.ui.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.data.session.CartStore
import com.itamadersomajinc.pharmapos.domain.engine.FefoEngine
import com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock
import com.itamadersomajinc.pharmapos.domain.engine.TrigramSearch
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.CartItem
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.PrescriptionDetails
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

data class PosUiState(
    val products: List<Product> = emptyList(),
    val batches: List<StockBatch> = emptyList(),
    val profile: PharmacyProfile = PharmacyProfile(),
    val searchQuery: String = "",
    val selectedCategory: String = "ALL",
    val cart: List<CartItem> = emptyList(),
    val discountPercentText: String = "0",
    val paidAmountText: String = "",
    val paymentMethod: String = "CASH",
    val customerName: String = "",
    val customerPhone: String = "",
    val prescription: PrescriptionDetails? = null,
    val completedSale: SaleTransaction? = null,
    val today: LocalDate = LocalDate.now()
) {
    val searchResults: List<Product>
        get() = TrigramSearch.search(searchQuery, products, selectedCategory)

    val subtotal: Double get() = cart.sumOf { it.final_price }
    val discountPercent: Double get() = discountPercentText.toDoubleOrNull() ?: 0.0
    val discountAmount: Double get() = subtotal * discountPercent / 100.0
    val netPayable: Double get() = maxOf(0.0, subtotal - discountAmount)
    val paidValue: Double get() = paidAmountText.toDoubleOrNull() ?: 0.0
    val changeDue: Double get() = maxOf(0.0, effectivePaid - netPayable)
    val effectivePaid: Double get() = if (paidValue > 0) paidValue else netPayable
    val antibioticItems: List<CartItem> get() = cart.filter { it.product.is_antibiotic }
    val hasAntibiotic: Boolean get() = antibioticItems.isNotEmpty()

    fun availablePieces(productId: String): Int =
        batches.filter { it.product_id == productId && !it.is_recalled }.sumOf { it.available_pieces }

    fun productBatches(productId: String): List<StockBatch> =
        batches.filter { it.product_id == productId }
}

@HiltViewModel
class PosViewModel @Inject constructor(
    private val repository: PharmaRepository,
    private val cartStore: CartStore,
    private val clock: HybridLogicalClock
) : ViewModel() {

    private val _state = MutableStateFlow(PosUiState())
    val state: StateFlow<PosUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            launch {
                repository.products().collect { list ->
                    _state.value = _state.value.copy(products = list)
                    recalculateCart()
                }
            }
            launch { repository.batches().collect { list -> _state.value = _state.value.copy(batches = list); recalculateCart() } }
            launch { repository.profile().collect { p -> _state.value = _state.value.copy(profile = p) } }
            launch { cartStore.items.collect { items -> _state.value = _state.value.copy(cart = items) } }
        }
    }

    fun setSearchQuery(value: String) { _state.value = _state.value.copy(searchQuery = value) }

    /**
     * Handles a scanned barcode / GTIN. An exact barcode match is added to the cart at once
     * (1 strip, FEFO allocated like a manual add). Otherwise the code goes into the search box.
     */
    fun onBarcodeScanned(code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        val product = _state.value.products.firstOrNull { it.barcode_gtin == trimmed }
        if (product != null) {
            addToCart(product, "strip")
            _state.value = _state.value.copy(searchQuery = "")
        } else {
            _state.value = _state.value.copy(searchQuery = trimmed)
        }
    }
    fun setCategory(category: String) { _state.value = _state.value.copy(selectedCategory = category) }
    fun setDiscount(text: String) {
        val filtered = text.filter { it.isDigit() || it == '.' }.take(5)
        _state.value = _state.value.copy(discountPercentText = filtered)
    }
    fun setPaid(text: String) { _state.value = _state.value.copy(paidAmountText = text.filter { it.isDigit() || it == '.' }.take(9)) }
    fun setPaymentMethod(method: String) { _state.value = _state.value.copy(paymentMethod = method) }
    fun setCustomerName(name: String) { _state.value = _state.value.copy(customerName = name) }
    fun setCustomerPhone(phone: String) { _state.value = _state.value.copy(customerPhone = phone) }
    fun clearCustomer() { _state.value = _state.value.copy(customerName = "", customerPhone = "") }

    fun setPrescription(details: PrescriptionDetails) {
        val s = _state.value
        _state.value = s.copy(
            prescription = details,
            customerName = if (s.customerName.isBlank() && details.patient_name.isNotBlank()) details.patient_name else s.customerName,
            customerPhone = if (s.customerPhone.isBlank() && details.patient_phone.isNotBlank()) details.patient_phone else s.customerPhone
        )
    }

    fun closeReceipt() { _state.value = _state.value.copy(completedSale = null) }

    private fun recalculateCart() {
        val s = _state.value
        val updated = s.cart.map { item ->
            val product = s.products.firstOrNull { it.id == item.product.id } ?: item.product
            val productBatches = s.batches.filter { it.product_id == product.id }
            val totalPieces = UnitCalculator.convertToPieces(item.quantity, item.selected_unit, product)
            val fefo = FefoEngine.allocateStockFEFO(productBatches, totalPieces)
            val unitPrice = UnitCalculator.getUnitPrice(product, item.selected_unit)
            val totalPrice = item.quantity * unitPrice
            item.copy(
                product = product,
                total_pieces = totalPieces,
                unit_price = unitPrice,
                total_price = totalPrice,
                final_price = totalPrice * (1 - item.discount_percent / 100.0),
                allocated_batches = fefo.allocatedBatches
            )
        }
        if (updated != s.cart) cartStore.set(updated)
    }

    fun addToCart(product: Product, unit: String = "strip", qty: Int = 1) {
        val current = cartStore.items.value
        val productBatches = _state.value.batches.filter { it.product_id == product.id }
        val existingIndex = current.indexOfFirst { it.product.id == product.id }
        if (existingIndex >= 0) {
            val existing = current[existingIndex]
            val newQty = existing.quantity + qty
            val totalPieces = UnitCalculator.convertToPieces(newQty, existing.selected_unit, product)
            val fefo = FefoEngine.allocateStockFEFO(productBatches, totalPieces)
            val unitPrice = UnitCalculator.getUnitPrice(product, existing.selected_unit)
            val totalPrice = newQty * unitPrice
            val updated = current.toMutableList()
            updated[existingIndex] = existing.copy(
                product = product,
                quantity = newQty,
                total_pieces = totalPieces,
                unit_price = unitPrice,
                total_price = totalPrice,
                final_price = totalPrice * (1 - existing.discount_percent / 100.0),
                allocated_batches = fefo.allocatedBatches
            )
            cartStore.set(updated)
        } else {
            val totalPieces = UnitCalculator.convertToPieces(qty, unit, product)
            val fefo = FefoEngine.allocateStockFEFO(productBatches, totalPieces)
            val unitPrice = UnitCalculator.getUnitPrice(product, unit)
            val totalPrice = qty * unitPrice
            val newItem = CartItem(
                id = "cart-${nowMillis()}-${product.id}",
                product = product,
                selected_unit = unit,
                quantity = qty,
                total_pieces = totalPieces,
                unit_price = unitPrice,
                total_price = totalPrice,
                discount_percent = 0.0,
                final_price = totalPrice,
                allocated_batches = fefo.allocatedBatches
            )
            cartStore.set(listOf(newItem) + current)
        }
    }

    fun updateCartItemUnit(cartId: String, newUnit: String) {
        val updated = cartStore.items.value.map { item ->
            if (item.id != cartId) return@map item
            val productBatches = _state.value.batches.filter { it.product_id == item.product.id }
            val totalPieces = UnitCalculator.convertToPieces(item.quantity, newUnit, item.product)
            val fefo = FefoEngine.allocateStockFEFO(productBatches, totalPieces)
            val unitPrice = UnitCalculator.getUnitPrice(item.product, newUnit)
            val totalPrice = item.quantity * unitPrice
            item.copy(
                selected_unit = newUnit,
                total_pieces = totalPieces,
                unit_price = unitPrice,
                total_price = totalPrice,
                final_price = totalPrice * (1 - item.discount_percent / 100.0),
                allocated_batches = fefo.allocatedBatches
            )
        }
        cartStore.set(updated)
    }

    fun updateCartItemQty(cartId: String, delta: Int) {
        val updated = cartStore.items.value.mapNotNull { item ->
            if (item.id != cartId) return@mapNotNull item
            val newQty = maxOf(1, item.quantity + delta)
            val productBatches = _state.value.batches.filter { it.product_id == item.product.id }
            val totalPieces = UnitCalculator.convertToPieces(newQty, item.selected_unit, item.product)
            val fefo = FefoEngine.allocateStockFEFO(productBatches, totalPieces)
            val totalPrice = newQty * item.unit_price
            item.copy(
                quantity = newQty,
                total_pieces = totalPieces,
                total_price = totalPrice,
                final_price = totalPrice * (1 - item.discount_percent / 100.0),
                allocated_batches = fefo.allocatedBatches
            )
        }
        cartStore.set(updated)
    }

    fun removeCartItem(cartId: String) {
        cartStore.set(cartStore.items.value.filter { it.id != cartId })
    }

    fun clearCart() {
        cartStore.clear()
    }

    /** Completes the sale. Returns true when a sale was created. */
    fun checkout(): Boolean {
        val s = _state.value
        if (s.cart.isEmpty()) return false
        val effectivePaid = if (s.paidValue > 0) s.paidValue else s.netPayable
        val nowMs = nowMillis()
        val sale = SaleTransaction(
            id = "sale-$nowMs",
            invoice_number = "ইনভয়েস-${LocalDate.now().year}${nowMs.toString().takeLast(5)}",
            timestamp = Instant.ofEpochMilli(nowMs).toString(),
            items = s.cart,
            subtotal = s.subtotal,
            discount_amount = s.discountAmount,
            tax_amount = 0.0,
            net_payable = s.netPayable,
            paid_amount = effectivePaid,
            change_returned = maxOf(0.0, effectivePaid - s.netPayable),
            payment_method = s.paymentMethod,
            customer_name = s.customerName.trim().ifBlank { null },
            customer_phone = s.customerPhone.trim().ifBlank { null },
            has_antibiotic = s.hasAntibiotic,
            prescription = s.prescription,
            cashier_name = cashierName,
            crdt_hlc = clock.now()
        )
        viewModelScope.launch {
            repository.createSale(sale)
            _state.value = _state.value.copy(
                completedSale = sale,
                paidAmountText = "",
                customerName = "",
                customerPhone = "",
                prescription = null,
                discountPercentText = "0"
            )
            cartStore.clear()
        }
        return true
    }

    var cashierName: String = "ফার্মাসিস্ট"
    var nowMillis: () -> Long = { System.currentTimeMillis() }
}
