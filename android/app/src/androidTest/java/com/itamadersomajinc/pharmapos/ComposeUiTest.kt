package com.itamadersomajinc.pharmapos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus
import com.itamadersomajinc.pharmapos.domain.model.BatchAllocation
import com.itamadersomajinc.pharmapos.domain.model.CartItem
import com.itamadersomajinc.pharmapos.domain.model.PrescriptionDetails
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.ui.dashboard.DashboardContent
import com.itamadersomajinc.pharmapos.ui.dashboard.DashboardUiState
import com.itamadersomajinc.pharmapos.ui.docs.DocsScreen
import com.itamadersomajinc.pharmapos.ui.inventory.AddProductDialog
import com.itamadersomajinc.pharmapos.ui.navigation.Routes
import com.itamadersomajinc.pharmapos.ui.pos.PosContent
import com.itamadersomajinc.pharmapos.ui.pos.PosUiState
import com.itamadersomajinc.pharmapos.ui.pos.ReceiptPaperPreview
import com.itamadersomajinc.pharmapos.ui.theme.PharmaPosTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ComposeUiTest {
    @get:Rule val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 31)
    private val napa = SeedData.initialProducts.first { it.id == "prod-003" }
    private val cef = SeedData.initialProducts.first { it.id == "prod-002" }

    private fun sampleSale() = SaleTransaction(
        id = "s1", invoice_number = "ইনভয়েস-202612345", timestamp = "2026-12-31T10:00:00Z",
        items = listOf(
            CartItem(
                id = "c1", product = cef, selected_unit = "strip", quantity = 1, total_pieces = 7,
                unit_price = 364.0, total_price = 364.0, final_price = 364.0,
                allocated_batches = listOf(BatchAllocation("CEF-2410", "2026-12-15", 7, "Rack B-01"))
            )
        ),
        subtotal = 364.0, discount_amount = 4.0, net_payable = 360.0, paid_amount = 400.0,
        change_returned = 40.0, payment_method = "CASH", customer_name = "রহিম", customer_phone = "01712345678",
        has_antibiotic = true,
        prescription = PrescriptionDetails(patient_name = "রহিম", patient_age = 35, doctor_name = "ডা. কামরুল"),
        cashier_name = "ফার্মাসিস্ট সাব্বির", crdt_hlc = "hlc-1"
    )

    @Test fun dashboardShowsKpisRecentSaleAndNavigatesToPos() {
        var navigated: String? = null
        val batch = StockBatch("b1", napa.id, "NAP-8812", "2026-12-20", "Rack A-01", 480, 2.45, "2026-01-01")
        val state = DashboardUiState(
            products = listOf(napa, cef),
            batches = listOf(batch),
            sales = listOf(sampleSale()),
            today = today
        )
        composeRule.setContent {
            PharmaPosTheme {
                DashboardContent(state = state, pharmacyName = "টেস্ট ফার্মেসি", onNavigate = { navigated = it })
            }
        }
        composeRule.onNodeWithText("স্বাগতম, টেস্ট ফার্মেসি").assertIsDisplayed()
        composeRule.onNodeWithText("আজকের মোট বিক্রয়").assertIsDisplayed()
        composeRule.onNodeWithText("ইনভয়েস-202612345").assertExists()
        composeRule.onNodeWithText("নতুন বিক্রয়").performClick()
        assertEquals(Routes.POS, navigated)
    }

    @Test fun posShowsProductsAndAddsSelectedUnitToCart() {
        var addedProductId: String? = null
        var addedUnit: String? = null
        var checkedOut = false
        val state = PosUiState(
            products = listOf(napa, cef),
            batches = listOf(
                StockBatch("b1", napa.id, "NAP-8812", "2027-03-31", "Rack A-01", 480, 2.45, "2026-01-01"),
                StockBatch("b2", cef.id, "CEF-2410", "2026-12-15", "Rack B-01", 28, 43.50, "2026-01-01")
            ),
            today = today
        )
        composeRule.setContent {
            PharmaPosTheme {
                PosContent(
                    state = state,
                    onSearch = {}, onCategory = {},
                    onAdd = { product, unit -> addedProductId = product.id; addedUnit = unit },
                    onUnitChange = { _, _ -> }, onQtyChange = { _, _ -> }, onRemove = {},
                    onClearCart = {}, onDiscount = {}, onPaid = {}, onPayment = {},
                    onCustomerName = {}, onCustomerPhone = {}, onClearCustomer = {},
                    onOpenPrescription = {}, onCheckout = { checkedOut = true }
                )
            }
        }
        composeRule.onNodeWithTag("pos_screen").assertExists()
        composeRule.onNodeWithText("কার্টে কোনো ওষুধ নেই। উপরের তালিকা থেকে ওষুধ যোগ করুন।").assertExists()
        composeRule.onNodeWithText("Napa Extra").performScrollTo().performClick()
        assertEquals(napa.id, addedProductId)
        assertEquals("strip", addedUnit)

        // "+বক্স" chip on the Cef-3 card adds a box.
        composeRule.onAllNodes(androidx.compose.ui.test.hasText("+বক্স"))[1].performScrollTo().performClick()
        assertEquals(cef.id, addedProductId)
        assertEquals("box", addedUnit)

        // Checkout is disabled while the cart is empty.
        composeRule.onNodeWithTag("pos_checkout").performScrollTo().performClick()
        assertEquals(false, checkedOut)
    }

    @Test fun posShowsCartItemFefoLineAndTotals() {
        val item = CartItem(
            id = "cart-1", product = napa, selected_unit = "strip", quantity = 2, total_pieces = 24,
            unit_price = 36.0, total_price = 72.0, final_price = 72.0,
            allocated_batches = listOf(
                BatchAllocation("NAP-8812", "2027-03-31", 10, "Rack A-01"),
                BatchAllocation("NAP-9001", "2027-08-30", 14, "Rack A-01")
            )
        )
        val state = PosUiState(
            products = listOf(napa),
            batches = listOf(StockBatch("b1", napa.id, "NAP-8812", "2027-03-31", "Rack A-01", 480, 2.45, "2026-01-01")),
            cart = listOf(item),
            discountPercentText = "10",
            paidAmountText = "100",
            today = today
        )
        composeRule.setContent {
            PharmaPosTheme {
                PosContent(
                    state = state,
                    onSearch = {}, onCategory = {}, onAdd = { _, _ -> },
                    onUnitChange = { _, _ -> }, onQtyChange = { _, _ -> }, onRemove = {},
                    onClearCart = {}, onDiscount = {}, onPaid = {}, onPayment = {},
                    onCustomerName = {}, onCustomerPhone = {}, onClearCustomer = {},
                    onOpenPrescription = {}, onCheckout = {}
                )
            }
        }
        composeRule.onNodeWithText("বিক্রয় (১)").assertExists()
        composeRule.onNodeWithText("FEFO ব্যাচ: NAP-8812 (১০ পিস), NAP-9001 (১৪ পিস)").assertExists()
        composeRule.onNodeWithText("= ২৪ পিস").assertExists()
        // subtotal 72, 10% discount -> 64.80 payable, paid 100 -> change 35.20
        composeRule.onNodeWithText("৳ ৬৪.৮০").assertExists()
        composeRule.onNodeWithText("৳ ৩৫.২০").assertExists()
    }

    @Test fun posShowsBarcodeScannerButtonWhenHandlerProvided() {
        var opened = false
        val state = PosUiState(products = listOf(napa), today = today)
        composeRule.setContent {
            PharmaPosTheme {
                PosContent(
                    state = state,
                    onSearch = {}, onCategory = {}, onAdd = { _, _ -> },
                    onUnitChange = { _, _ -> }, onQtyChange = { _, _ -> }, onRemove = {},
                    onClearCart = {}, onDiscount = {}, onPaid = {}, onPayment = {},
                    onCustomerName = {}, onCustomerPhone = {}, onClearCustomer = {},
                    onOpenPrescription = {}, onCheckout = {}, onOpenScanner = { opened = true }
                )
            }
        }
        composeRule.onNodeWithTag("pos_scan_barcode").performScrollTo().performClick()
        assertTrue(opened)
    }

    @Test fun receiptPaperPreviewShowsBrandingItemsAndPrescription() {
        composeRule.setContent {
            PharmaPosTheme {
                ReceiptPaperPreview(sale = sampleSale(), profile = SeedData.demoPharmacyProfile)
            }
        }
        composeRule.onNodeWithText("জনতা মডেল ফার্মেসি").assertExists()
        composeRule.onNodeWithText("ইনভয়েস: ইনভয়েস-202612345").assertExists()
        composeRule.onNodeWithText("Cef-3 200mg").assertExists()
        composeRule.onNodeWithText("৳ ৩৬০.০০").assertExists()
        composeRule.onNodeWithText("ফেরত:").assertExists()
        composeRule.onNodeWithText("PharmaPOS · IT Amadersomaj Inc").assertExists()
    }

    @Test fun docsScreenDescribesNativeArchitecture() {
        composeRule.setContent { PharmaPosTheme { DocsScreen() } }
        composeRule.onNodeWithText("PharmaPOS · নেটিভ অ্যান্ড্রয়েড আর্কিটেকচার").assertIsDisplayed()
        composeRule.onNodeWithText("Kotlin + Compose").assertExists()
        composeRule.onNodeWithText("সংস্করণ ২.১.০").assertExists()
        assertNull(null)
    }

    @Test fun addProductFormOpensCompanyPickerAndSelectsCompany() {
        composeRule.setContent {
            PharmaPosTheme {
                AddProductDialog(onDismiss = {}, onSave = { _, _ -> })
            }
        }
        composeRule.onNodeWithText("নতুন ওষুধ যোগ করুন").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_manufacturer").performScrollTo().performClick()
        // The bottom sheet shows the custom entry row and the searchable list.
        composeRule.onNodeWithText("তালিকায় নেই? নিজে লিখুন").assertExists()
        // Default value is Square, so pick a different company to have a single matching node.
        composeRule.onNodeWithText("Incepta Pharmaceuticals Ltd.").performClick()
        composeRule.onNodeWithText("Incepta Pharmaceuticals Ltd.").assertExists()
    }

    @Test fun expiryStatusBadgeThresholds() {
        // Sanity check that the badge key used by the UI maps to healthy for far dates.
        val analysis = com.itamadersomajinc.pharmapos.domain.engine.FefoEngine.analyzeExpiry("2028-01-01", today)
        assertEquals(ExpiryStatus.HEALTHY, analysis.status)
        assertEquals("healthy", analysis.badgeKey)
    }
}
