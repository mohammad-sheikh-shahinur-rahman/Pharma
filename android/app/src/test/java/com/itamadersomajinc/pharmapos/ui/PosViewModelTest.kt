package com.itamadersomajinc.pharmapos.ui

import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.data.session.CartStore
import com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock
import com.itamadersomajinc.pharmapos.domain.model.PrescriptionDetails
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.ui.login.LoginViewModel
import com.itamadersomajinc.pharmapos.ui.onboarding.OnboardingViewModel
import com.itamadersomajinc.pharmapos.ui.pos.PosViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PosViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private val napa = SeedData.initialProducts.first { it.id == "prod-003" } // 12/strip, 20 strips/box
    private val cef = SeedData.initialProducts.first { it.id == "prod-002" } // antibiotic

    private fun batchesForNapa() = listOf(
        StockBatch("b1", napa.id, "NAP-EARLY", "2027-01-10", "Rack A-01", 10, 2.45, "2026-01-01"),
        StockBatch("b2", napa.id, "NAP-LATE", "2027-06-10", "Rack A-01", 100, 2.45, "2026-01-01"),
        StockBatch("b3", napa.id, "NAP-RECALLED", "2026-12-01", "Rack A-01", 50, 2.45, "2026-01-01", is_recalled = true)
    )

    @Test fun addToCartAllocatesFefoMergesAndRecalculates() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply {
            productFlow.value = listOf(napa)
            batchFlow.value = batchesForNapa()
        }
        val cart = CartStore()
        val vm = PosViewModel(repo, cart, HybridLogicalClock("DESKTOP_MAIN") { 1_000L })
        advanceUntilIdle()
        vm.nowMillis = { 1_700_000_000_000L }

        vm.addToCart(napa, "strip")
        advanceUntilIdle()
        val item = vm.state.value.cart.single()
        assertEquals("strip", item.selected_unit)
        assertEquals(1, item.quantity)
        assertEquals(12, item.total_pieces)
        assertTrue(item.id.startsWith("cart-"))
        assertEquals(listOf("NAP-EARLY", "NAP-LATE"), item.allocated_batches.map { it.batch_number })
        assertEquals(listOf(10, 2), item.allocated_batches.map { it.pieces_deducted })
        assertEquals(36.0, item.final_price, 0.001)
        assertEquals(36.0, vm.state.value.subtotal, 0.001)

        // Adding the same product again merges quantities and re-allocates.
        vm.addToCart(napa, "strip")
        advanceUntilIdle()
        val merged = vm.state.value.cart.single()
        assertEquals(2, merged.quantity)
        assertEquals(24, merged.total_pieces)
        assertEquals(listOf(10, 14), merged.allocated_batches.map { it.pieces_deducted })

        // Switching the unit recalculates price and pieces.
        vm.updateCartItemUnit(merged.id, "box")
        advanceUntilIdle()
        val boxed = vm.state.value.cart.single()
        assertEquals(480, boxed.total_pieces) // 2 boxes * 240
        assertEquals(1440.0, boxed.final_price, 0.001) // quantity stays 2, unit price = MRP per box

        vm.updateCartItemUnit(merged.id, "piece")
        advanceUntilIdle()
        assertEquals(6.0, vm.state.value.cart.single().final_price, 0.001)

        // Quantity never drops below 1.
        vm.updateCartItemQty(merged.id, -10)
        advanceUntilIdle()
        assertEquals(1, vm.state.value.cart.single().quantity)
        assertEquals(3.0, vm.state.value.cart.single().final_price, 0.001)

        vm.removeCartItem(merged.id)
        advanceUntilIdle()
        assertTrue(vm.state.value.cart.isEmpty())
    }

    @Test fun checkoutCreatesSaleClearsCartAndComputesTotals() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply {
            productFlow.value = listOf(napa)
            batchFlow.value = batchesForNapa()
        }
        val cart = CartStore()
        val vm = PosViewModel(repo, cart, HybridLogicalClock("DESKTOP_MAIN") { 1_000L })
        advanceUntilIdle()
        vm.nowMillis = { 1_700_000_000_000L }
        vm.cashierName = "ফার্মাসিস্ট সাব্বির"

        vm.addToCart(napa, "strip")
        advanceUntilIdle()
        vm.setDiscount("10")
        vm.setPaid("50")
        vm.setPaymentMethod("BKASH")
        vm.setCustomerName("রহিম")
        vm.setCustomerPhone("01712345678")
        assertEquals(36.0, vm.state.value.subtotal, 0.001)
        assertEquals(3.6, vm.state.value.discountAmount, 0.001)
        assertEquals(32.4, vm.state.value.netPayable, 0.001)
        assertEquals(17.6, vm.state.value.changeDue, 0.001)

        assertTrue(vm.checkout())
        advanceUntilIdle()
        val sale = repo.createdSales.single()
        assertTrue(sale.invoice_number.startsWith("ইনভয়েস-"))
        assertEquals(36.0, sale.subtotal, 0.001)
        assertEquals(3.6, sale.discount_amount, 0.001)
        assertEquals(0.0, sale.tax_amount, 0.001)
        assertEquals(32.4, sale.net_payable, 0.001)
        assertEquals(50.0, sale.paid_amount, 0.001)
        assertEquals(17.6, sale.change_returned, 0.001)
        assertEquals("BKASH", sale.payment_method)
        assertEquals("রহিম", sale.customer_name)
        assertEquals("01712345678", sale.customer_phone)
        assertEquals("ফার্মাসিস্ট সাব্বির", sale.cashier_name)
        assertFalse(sale.has_antibiotic)
        assertEquals("${1_000L.toString(36)}-0-DESKTOP_MAIN", sale.crdt_hlc)

        assertTrue(cart.items.value.isEmpty())
        assertEquals(sale.id, vm.state.value.completedSale?.id)
        assertEquals("", vm.state.value.paidAmountText)
        assertEquals("0", vm.state.value.discountPercentText)
        assertNull(vm.state.value.customerName.takeIf { it.isNotBlank() })
        // Empty cart cannot be checked out again.
        assertFalse(vm.checkout())
    }

    @Test fun antibioticSaleCarriesPrescriptionAndOptionalCustomer() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply {
            productFlow.value = listOf(cef)
            batchFlow.value = listOf(StockBatch("c1", cef.id, "CEF-1", "2027-05-20", "Rack B-01", 84, 43.50, "2026-01-01"))
        }
        val vm = PosViewModel(repo, CartStore(), HybridLogicalClock("DESKTOP_MAIN") { 1_000L })
        advanceUntilIdle()
        vm.nowMillis = { 1_700_000_000_000L }

        vm.addToCart(cef, "strip")
        advanceUntilIdle()
        assertTrue(vm.state.value.hasAntibiotic)
        assertEquals(listOf("Cef-3 200mg"), vm.state.value.antibioticItems.map { it.product.brand_name })

        // Prescription is optional: checkout works without it and records has_antibiotic.
        assertTrue(vm.checkout())
        advanceUntilIdle()
        assertEquals(1, repo.createdSales.size)
        assertTrue(repo.createdSales.first().has_antibiotic)
        assertNull(repo.createdSales.first().prescription)
        vm.closeReceipt()
        assertNull(vm.state.value.completedSale)

        // With prescription: customer fields are auto-filled only when blank.
        vm.addToCart(cef, "strip")
        advanceUntilIdle()
        vm.setPrescription(
            PrescriptionDetails(
                patient_name = "রোগী করিম", patient_phone = "01812345678", patient_age = 30,
                doctor_name = "ডা. রহিম", doctor_bmdc_reg = "A-99999"
            )
        )
        assertEquals("রোগী করিম", vm.state.value.customerName)
        assertEquals("01812345678", vm.state.value.customerPhone)
        assertTrue(vm.checkout())
        advanceUntilIdle()
        val second = repo.createdSales.last()
        assertTrue(second.has_antibiotic)
        assertEquals("রোগী করিম", second.prescription?.patient_name)
        assertEquals("ডা. রহিম", second.prescription?.doctor_name)
        assertNull(vm.state.value.prescription)
    }

    @Test fun creditSaleLeavesUnpaidBalanceForDueLedger() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply {
            productFlow.value = listOf(napa)
            batchFlow.value = batchesForNapa()
        }
        val vm = PosViewModel(repo, CartStore(), HybridLogicalClock("DESKTOP_MAIN") { 1_000L })
        advanceUntilIdle()
        vm.nowMillis = { 1_700_000_000_000L }
        vm.addToCart(napa, "strip")
        advanceUntilIdle()
        vm.setPaid("10")
        assertTrue(vm.checkout())
        advanceUntilIdle()
        val sale = repo.createdSales.single()
        assertEquals(10.0, sale.paid_amount, 0.001)
        assertTrue(sale.net_payable - sale.paid_amount > 0)
    }
    @Test fun barcodeScanAddsMatchingProductAndFallsBackToSearch() = runTest(dispatcher) {
        val repo = FakePharmaRepository().apply {
            productFlow.value = listOf(napa, cef)
            batchFlow.value = batchesForNapa()
        }
        val vm = PosViewModel(repo, CartStore(), HybridLogicalClock("DESKTOP_MAIN") { 1_000L })
        advanceUntilIdle()

        // Exact GTIN match adds one strip to the cart and clears the search box.
        vm.onBarcodeScanned("  " + napa.barcode_gtin + " ")
        advanceUntilIdle()
        assertEquals(1, vm.state.value.cart.size)
        assertEquals(napa.id, vm.state.value.cart.single().product.id)
        assertEquals("strip", vm.state.value.cart.single().selected_unit)
        assertEquals(1, vm.state.value.cart.single().quantity)
        assertEquals("", vm.state.value.searchQuery)

        // Unknown barcode becomes the search term (manual lookup), cart stays unchanged.
        vm.onBarcodeScanned("0000000000000")
        assertEquals("0000000000000", vm.state.value.searchQuery)
        assertEquals(1, vm.state.value.cart.size)

        // Blank input is ignored.
        vm.onBarcodeScanned("   ")
        assertEquals("0000000000000", vm.state.value.searchQuery)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun loginAcceptsPinLegacyPasswordsAndRejectsWrong() = runTest(dispatcher) {
        val repo = FakePharmaRepository()
        val user = com.itamadersomajinc.pharmapos.domain.model.AppUser(
            id = "u1", name = "সাব্বির", username = "admin", role = "SUPER_ADMIN", pin = "4321", created_at = "2026-01-01"
        )
        repo.userFlow.value = listOf(user)
        val vm = LoginViewModel(repo)
        advanceUntilIdle()
        assertEquals("u1", vm.state.value.selectedUser?.id)

        listOf("4", "3", "2", "1").forEach { vm.appendDigit(it) }
        assertEquals(user, vm.submit())

        vm.clear()
        vm.updateEntered("boribox2026")
        assertEquals(user, vm.submit())

        vm.updateEntered("pharmapos2026")
        assertEquals(user, vm.submit())

        vm.updateEntered("9999")
        assertNull(vm.submit())
        assertEquals(com.itamadersomajinc.pharmapos.domain.validation.Validators.LOGIN_ERROR, vm.state.value.error)

        vm.backspace()
        assertEquals("999", vm.state.value.entered)
        vm.toggleShowPassword()
        assertTrue(vm.state.value.showPassword)
    }

    @Test fun loginVerifiesArgon2idHashedPinAndUpgradesLegacyPlainPin() = runTest(dispatcher) {
        val hashedPin = com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.hash("2580")
        val hashedUser = com.itamadersomajinc.pharmapos.domain.model.AppUser(
            id = "u2", name = "রহিমা", username = "rahima", role = "CASHIER", pin = hashedPin, created_at = "2026-01-01"
        )
        val legacyUser = com.itamadersomajinc.pharmapos.domain.model.AppUser(
            id = "u3", name = "করিম", username = "karim", role = "CASHIER", pin = "1357", created_at = "2026-01-01"
        )
        val repo = FakePharmaRepository()
        repo.userFlow.value = listOf(hashedUser, legacyUser)
        val vm = LoginViewModel(repo)
        advanceUntilIdle()

        vm.selectUser(hashedUser)
        vm.updateEntered("2580")
        assertEquals(hashedUser, vm.submit())
        vm.updateEntered("1111")
        assertNull(vm.submit())
        // Legacy shared passwords still work for a hashed user.
        vm.updateEntered("boribox2026")
        assertEquals(hashedUser, vm.submit())

        // Legacy plain pin works once and is replaced by an Argon2id hash.
        vm.selectUser(legacyUser)
        listOf("1", "3", "5", "7").forEach { vm.appendDigit(it) }
        assertEquals(legacyUser, vm.submit())
        advanceUntilIdle()
        val stored = repo.userFlow.value.first { it.id == "u3" }
        assertTrue(stored.pin.startsWith(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.PREFIX))
        assertTrue(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.verify("1357", stored.pin))

        // After the upgrade the hashed pin still logs in.
        vm.selectUser(legacyUser.copy(pin = stored.pin))
        vm.clear()
        listOf("1", "3", "5", "7").forEach { vm.appendDigit(it) }
        assertEquals("u3", vm.submit()?.id)
    }

    @Test fun loginWithoutUsersShowsError() = runTest(dispatcher) {
        val vm = LoginViewModel(FakePharmaRepository())
        advanceUntilIdle()
        assertNull(vm.submit())
        assertNotNull(vm.state.value.error)
    }

    @Test fun onboardingWizardValidatesEachStep() {
        val vm = OnboardingViewModel()
        assertFalse(vm.nextFromStep1())
        assertEquals("অনুগ্রহ করে ফার্মেসির নাম লিখুন।", vm.state.value.error)
        assertEquals(1, vm.state.value.step)

        vm.update { it.copy(pharmacyName = "জনতা ফার্মেসি", drugLicenseNo = "DL-1", pharmacyPhone = "01711223344", ownerName = "মালিক") }
        assertTrue(vm.nextFromStep1())
        assertEquals(2, vm.state.value.step)

        vm.update { it.copy(adminName = "সাব্বির", adminUsername = "admin", adminPassword = "secret1", confirmPassword = "secret2", adminPin = "1234") }
        assertFalse(vm.nextFromStep2())
        assertEquals("পাসওয়ার্ড দুটি হুবহু মিলছে না!", vm.state.value.error)

        vm.update { it.copy(confirmPassword = "secret1") }
        assertTrue(vm.nextFromStep2())
        assertEquals(3, vm.state.value.step)

        val payload = vm.buildPayload()
        assertEquals("জনতা ফার্মেসি", payload.pharmacy.pharmacy_name)
        assertEquals("DL-1", payload.pharmacy.drug_license_no)
        assertEquals("admin", payload.admin.username)
        assertEquals("1234", payload.admin.pin)
        assertEquals("secret1", payload.admin.password)

        vm.back()
        assertEquals(2, vm.state.value.step)
    }
}
