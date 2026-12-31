package com.itamadersomajinc.pharmapos.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.domain.engine.Analytics
import com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus
import com.itamadersomajinc.pharmapos.domain.engine.FefoEngine
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.model.StockBatch
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.ExpiryBadge
import com.itamadersomajinc.pharmapos.ui.components.MetricCard
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.SectionHeader
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.statusPalette
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.navigation.Routes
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
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class DashboardUiState(
    val products: List<Product> = emptyList(),
    val batches: List<StockBatch> = emptyList(),
    val sales: List<SaleTransaction> = emptyList(),
    val today: LocalDate = LocalDate.now()
) {
    val totalSales: Double get() = sales.sumOf { it.net_payable }
    val salesCount: Int get() = sales.size
    val criticalCount: Int get() = batches.count { FefoEngine.analyzeExpiry(it.expiry_date, today).status == ExpiryStatus.CRITICAL }
    val antibioticCount: Int get() = sales.count { it.has_antibiotic }
    val nearestBatches: List<StockBatch>
        get() = batches.sortedBy { FefoEngine.parseDate(it.expiry_date)?.toEpochDay() ?: Long.MAX_VALUE }.take(4)
}

@HiltViewModel
class DashboardViewModel @Inject constructor(repository: PharmaRepository) : ViewModel() {
    val state: StateFlow<DashboardUiState> = combine(
        repository.products(), repository.batches(), repository.sales()
    ) { products, batches, sales -> DashboardUiState(products, batches, sales) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())
}

@Composable
fun DashboardScreen(
    pharmacyName: String,
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DashboardContent(state, pharmacyName, onNavigate)
}

@Composable
fun DashboardContent(state: DashboardUiState, pharmacyName: String, onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Welcome card
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("স্বাগতম, $pharmacyName", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "ফার্মেসির দৈনন্দিন কার্যক্রমের চিত্র · সম্পূর্ণ অফলাইন ও স্থানীয় তথ্যভাণ্ডারে সুরক্ষিত",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.itamadersomajinc.pharmapos.ui.components.AppButton(
                        "মজুদ দেখুন", { onNavigate(Routes.INVENTORY) }, icon = Icons.Default.Inventory2,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f), minHeight = 42.dp
                    )
                    com.itamadersomajinc.pharmapos.ui.components.AppButton(
                        "হিসাব দেখুন", { onNavigate(Routes.ACCOUNTS) }, icon = Icons.Default.PieChart,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f), minHeight = 42.dp
                    )
                }
                com.itamadersomajinc.pharmapos.ui.components.AppButton(
                    "নতুন বিক্রয়", { onNavigate(Routes.POS) }, icon = Icons.Default.ShoppingCart,
                    modifier = Modifier.fillMaxWidth(), minHeight = 46.dp
                )
            }
        }

        // KPI grid
        val avg = if (state.salesCount > 0) state.totalSales / state.salesCount else 0.0
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                title = "আজকের মোট বিক্রয়", value = taka(state.totalSales),
                subtitle = "${bn(state.salesCount)} টি বিক্রয় সম্পন্ন", icon = Icons.Default.Payments,
                accent = com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Navy50, Navy700),
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "মোট বিক্রয় রশিদ", value = bn(state.salesCount), trailingValue = "টি",
                subtitle = "গড় রশিদ: ${taka(avg, 0)}", icon = Icons.Default.Receipt,
                accent = com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Green50, Green700),
                modifier = Modifier.weight(1f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                title = "আসন্ন মেয়াদ শেষ", value = bn(state.criticalCount), trailingValue = "ব্যাচ",
                subtitle = if (state.criticalCount > 0) "কোম্পানি ফেরত বা ছাড় দিন" else "কোনো মেয়াদ উত্তীর্ণ নেই",
                icon = Icons.Default.Warning, accent = com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Rose50, Rose700),
                valueColor = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "অ্যান্টিবায়োটিক বিক্রয়", value = bn(state.antibioticCount), trailingValue = "টি",
                subtitle = "প্রেসক্রিপশন রেজিস্টারে নথিভুক্ত", icon = Icons.Default.Warning,
                accent = com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Indigo50, Indigo700),
                modifier = Modifier.weight(1f)
            )
        }

        // Expiry radar
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("মেয়াদ সতর্কতা", Icons.Default.AccessTime) {
                    TextButton(onClick = { onNavigate(Routes.INVENTORY) }) {
                        Text("সব দেখুন", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                if (state.nearestBatches.isEmpty()) {
                    Text("কোনো ব্যাচ নেই", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.nearestBatches.forEach { batch ->
                    val product = state.products.firstOrNull { it.id == batch.product_id }
                    if (product != null) {
                        val analysis = FefoEngine.analyzeExpiry(batch.expiry_date, state.today)
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(10.dp)
                                .then(Modifier),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(product.brand_name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("ব্যাচ: ${batch.batch_number} · ${batch.rack_location}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                ExpiryBadge(analysis)
                                Text("মজুদ: ${bn(batch.available_pieces)} পিস", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Recent sales
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("সাম্প্রতিক বিক্রয় রশিদ", Icons.Default.Receipt) {
                    TextButton(onClick = { onNavigate(Routes.POS) }) {
                        Text("বিক্রয় কাউন্টার", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                if (state.sales.isEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("এখনো কোনো বিক্রয় রশিদ নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        com.itamadersomajinc.pharmapos.ui.components.AppButton(
                            "বিক্রয় শুরু করুন", { onNavigate(Routes.POS) },
                            containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, minHeight = 40.dp
                        )
                    }
                } else {
                    state.sales.take(5).forEach { sale ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(sale.invoice_number, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    if (sale.customer_name != null) Text(" · ${sale.customer_name}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    if (sale.has_antibiotic) {
                                        Spacer(Modifier.width(6.dp))
                                        Badge("অ্যান্টিবায়োটিক", statusPalette("critical"))
                                    }
                                }
                                Text(sale.items.joinToString(", ") { it.product.brand_name }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(taka(sale.net_payable), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("${if (sale.payment_method == "CASH") "ক্যাশ" else sale.payment_method} · ${sale.timestamp.drop(11).take(5)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Keep the compiler aware that fmtAmount is used by previews/tests through the same helper set.
@Suppress("unused")
private fun formatForTest(v: Double): String = fmtAmount(v)
