package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.CashierClosing
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import java.time.LocalDate

enum class DateFilter(val labelBn: String) {
    TODAY("আজ"), YESTERDAY("গতকাল"), WEEK("৭ দিন"), MONTH("চলতি মাস"), ALL("সব")
}

data class TodaySalesStats(
    val cashSales: Double = 0.0,
    val digitalSales: Double = 0.0,
    val cardSales: Double = 0.0,
    val totalSales: Double = 0.0,
    val totalDiscounts: Double = 0.0,
    val drawerExpenses: Double = 0.0,
    val invoicesCount: Int = 0
)

data class ProfitLossStats(
    val grossRevenue: Double = 0.0,
    val totalCOGS: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val netSales: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalOperatingExpense: Double = 0.0,
    val netProfit: Double = 0.0,
    val profitMarginPercent: Double = 0.0,
    val grossMarginPercent: Double = 0.0
)

data class ProductAnalytics(
    val product: Product,
    val quantityPieces: Int,
    val revenue: Double,
    val cost: Double,
    val profit: Double,
    val saleCount: Int
)

data class ProductStockRow(
    val product: Product,
    val totalPieces: Int,
    val breakdown: UnitBreakdown,
    val earliestBatch: StockBatch?,
    val expiryAnalysis: ExpiryAnalysis?,
    val batchCount: Int,
    val isLowStock: Boolean,
    val isOutOfStock: Boolean,
    val rackLocations: String
)

data class BatchRow(
    val batch: StockBatch,
    val product: Product,
    val expiry: ExpiryAnalysis
)

data class InventoryStats(
    val totalProducts: Int = 0,
    val totalBatches: Int = 0,
    val totalInventoryValue: Double = 0.0,
    val criticalExpiringBatches: Int = 0,
    val warningExpiringBatches: Int = 0,
    val lowStockMedicines: Int = 0,
    val antibioticCount: Int = 0
)

/** Pure business calculations ported from the TypeScript screens. */
object Analytics {
    fun salesDate(sale: SaleTransaction): String = sale.timestamp.take(10)

    fun filterSalesByDate(sales: List<SaleTransaction>, filter: DateFilter, today: LocalDate = LocalDate.now()): List<SaleTransaction> {
        val todayStr = today.toString()
        val yesterday = today.minusDays(1).toString()
        val weekAgo = today.minusDays(7).toString()
        val monthAgo = today.minusDays(30).toString()
        return sales.filter { s ->
            val d = salesDate(s)
            when (filter) {
                DateFilter.TODAY -> d == todayStr
                DateFilter.YESTERDAY -> d == yesterday
                DateFilter.WEEK -> d >= weekAgo
                DateFilter.MONTH -> d >= monthAgo
                DateFilter.ALL -> true
            }
        }
    }

    fun filterExpensesByDate(expenses: List<PharmacyExpense>, filter: DateFilter, today: LocalDate = LocalDate.now()): List<PharmacyExpense> {
        val todayStr = today.toString()
        val yesterday = today.minusDays(1).toString()
        val weekAgo = today.minusDays(7).toString()
        val monthAgo = today.minusDays(30).toString()
        return expenses.filter { e ->
            when (filter) {
                DateFilter.TODAY -> e.date == todayStr
                DateFilter.YESTERDAY -> e.date == yesterday
                DateFilter.WEEK -> e.date >= weekAgo
                DateFilter.MONTH -> e.date >= monthAgo
                DateFilter.ALL -> true
            }
        }
    }

    fun todaySalesStats(sales: List<SaleTransaction>, expenses: List<PharmacyExpense>, today: LocalDate = LocalDate.now()): TodaySalesStats {
        val todayStr = today.toString()
        val todaySales = sales.filter { salesDate(it) == todayStr }
        return TodaySalesStats(
            cashSales = todaySales.filter { it.payment_method == "CASH" }.sumOf { it.net_payable },
            digitalSales = todaySales.filter { it.payment_method == "BKASH" || it.payment_method == "NAGAD" }.sumOf { it.net_payable },
            cardSales = todaySales.filter { it.payment_method == "CARD" }.sumOf { it.net_payable },
            totalSales = todaySales.sumOf { it.net_payable },
            totalDiscounts = todaySales.sumOf { it.discount_amount },
            drawerExpenses = expenses.filter { it.date == todayStr && it.is_paid_from_drawer }.sumOf { it.amount },
            invoicesCount = todaySales.size
        )
    }

    fun profitLoss(
        sales: List<SaleTransaction>,
        expenses: List<PharmacyExpense>,
        products: List<Product>
    ): ProfitLossStats {
        var grossRevenue = 0.0
        var totalCOGS = 0.0
        var totalDiscount = 0.0
        for (sale in sales) {
            grossRevenue += sale.subtotal
            totalDiscount += sale.discount_amount
            for (item in sale.items) {
                val prod = products.firstOrNull { it.id == item.product.id } ?: item.product
                totalCOGS += prod.cost_per_piece * item.total_pieces
            }
        }
        val netSales = grossRevenue - totalDiscount
        val grossProfit = netSales - totalCOGS
        val operating = expenses.sumOf { it.amount }
        val netProfit = grossProfit - operating
        return ProfitLossStats(
            grossRevenue = grossRevenue,
            totalCOGS = totalCOGS,
            totalDiscount = totalDiscount,
            netSales = netSales,
            grossProfit = grossProfit,
            totalOperatingExpense = operating,
            netProfit = netProfit,
            profitMarginPercent = if (netSales > 0) netProfit / netSales * 100 else 0.0,
            grossMarginPercent = if (netSales > 0) grossProfit / netSales * 100 else 0.0
        )
    }

    fun productAnalytics(sales: List<SaleTransaction>, products: List<Product>): List<ProductAnalytics> {
        val map = LinkedHashMap<String, ProductAnalytics>()
        for (sale in sales) {
            for (item in sale.items) {
                val prod = products.firstOrNull { it.id == item.product.id } ?: item.product
                val itemCost = prod.cost_per_piece * item.total_pieces
                val itemRev = item.final_price
                val existing = map[prod.id]
                map[prod.id] = if (existing != null) {
                    existing.copy(
                        quantityPieces = existing.quantityPieces + item.total_pieces,
                        revenue = existing.revenue + itemRev,
                        cost = existing.cost + itemCost,
                        profit = existing.profit + (itemRev - itemCost),
                        saleCount = existing.saleCount + 1
                    )
                } else {
                    ProductAnalytics(prod, item.total_pieces, itemRev, itemCost, itemRev - itemCost, 1)
                }
            }
        }
        return map.values.sortedByDescending { it.revenue }
    }

    fun buildProductStockRows(products: List<Product>, batches: List<StockBatch>, today: LocalDate = LocalDate.now()): List<ProductStockRow> {
        return products.map { product ->
            val productBatches = batches.filter { it.product_id == product.id && !it.is_recalled }
            val totalPieces = productBatches.sumOf { it.available_pieces }
            val earliest = productBatches
                .filter { it.available_pieces > 0 }
                .minByOrNull { FefoEngine.parseDate(it.expiry_date) ?: LocalDate.MAX }
            val expiry = earliest?.let { FefoEngine.analyzeExpiry(it.expiry_date, today) }
            val isOut = totalPieces == 0
            val isLow = totalPieces < minOf(50, product.pieces_per_box.coerceAtLeast(1))
            val racks = productBatches.map { it.rack_location }.distinct().joinToString(", ")
            ProductStockRow(
                product = product,
                totalPieces = totalPieces,
                breakdown = UnitCalculator.breakdownPieces(totalPieces, product),
                earliestBatch = earliest,
                expiryAnalysis = expiry,
                batchCount = productBatches.size,
                isLowStock = isLow,
                isOutOfStock = isOut,
                rackLocations = racks.ifEmpty { "র্যাক A-01" }
            )
        }
    }

    fun rankProductRow(row: ProductStockRow): Int = when {
        row.expiryAnalysis?.status == ExpiryStatus.EXPIRED -> 1
        row.isOutOfStock || row.totalPieces == 0 -> 2
        row.expiryAnalysis?.status == ExpiryStatus.CRITICAL -> 3
        row.isLowStock -> 4
        row.expiryAnalysis?.status == ExpiryStatus.WARNING -> 5
        else -> 10
    }

    /** Pinned order: expired first, then stock-out, critical, low stock, warning. */
    fun sortProductRows(rows: List<ProductStockRow>): List<ProductStockRow> =
        rows.sortedWith(
            compareBy<ProductStockRow> { rankProductRow(it) }
                .thenBy { it.earliestBatch?.let { b -> FefoEngine.parseDate(b.expiry_date)?.toEpochDay() ?: Long.MAX_VALUE } ?: Long.MAX_VALUE }
                .thenBy { it.product.brand_name }
        )

    fun buildBatchRows(batches: List<StockBatch>, products: List<Product>, today: LocalDate = LocalDate.now()): List<BatchRow> {
        return batches.mapNotNull { batch ->
            val product = products.firstOrNull { it.id == batch.product_id } ?: return@mapNotNull null
            BatchRow(batch, product, FefoEngine.analyzeExpiry(batch.expiry_date, today))
        }
    }

    fun rankBatchRow(row: BatchRow): Int = when {
        row.expiry.status == ExpiryStatus.EXPIRED -> 1
        row.batch.available_pieces == 0 -> 2
        row.expiry.status == ExpiryStatus.CRITICAL -> 3
        row.expiry.status == ExpiryStatus.WARNING -> 4
        else -> 10
    }

    fun sortBatchRows(rows: List<BatchRow>): List<BatchRow> =
        rows.sortedWith(
            compareBy<BatchRow> { rankBatchRow(it) }
                .thenBy { FefoEngine.parseDate(it.batch.expiry_date)?.toEpochDay() ?: Long.MAX_VALUE }
        )

    fun inventoryStats(products: List<Product>, batches: List<StockBatch>, today: LocalDate = LocalDate.now()): InventoryStats {
        val rows = buildProductStockRows(products, batches, today)
        val expiries = batches.map { FefoEngine.analyzeExpiry(it.expiry_date, today) }
        return InventoryStats(
            totalProducts = products.size,
            totalBatches = batches.size,
            totalInventoryValue = batches.sumOf { it.available_pieces * it.cost_per_piece },
            criticalExpiringBatches = expiries.count { it.status == ExpiryStatus.CRITICAL || it.status == ExpiryStatus.EXPIRED },
            warningExpiringBatches = expiries.count { it.status == ExpiryStatus.WARNING },
            lowStockMedicines = rows.count { it.isLowStock || it.isOutOfStock },
            antibioticCount = products.count { it.is_antibiotic }
        )
    }

    /** Builds a cashier closing record from today's live reconciliation figures. */
    fun buildClosing(
        id: String,
        date: String,
        shiftName: String,
        cashierName: String,
        openingCash: Double,
        stats: TodaySalesStats,
        actualCash: Double,
        closedAt: String,
        notes: String?
    ): CashierClosing {
        val expected = openingCash + stats.cashSales - stats.drawerExpenses
        return CashierClosing(
            id = id,
            date = date,
            shift_name = shiftName,
            cashier_name = cashierName,
            opening_cash = openingCash,
            cash_sales = stats.cashSales,
            digital_sales = stats.digitalSales,
            card_sales = stats.cardSales,
            total_sales = stats.totalSales,
            total_discounts = stats.totalDiscounts,
            drawer_expenses = stats.drawerExpenses,
            expected_cash = expected,
            actual_cash = actualCash,
            variance = actualCash - expected,
            status = "CLOSED",
            closed_at = closedAt,
            notes = notes
        )
    }

    fun supplierTotalDue(bills: List<com.itamadersomajinc.pharmapos.domain.model.SupplierBill>): Double =
        bills.sumOf { it.due_amount }

    fun customerTotalDue(dues: List<CustomerDue>): Double = dues.sumOf { it.due_amount }

    /** Applies a payment to a supplier bill and returns the updated record. */
    fun applySupplierPayment(
        bill: com.itamadersomajinc.pharmapos.domain.model.SupplierBill,
        amount: Double,
        date: String
    ): com.itamadersomajinc.pharmapos.domain.model.SupplierBill {
        val newPaid = bill.paid_amount + amount
        val newDue = maxOf(0.0, bill.total_amount - newPaid)
        return bill.copy(
            paid_amount = newPaid,
            due_amount = newDue,
            status = if (newDue == 0.0) "PAID" else "PARTIAL",
            last_payment_date = date
        )
    }

    fun applyCustomerDuePayment(due: CustomerDue, amount: Double, note: String, date: String): CustomerDue {
        val newPaid = due.paid_amount + amount
        val newDue = maxOf(0.0, due.total_bill - newPaid)
        val mergedNote = if (note.isNotBlank()) {
            if (due.notes.isNullOrEmpty()) note else "${due.notes} | $note"
        } else due.notes
        return due.copy(
            paid_amount = newPaid,
            due_amount = newDue,
            status = if (newDue == 0.0) "CLEARED" else "PARTIAL",
            last_payment_date = date,
            notes = mergedNote
        )
    }
}
