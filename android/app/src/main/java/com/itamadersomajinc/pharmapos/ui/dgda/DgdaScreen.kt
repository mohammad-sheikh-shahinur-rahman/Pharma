package com.itamadersomajinc.pharmapos.ui.dgda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.data.backup.FileExporter
import com.itamadersomajinc.pharmapos.domain.engine.ReceiptFormatter
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.MetricCard
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.theme.Amber50
import com.itamadersomajinc.pharmapos.ui.theme.Amber700
import com.itamadersomajinc.pharmapos.ui.theme.Green50
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Indigo50
import com.itamadersomajinc.pharmapos.ui.theme.Indigo700
import com.itamadersomajinc.pharmapos.ui.theme.Navy50
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Rose50
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DgdaUiState(
    val sales: List<SaleTransaction> = emptyList(),
    val profile: PharmacyProfile = PharmacyProfile(),
    val query: String = ""
) {
    val antibioticSales: List<SaleTransaction> get() = sales.filter { it.has_antibiotic }
    val filtered: List<SaleTransaction>
        get() {
            val q = query.trim().lowercase()
            val base = sales.filter { it.has_antibiotic || it.prescription != null }.sortedByDescending { it.timestamp }
            if (q.isEmpty()) return base
            return base.filter { s ->
                val p = s.prescription
                s.invoice_number.lowercase().contains(q) ||
                    (s.customer_name?.lowercase()?.contains(q) == true) ||
                    (s.customer_phone?.contains(q) == true) ||
                    (p?.patient_name?.lowercase()?.contains(q) == true) ||
                    (p?.patient_phone?.contains(q) == true) ||
                    (p?.doctor_name?.lowercase()?.contains(q) == true) ||
                    (p?.doctor_bmdc_reg?.lowercase()?.contains(q) == true) ||
                    (p?.indication?.lowercase()?.contains(q) == true) ||
                    s.items.any { it.product.brand_name.lowercase().contains(q) || it.product.generic_name.lowercase().contains(q) }
            }
        }
    val withPrescription: Int get() = sales.count { it.has_antibiotic && it.prescription != null }
    val withoutPrescription: Int get() = sales.count { it.has_antibiotic && it.prescription == null }
}

@HiltViewModel
class DgdaViewModel @Inject constructor(repository: PharmaRepository) : ViewModel() {
    private val _state = MutableStateFlow(DgdaUiState())
    val state: StateFlow<DgdaUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            launch { repository.sales().collect { list -> _state.value = _state.value.copy(sales = list) } }
            launch { repository.profile().collect { p -> _state.value = _state.value.copy(profile = p) } }
        }
    }

    fun setQuery(value: String) { _state.value = _state.value.copy(query = value) }
}

@Composable
fun DgdaScreen(onMessage: (String) -> Unit, viewModel: DgdaViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var exportMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InfoBanner(
            "DGDA অ্যান্টিবায়োটিক বিক্রয় নিবন্ধন খাতা — প্রতিটি অ্যান্টিবায়োটিক বিক্রয়ের ইনভয়েস, রোগী, ডাক্তার ও ব্যাচ নম্বর এখানে সংরক্ষিত থাকে। ডিজিডিএ ইন্সপেকশনের সময় এই ডিজিটাল খাতা দেখানো যাবে।",
            BadgePalette(Indigo50, Indigo700)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("মোট অ্যান্টিবায়োটিক বিক্রয়", bn(state.antibioticSales.size), "সব সময়ের হিসাব", Icons.Default.Warning, BadgePalette(Rose50, Rose700), modifier = Modifier.weight(1f))
            MetricCard("প্রেসক্রিপশন নিবন্ধিত", bn(state.withPrescription), "তথ্যসহ সংরক্ষিত", Icons.Default.Description, BadgePalette(Green50, Green700), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("তথ্য ছাড়া বিক্রয়", bn(state.withoutPrescription), "ভীড়ের সময় সরাসরি বিল", Icons.Default.Warning, BadgePalette(Amber50, Amber700), valueColor = Amber700, modifier = Modifier.weight(1f))
            MetricCard("মোট লগ এন্ট্রি", bn(state.filtered.size), "বর্তমান ফিল্টার অনুযায়ী", Icons.Default.Description, BadgePalette(Navy50, Navy700), modifier = Modifier.weight(1f))
        }

        AppButton(
            text = "DGDA খাতা CSV এক্সপোর্ট করুন",
            onClick = {
                val csv = ReceiptFormatter.dgdaCsv(state.filtered)
                runCatching {
                    val path = FileExporter.saveToDownloads(context, "dgda-antibiotic-log-${LocalDate.now()}.csv", csv.toByteArray(Charsets.UTF_8), "text/csv")
                    exportMessage = "CSV সংরক্ষিত হয়েছে: $path"
                    onMessage("DGDA CSV এক্সপোর্ট সম্পন্ন")
                }.onFailure {
                    exportMessage = it.message ?: "এক্সপোর্ট ব্যর্থ হয়েছে"
                    onMessage("এক্সপোর্ট ব্যর্থ হয়েছে")
                }
            },
            icon = Icons.Default.Description,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 46.dp
        )
        exportMessage?.let { InfoBanner(it, BadgePalette(Green50, Green700)) }

        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            AppTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                label = "খাতা খুঁজুন",
                placeholder = "ইনভয়েস, রোগী, মোবাইল, ডাক্তার, BMDC বা ওষুধের নাম...",
                required = false
            )
        }

        if (state.filtered.isEmpty()) {
            Text("কোনো অ্যান্টিবায়োটিক বিক্রয় রেকর্ড নেই। POS-এ অ্যান্টিবায়োটিক বিক্রি করলে এখানে স্বয়ংক্রিয়ভাবে যুক্ত হবে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(20.dp))
        }

        state.filtered.forEach { sale ->
            val p = sale.prescription
            PharmaCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sale.invoice_number, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            Text("${bn(sale.timestamp.take(10))} · ক্যাশিয়ার: ${sale.cashier_name} · ${sale.payment_method}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Badge(
                            if (p != null) "প্রেসক্রিপশন নিবন্ধিত" else "তথ্য ছাড়া",
                            if (p != null) BadgePalette(Green50, Green700) else BadgePalette(Amber50, Amber700)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        sale.items.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${item.product.brand_name} (${item.product.generic_name})" + if (item.product.is_antibiotic) " · অ্যান্টিবায়োটিক" else "",
                                    fontSize = 11.sp, fontWeight = if (item.product.is_antibiotic) FontWeight.Bold else FontWeight.Normal,
                                    color = if (item.product.is_antibiotic) MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${bn(item.quantity)} ${com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator.unitLabelBn(item.selected_unit)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "ব্যাচ: ${item.allocated_batches.joinToString(", ") { it.batch_number }.ifEmpty { "—" }}",
                                fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                    if (p != null) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("রোগী: ${p.patient_name.ifBlank { sale.customer_name ?: "সাধারণ ক্রেতা" }}${if (p.patient_age > 0) " (${bn(p.patient_age)} বছর)" else ""} · ${if (p.patient_gender == "Female") "মহিলা" else if (p.patient_gender == "Other") "অন্যান্য" else "পুরুষ"}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("মোবাইল: ${p.patient_phone.ifBlank { sale.customer_phone ?: "—" }}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("ডাক্তার: ${p.doctor_name.ifBlank { "মৌখিক পরামর্শ / অনুল্লেখিত" }}${if (p.doctor_bmdc_reg.isNotBlank()) " (BMDC: ${p.doctor_bmdc_reg})" else ""}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (p.hospital_clinic.isNotBlank()) Text("হাসপাতাল/ক্লিনিক: ${p.hospital_clinic}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (p.indication.isNotBlank()) Text("রোগের কারণ: ${p.indication}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("প্রেসক্রিপশনের তারিখ: ${bn(p.prescription_date.ifBlank { sale.timestamp.take(10) })}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text("ভীড়ের সময় তথ্য ছাড়া সরাসরি বিক্রয় (ঐচ্ছিক নীতি অনুযায়ী)।", fontSize = 11.sp, color = com.itamadersomajinc.pharmapos.ui.components.warningColor())
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Suppress("unused")
private val unusedSlate = Slate100
