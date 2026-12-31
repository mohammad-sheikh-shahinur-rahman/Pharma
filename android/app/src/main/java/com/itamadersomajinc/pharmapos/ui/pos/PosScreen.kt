package com.itamadersomajinc.pharmapos.ui.pos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.domain.engine.FefoEngine
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.CartItem
import com.itamadersomajinc.pharmapos.domain.model.PrescriptionDetails
import com.itamadersomajinc.pharmapos.domain.model.Product
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.ExpiryBadge
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.theme.Amber50
import com.itamadersomajinc.pharmapos.ui.theme.Amber700
import com.itamadersomajinc.pharmapos.ui.theme.Green600
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Navy50
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate400
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import java.time.LocalDate

@Composable
fun PosScreen(
    cashierName: String,
    onSaleCompleted: (String) -> Unit,
    viewModel: PosViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(cashierName) { viewModel.cashierName = cashierName }
    var showPrescription by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }

    PosContent(
        state = state,
        onSearch = viewModel::setSearchQuery,
        onCategory = viewModel::setCategory,
        onAdd = { product, unit -> viewModel.addToCart(product, unit) },
        onUnitChange = viewModel::updateCartItemUnit,
        onQtyChange = viewModel::updateCartItemQty,
        onRemove = viewModel::removeCartItem,
        onClearCart = { showClearConfirm = true },
        onDiscount = viewModel::setDiscount,
        onPaid = viewModel::setPaid,
        onPayment = viewModel::setPaymentMethod,
        onCustomerName = viewModel::setCustomerName,
        onCustomerPhone = viewModel::setCustomerPhone,
        onClearCustomer = viewModel::clearCustomer,
        onOpenPrescription = { showPrescription = true },
        onCheckout = {
            if (viewModel.checkout()) onSaleCompleted("বিল সম্পন্ন হয়েছে")
        },
        onOpenScanner = { showScanner = true }
    )

    if (showScanner) {
        com.itamadersomajinc.pharmapos.ui.components.BarcodeScannerDialog(
            onDismiss = { showScanner = false },
            onScanned = viewModel::onBarcodeScanned
        )
    }

    if (showPrescription) {
        PrescriptionDialog(
            initial = state.prescription,
            antibioticNames = state.antibioticItems.map { it.product.brand_name },
            onDismiss = { showPrescription = false },
            onSave = { details ->
                viewModel.setPrescription(details)
                showPrescription = false
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("কার্ট খালি করুন?", fontWeight = FontWeight.Bold) },
            text = { Text("আপনি কি কার্টের সমস্ত ওষুধ মুছে ফেলতে চান?") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearCart(); showClearConfirm = false }) {
                    Text("হ্যাঁ, খালি করুন", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("বাতিল") } }
        )
    }

    val completed = state.completedSale
    if (completed != null) {
        ReceiptDialog(
            sale = completed,
            profile = state.profile,
            onClose = viewModel::closeReceipt,
            onMessage = onSaleCompleted
        )
    }
}

@Composable
fun PosContent(
    state: PosUiState,
    onSearch: (String) -> Unit,
    onCategory: (String) -> Unit,
    onAdd: (Product, String) -> Unit,
    onUnitChange: (String, String) -> Unit,
    onQtyChange: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
    onClearCart: () -> Unit,
    onDiscount: (String) -> Unit,
    onPaid: (String) -> Unit,
    onPayment: (String) -> Unit,
    onCustomerName: (String) -> Unit,
    onCustomerPhone: (String) -> Unit,
    onClearCustomer: () -> Unit,
    onOpenPrescription: () -> Unit,
    onCheckout: () -> Unit,
    onOpenScanner: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)
            .testTag("pos_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Antibiotic warning
        if (state.hasAntibiotic) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Amber50).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = com.itamadersomajinc.pharmapos.ui.components.warningColor(), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("কার্টে অ্যান্টিবায়োটিক রয়েছে (তথ্য ঐচ্ছিক)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = com.itamadersomajinc.pharmapos.ui.components.warningColor())
                    Text("ভীড়ের মধ্যে তথ্য দেয়া সম্ভব না হলে সরাসরি বিল করতে পারবেন; নাম ও BMDC বাধ্যতামূলক নয়।", fontSize = 11.sp, color = com.itamadersomajinc.pharmapos.ui.components.warningColor())
                }
            }
            AppButton(
                text = if (state.prescription != null) "✓ প্রেসক্রিপশন সংরক্ষিত" else "প্রেসক্রিপশন দিন (ঐচ্ছিক)",
                onClick = onOpenPrescription,
                containerColor = if (state.prescription != null) Green600 else com.itamadersomajinc.pharmapos.ui.components.warningColor(),
                modifier = Modifier.fillMaxWidth(),
                minHeight = 42.dp
            )
        }

        // Search card
        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("FTS5 Trigram সার্চ ইঞ্জিন সক্রিয় (<১ms)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        if (state.searchResults.isNotEmpty()) "${bn(state.searchResults.size)} টি ম্যাচ" else "কোনো ফলাফল নেই",
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f), fontFamily = FontFamily.Monospace
                    )
                }
                AppTextField(
                    value = state.searchQuery,
                    onValueChange = onSearch,
                    label = "ওষুধ খুঁজুন",
                    placeholder = "ওষুধের নাম লিখুন অথবা বারকোড স্ক্যান করুন...",
                    required = false,
                    trailingIcon = onOpenScanner?.let { openScanner ->
                        {
                            IconButton(onClick = openScanner, modifier = Modifier.testTag("pos_scan_barcode")) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "বারকোড স্ক্যান করুন", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "ALL" to "সব ওষুধ",
                        "OTC" to "সাধারণ ওষুধ",
                        "ANTIBIOTIC" to "অ্যান্টিবায়োটিক",
                        "PRESCRIPTION" to "প্রেসক্রিপশন প্রয়োজন"
                    ).forEach { (id, label) ->
                        SelectChip(label, state.selectedCategory == id, { onCategory(id) })
                    }
                }
            }
        }

        // Medicine list
        if (state.searchResults.isEmpty()) {
            PharmaCard {
                Text("কোনো ওষুধ পাওয়া যায়নি। ওষুধের নাম বা জেনেরিক নাম লিখে খুঁজুন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(12.dp))
            }
        } else {
            state.searchResults.forEach { product ->
                ProductRow(
                    product = product,
                    batches = state.productBatches(product.id),
                    today = state.today,
                    onAdd = onAdd
                )
            }
        }

        // Cart card
        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (state.profile.pharmacy_name.isNotBlank()) "${state.profile.pharmacy_name} · " else "") + "বিক্রয় (${bn(state.cart.size)})",
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                    )
                    if (state.cart.isNotEmpty()) {
                        TextButton(onClick = onClearCart) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("খালি করুন", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (state.cart.isEmpty()) {
                    Text("কার্টে কোনো ওষুধ নেই। উপরের তালিকা থেকে ওষুধ যোগ করুন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                } else {
                    state.cart.forEach { item ->
                        CartRow(
                            item = item,
                            onUnitChange = onUnitChange,
                            onQtyChange = onQtyChange,
                            onRemove = onRemove
                        )
                    }
                }
            }
        }

        // Billing card
        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ক্রেতার তথ্য (ঐচ্ছিক)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (state.customerName.isNotBlank() || state.customerPhone.isNotBlank()) {
                        TextButton(onClick = onClearCustomer) { Text("মুছুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(state.customerName, onCustomerName, "ক্রেতার নাম", placeholder = "ঐচ্ছিক...", modifier = Modifier.weight(1f))
                    AppTextField(state.customerPhone, onCustomerPhone, "মোবাইল", placeholder = "ঐচ্ছিক...", keyboardType = KeyboardType.Phone, modifier = Modifier.weight(1f))
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH" to "ক্যাশ", "BKASH" to "বিকাশ", "NAGAD" to "নগদ", "CARD" to "কার্ড").forEach { (id, label) ->
                        SelectChip(label, state.paymentMethod == id, { onPayment(id) })
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("মোট দাম:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(taka(state.subtotal), fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("ছাড় (%):", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = state.discountPercentText,
                        onValueChange = onDiscount,
                        modifier = Modifier.width(84.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, textAlign = androidx.compose.ui.text.style.TextAlign.End),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Text("- ${taka(state.discountAmount)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary, fontFamily = FontFamily.Monospace)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("সর্বমোট প্রদেয়:", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(taka(state.netPayable), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(
                        value = state.paidAmountText,
                        onValueChange = onPaid,
                        label = "জমা টাকা",
                        placeholder = if (state.netPayable > 0) fmtAmount(state.netPayable, 0) else "০",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    Column(Modifier.weight(1f)) {
                        Text("ফেরত টাকা:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(taka(state.changeDue), fontSize = 14.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                AppButton(
                    text = "বিল সম্পন্ন করুন",
                    onClick = onCheckout,
                    enabled = state.cart.isNotEmpty(),
                    icon = Icons.Default.Print,
                    containerColor = if (state.cart.isEmpty()) Slate400 else Green600,
                    modifier = Modifier.fillMaxWidth().testTag("pos_checkout"),
                    minHeight = 50.dp
                )
            }
        }
    }
}

@Composable
private fun ProductRow(
    product: Product,
    batches: List<com.itamadersomajinc.pharmapos.domain.model.StockBatch>,
    today: LocalDate,
    onAdd: (Product, String) -> Unit
) {
    val totalPieces = batches.filter { !it.is_recalled }.sumOf { it.available_pieces }
    val breakdown = UnitCalculator.breakdownPieces(totalPieces, product)
    val earliest = batches.filter { it.available_pieces > 0 }.minByOrNull { FefoEngine.parseDate(it.expiry_date)?.toEpochDay() ?: Long.MAX_VALUE }
    val expiry = earliest?.let { FefoEngine.analyzeExpiry(it.expiry_date, today) }
    PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), onClick = { onAdd(product, "strip") }) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(product.brand_name, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                if (product.is_antibiotic) {
                    Spacer(Modifier.width(6.dp))
                    Badge("অ্যান্টিবায়োটিক", com.itamadersomajinc.pharmapos.ui.components.statusPalette("critical"))
                }
                Spacer(Modifier.weight(1f))
                Text("প্রতি পাতা: ${taka(product.mrp_per_strip)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Text("${product.generic_name} · ${product.manufacturer}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge("মজুদ: ${breakdown.formattedBengali}", com.itamadersomajinc.pharmapos.ui.components.BadgePalette(com.itamadersomajinc.pharmapos.ui.theme.Green50, Green700))
                if (expiry != null && expiry.status != com.itamadersomajinc.pharmapos.domain.engine.ExpiryStatus.HEALTHY) {
                    Spacer(Modifier.width(6.dp))
                    ExpiryBadge(expiry)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectChip("+বক্স", false, { onAdd(product, "box") })
                SelectChip("+পাতা", true, { onAdd(product, "strip") })
                SelectChip("+পিস", false, { onAdd(product, "piece") })
            }
        }
    }
}

@Composable
private fun CartRow(
    item: CartItem,
    onUnitChange: (String, String) -> Unit,
    onQtyChange: (String, Int) -> Unit,
    onRemove: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(item.product.brand_name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("${item.product.generic_name} · ${item.product.dosage_form}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(taka(item.final_price), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("একক: ${taka(item.unit_price)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("box" to "বক্স", "strip" to "পাতা", "piece" to "পিস").forEach { (unit, label) ->
                SelectChip(label, item.selected_unit == unit, { onUnitChange(item.id, unit) })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("পরিমাণ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            IconButton(onClick = { onQtyChange(item.id, -1) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "কমান", modifier = Modifier.size(16.dp))
            }
            Text(bn(item.quantity), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            IconButton(onClick = { onQtyChange(item.id, 1) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Add, contentDescription = "বাড়ান", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { onRemove(item.id) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
        Text("= ${bn(item.total_pieces)} পিস", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f), fontFamily = FontFamily.Monospace)
        Text(
            "FEFO ব্যাচ: " + item.allocated_batches.joinToString(", ") { "${it.batch_number} (${bn(it.pieces_deducted)} পিস)" }.ifEmpty { "স্টক নেই" },
            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun PrescriptionDialog(
    initial: PrescriptionDetails?,
    antibioticNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (PrescriptionDetails) -> Unit
) {
    var patientName by remember { mutableStateOf(initial?.patient_name ?: "") }
    var patientPhone by remember { mutableStateOf(initial?.patient_phone ?: "") }
    var patientAge by remember { mutableStateOf((initial?.patient_age ?: 0).takeIf { it > 0 }?.toString() ?: "") }
    var gender by remember { mutableStateOf(initial?.patient_gender ?: "Male") }
    var doctorName by remember { mutableStateOf(initial?.doctor_name ?: "") }
    var bmdc by remember { mutableStateOf(initial?.doctor_bmdc_reg ?: "") }
    var hospital by remember { mutableStateOf(initial?.hospital_clinic ?: "") }
    var date by remember { mutableStateOf(initial?.prescription_date?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString()) }
    var indication by remember { mutableStateOf(initial?.indication ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("প্রেসক্রিপশন ও রোগীর তথ্য (ঐচ্ছিক)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("ভীড়ের সময় তথ্য পূরণ বাধ্যতামূলক নয়। চাইলে এড়িয়ে যেতে পারেন।", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (antibioticNames.isNotEmpty()) {
                    Text("শনাক্তকৃত অ্যান্টিবায়োটিক: ${antibioticNames.joinToString(", ")}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
                AppTextField(patientName, { patientName = it }, "রোগীর নাম", placeholder = "যেমন: রোগীর নাম")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(patientAge, { v -> patientAge = v.filter { it.isDigit() }.take(3) }, "বয়স", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(patientPhone, { patientPhone = it.filter { c -> c.isDigit() || c == '+' }.take(15) }, "মোবাইল", keyboardType = KeyboardType.Phone, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male" to "পুরুষ", "Female" to "মহিলা", "Other" to "অন্যান্য").forEach { (id, label) ->
                        SelectChip(label, gender == id, { gender = id })
                    }
                }
                AppTextField(doctorName, { doctorName = it }, "ডাক্তারের নাম", placeholder = "ডাক্তারের নাম")
                AppTextField(bmdc, { bmdc = it }, "ডাক্তারের BMDC রেজি. নং", placeholder = "যেমন: A-12345")
                AppTextField(hospital, { hospital = it }, "হাসপাতাল / ক্লিনিক", placeholder = "হাসপাতাল বা ক্লিনিক")
                AppTextField(date, { date = it }, "প্রেসক্রিপশনের তারিখ", placeholder = "YYYY-MM-DD")
                AppTextField(indication, { indication = it }, "রোগের কারণ / উপসর্গ", placeholder = "যেমন: জ্বর ও গলা ব্যথা")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    PrescriptionDetails(
                        patient_name = patientName.trim(),
                        patient_phone = patientPhone.trim(),
                        patient_age = patientAge.toIntOrNull() ?: 0,
                        patient_gender = gender,
                        doctor_name = doctorName.trim(),
                        doctor_bmdc_reg = bmdc.trim(),
                        hospital_clinic = hospital.trim(),
                        prescription_date = date.trim(),
                        indication = indication.trim()
                    )
                )
            }) { Text("সংরক্ষণ করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("এড়িয়ে যান", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
