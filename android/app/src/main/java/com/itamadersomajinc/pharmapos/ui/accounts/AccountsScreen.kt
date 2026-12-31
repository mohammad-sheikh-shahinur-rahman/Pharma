package com.itamadersomajinc.pharmapos.ui.accounts

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.data.backup.FileExporter
import com.itamadersomajinc.pharmapos.domain.engine.DateFilter
import com.itamadersomajinc.pharmapos.domain.engine.ReceiptFormatter
import com.itamadersomajinc.pharmapos.domain.model.CashierClosing
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.PharmacyExpense
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SupplierBill
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.ErrorBanner
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.KeyValueRow
import com.itamadersomajinc.pharmapos.ui.components.MetricCard
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.receipt.ReceiptBitmap
import com.itamadersomajinc.pharmapos.ui.receipt.ReceiptPrinter
import com.itamadersomajinc.pharmapos.ui.theme.Amber50
import com.itamadersomajinc.pharmapos.ui.theme.Amber700
import com.itamadersomajinc.pharmapos.ui.theme.Green50
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Navy50
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Rose50
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import java.time.LocalDate

@Composable
fun AccountsScreen(
    isCashier: Boolean,
    cashierName: String,
    onMessage: (String) -> Unit,
    viewModel: AccountsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(isCashier, cashierName) { viewModel.configure(isCashier, cashierName) }
    var showExpense by remember { mutableStateOf(false) }
    var showClosing by remember { mutableStateOf(false) }
    var paySupplier by remember { mutableStateOf<SupplierBill?>(null) }
    var collectDue by remember { mutableStateOf<CustomerDue?>(null) }
    var zPreview by remember { mutableStateOf<CashierClosing?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AccountsTab.entries.forEach { tab -> SelectChip(tab.label, state.tab == tab, { viewModel.setTab(tab) }) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DateFilter.entries.forEach { f -> SelectChip(f.labelBn, state.dateFilter == f, { viewModel.setDateFilter(f) }) }
        }

        when (state.tab) {
            AccountsTab.OVERVIEW -> OverviewTab(state, onAddExpense = { showExpense = true })
            AccountsTab.CLOSING -> ClosingTab(
                state = state,
                onStartClosing = { showClosing = true },
                onShowZReport = { zPreview = it }
            )
            AccountsTab.DUES -> DuesTab(
                state = state,
                onPaySupplier = { paySupplier = it },
                onCollectDue = { collectDue = it },
                onSmsReminder = { due -> viewModel.sendDueReminderSms(due) { message -> onMessage(message) } }
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showExpense) {
        AddExpenseDialog(
            cashierName = state.cashierName,
            onDismiss = { showExpense = false },
            onSave = { expense ->
                viewModel.addExpense(expense)
                showExpense = false
                onMessage("খরচ সংরক্ষিত হয়েছে: ${expense.title}")
            }
        )
    }
    if (showClosing) {
        CashierClosingDialog(
            state = state,
            onDismiss = { showClosing = false },
            onSubmit = { shiftName, opening, actual, notes ->
                viewModel.recordClosing(shiftName, opening, actual, notes)
                showClosing = false
            }
        )
    }
    zPreview?.let { closing ->
        ZReportDialog(closing, state.profile, onClose = { zPreview = null }, onMessage = onMessage)
    }
    paySupplier?.let { bill ->
        SupplierPaymentDialog(
            bill = bill,
            onDismiss = { paySupplier = null },
            onPay = { amount, method ->
                viewModel.paySupplier(bill, amount, method)
                paySupplier = null
                onMessage("সাপ্লায়ার পরিশোধ সংরক্ষিত হয়েছে")
            }
        )
    }
    collectDue?.let { due ->
        CustomerDueDialog(
            due = due,
            onDismiss = { collectDue = null },
            onCollect = { amount, note, method ->
                viewModel.collectCustomerDue(due, amount, note, method)
                collectDue = null
                onMessage("গ্রাহক বকেয়া আদায় সংরক্ষিত হয়েছে")
            }
        )
    }
}

@Composable
private fun OverviewTab(state: AccountsUiState, onAddExpense: () -> Unit) {
    val stats = state.todayStats
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("আজকের বিক্রয়", taka(stats.totalSales, 0), "${bn(stats.invoicesCount)} টি ইনভয়েস", Icons.Default.PieChart, BadgePalette(Navy50, Navy700), modifier = Modifier.weight(1f))
        MetricCard("নগদ ক্যাশ", taka(stats.cashSales, 0), "ড্রয়ার ক্যাশ বিক্রয়", Icons.Default.PieChart, BadgePalette(Green50, Green700), modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("ডিজিটাল (বিকাশ/নগদ)", taka(stats.digitalSales, 0), "মোবাইল ব্যাংকিং", Icons.Default.PieChart, BadgePalette(Amber50, Amber700), modifier = Modifier.weight(1f))
        MetricCard("ব্যাংক কার্ড", taka(stats.cardSales, 0), "কার্ড পেমেন্ট", Icons.Default.PieChart, BadgePalette(Slate100, Navy700), modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("মোট ডিসকাউন্ট", taka(stats.totalDiscounts, 0), "আজকের ছাড়ের সমষ্টি", Icons.Default.PieChart, BadgePalette(Rose50, Rose700), modifier = Modifier.weight(1f))
        MetricCard("ড্রয়ার থেকে খরচ", taka(stats.drawerExpenses, 0), "ক্যাশ ড্রয়ার থেকে প্রদত্ত", Icons.Default.Warning, BadgePalette(Amber50, Amber700), modifier = Modifier.weight(1f))
    }

    if (state.pnlVisible) {
        val pnl = state.profitLoss
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("লাভ-ক্ষতি (P&L) বিবরণী · ${state.dateFilter.labelBn}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                KeyValueRow("মোট বিক্রয় (গ্রস)", taka(pnl.grossRevenue))
                KeyValueRow("মোট ডিসকাউন্ট", "- ${taka(pnl.totalDiscount)}", MaterialTheme.colorScheme.error)
                KeyValueRow("নেট বিক্রয়", taka(pnl.netSales), bold = true)
                KeyValueRow("বিক্রিত পণ্যের ক্রয়মূল্য (COGS)", "- ${taka(pnl.totalCOGS)}")
                KeyValueRow("গ্রস মুনাফা", taka(pnl.grossProfit), MaterialTheme.colorScheme.secondary, bold = true)
                KeyValueRow("পরিচালন খরচ", "- ${taka(pnl.totalOperatingExpense)}", MaterialTheme.colorScheme.error)
                KeyValueRow("নেট মুনাফা", taka(pnl.netProfit), if (pnl.netProfit >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, bold = true)
                KeyValueRow("নেট মুনাফার হার", "${bn(fmtAmount(pnl.profitMarginPercent, 1))}%")
                KeyValueRow("গ্রস মুনাফার হার", "${bn(fmtAmount(pnl.grossMarginPercent, 1))}%")
                Text("* বিক্রয় তারিখ অনুযায়ী ফিল্টার করা হয়েছে; ওষুধের ক্রয়মূল্য বর্তমান মাস্টার ডেটা থেকে হিসাবকৃত।", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        InfoBanner("ক্যাশিয়ারের জন্য লাভ-ক্ষতি (P&L) বিবরণী দৃশ্যমান নয়।", BadgePalette(Amber50, Amber700))
    }

    val analytics = state.productAnalytics
    if (analytics.isNotEmpty()) {
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("শীর্ষ বিক্রিত ওষুধ (${state.dateFilter.labelBn})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                analytics.take(5).forEachIndexed { index, item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Badge("#${bn(index + 1)}", BadgePalette(Navy50, Navy700))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.product.brand_name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${bn(item.quantityPieces)} পিস · ${bn(item.saleCount)} বার বিক্রয়", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(taka(item.revenue), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("মুনাফা: ${taka(item.profit)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }

    // Ledgers
    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("বিক্রয় খতিয়ান · ${state.dateFilter.labelBn}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Badge("${bn(state.filteredSales.size)} টি", BadgePalette(Navy50, Navy700))
            }
            if (state.filteredSales.isEmpty()) {
                Text("এই সময়ে কোনো বিক্রয় নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.filteredSales.take(15).forEach { sale ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(sale.invoice_number, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("${sale.timestamp.take(10)} · ${sale.payment_method} · ${sale.cashier_name}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(taka(sale.net_payable), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("খরচের খতিয়ান · ${state.dateFilter.labelBn}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                AppButton("খরচ যোগ করুন", onAddExpense, icon = Icons.Default.Add, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, minHeight = 36.dp)
            }
            if (state.filteredExpenses.isEmpty()) {
                Text("এই সময়ে কোনো খরচ নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.filteredExpenses.forEach { exp ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(exp.title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${bn(exp.date)} · ${exp.payment_method}${if (exp.is_paid_from_drawer) " · ড্রয়ার" else ""} · ${exp.recorded_by}",
                            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Badge(expenseCategoryLabel(exp.category), BadgePalette(Slate100, Slate500))
                    }
                    Text("- ${taka(exp.amount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

private fun expenseCategoryLabel(c: String): String = when (c) {
    "RENT" -> "দোকান ভাড়া"
    "ELECTRICITY" -> "বিদ্যুৎ বিল"
    "SALARY" -> "বেতন"
    "TRANSPORT" -> "পরিবহন"
    "MAINTENANCE" -> "রক্ষণাবেক্ষণ"
    "SUPPLIER_PAYMENT" -> "সাপ্লায়ার পরিশোধ"
    "OTHER" -> "অন্যান্য"
    else -> c
}

@Composable
private fun ClosingTab(state: AccountsUiState, onStartClosing: () -> Unit, onShowZReport: (CashierClosing) -> Unit) {
    val stats = state.todayStats
    val expected = stats.cashSales - stats.drawerExpenses
    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("লাইভ ড্রয়ার রিকনসিলিয়েশন (আজ)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("আজকের সমস্ত নগদ ক্যাশ বিক্রয় ও ড্রয়ার থেকে খরচ হিসাব করে প্রত্যাশিত ক্যাশ দেখানো হচ্ছে।", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            KeyValueRow("নগদ ক্যাশ বিক্রয়", taka(stats.cashSales))
            KeyValueRow("ডিজিটাল (বিকাশ/নগদ)", taka(stats.digitalSales))
            KeyValueRow("ব্যাংক কার্ড", taka(stats.cardSales))
            KeyValueRow("ড্রয়ার থেকে খরচ", "- ${taka(stats.drawerExpenses)}", MaterialTheme.colorScheme.error)
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)).padding(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("লাইভ প্রত্যাশিত ড্রয়ার ক্যাশ (প্রারম্ভিক ক্যাশ ছাড়া)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    Text(taka(expected), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                }
            }
            AppButton("ক্যাশ ক্লোজিং সম্পন্ন করুন (Z-রিপোর্ট)", onStartClosing, icon = Icons.Default.Print, modifier = Modifier.fillMaxWidth(), minHeight = 46.dp)
        }
    }

    Text("সংরক্ষিত ক্লোজিং রেকর্ড (${state.dateFilter.labelBn})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
    if (state.filteredClosings.isEmpty()) {
        Text("এই সময়ে কোনো ক্যাশ ক্লোজিং রেকর্ড নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    state.filteredClosings.forEach { c ->
        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.shift_name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${bn(c.date)} · ক্যাশিয়ার: ${c.cashier_name}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onShowZReport(c) }) {
                        Text("Z-রিপোর্ট", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                KeyValueRow("প্রারম্ভিক ক্যাশ", taka(c.opening_cash))
                KeyValueRow("প্রত্যাশিত ড্রয়ার ক্যাশ", taka(c.expected_cash))
                KeyValueRow("গণনাকৃত ক্যাশ", taka(c.actual_cash), bold = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(
                        when {
                            c.variance == 0.0 -> "ব্যালেন্স সঠিক"
                            c.variance > 0 -> "ক্যাশ বেশি: ${taka(c.variance)}"
                            else -> "ক্যাশ ঘাটতি: ${taka(-c.variance)}"
                        },
                        when {
                            c.variance == 0.0 -> BadgePalette(Green50, Green700)
                            c.variance > 0 -> BadgePalette(Amber50, Amber700)
                            else -> BadgePalette(Rose50, Rose700)
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    Text(c.status, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun DuesTab(
    state: AccountsUiState,
    onPaySupplier: (SupplierBill) -> Unit,
    onCollectDue: (CustomerDue) -> Unit,
    onSmsReminder: (CustomerDue) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("সাপ্লায়ার মোট বকেয়া", taka(state.supplierTotalDue, 0), "${bn(state.supplierBills.size)} টি বিল", Icons.Default.Warning, BadgePalette(Amber50, Amber700), valueColor = Amber700, modifier = Modifier.weight(1f))
        MetricCard("গ্রাহক মোট বকেয়া", taka(state.customerTotalDue, 0), "${bn(state.customerDues.size)} জন গ্রাহক", Icons.Default.Warning, BadgePalette(Rose50, Rose700), valueColor = Rose700, modifier = Modifier.weight(1f))
    }

    Text("সাপ্লায়ার বিল খাতা", fontSize = 14.sp, fontWeight = FontWeight.Bold)
    if (state.supplierBills.isEmpty()) {
        Text("কোনো সাপ্লায়ার বিল নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    state.supplierBills.forEach { bill ->
        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(bill.supplier_name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${bill.company} · ইনভয়েস: ${bill.invoice_no} · ${bn(bill.invoice_date)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Badge(
                        when (bill.status) {
                            "PAID" -> "পরিশোধিত"
                            "PARTIAL" -> "আংশিক"
                            else -> "বকেয়া"
                        },
                        when (bill.status) {
                            "PAID" -> BadgePalette(Green50, Green700)
                            "PARTIAL" -> BadgePalette(Amber50, Amber700)
                            else -> BadgePalette(Rose50, Rose700)
                        }
                    )
                }
                KeyValueRow("মোট বিল", taka(bill.total_amount))
                KeyValueRow("পরিশোধিত", taka(bill.paid_amount))
                KeyValueRow("বকেয়া", taka(bill.due_amount), if (bill.due_amount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary, bold = true)
                if (bill.last_payment_date != null) Text("সর্বশেষ পরিশোধ: ${bn(bill.last_payment_date)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (bill.due_amount > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        AppButton("পরিশোধ করুন", { onPaySupplier(bill) }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, minHeight = 38.dp)
                    }
                }
            }
        }
    }

    Text("গ্রাহক বকেয়া খাতা (বাকি বিক্রয়)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
    if (state.customerDues.isEmpty()) {
        Text("কোনো গ্রাহক বকেয়া নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    state.customerDues.forEach { due ->
        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(due.customer_name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${due.customer_phone} · ইনভয়েস: ${due.invoice_number} · ${bn(due.invoice_date)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Badge(
                        if (due.status == "CLEARED") "পরিশোধিত" else if (due.status == "PARTIAL") "আংশিক" else "বকেয়া",
                        when (due.status) {
                            "CLEARED" -> BadgePalette(Green50, Green700)
                            "PARTIAL" -> BadgePalette(Amber50, Amber700)
                            else -> BadgePalette(Rose50, Rose700)
                        }
                    )
                }
                KeyValueRow("মোট বিল", taka(due.total_bill))
                KeyValueRow("পরিশোধিত", taka(due.paid_amount))
                KeyValueRow("বকেয়া", taka(due.due_amount), if (due.due_amount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary, bold = true)
                if (!due.notes.isNullOrBlank()) Text("নোট: ${due.notes}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (due.due_amount > 0) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (due.customer_phone.filter { it.isDigit() }.length >= 11) {
                            AppButton(
                                "SMS তাগাদা",
                                { onSmsReminder(due) },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                minHeight = 38.dp
                            )
                        }
                        AppButton("আদায় করুন", { onCollectDue(due) }, containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary, minHeight = 38.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun AddExpenseDialog(cashierName: String, onDismiss: () -> Unit, onSave: (PharmacyExpense) -> Unit) {
    var category by remember { mutableStateOf("RENT") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var fromDrawer by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন খরচ যোগ করুন", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                Text("খরচের ক্যাটাগরি", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("RENT", "ELECTRICITY", "SALARY", "TRANSPORT", "MAINTENANCE", "OTHER").chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { c ->
                                SelectChip(expenseCategoryLabel(c), category == c, { category = c }, Modifier.weight(1f))
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                AppTextField(title, { title = it }, "খরচের বিবরণ / শিরোনাম", placeholder = "যেমন: দোকান ভাড়া (ডিসেম্বর)", required = true)
                AppTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' }.take(9) }, "পরিমাণ (টাকা)", keyboardType = KeyboardType.Decimal, required = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH" to "ক্যাশ", "BKASH" to "বিকাশ", "NAGAD" to "নগদ", "CARD" to "কার্ড").forEach { (m, label) ->
                        SelectChip(label, method == m, { method = m })
                    }
                }
                SelectChip(
                    if (fromDrawer) "✓ ক্যাশ ড্রয়ার থেকে পরিশোধিত" else "ড্রয়ার থেকে পরিশোধিত নয়",
                    fromDrawer,
                    { fromDrawer = !fromDrawer }
                )
                AppTextField(note, { note = it }, "নোট (ঐচ্ছিক)", required = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = amountText.toDoubleOrNull()
                val err = Validators.validateExpense(title, amount)
                if (err != null) {
                    error = err
                } else if (amount != null) {
                    onSave(
                        PharmacyExpense(
                            id = "exp-${System.currentTimeMillis()}",
                            date = LocalDate.now().toString(),
                            category = category,
                            title = title.trim(),
                            amount = amount,
                            payment_method = method,
                            is_paid_from_drawer = fromDrawer,
                            note = note.trim().ifBlank { null },
                            recorded_by = cashierName
                        )
                    )
                }
            }) { Text("সংরক্ষণ করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun CashierClosingDialog(
    state: AccountsUiState,
    onDismiss: () -> Unit,
    onSubmit: (shiftName: String, openingCash: Double, actualCash: Double, notes: String?) -> Unit
) {
    var shiftName by remember { mutableStateOf("সারাদিনের হিসাব (Full Day)") }
    var openingText by remember { mutableStateOf("2000") }
    var actualText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val stats = state.todayStats
    val opening = openingText.toDoubleOrNull() ?: 0.0
    val expected = opening + stats.cashSales - stats.drawerExpenses
    val actual = actualText.toDoubleOrNull()
    val variance = (actual ?: expected) - expected

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("ক্যাশিয়ার শিফট ক্লোজিং", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("তারিখ: ${bn(state.today)} · ক্যাশিয়ার: ${state.cashierName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                Text("শিফট নির্বাচন", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("সারাদিনের হিসাব (Full Day)", "সকালের শিফট (Morning)", "রাতের শিফট (Night)").forEach { s ->
                        SelectChip(s, shiftName == s, { shiftName = s }, Modifier.fillMaxWidth())
                    }
                }
                AppTextField(openingText, { openingText = it.filter { c -> c.isDigit() || c == '.' }.take(9) }, "প্রারম্ভিক ক্যাশ ড্রয়ার (৳)", keyboardType = KeyboardType.Decimal, required = true)
                KeyValueRow("নগদ ক্যাশ বিক্রয়", taka(stats.cashSales))
                KeyValueRow("ডিজিটাল (বিকাশ/নগদ)", taka(stats.digitalSales))
                KeyValueRow("ব্যাংক কার্ড", taka(stats.cardSales))
                KeyValueRow("ড্রয়ার থেকে খরচ", "- ${taka(stats.drawerExpenses)}", MaterialTheme.colorScheme.error)
                KeyValueRow("প্রত্যাশিত ড্রয়ার ক্যাশ", taka(expected), bold = true)
                AppTextField(actualText, { actualText = it.filter { c -> c.isDigit() || c == '.' }.take(9) }, "গণনাকৃত বাস্তব ড্রয়ার ক্যাশ (৳)", keyboardType = KeyboardType.Decimal, required = true)
                if (actual != null) {
                    val diff = actual - expected
                    InfoBanner(
                        when {
                            diff == 0.0 -> "সঠিক ব্যালেন্স ✓ (পার্থক্য ৳ ০)"
                            diff > 0 -> "ক্যাশ বেশি: ${taka(diff)}"
                            else -> "ক্যাশ ঘাটতি: ${taka(-diff)}"
                        },
                        if (diff == 0.0) BadgePalette(Green50, Green700) else if (diff > 0) BadgePalette(Amber50, Amber700) else BadgePalette(Rose50, Rose700)
                    )
                }
                AppTextField(notes, { notes = it }, "নোট / মন্তব্য (ঐচ্ছিক)", required = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val err = Validators.validateClosing(actual)
                if (err != null) {
                    error = err
                } else if (actual != null) {
                    onSubmit(shiftName, opening, actual, notes.trim().ifBlank { null })
                }
            }) { Text("ক্লোজিং সম্পন্ন করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun ZReportDialog(closing: CashierClosing, profile: PharmacyProfile, onClose: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val text = remember(closing, profile) { ReceiptFormatter.zReportText(closing, profile) }
    AlertDialog(
        onDismissRequest = onClose,
        title = {
            Column {
                Text("Z-রিপোর্ট প্রিভিউ", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${bn(closing.date)} · ${closing.shift_name}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp)) {
                    Text(text, fontSize = 10.sp, fontFamily = FontFamily.Monospace, lineHeight = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip("শেয়ার / কপি", false, {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Z-রিপোর্ট ${closing.date}")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Z-রিপোর্ট শেয়ার করুন")) }
                    })
                    SelectChip("টেক্সট সেভ", false, {
                        runCatching {
                            val path = FileExporter.saveToDownloads(context, "pharmapos-zreport-${closing.date}.txt", text.toByteArray(), "text/plain")
                            onMessage("Z-রিপোর্ট সংরক্ষিত: $path")
                        }.onFailure { onMessage(it.message ?: "সংরক্ষণ ব্যর্থ") }
                    })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    val bitmap = ReceiptBitmap.renderTextReport(text.lines(), 80)
                    ReceiptPrinter.print(context, bitmap, "PharmaPOS-ZReport-${closing.date}")
                    onMessage("Z-রিপোর্ট সিস্টেম প্রিন্টারে পাঠানো হয়েছে")
                }.onFailure { onMessage(it.message ?: "প্রিন্ট ব্যর্থ") }
            }) {
                Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("প্রিন্ট করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("বন্ধ", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun SupplierPaymentDialog(bill: SupplierBill, onDismiss: () -> Unit, onPay: (Double, String) -> Unit) {
    var amountText by remember { mutableStateOf(fmtAmount(bill.due_amount)) }
    var method by remember { mutableStateOf("CASH") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("সাপ্লায়ার পরিশোধ", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${bill.supplier_name} · ${bill.company} · বকেয়া: ${taka(bill.due_amount)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                KeyValueRow("ইনভয়েস নম্বর", bill.invoice_no)
                KeyValueRow("মোট বিল", taka(bill.total_amount))
                KeyValueRow("বকেয়া পরিমাণ", taka(bill.due_amount), MaterialTheme.colorScheme.error, bold = true)
                AppTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' }.take(9) }, "পরিশোধের পরিমাণ (৳)", keyboardType = KeyboardType.Decimal, required = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH" to "ক্যাশ", "BKASH" to "বিকাশ", "NAGAD" to "নগদ", "CARD" to "কার্ড").forEach { (m, label) ->
                        SelectChip(label, method == m, { method = m })
                    }
                }
                InfoBanner("নগদ ক্যাশে পরিশোধ করলে ড্রয়ার খরচে (সাপ্লায়ার পরিশোধ) স্বয়ংক্রিয়ভাবে যুক্ত হবে।", BadgePalette(Navy50, Navy700))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = amountText.toDoubleOrNull()
                val err = Validators.validateSupplierPayment(amount, bill.due_amount)
                if (err != null) {
                    error = err
                } else if (amount != null) {
                    onPay(amount, method)
                }
            }) { Text("পরিশোধ নিশ্চিত করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
fun CustomerDueDialog(due: CustomerDue, onDismiss: () -> Unit, onCollect: (Double, String?, String) -> Unit) {
    var amountText by remember { mutableStateOf(fmtAmount(due.due_amount)) }
    var note by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("গ্রাহক বকেয়া আদায়", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${due.customer_name} · ${due.customer_phone} · বকেয়া: ${taka(due.due_amount)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                KeyValueRow("ইনভয়েস নম্বর", due.invoice_number)
                KeyValueRow("মোট বিল", taka(due.total_bill))
                KeyValueRow("বকেয়া পরিমাণ", taka(due.due_amount), MaterialTheme.colorScheme.error, bold = true)
                AppTextField(amountText, { amountText = it.filter { c -> c.isDigit() || c == '.' }.take(9) }, "আদায়ের পরিমাণ (৳)", keyboardType = KeyboardType.Decimal, required = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH" to "ক্যাশ", "BKASH" to "বিকাশ", "NAGAD" to "নগদ", "CARD" to "কার্ড").forEach { (m, label) ->
                        SelectChip(label, method == m, { method = m })
                    }
                }
                AppTextField(note, { note = it }, "নোট (ঐচ্ছিক)", required = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = amountText.toDoubleOrNull()
                val err = Validators.validateCustomerDueCollection(amount, due.due_amount)
                if (err != null) {
                    error = err
                } else if (amount != null) {
                    onCollect(amount, note.trim().ifBlank { null }, method)
                }
            }) { Text("আদায় নিশ্চিত করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}
