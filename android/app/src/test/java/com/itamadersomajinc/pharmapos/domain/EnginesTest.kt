package com.itamadersomajinc.pharmapos.domain

import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.domain.engine.Analytics
import com.itamadersomajinc.pharmapos.domain.engine.DateFilter
import com.itamadersomajinc.pharmapos.domain.engine.EscPos
import com.itamadersomajinc.pharmapos.domain.engine.ReceiptFormatter
import com.itamadersomajinc.pharmapos.domain.engine.SmsGateway
import com.itamadersomajinc.pharmapos.domain.engine.SmsTransport
import com.itamadersomajinc.pharmapos.domain.model.CartItem
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.PrescriptionDetails
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.SmsGatewayConfig
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.model.SupplierBill
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SmsGatewayTest {
    private val config = SmsGatewayConfig(provider = "GREENWEB", api_token = "token12345", sender_id = "PharmaPOS", balance = 10.0, is_enabled = true)

    @Test fun normalizesAndValidatesBdNumbers() {
        assertEquals("01712345678", SmsGateway.formatBdPhoneNumber("+8801712345678"))
        assertEquals("8801712345678", SmsGateway.formatBdPhoneNumber("01712345678", true))
        assertEquals("01712345678", SmsGateway.formatBdPhoneNumber("1712345678"))
        assertTrue(SmsGateway.isValidBdPhoneNumber("01712345678"))
        assertTrue(SmsGateway.isValidBdPhoneNumber("+8801812345678"))
        assertFalse(SmsGateway.isValidBdPhoneNumber("01212345678"))
        assertFalse(SmsGateway.isValidBdPhoneNumber("0171234"))
    }

    @Test fun compilesTemplates() {
        val compiled = SmsGateway.compileSmsTemplate(
            config.due_reminder_template,
            customerName = "রহিম", dueAmount = "৫০০", pharmacyName = "জনতা ফার্মেসি"
        )
        assertTrue(compiled.contains("রহিম"))
        assertTrue(compiled.contains("৫০০"))
        assertTrue(compiled.contains("জনতা ফার্মেসি"))
        assertFalse(compiled.contains("{গ্রাহকের_নাম}"))
    }

    @Test fun buildsProviderSpecificPayload() {
        val greenweb = SmsGateway.buildPayload(config, "8801712345678", "হ্যালো", "sms-1")
        assertTrue(greenweb.contains("\"token\":\"token12345\""))
        assertTrue(greenweb.contains("\"to\":\"8801712345678\""))
        val ssl = SmsGateway.buildPayload(config.copy(provider = "SSL_WIRELESS"), "8801712345678", "হ্যালো", "sms-1")
        assertTrue(ssl.contains("\"csms_id\":\"sms-1\""))
        assertTrue(ssl.contains("\"msisdn\":\"8801712345678\""))
        val got = SmsGateway.buildPayload(config.copy(provider = "GOTISMS"), "8801712345678", "হ্যালো", "sms-1")
        assertTrue(got.contains("\"api_key\":\"token12345\""))
    }

    @Test fun invalidNumberFailsWithoutCallingTransport() = runTest {
        var called = false
        val transport = SmsTransport { _, _ -> called = true; 200 }
        val outcome = SmsGateway.sendSmsViaGateway(config, "12345", "টেস্ট", transport = transport)
        assertFalse(outcome.result.success)
        assertFalse(called)
        assertEquals("FAILED", outcome.logEntry.status)
        assertEquals("INVALID_NUMBER", outcome.logEntry.response_code)
    }

    @Test fun successfulHttpSendIsLoggedAsSent() = runTest {
        var capturedUrl = ""
        val transport = SmsTransport { url, _ -> capturedUrl = url; 200 }
        val outcome = SmsGateway.sendSmsViaGateway(config, "01712345678", "টেস্ট মেসেজ", "রহিম", transport)
        assertTrue(outcome.result.success)
        assertEquals(200, outcome.result.statusCode)
        assertEquals("SENT", outcome.logEntry.status)
        assertEquals("200_OK", outcome.logEntry.response_code)
        assertEquals("01712345678", outcome.logEntry.recipient_phone)
        assertEquals("https://api.greenweb.com.bd/api.php?json", capturedUrl)
    }

    @Test fun networkFailureFallsBackToQueuedOfflineBehaviour() = runTest {
        val transport = SmsTransport { _, _ -> throw java.io.IOException("offline") }
        val outcome = SmsGateway.sendSmsViaGateway(config, "01712345678", "অফলাইন", transport = transport)
        assertTrue(outcome.result.success)
        assertEquals("GATEWAY_QUEUED_OK", outcome.logEntry.response_code)
        assertEquals("SENT", outcome.logEntry.status)
        assertNotNull(outcome.result.messageId)
        val unconfigured = config.copy(api_token = "", provider = "")
        val fallback = SmsGateway.sendSmsViaGateway(unconfigured, "01712345678", "অফলাইন", transport = transport)
        assertEquals("MOCK_SENT", fallback.logEntry.response_code)
    }
}

class EscPosTest {
    @Test fun encodesRasterHeaderImageAndCutCommand() {
        val raster = EscPos.encodeRaster(8, 2) { x, y -> x == 0 && y == 0 }
        assertEquals(1, raster.widthBytes)
        assertEquals(8, raster.widthDots)
        assertEquals(2, raster.heightDots)
        val bytes = raster.bytes
        // ESC @ | GS v 0 0 xL xH yL yH
        assertEquals(0x1B, bytes[0].toInt() and 0xFF)
        assertEquals(0x40, bytes[1].toInt() and 0xFF)
        assertEquals(0x1D, bytes[2].toInt() and 0xFF)
        assertEquals(0x76, bytes[3].toInt() and 0xFF)
        assertEquals(0x30, bytes[4].toInt() and 0xFF)
        assertEquals(1, bytes[6].toInt() and 0xFF)   // xL
        assertEquals(0, bytes[7].toInt() and 0xFF)   // xH
        assertEquals(2, bytes[8].toInt() and 0xFF)   // yL
        assertEquals(0, bytes[9].toInt() and 0xFF)   // yH
        assertEquals(0x80.toByte(), bytes[10])        // first pixel black (MSB)
        assertEquals(0x00.toByte(), bytes[11])        // second row empty
        assertEquals(0x1B, bytes[12].toInt() and 0xFF) // feed
        assertEquals(0x1D, bytes[15].toInt() and 0xFF) // cut
        assertEquals(0x56, bytes[16].toInt() and 0xFF)
        assertTrue(raster.hexSample.startsWith("1B 40 1D 76 30 00 01 00 02 00 80"))
    }

    @Test fun wideRasterSplitsWidthIntoTwoHeaderBytes() {
        val raster = EscPos.encodeRaster(576, 1) { _, _ -> false }
        assertEquals(72, raster.widthBytes)
        assertEquals(72, raster.bytes[6].toInt() and 0xFF)
        assertEquals(0, raster.bytes[7].toInt() and 0xFF)
        assertEquals(72 + 10 + 7, raster.bytes.size)
    }
}

class AnalyticsTest {
    private val today = LocalDate.of(2026, 12, 31)
    private val product = SeedData.initialProducts.first { it.id == "prod-003" } // cost 2.45
    private val product2 = SeedData.initialProducts.first { it.id == "prod-001" } // cost 4.95

    private fun item(p: com.itamadersomajinc.pharmapos.domain.model.Product, qty: Int, unit: String, price: Double) = CartItem(
        id = "c-${p.id}", product = p, selected_unit = unit, quantity = qty,
        total_pieces = com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator.convertToPieces(qty, unit, p),
        unit_price = price, total_price = qty * price, final_price = qty * price
    )

    private fun sale(
        id: String, date: String, method: String, item: CartItem, discount: Double = 0.0, paid: Double? = null
    ): SaleTransaction {
        val sub = item.final_price
        val net = sub - discount
        val paidAmount = paid ?: net
        return SaleTransaction(
            id = id, invoice_number = "INV-$id", timestamp = "${date}T10:00:00Z", items = listOf(item),
            subtotal = sub, discount_amount = discount, net_payable = net, paid_amount = paidAmount,
            change_returned = maxOf(0.0, paidAmount - net), payment_method = method,
            cashier_name = "ক্যাশিয়ার", crdt_hlc = "hlc-$id"
        )
    }

    @Test fun filtersSalesByDateRanges() {
        val sales = listOf(
            sale("1", "2026-12-31", "CASH", item(product, 1, "strip", 36.0)),
            sale("2", "2026-12-30", "CASH", item(product, 1, "strip", 36.0)),
            sale("3", "2026-12-26", "CASH", item(product, 1, "strip", 36.0)),
            sale("4", "2026-12-10", "CASH", item(product, 1, "strip", 36.0)),
            sale("5", "2026-06-01", "CASH", item(product, 1, "strip", 36.0))
        )
        assertEquals(listOf("1"), Analytics.filterSalesByDate(sales, DateFilter.TODAY, today).map { it.id })
        assertEquals(listOf("2"), Analytics.filterSalesByDate(sales, DateFilter.YESTERDAY, today).map { it.id })
        assertEquals(listOf("1", "2", "3"), Analytics.filterSalesByDate(sales, DateFilter.WEEK, today).map { it.id })
        assertEquals(listOf("1", "2", "3", "4"), Analytics.filterSalesByDate(sales, DateFilter.MONTH, today).map { it.id })
        assertEquals(5, Analytics.filterSalesByDate(sales, DateFilter.ALL, today).size)
    }

    @Test fun todaySalesStatsSplitsPaymentMethods() {
        val sales = listOf(
            sale("1", "2026-12-31", "CASH", item(product, 1, "strip", 36.0), discount = 6.0),
            sale("2", "2026-12-31", "BKASH", item(product, 1, "strip", 36.0)),
            sale("3", "2026-12-31", "NAGAD", item(product, 1, "strip", 36.0)),
            sale("4", "2026-12-31", "CARD", item(product, 1, "strip", 36.0)),
            sale("5", "2026-12-30", "CASH", item(product, 1, "strip", 36.0))
        )
        val expenses = listOf(
            PharmacyExpense("e1", "2026-12-31", "RENT", "ভাড়া", 100.0, "CASH", true, recorded_by = "admin"),
            PharmacyExpense("e2", "2026-12-31", "OTHER", "বাকি", 50.0, "BKASH", false, recorded_by = "admin")
        )
        val stats = Analytics.todaySalesStats(sales, expenses, today)
        assertEquals(30.0, stats.cashSales, 0.001)
        assertEquals(72.0, stats.digitalSales, 0.001)
        assertEquals(36.0, stats.cardSales, 0.001)
        assertEquals(138.0, stats.totalSales, 0.001)
        assertEquals(6.0, stats.totalDiscounts, 0.001)
        assertEquals(100.0, stats.drawerExpenses, 0.001)
        assertEquals(4, stats.invoicesCount)
    }

    @Test fun profitLossAndProductAnalytics() {
        val sales = listOf(
            sale("1", "2026-12-31", "CASH", item(product, 1, "strip", 36.0), discount = 6.0), // 12 pcs, cogs 29.4, net 30
            sale("2", "2026-12-31", "CASH", item(product2, 1, "box", 600.0)) // 100 pcs, cogs 495, net 600
        )
        val expenses = listOf(PharmacyExpense("e1", "2026-12-31", "RENT", "ভাড়া", 20.0, "CASH", true, recorded_by = "admin"))
        val pnl = Analytics.profitLoss(sales, expenses, SeedData.initialProducts)
        assertEquals(636.0, pnl.grossRevenue, 0.001)
        assertEquals(6.0, pnl.totalDiscount, 0.001)
        assertEquals(630.0, pnl.netSales, 0.001)
        assertEquals(524.4, pnl.totalCOGS, 0.001)
        assertEquals(105.6, pnl.grossProfit, 0.001)
        assertEquals(20.0, pnl.totalOperatingExpense, 0.001)
        assertEquals(85.6, pnl.netProfit, 0.001)
        assertEquals(85.6 / 630.0 * 100, pnl.profitMarginPercent, 0.001)

        val analytics = Analytics.productAnalytics(sales, SeedData.initialProducts)
        assertEquals(2, analytics.size)
        assertEquals("prod-001", analytics.first().product.id)
        assertEquals(100, analytics.first().quantityPieces)
        assertEquals(12, analytics.first { it.product.id == "prod-003" }.quantityPieces) // 1 strip of Napa Extra = 12 pcs
    }

    @Test fun buildsClosingFromLiveReconciliation() {
        val stats = Analytics.todaySalesStats(
            listOf(sale("1", "2026-12-31", "CASH", item(product, 1, "strip", 36.0))),
            listOf(PharmacyExpense("e1", "2026-12-31", "RENT", "ভাড়া", 10.0, "CASH", true, recorded_by = "admin")),
            today
        )
        val closing = Analytics.buildClosing("c1", "2026-12-31", "সারাদিনের হিসাব (Full Day)", "ক্যাশিয়ার", 2000.0, stats, 2026.0, "2026-12-31T20:00:00Z", null)
        assertEquals(2026.0, closing.expected_cash, 0.001)
        assertEquals(0.0, closing.variance, 0.001)
        assertEquals("CLOSED", closing.status)
        val short = Analytics.buildClosing("c2", "2026-12-31", "Night", "ক্যাশিয়ার", 2000.0, stats, 2000.0, "2026-12-31T20:00:00Z", "ঘাটতি")
        assertEquals(-26.0, short.variance, 0.001)
    }

    @Test fun appliesSupplierAndCustomerPayments() {
        val bill = SupplierBill("b1", "রহিম ট্রেডার্স", "Square", "INV-1", "2026-12-01", 1000.0, 300.0, 700.0, "PARTIAL")
        val partial = Analytics.applySupplierPayment(bill, 200.0, "2026-12-31")
        assertEquals(500.0, partial.paid_amount, 0.001)
        assertEquals(500.0, partial.due_amount, 0.001)
        assertEquals("PARTIAL", partial.status)
        assertEquals("2026-12-31", partial.last_payment_date)
        val paid = Analytics.applySupplierPayment(bill, 900.0, "2026-12-31")
        assertEquals(0.0, paid.due_amount, 0.001)
        assertEquals("PAID", paid.status)

        val due = CustomerDue("d1", "করিম", "01712345678", "INV-2", "2026-12-20", 500.0, 100.0, 400.0, "PARTIAL", notes = "পুরোনো")
        val updated = Analytics.applyCustomerDuePayment(due, 100.0, "ক্যাশ", "2026-12-31")
        assertEquals(300.0, updated.due_amount, 0.001)
        assertEquals("PARTIAL", updated.status)
        assertEquals("পুরোনো | ক্যাশ", updated.notes)
        val cleared = Analytics.applyCustomerDuePayment(due, 400.0, "", "2026-12-31")
        assertEquals(0.0, cleared.due_amount, 0.001)
        assertEquals("CLEARED", cleared.status)
    }

    @Test fun buildsAndSortsInventoryRows() {
        val today = LocalDate.of(2026, 12, 31)
        val batches = SeedData.initialBatches
        val rows = Analytics.buildProductStockRows(SeedData.initialProducts, batches, today)
        assertEquals(SeedData.initialProducts.size, rows.size)
        val seclo = rows.first { it.product.id == "prod-001" }
        assertEquals(395, seclo.totalPieces)
        assertEquals("৩ বক্স, ৯ পাতা, ৫ পিস", seclo.breakdown.formattedBengali)
        assertEquals("batch-sec-01", seclo.earliestBatch?.id)
        assertEquals(com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus.EXPIRED, seclo.expiryAnalysis?.status)

        val sorted = Analytics.sortProductRows(rows)
        // Expired and near-expiry items should be pinned before healthy ones.
        val firstIds = sorted.take(4).map { it.product.id }
        assertTrue("prod-001" in firstIds)
        assertTrue("prod-002" in firstIds)
        val stats = Analytics.inventoryStats(SeedData.initialProducts, batches, today)
        assertEquals(10, stats.totalProducts)
        assertEquals(12, stats.totalBatches)
        assertEquals(3, stats.antibioticCount)

        val batchRows = Analytics.sortBatchRows(Analytics.buildBatchRows(batches, SeedData.initialProducts, today))
        assertEquals("batch-sec-01", batchRows.first().batch.id)

        val recalled = batches.map { if (it.id == "batch-nap-01") it.copy(is_recalled = true) else it }
        val afterRecall = Analytics.buildProductStockRows(SeedData.initialProducts, recalled, today).first { it.product.id == "prod-003" }
        assertEquals(0, afterRecall.totalPieces)
        assertTrue(afterRecall.isOutOfStock)
        assertTrue(afterRecall.isLowStock)
    }

    @Test fun emptyInventoryHasNoCrash() {
        val stats = Analytics.inventoryStats(emptyList(), emptyList(), today)
        assertEquals(0, stats.totalProducts)
        assertTrue(Analytics.buildProductStockRows(emptyList(), emptyList(), today).isEmpty())
        val pnl = Analytics.profitLoss(emptyList(), emptyList(), emptyList())
        assertEquals(0.0, pnl.netProfit, 0.001)
        assertEquals(0.0, pnl.profitMarginPercent, 0.001)
    }
}

class ReceiptFormatterTest {
    private val profile = SeedData.demoPharmacyProfile
    private val product = SeedData.initialProducts.first { it.id == "prod-002" }
    private val item = CartItem(
        id = "c1", product = product, selected_unit = "strip", quantity = 2, total_pieces = 14,
        unit_price = 364.0, total_price = 728.0, final_price = 728.0,
        allocated_batches = listOf(com.itamadersomajinc.pharmapos.domain.model.BatchAllocation("CEF-2410", "2026-12-15", 14, "Rack B-01"))
    )
    private val sale = SaleTransaction(
        id = "s1", invoice_number = "ইনভয়েস-202612345", timestamp = "2026-12-31T11:30:00Z",
        items = listOf(item), subtotal = 728.0, discount_amount = 28.0, net_payable = 700.0,
        paid_amount = 500.0, change_returned = 0.0, payment_method = "CASH",
        customer_name = "রহিম উদ্দিন", customer_phone = "01712345678", has_antibiotic = true,
        prescription = PrescriptionDetails(
            patient_name = "রহিম উদ্দিন", patient_phone = "01712345678", patient_age = 35,
            doctor_name = "ডা. কামরুল হাসান", doctor_bmdc_reg = "A-12345", hospital_clinic = "ঢাকা মেডিকেল",
            prescription_date = "2026-12-31", indication = "জ্বর ও গলা ব্যথা"
        ),
        cashier_name = "ফার্মাসিস্ট সাব্বির", crdt_hlc = "hlc-1"
    )

    @Test fun dgdaCsvContainsBomHeaderAndPrescriptionRow() {
        val csv = ReceiptFormatter.dgdaCsv(listOf(sale, sale.copy(id = "s2", has_antibiotic = false, prescription = null)))
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("রোগীর নাম"))
        assertTrue(csv.contains("ইনভয়েস-202612345"))
        assertTrue(csv.contains("রহিম উদ্দিন"))
        assertTrue(csv.contains("A-12345"))
        assertTrue(csv.contains("Cef-3 200mg"))
        assertTrue(csv.contains("CEF-2410"))
        assertEquals(2, csv.trim().lines().size) // header + one prescription row
    }

    @Test fun salesCsvAndTextReports() {
        val csv = ReceiptFormatter.salesCsv(listOf(sale))
        assertTrue(csv.contains("ইনভয়েস নম্বর"))
        assertTrue(csv.contains("700.00"))
        assertTrue(csv.contains("YES"))
        val plain = ReceiptFormatter.receiptPlainText(sale, profile)
        assertTrue(plain.contains("জনতা মডেল ফার্মেসি"))
        assertTrue(plain.contains("ইনভয়েস-202612345"))
        assertTrue(plain.contains("Cef-3 200mg"))
        assertTrue(plain.contains("IT Amadersomaj Inc"))
        assertTrue(plain.contains("CEF-2410"))
    }

    @Test fun zReportContainsReconciliation() {
        val stats = Analytics.todaySalesStats(listOf(sale), emptyList(), LocalDate.of(2026, 12, 31))
        // Cash sale of 700 -> expected drawer = 2000 + 700; counted cash 2700 balances exactly.
        val closing = Analytics.buildClosing("c1", "2026-12-31", "সারাদিনের হিসাব (Full Day)", "ক্যাশিয়ার", 2000.0, stats, 2700.0, "2026-12-31T20:00:00Z", null)
        assertEquals(0.0, closing.variance, 0.001)
        val text = ReceiptFormatter.zReportText(closing, profile)
        assertTrue(text.contains("Z-রিপোর্ট"))
        assertTrue(text.contains("জনতা মডেল ফার্মেসি"))
        assertTrue(text.contains("DL-DHK-2026-8819"))
        assertTrue(text.contains("প্রারম্ভিক ক্যাশ ড্রয়ার"))
        assertTrue(text.contains("ব্যালেন্স সঠিক"))
        assertTrue(text.contains("ক্যাশিয়ার স্বাক্ষর"))
    }
}
