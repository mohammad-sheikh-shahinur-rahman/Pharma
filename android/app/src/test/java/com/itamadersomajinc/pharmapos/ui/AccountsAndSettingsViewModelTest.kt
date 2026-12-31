package com.itamadersomajinc.pharmapos.ui

import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.domain.model.CartItem
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.SupplierBill
import com.itamadersomajinc.pharmapos.ui.accounts.AccountsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val today = LocalDate.now().toString()
    private val napa = SeedData.initialProducts.first { it.id == "prod-003" }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun todaySale() = SaleTransaction(
        id = "s1", invoice_number = "INV-1", timestamp = "${today}T09:30:00Z",
        items = listOf(
            CartItem(
                id = "c1", product = napa, selected_unit = "strip", quantity = 1, total_pieces = 12,
                unit_price = 36.0, total_price = 36.0, final_price = 36.0
            )
        ),
        subtotal = 36.0, discount_amount = 6.0, net_payable = 30.0, paid_amount = 30.0,
        change_returned = 0.0, payment_method = "CASH", cashier_name = "ক্যাশিয়ার", crdt_hlc = "hlc-1"
    )

    @Test fun overviewAggregatesSalesExpensesAndHidesPnlForCashier() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply {
            saleFlow.value = listOf(todaySale())
            expenseFlow.value = listOf(PharmacyExpense("e1", today, "RENT", "ভাড়া", 10.0, "CASH", true, recorded_by = "admin"))
            productFlow.value = SeedData.initialProducts
        }
        val vm = AccountsViewModel(repo)
        advanceUntilIdle()
        val s = vm.state.value
        assertEquals(1, s.filteredSales.size)
        assertEquals(30.0, s.todayStats.totalSales, 0.001)
        assertEquals(10.0, s.todayStats.drawerExpenses, 0.001)
        assertEquals(30.0, s.profitLoss.netSales, 0.001)
        assertEquals(30.0 - 2.45 * 12, s.profitLoss.grossProfit, 0.001)
        assertEquals(30.0 - 2.45 * 12 - 10.0, s.profitLoss.netProfit, 0.001)
        assertTrue(s.pnlVisible)

        vm.configure(isCashier = true, cashierName = "তানভীর")
        assertFalse(vm.state.value.pnlVisible)
        assertEquals("তানভীর", vm.state.value.cashierName)
    }

    @Test fun expenseAndClosingFlow() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply { saleFlow.value = listOf(todaySale()) }
        val vm = AccountsViewModel(repo)
        advanceUntilIdle()
        vm.configure(isCashier = false, cashierName = "ক্যাশিয়ার তানভীর")
        vm.addExpense(PharmacyExpense("e1", today, "ELECTRICITY", "বিদ্যুৎ বিল", 50.0, "CASH", true, recorded_by = "তানভীর"))
        advanceUntilIdle()
        assertEquals(1, repo.expenseFlow.value.size)

        val closing = vm.recordClosing("সারাদিনের হিসাব (Full Day)", 2000.0, 1980.0, "ঘাটতি আছে")
        advanceUntilIdle()
        assertEquals(2000.0 + 30.0 - 50.0, closing.expected_cash, 0.001)
        assertEquals(1980.0, closing.actual_cash, 0.001)
        assertEquals(0.0, closing.variance, 0.001)
        assertEquals("ক্যাশিয়ার তানভীর", closing.cashier_name)
        assertEquals(today, closing.date)
        assertEquals("CLOSED", closing.status)
        assertEquals(1, repo.closingFlow.value.size)
        assertEquals(closing.id, vm.state.value.completedClosing?.id)
        vm.dismissZReport()
        assertEquals(null, vm.state.value.completedClosing)
    }

    @Test fun supplierPaymentAndCustomerCollectionUpdateLedgers() = runTest(dispatcher) {
        val bill = SupplierBill("b1", "রহিম ট্রেডার্স", "Square", "SINV-1", today, 1000.0, 200.0, 800.0, "PARTIAL")
        val due = CustomerDue("d1", "করিম", "01712345678", "INV-9", today, 500.0, 100.0, 400.0, "PARTIAL")
        val repo = FakePharmaRepository().apply {
            billFlow.value = listOf(bill)
            dueFlow.value = listOf(due)
        }
        val vm = AccountsViewModel(repo)
        advanceUntilIdle()
        assertEquals(800.0, vm.state.value.supplierTotalDue, 0.001)
        assertEquals(400.0, vm.state.value.customerTotalDue, 0.001)

        vm.paySupplier(bill, 300.0, "CASH")
        advanceUntilIdle()
        val updatedBill = repo.billFlow.value.single()
        assertEquals(500.0, updatedBill.paid_amount, 0.001)
        assertEquals(500.0, updatedBill.due_amount, 0.001)
        val expense = repo.expenseFlow.value.single()
        assertEquals("SUPPLIER_PAYMENT", expense.category)
        assertEquals(300.0, expense.amount, 0.001)
        assertTrue(expense.is_paid_from_drawer)
        assertEquals("ফার্মাসিস্ট রফিক", expense.recorded_by)

        vm.paySupplier(updatedBill, 500.0, "BKASH")
        advanceUntilIdle()
        assertEquals("PAID", repo.billFlow.value.single().status)
        assertEquals(1, repo.expenseFlow.value.size) // non-cash payment does not touch the drawer

        vm.collectCustomerDue(due, 400.0, "সম্পূর্ণ পরিশোধ", "CASH")
        advanceUntilIdle()
        val updatedDue = repo.dueFlow.value.single()
        assertEquals(0.0, updatedDue.due_amount, 0.001)
        assertEquals("CLEARED", updatedDue.status)
        assertEquals("সম্পূর্ণ পরিশোধ", updatedDue.notes)
    }
}
