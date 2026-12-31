package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.BatchAllocation
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class ExpiryStatus { EXPIRED, CRITICAL, WARNING, HEALTHY }

data class ExpiryAnalysis(
    val status: ExpiryStatus,
    val daysRemaining: Int,
    val labelBengali: String,
    val badgeKey: String
)

data class BatchAllocationResult(
    val allocatedBatches: List<BatchAllocation>,
    val remainingRequestedPieces: Int,
    val isFullySatisfied: Boolean
)

/** FEFO (First Expire, First Out) allocation and expiry analysis. */
object FefoEngine {
    private val iso: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun allocateStockFEFO(availableBatches: List<StockBatch>, piecesRequested: Int): BatchAllocationResult {
        if (piecesRequested <= 0) {
            return BatchAllocationResult(emptyList(), 0, true)
        }
        val sorted = availableBatches
            .filter { it.available_pieces > 0 && !it.is_recalled }
            .sortedBy { parseDate(it.expiry_date) ?: LocalDate.MAX }
        var needed = piecesRequested
        val allocations = mutableListOf<BatchAllocation>()
        for (batch in sorted) {
            if (needed <= 0) break
            val deduct = minOf(needed, batch.available_pieces)
            allocations.add(
                BatchAllocation(
                    batch_number = batch.batch_number,
                    expiry_date = batch.expiry_date,
                    pieces_deducted = deduct,
                    rack_location = batch.rack_location
                )
            )
            needed -= deduct
        }
        return BatchAllocationResult(allocations, needed, needed == 0)
    }

    fun parseDate(text: String): LocalDate? = try {
        LocalDate.parse(text.take(10), iso)
    } catch (_: Exception) {
        null
    }

    /** Days remaining status. Matches the TypeScript implementation: <0 expired, <=30 critical, <=90 warning. */
    fun analyzeExpiry(expiryDateStr: String, today: LocalDate = LocalDate.now()): ExpiryAnalysis {
        val expiry = parseDate(expiryDateStr)
        val days = if (expiry == null) Int.MAX_VALUE else ChronoUnit.DAYS.between(today, expiry).toInt()
        return when {
            days < 0 -> ExpiryAnalysis(ExpiryStatus.EXPIRED, days, "মেয়াদ শেষ", "expired")
            days <= 30 -> ExpiryAnalysis(
                ExpiryStatus.CRITICAL, days,
                "${UnitCalculator.toBengaliNumber(days)} দিন বাকি (জরুরি)", "critical"
            )
            days <= 90 -> ExpiryAnalysis(
                ExpiryStatus.WARNING, days,
                "${UnitCalculator.toBengaliNumber(days)} দিন বাকি", "warning"
            )
            else -> ExpiryAnalysis(ExpiryStatus.HEALTHY, days, "মেয়াদ ঠিক আছে", "healthy")
        }
    }
}
