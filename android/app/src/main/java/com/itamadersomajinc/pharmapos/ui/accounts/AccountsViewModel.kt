package com.itamadersomajinc.pharmapos.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.domain.engine.Analytics
import com.itamadersomajinc.pharmapos.domain.engine.DateFilter
import com.itamadersomajinc.pharmapos.domain.engine.ProductAnalytics
import com.itamadersomajinc.pharmapos.domain.engine.ProfitLossStats
import com.itamadersomajinc.pharmapos.domain.engine.TodaySalesStats
import com.itamadersomajinc.pharmapos.domain.model.CashierClosing
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.SupplierBill
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

enum class AccountsTab(val label: String) {
    OVERVIEW("লেনদেন ও লাভ-ক্ষতি"), CLOSING("ক্যাশ ক্লোজিং (Z)"), DUES("বকেয়া খাতা")
}

data class AccountsUiState(
    val sales: List<SaleTransaction> = emptyList(),
    val expenses: List<PharmacyExpense> = emptyList(),
    val products: List<Product> = emptyList(),
    val supplierBills: List<SupplierBill> = emptyList(),
    val customerDues: List<CustomerDue> = emptyList(),
    val closings: List<CashierClosing> = emptyList(),
    val profile: PharmacyProfile = PharmacyProfile(),
    val tab: AccountsTab = AccountsTab.OVERVIEW,
    val dateFilter: DateFilter = DateFilter.TODAY,
    val isCashier: Boolean = false,
    val cashierName: String = "ফার্মাসিস্ট",
    val completedClosing: CashierClosing? = null,
    val today: LocalDate = LocalDate.now()
) {
    val filteredSales: List<SaleTransaction> get() = Analytics.filterSalesByDate(sales, dateFilter, today).sortedByDescending { it.timestamp }
    val filteredExpenses: List<PharmacyExpense> get() = Analytics.filterExpensesByDate(expenses, dateFilter, today).sortedByDescending { it.date }
    val todayStats: TodaySalesStats get() = Analytics.todaySalesStats(sales, expenses, today)
    val profitLoss: ProfitLossStats get() = Analytics.profitLoss(filteredSales, filteredExpenses, products)
    val productAnalytics: List<ProductAnalytics> get() = Analytics.productAnalytics(filteredSales, products)
    val supplierTotalDue: Double get() = Analytics.supplierTotalDue(supplierBills)
    val customerTotalDue: Double get() = Analytics.customerTotalDue(customerDues)
    val filteredClosings: List<CashierClosing>
        get() = closings.filter { c ->
            when (dateFilter) {
                DateFilter.TODAY -> c.date == today.toString()
                DateFilter.YESTERDAY -> c.date == today.minusDays(1).toString()
                DateFilter.WEEK -> c.date >= today.minusDays(7).toString()
                DateFilter.MONTH -> c.date >= today.minusDays(30).toString()
                DateFilter.ALL -> true
            }
        }.sortedByDescending { it.closed_at ?: it.date }
    val pnlVisible: Boolean get() = !isCashier
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val repository: PharmaRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AccountsUiState())
    val state: StateFlow<AccountsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            launch { repository.sales().collect { list -> _state.value = _state.value.copy(sales = list) } }
            launch { repository.expenses().collect { list -> _state.value = _state.value.copy(expenses = list) } }
            launch { repository.products().collect { list -> _state.value = _state.value.copy(products = list) } }
            launch { repository.supplierBills().collect { list -> _state.value = _state.value.copy(supplierBills = list.sortedByDescending { it.invoice_date }) } }
            launch { repository.customerDues().collect { list -> _state.value = _state.value.copy(customerDues = list.sortedByDescending { it.invoice_date }) } }
            launch { repository.cashierClosings().collect { list -> _state.value = _state.value.copy(closings = list) } }
            launch { repository.profile().collect { p -> _state.value = _state.value.copy(profile = p) } }
        }
    }

    fun configure(isCashier: Boolean, cashierName: String) {
        _state.value = _state.value.copy(isCashier = isCashier, cashierName = cashierName)
    }

    fun setTab(tab: AccountsTab) { _state.value = _state.value.copy(tab = tab) }
    fun setDateFilter(filter: DateFilter) { _state.value = _state.value.copy(dateFilter = filter) }
    fun dismissZReport() { _state.value = _state.value.copy(completedClosing = null) }

    fun addExpense(expense: PharmacyExpense) {
        viewModelScope.launch { repository.addExpense(expense) }
    }

    fun recordClosing(
        shiftName: String,
        openingCash: Double,
        actualCash: Double,
        notes: String?
    ): CashierClosing {
        val s = _state.value
        val now = System.currentTimeMillis()
        val closing = Analytics.buildClosing(
            id = "close-$now",
            date = s.today.toString(),
            shiftName = shiftName,
            cashierName = s.cashierName,
            openingCash = openingCash,
            stats = s.todayStats,
            actualCash = actualCash,
            closedAt = Instant.ofEpochMilli(now).toString(),
            notes = notes
        )
        viewModelScope.launch { repository.saveCashierClosing(closing) }
        _state.value = _state.value.copy(completedClosing = closing)
        return closing
    }

    fun paySupplier(bill: SupplierBill, amount: Double, paymentMethod: String) {
        val s = _state.value
        val date = s.today.toString()
        val updated = Analytics.applySupplierPayment(bill, amount, date)
        viewModelScope.launch {
            repository.updateSupplierBill(updated)
            if (paymentMethod == "CASH") {
                repository.addExpense(
                    PharmacyExpense(
                        id = "exp-${System.currentTimeMillis()}",
                        date = date,
                        category = "SUPPLIER_PAYMENT",
                        title = "সাপ্লায়ার বিল পরিশোধ: ${bill.supplier_name} (${bill.company}) — ${bill.invoice_no}",
                        amount = amount,
                        payment_method = "CASH",
                        is_paid_from_drawer = true,
                        recorded_by = "ফার্মাসিস্ট রফিক"
                    )
                )
            }
        }
    }

    fun collectCustomerDue(due: CustomerDue, amount: Double, note: String?, paymentMethod: String) {
        val date = _state.value.today.toString()
        val updated = Analytics.applyCustomerDuePayment(due, amount, note ?: "", date)
        viewModelScope.launch { repository.updateCustomerDue(updated) }
    }

    /** Sends the due-reminder SMS through the configured gateway and records it in the SMS log. */
    fun sendDueReminderSms(due: CustomerDue, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val smsConfig = repository.smsConfig().first()
            val profile = repository.profile().first()
            val message = com.itamadersomajinc.pharmapos.domain.engine.SmsGateway.compileSmsTemplate(
                smsConfig.due_reminder_template,
                customerName = due.customer_name,
                dueAmount = due.due_amount.toLong().toString(),
                pharmacyName = profile.pharmacy_name.ifBlank { "PharmaPOS" },
                invoiceNo = due.invoice_number,
                date = _state.value.today.toString()
            )
            val outcome = com.itamadersomajinc.pharmapos.domain.engine.SmsGateway.sendSmsViaGateway(
                smsConfig, due.customer_phone, message, due.customer_name
            )
            repository.addSmsLog(outcome.logEntry)
            onResult(outcome.result.responseMessage ?: outcome.result.error ?: "এসএমএস সম্পন্ন")
        }
    }
}
