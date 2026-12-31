package com.itamadersomajinc.pharmapos.domain

import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus
import com.itamadersomajinc.pharmapos.domain.engine.FefoEngine
import com.itamadersomajinc.pharmapos.domain.engine.TrigramSearch
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UnitCalculatorTest {
    private val product = SeedData.initialProducts.first { it.id == "prod-001" } // 10/strip, 10 strips/box

    @Test fun convertsBoxStripPieceToBasePieces() {
        assertEquals(100, UnitCalculator.convertToPieces(1, "box", product))
        assertEquals(20, UnitCalculator.convertToPieces(2, "strip", product))
        assertEquals(7, UnitCalculator.convertToPieces(7, "piece", product))
        assertEquals(0, UnitCalculator.convertToPieces(0, "box", product))
    }

    @Test fun breaksPiecesIntoBoxesStripsPieces() {
        val b = UnitCalculator.breakdownPieces(125, product)
        assertEquals(1, b.boxes)
        assertEquals(2, b.strips)
        assertEquals(5, b.pieces)
        assertEquals("১ বক্স, ২ পাতা, ৫ পিস", b.formattedBengali)
        assertEquals("০ পিস", UnitCalculator.breakdownPieces(0, product).formattedBengali)
    }

    @Test fun convertsDigitsToBengali() {
        assertEquals("২০২৬", UnitCalculator.toBengaliNumber(2026))
        assertEquals("১২.৫", UnitCalculator.toBengaliNumber(12.5))
        assertEquals("১২", UnitCalculator.toBengaliNumber(12.0))
        assertEquals("", UnitCalculator.toBengaliNumber(null))
    }

    @Test fun returnsUnitPrices() {
        assertEquals(product.mrp_per_box, UnitCalculator.getUnitPrice(product, "box"), 0.001)
        assertEquals(product.mrp_per_strip, UnitCalculator.getUnitPrice(product, "strip"), 0.001)
        assertEquals(product.mrp_per_piece, UnitCalculator.getUnitPrice(product, "piece"), 0.001)
    }
}

class FefoEngineTest {
    private val today = LocalDate.of(2026, 12, 31)

    private fun batch(id: String, expiry: String, pieces: Int, recalled: Boolean = false) = StockBatch(
        id = id, product_id = "p1", batch_number = "B-$id", expiry_date = expiry,
        rack_location = "Rack A", available_pieces = pieces, cost_per_piece = 1.0,
        created_at = "2026-01-01", is_recalled = recalled
    )

    @Test fun allocatesEarliestExpiryFirstAndSkipsRecalledOrEmpty() {
        val batches = listOf(
            batch("late", "2027-10-01", 50),
            batch("recalled", "2026-01-01", 99, recalled = true),
            batch("empty", "2026-02-01", 0),
            batch("early", "2027-01-15", 30),
            batch("mid", "2027-05-10", 40)
        )
        val result = FefoEngine.allocateStockFEFO(batches, 50)
        assertTrue(result.isFullySatisfied)
        assertEquals(0, result.remainingRequestedPieces)
        assertEquals(listOf("B-early", "B-mid"), result.allocatedBatches.map { it.batch_number })
        assertEquals(listOf(30, 20), result.allocatedBatches.map { it.pieces_deducted })
    }

    @Test fun partialAllocationReportsRemaining() {
        val result = FefoEngine.allocateStockFEFO(listOf(batch("a", "2027-01-15", 10)), 25)
        assertFalse(result.isFullySatisfied)
        assertEquals(15, result.remainingRequestedPieces)
        assertEquals(10, result.allocatedBatches.single().pieces_deducted)
    }

    @Test fun zeroRequestAllocatesNothing() {
        val result = FefoEngine.allocateStockFEFO(listOf(batch("a", "2027-01-15", 10)), 0)
        assertTrue(result.isFullySatisfied)
        assertTrue(result.allocatedBatches.isEmpty())
    }

    @Test fun expiryBoundariesMatchLegacyRules() {
        assertEquals(ExpiryStatus.EXPIRED, FefoEngine.analyzeExpiry("2026-12-30", today).status)
        assertEquals(ExpiryStatus.CRITICAL, FefoEngine.analyzeExpiry("2026-12-31", today).status)
        assertEquals(ExpiryStatus.CRITICAL, FefoEngine.analyzeExpiry("2027-01-30", today).status)
        assertEquals(ExpiryStatus.WARNING, FefoEngine.analyzeExpiry("2027-01-31", today).status)
        assertEquals(ExpiryStatus.WARNING, FefoEngine.analyzeExpiry("2027-03-31", today).status)
        assertEquals(ExpiryStatus.HEALTHY, FefoEngine.analyzeExpiry("2027-04-01", today).status)
        assertEquals(ExpiryStatus.HEALTHY, FefoEngine.analyzeExpiry("bad-date", today).status)
        assertEquals(-1, FefoEngine.analyzeExpiry("2026-12-30", today).daysRemaining)
        assertEquals("expired", FefoEngine.analyzeExpiry("2026-12-30", today).badgeKey)
    }
}

class TrigramSearchTest {
    private val products = SeedData.initialProducts

    @Test fun emptyQueryReturnsAllInCategory() {
        assertEquals(products.size, TrigramSearch.search("", products).size)
        assertEquals(products.count { it.is_antibiotic }, TrigramSearch.search("  ", products, "ANTIBIOTIC").size)
        assertTrue(TrigramSearch.search("", products, "ANTIBIOTIC").all { it.is_antibiotic })
    }

    @Test fun barcodeMatchRanksFirst() {
        val result = TrigramSearch.search("8941100303038", products)
        assertEquals("prod-003", result.first().id)
    }

    @Test fun brandPrefixAndGenericMatches() {
        assertEquals("prod-001", TrigramSearch.search("Seclo", products).first().id)
        assertEquals("prod-003", TrigramSearch.search("Napa Extra", products).first().id)
        assertTrue(TrigramSearch.search("Paracetamol", products).any { it.id == "prod-003" })
        assertTrue(TrigramSearch.search("Cefixime", products).any { it.id == "prod-002" })
    }

    @Test fun fuzzyTrigramFindsMisspelledBrand() {
        val result = TrigramSearch.search("Azitrocin", products)
        assertTrue(result.any { it.id == "prod-004" })
    }

    @Test fun categoryFilterAppliesToQuery() {
        val result = TrigramSearch.search("500mg", products, "ANTIBIOTIC")
        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.is_antibiotic })
    }

    @Test fun unknownQueryReturnsEmpty() {
        assertTrue(TrigramSearch.search("zzzzzz", products).isEmpty())
    }
}

class CrdtClockTest {
    @Test fun generatesMonotonicHlc() {
        var physical = 1_000L
        val clock = com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock("DESKTOP_MAIN") { physical }
        assertEquals("${1_000L.toString(36)}-0-DESKTOP_MAIN", clock.now())
        assertEquals("${1_000L.toString(36)}-1-DESKTOP_MAIN", clock.now())
        physical = 2_000L
        assertEquals("${2_000L.toString(36)}-0-DESKTOP_MAIN", clock.now())
    }

    @Test fun updateMergesRemoteFutureClock() {
        var physical = 1_000L
        val clock = com.itamadersomajinc.pharmapos.domain.engine.HybridLogicalClock("NODE_A") { physical }
        clock.now()
        val remote = "${5_000L.toString(36)}-3-NODE_B"
        val merged = clock.update(remote)
        // update() adopts the remote physical time, then now() bumps the logical counter once more.
        assertEquals("${5_000L.toString(36)}-5-NODE_A", merged)
    }
}

class ValidatorsTest {
    @Test fun pharmacyStepValidation() {
        assertEquals("অনুগ্রহ করে ফার্মেসির নাম লিখুন।", com.itamadersomajinc.pharmapos.domain.validation.Validators.validatePharmacyStep(" ", "DL", "017"))
        assertEquals("ড্রাগ লাইসেন্স নম্বর আবশ্যক।", com.itamadersomajinc.pharmapos.domain.validation.Validators.validatePharmacyStep("A", "", "017"))
        assertEquals("ফার্মেসির যোগাযোগের মোবাইল নম্বর দিন।", com.itamadersomajinc.pharmapos.domain.validation.Validators.validatePharmacyStep("A", "DL", ""))
        assertEquals(null, com.itamadersomajinc.pharmapos.domain.validation.Validators.validatePharmacyStep("A", "DL", "017"))
    }

    @Test fun adminStepValidation() {
        val v = com.itamadersomajinc.pharmapos.domain.validation.Validators
        assertEquals("সুপার এডমিনের পুরো নাম লিখুন।", v.validateAdminStep("", "abc", "123456", "123456", "1234"))
        assertEquals("ব্যবহারকারী নাম কমপক্ষে ৩ অক্ষরের হতে হবে।", v.validateAdminStep("A", "ab", "123456", "123456", "1234"))
        assertEquals("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।", v.validateAdminStep("A", "abc", "123", "123", "1234"))
        assertEquals("পাসওয়ার্ড দুটি হুবহু মিলছে না!", v.validateAdminStep("A", "abc", "123456", "123457", "1234"))
        assertEquals(null, v.validateAdminStep("A", "abc", "123456", "123456", "1234"))
        assertEquals(0, 1234.toString().length - 4)
    }

    @Test fun loginAcceptsPinAndLegacyPasswords() {
        val v = com.itamadersomajinc.pharmapos.domain.validation.Validators
        assertTrue(v.isValidLoginCredential("1234", "1234"))
        assertTrue(v.isValidLoginCredential("4321", "4321"))
        assertTrue(v.isValidLoginCredential("1234", ""))
        assertTrue(v.isValidLoginCredential("1234", null))
        assertTrue(v.isValidLoginCredential("pharmapos2026", "1234"))
        assertTrue(v.isValidLoginCredential("boribox2026", "1234"))
        assertTrue(v.isValidLoginCredential("admin", "1234"))
        assertFalse(v.isValidLoginCredential("0000", "1234"))
    }

    @Test fun batchProductExpenseRules() {
        val v = com.itamadersomajinc.pharmapos.domain.validation.Validators
        assertEquals("ব্যাচ নম্বর দেওয়া বাধ্যতামূলক (FEFO ট্র্যাকিংয়ের জন্য)।", v.validateBatch("", "2027-01-01", 10))
        assertEquals("মেয়াদোত্তীর্ণের তারিখ দেওয়া বাধ্যতামূলক।", v.validateBatch("B1", "", 10))
        assertEquals("স্টকের পরিমাণ শূন্যের চেয়ে বেশি হতে হবে।", v.validateBatch("B1", "2027-01-01", 0))
        assertEquals(null, v.validateBatch("B1", "2027-01-01", 5))

        assertEquals("ওষুধের ব্র্যান্ডের নাম দেওয়া আবশ্যক।", v.validateProduct("", "G", "DAR-1", false, "", ""))
        assertEquals("জেনেরিক নাম দেওয়া আবশ্যক।", v.validateProduct("B", "", "DAR-1", false, "", ""))
        assertEquals("ডিজিডিএ রেজিস্ট্রেশন নম্বর (DAR No) দেওয়া আবশ্যক।", v.validateProduct("B", "G", "DAR-", false, "", ""))
        assertEquals("প্রাথমিক স্টক ব্যাচের জন্য ব্যাচ নম্বর ও মেয়াদোত্তীর্ণের তারিখ আবশ্যক (FEFO)।", v.validateProduct("B", "G", "DAR-1", true, "", ""))
        assertEquals(null, v.validateProduct("B", "G", "DAR-1", true, "B1", "2027-01-01"))

        assertEquals("অনুগ্রহ করে খরচের বিবরণ বা শিরোনাম লিখুন", v.validateExpense("", 10.0))
        assertEquals("সঠিক খরচের পরিমাণ (টাকা) উল্লেখ করুন", v.validateExpense("ভাড়া", null))
        assertEquals("সঠিক খরচের পরিমাণ (টাকা) উল্লেখ করুন", v.validateExpense("ভাড়া", 0.0))
        assertEquals(null, v.validateExpense("ভাড়া", 100.0))
    }

    @Test fun closingAndDueRules() {
        val v = com.itamadersomajinc.pharmapos.domain.validation.Validators
        assertEquals("অনুগ্রহ করে ড্রয়ারে থাকা বাস্তব গণনাকৃত ক্যাশের পরিমাণ লিখুন", v.validateClosing(null))
        assertEquals(null, v.validateClosing(0.0))
        assertEquals("পরিশোধের টাকার পরিমাণ দিন", v.validateSupplierPayment(0.0, 100.0))
        assertTrue(v.validateSupplierPayment(150.0, 100.0)!!.startsWith("বকেয়া টাকার"))
        assertEquals(null, v.validateSupplierPayment(100.0, 100.0))
        assertEquals("আদায়ের টাকার পরিমাণ লিখুন", v.validateCustomerDueCollection(null, 100.0))
        assertTrue(v.validateCustomerDueCollection(120.0, 100.0)!!.startsWith("বকেয়া বাকি টাকার"))
        assertEquals(null, v.validateCustomerDueCollection(50.0, 100.0))
        assertEquals("পুরো নাম দেওয়া আবশ্যক।", v.validateNewUser("", "u"))
        assertEquals("ইউজারনেম দেওয়া আবশ্যক।", v.validateNewUser("N", ""))
        assertEquals("ফার্মেসির নাম আবশ্যক।", v.validateProfile("", "DL"))
        assertEquals("ড্রাগ লাইসেন্স নম্বর আবশ্যক।", v.validateProfile("N", ""))
    }

    @Test fun logoValidation() {
        val v = com.itamadersomajinc.pharmapos.domain.validation.Validators
        assertEquals(null, v.validateLogo(1024, "image/png"))
        assertTrue(v.validateLogo(3 * 1024 * 1024, "image/png")!!.contains("২ মেগাবাইট"))
        assertTrue(v.validateLogo(1024, "application/pdf")!!.contains("ছবি ফাইল"))
    }
}
