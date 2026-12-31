package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.CashierClosing
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction

/** CSV and plain-text report builders (used for export / share). */
object ReceiptFormatter {
    private fun csvCell(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    fun dgdaCsv(sales: List<SaleTransaction>): String {
        val headers = listOf(
            "ইনভয়েস নং", "তারিখ", "রোগীর নাম", "বয়স", "মোবাইল নম্বর", "ডাক্তারের নাম",
            "BMDC রেজি নং", "ওষুধের নাম", "ব্যাচ নম্বর", "মোট পিস", "রোগের কারণ"
        )
        val rows = sales.filter { it.has_antibiotic && it.prescription != null }.map { s ->
            val p = s.prescription
            val medNames = s.items.joinToString("; ") { it.product.brand_name }
            val batchNos = s.items.flatMap { i -> i.allocated_batches.map { it.batch_number } }.joinToString("; ")
            val totalPieces = s.items.sumOf { it.total_pieces }
            listOf(
                csvCell(s.invoice_number),
                s.timestamp.take(10),
                csvCell(p?.patient_name?.ifBlank { s.customer_name } ?: s.customer_name ?: "সাধারণ ক্রেতা"),
                if ((p?.patient_age ?: 0) > 0) p!!.patient_age.toString() else "-",
                p?.patient_phone?.ifBlank { s.customer_phone } ?: s.customer_phone ?: "-",
                csvCell(p?.doctor_name?.ifBlank { "মৌখিক পরামর্শ / অনুল্লেখিত" } ?: "মৌখিক পরামর্শ / অনুল্লেখিত"),
                p?.doctor_bmdc_reg?.ifBlank { "-" } ?: "-",
                csvCell(medNames),
                csvCell(batchNos),
                totalPieces.toString(),
                csvCell(p?.indication?.ifBlank { "-" } ?: "-")
            ).joinToString(",")
        }
        return "\uFEFF" + (listOf(headers.joinToString(",")) + rows).joinToString("\n")
    }

    fun salesCsv(sales: List<SaleTransaction>): String {
        val headers = listOf(
            "ইনভয়েস নম্বর", "তারিখ ও সময়", "গ্রাহকের নাম", "ফোন", "মোট বিল", "ছাড়",
            "পরিশোধযোগ্য", "পেমেন্ট মাধ্যম", "অ্যান্টিবায়োটিক", "ক্যাশিয়ার"
        )
        val rows = sales.map { s ->
            listOf(
                csvCell(s.invoice_number),
                csvCell(s.timestamp),
                csvCell(s.customer_name ?: "সাধারণ গ্রাহক"),
                csvCell(s.customer_phone ?: "-"),
                String.format("%.2f", s.subtotal),
                String.format("%.2f", s.discount_amount),
                String.format("%.2f", s.net_payable),
                s.payment_method,
                if (s.has_antibiotic) "YES" else "NO",
                csvCell(s.cashier_name)
            ).joinToString(",")
        }
        return "\uFEFF" + (listOf(headers.joinToString(",")) + rows).joinToString("\n")
    }

    fun zReportText(closing: CashierClosing, profile: PharmacyProfile): String {
        val shop = profile.pharmacy_name.ifBlank { "ফার্মাপিওএস মডেল ফার্মেসি" }
        val varianceLabel = when {
            closing.variance == 0.0 -> "ব্যালেন্স সঠিক"
            closing.variance > 0 -> "ক্যাশ বেশি"
            else -> "ক্যাশ ঘাটতি"
        }
        return buildString {
            appendLine("========================================")
            appendLine(shop)
            appendLine("ডিজিডিএ লাইসেন্স: ${profile.drug_license_no}")
            appendLine("========================================")
            appendLine("ক্যাশিয়ার শিফট ক্লোজিং Z-রিপোর্ট")
            appendLine("তারিখ: ${closing.date} | শিফট: ${closing.shift_name}")
            appendLine("ক্যাশিয়ার: ${closing.cashier_name}")
            appendLine("ক্লোজিং সময়: ${closing.closed_at ?: ""}")
            appendLine("----------------------------------------")
            appendLine("প্রারম্ভিক ক্যাশ ড্রয়ার: ৳ ${String.format("%.2f", closing.opening_cash)}")
            appendLine("মোট বিক্রয়: ৳ ${String.format("%.2f", closing.total_sales)}")
            appendLine("মোট ডিসকাউন্ট: ৳ ${String.format("%.2f", closing.total_discounts)}")
            appendLine("----------------------------------------")
            appendLine("বিক্রয় মাধ্যম বিভাজন:")
            appendLine("- নগদ ক্যাশ: ৳ ${String.format("%.2f", closing.cash_sales)}")
            appendLine("- ডিজিটাল (বিকাশ/নগদ): ৳ ${String.format("%.2f", closing.digital_sales)}")
            appendLine("- ব্যাংক কার্ড: ৳ ${String.format("%.2f", closing.card_sales)}")
            appendLine("----------------------------------------")
            appendLine("ড্রয়ার থেকে খরচ: ৳ ${String.format("%.2f", closing.drawer_expenses)}")
            appendLine("প্রত্যাশিত ড্রয়ার ক্যাশ: ৳ ${String.format("%.2f", closing.expected_cash)}")
            appendLine("গণনাকৃত ড্রয়ার ক্যাশ: ৳ ${String.format("%.2f", closing.actual_cash)}")
            appendLine("পার্থক্য (শর্ট/এক্সেস): ৳ ${String.format("%.2f", closing.variance)} ($varianceLabel)")
            appendLine("----------------------------------------")
            appendLine("ক্যাশিয়ার স্বাক্ষর: _____________")
            appendLine("ম্যানেজার স্বাক্ষর: _____________")
            appendLine("========================================")
        }
    }

    fun receiptPlainText(sale: SaleTransaction, profile: PharmacyProfile): String = buildString {
        appendLine(profile.pharmacy_name.ifBlank { "ফার্মাপিওএস মডেল ফার্মেসি" })
        appendLine(profile.address)
        appendLine("মোবাইল: ${profile.phone}")
        appendLine("ডিজিডিএ লাইসেন্স: ${profile.drug_license_no}")
        appendLine("----------------------------------------")
        appendLine("ইনভয়েস: ${sale.invoice_number}  ${sale.timestamp.take(10)}")
        appendLine("ক্যাশিয়ার: ${sale.cashier_name}")
        appendLine("ক্রেতা: ${sale.customer_name ?: "সাধারণ ক্রেতা"}")
        appendLine("----------------------------------------")
        for (item in sale.items) {
            appendLine("${item.product.brand_name}  ৳ ${String.format("%.2f", item.final_price)}")
            appendLine("  ${item.quantity} ${UnitCalculator.unitLabelBn(item.selected_unit)} (${item.total_pieces} পিস) · ব্যাচ: ${item.allocated_batches.joinToString(",") { it.batch_number }}")
        }
        appendLine("----------------------------------------")
        appendLine("মোট: ৳ ${String.format("%.2f", sale.subtotal)}")
        appendLine("ছাড়: ৳ ${String.format("%.2f", sale.discount_amount)}")
        appendLine("প্রদেয়: ৳ ${String.format("%.2f", sale.net_payable)}")
        appendLine("জমা: ৳ ${String.format("%.2f", sale.paid_amount)}  ফেরত: ৳ ${String.format("%.2f", sale.change_returned)}")
        appendLine("পেমেন্ট: ${sale.payment_method}")
        appendLine("----------------------------------------")
        appendLine("ধন্যবাদ! আবার আসবেন।")
        appendLine("IT Amadersomaj Inc")
    }
}
