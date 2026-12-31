package com.itamadersomajinc.pharmapos

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itamadersomajinc.pharmapos.data.local.PharmaPosDatabase
import com.itamadersomajinc.pharmapos.data.repository.PharmaRepositoryImpl
import com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.BatchAllocation
import com.itamadersomajinc.pharmapos.domain.model.CartItem
import com.itamadersomajinc.pharmapos.domain.model.OnboardingSetupPayload
import com.itamadersomajinc.pharmapos.domain.model.AdminSetup
import com.itamadersomajinc.pharmapos.domain.model.PharmacySetup
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: PharmaPosDatabase
    private lateinit var repository: PharmaRepositoryImpl

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PharmaPosDatabase::class.java
        ).allowMainThreadQueries().build()
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }
        repository = PharmaRepositoryImpl(db, db.dao(), json)
    }

    @After fun tearDown() {
        db.close()
    }

    @Test fun seedsCatalogueProfileAndDefaults() = runBlocking {
        repository.ensureSeeded()
        val products = repository.products().first()
        assertEquals(10, products.size)
        // Product list order depends on device locale collation, so assert on the set of ids.
        assertEquals(10, products.map { it.id }.toSet().size)
        assertTrue(products.any { it.id == "prod-001" })
        assertEquals(12, repository.batches().first().size)
        assertEquals("", repository.profileOnce().pharmacy_name)
        assertEquals("GREENWEB", repository.smsConfig().first().provider)
        assertFalse(repository.isSetupCompleted())

        // Demo mode fills the sample pharmacy profile and admin account.
        val (demoUser, demoProfile) = repository.ensureDemoMode()
        assertEquals("জনতা মডেল ফার্মেসি", demoProfile.pharmacy_name)
        assertEquals("SUPER_ADMIN", demoUser.role)
        assertTrue(demoUser.pin.startsWith(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.PREFIX))
        assertTrue(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.verify("1234", demoUser.pin))
        assertEquals("জনতা মডেল ফার্মেসি", repository.profile().first().pharmacy_name)
        assertTrue(repository.isSetupCompleted())
    }

    @Test fun onboardingBootstrapCreatesAdminAndCompletesSetup() = runBlocking {
        repository.ensureSeeded()
        val admin = repository.bootstrapFirstTimeSetup(
            OnboardingSetupPayload(
                pharmacy = PharmacySetup(
                    pharmacy_name = "নিউ লাইফ ফার্মেসি", owner_name = "মালিক",
                    drug_license_no = "DL-123", address = "ঢাকা", phone = "01711223344",
                    printer_paper_width = "58mm"
                ),
                admin = AdminSetup("সাব্বির", "Admin", "secret1", "4321", "01711223344")
            )
        )
        assertEquals("SUPER_ADMIN", admin.role)
        assertEquals("admin", admin.username)
        // PIN is stored as an Argon2id hash, never as plain text.
        assertNotEquals("4321", admin.pin)
        assertTrue(admin.pin.startsWith(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.PREFIX))
        assertTrue(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.verify("4321", admin.pin))
        assertFalse(com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.verify("0000", admin.pin))
        assertTrue(repository.isSetupCompleted())
        val profile = repository.profile().first()
        assertEquals("নিউ লাইফ ফার্মেসি", profile.pharmacy_name)
        assertEquals("58mm", profile.printer_paper_width)
        assertEquals(1, repository.users().first().size)
    }

    @Test fun createSaleDeductsBatchCreatesDueAndCrdtLog() = runBlocking {
        repository.ensureSeeded()
        // Napa Extra batch NAP-8812 has 480 pieces.
        val product = repository.products().first().first { it.id == "prod-003" }
        val sale = SaleTransaction(
            id = "sale-test-1",
            invoice_number = "ইনভয়েস-202699999",
            timestamp = "2026-12-31T10:15:00Z",
            items = listOf(
                CartItem(
                    id = "cart-test-1", product = product, selected_unit = "strip", quantity = 2,
                    total_pieces = 24, unit_price = 36.0, total_price = 72.0, final_price = 72.0,
                    allocated_batches = listOf(BatchAllocation("NAP-8812", "2027-03-31", 24, "Rack A-01"))
                )
            ),
            subtotal = 72.0, discount_amount = 2.0, net_payable = 70.0, paid_amount = 50.0,
            change_returned = 0.0, payment_method = "CASH",
            customer_name = "রহিম", customer_phone = "01712345678",
            cashier_name = "ফার্মাসিস্ট সাব্বির",
            crdt_hlc = HybridLogicalClock("DESKTOP_MAIN") { 1_000L }.now()
        )
        repository.createSale(sale)

        val sales = repository.sales().first()
        assertEquals(1, sales.size)
        assertEquals("ইনভয়েস-202699999", sales.first().invoice_number)

        val batch = repository.batches().first().first { it.batch_number == "NAP-8812" }
        assertEquals(456, batch.available_pieces)

        val dues = repository.customerDues().first()
        assertEquals(1, dues.size)
        assertEquals("রহিম", dues.first().customer_name)
        assertEquals(20.0, dues.first().due_amount, 0.001)
        assertEquals("PARTIAL", dues.first().status)

        val crdt = repository.crdtLog().first()
        assertEquals(1, crdt.size)
        assertEquals("sales", crdt.first().table_name)
        assertEquals("sale-test-1", crdt.first().record_id)

        // Recalled batches are excluded from allocation and stock rows.
        repository.toggleBatchRecall(batch.id)
        val afterRecall = repository.batches().first().first { it.id == batch.id }
        assertTrue(afterRecall.is_recalled)
    }

    @Test fun fullyPaidSaleDoesNotCreateCustomerDue() = runBlocking {
        repository.ensureSeeded()
        val product = repository.products().first().first { it.id == "prod-001" }
        val sale = SaleTransaction(
            id = "sale-test-2", invoice_number = "INV-2", timestamp = "2026-12-31T11:00:00Z",
            items = listOf(
                CartItem(
                    id = "cart-test-2", product = product, selected_unit = "strip", quantity = 1,
                    total_pieces = 10, unit_price = 60.0, total_price = 60.0, final_price = 60.0,
                    allocated_batches = listOf(BatchAllocation("SEC-2401", "2026-11-08", 10, "Rack A-02"))
                )
            ),
            subtotal = 60.0, discount_amount = 0.0, net_payable = 60.0, paid_amount = 60.0,
            change_returned = 0.0, payment_method = "BKASH", cashier_name = "ক্যাশিয়ার",
            crdt_hlc = "hlc-2"
        )
        repository.createSale(sale)
        assertTrue(repository.customerDues().first().isEmpty())
        val batch = repository.batches().first().first { it.batch_number == "SEC-2401" }
        assertEquals(35, batch.available_pieces)
    }

    @Test fun expensesUsersAndClosingsPersist() = runBlocking {
        repository.ensureSeeded()
        repository.addExpense(
            com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense(
                id = "e1", date = "2026-12-31", category = "RENT", title = "ভাড়া", amount = 5000.0,
                payment_method = "CASH", is_paid_from_drawer = true, recorded_by = "admin"
            )
        )
        assertEquals(1, repository.expenses().first().size)
        repository.saveUser(AppUser("u9", "তানভীর", "tanvir", "CASHIER", "01700000000", "1234", "ACTIVE", "2026-12-31"))
        assertEquals("tanvir", repository.getUserById("u9")?.username)
        repository.saveCashierClosing(
            com.itamadersomajinc.pharmapos.domain.model.CashierClosing(
                id = "c1", date = "2026-12-31", shift_name = "Full Day", cashier_name = "ক্যাশিয়ার",
                opening_cash = 2000.0, cash_sales = 100.0, digital_sales = 0.0, card_sales = 0.0,
                total_sales = 100.0, total_discounts = 0.0, drawer_expenses = 0.0, expected_cash = 2100.0,
                actual_cash = 2100.0, variance = 0.0, status = "CLOSED"
            )
        )
        assertEquals("Full Day", repository.cashierClosings().first().single().shift_name)
        assertNotNull(repository.exportSnapshotJson())
        assertFalse(repository.exportSnapshotJson().isBlank())
        assertTrue(repository.exportSnapshotJson().contains("\"products\""))
    }
}
