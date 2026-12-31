package com.itamadersomajinc.pharmapos.ui.mobilepos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.pos.PosContent
import com.itamadersomajinc.pharmapos.ui.pos.PosViewModel
import com.itamadersomajinc.pharmapos.ui.pos.PrescriptionDialog
import com.itamadersomajinc.pharmapos.ui.pos.ReceiptDialog
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Slate500

/** Full-screen compact counter mode for phones (old "MobilePosView" workflow). Shares the same cart and sale engine. */
@Composable
fun MobilePosScreen(
    onExit: () -> Unit,
    onMessage: (String) -> Unit,
    viewModel: PosViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showPrescription by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.cashierName = "মোবাইল কাউন্টার" }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary).statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = androidx.compose.ui.graphics.Color.White)
            }
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.Smartphone, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("মোবাইল বিক্রয় কাউন্টার", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.White)
                Text(
                    (state.profile.pharmacy_name.ifBlank { "ফার্মাপিওস" }) + " · কার্টে ${bn(state.cart.size)} টি আইটেম",
                    fontSize = 10.sp, color = androidx.compose.ui.graphics.Color(0xFFCBD5E1)
                )
            }
            Text("নেটিভ মোড", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFF34D399))
        }
        Box(Modifier.weight(1f)) {
            PosContent(
                state = state,
                onSearch = viewModel::setSearchQuery,
                onCategory = viewModel::setCategory,
                onAdd = { product, unit -> viewModel.addToCart(product, unit) },
                onUnitChange = viewModel::updateCartItemUnit,
                onQtyChange = viewModel::updateCartItemQty,
                onRemove = viewModel::removeCartItem,
                onClearCart = viewModel::clearCart,
                onDiscount = viewModel::setDiscount,
                onPaid = viewModel::setPaid,
                onPayment = viewModel::setPaymentMethod,
                onCustomerName = viewModel::setCustomerName,
                onCustomerPhone = viewModel::setCustomerPhone,
                onClearCustomer = viewModel::clearCustomer,
                onOpenPrescription = { showPrescription = true },
                onCheckout = { if (viewModel.checkout()) onMessage("মোবাইল কাউন্টার বিক্রয় সম্পন্ন হয়েছে") },
                onOpenScanner = { showScanner = true }
            )
        }
    }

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
            onSave = { details -> viewModel.setPrescription(details); showPrescription = false }
        )
    }
    val completed = state.completedSale
    if (completed != null) {
        ReceiptDialog(completed, state.profile, onClose = viewModel::closeReceipt, onMessage = onMessage)
    }
}

