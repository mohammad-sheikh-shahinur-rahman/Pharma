package com.itamadersomajinc.pharmapos.ui.pos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.receipt.ReceiptBitmap
import com.itamadersomajinc.pharmapos.ui.receipt.ReceiptPrinter
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate500

/** Thermal receipt preview / ESC/POS inspector shown right after checkout. */
@Composable
fun ReceiptDialog(
    sale: SaleTransaction,
    profile: PharmacyProfile,
    onClose: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var paperWidth by remember { mutableStateOf(if (profile.printer_paper_width == "80mm") 80 else 58) }
    var showHex by remember { mutableStateOf(false) }
    val bitmap = remember(sale.id, paperWidth, profile) {
        runCatching { ReceiptBitmap.render(context, sale, profile, paperWidth) }.getOrNull()
    }
    val raster = remember(bitmap) { bitmap?.let { runCatching { ReceiptBitmap.toEscPos(it) }.getOrNull() } }

    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.testTag("receipt_dialog"),
        title = {
            Column {
                Text(profile.pharmacy_name.ifBlank { "ক্যাশ মেমো" } + " · থার্মাল প্রিন্ট প্রিভিউ", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("${sale.invoice_number} · পরিষ্কার বাংলা ফন্ট রেন্ডার", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip("৫৮ মিমি", paperWidth == 58, { paperWidth = 58 })
                    SelectChip("৮০ মিমি", paperWidth == 80, { paperWidth = 80 })
                    Spacer(Modifier.weight(1f))
                    SelectChip("মেমো প্রিভিউ", !showHex, { showHex = false })
                    SelectChip("হেক্স", showHex, { showHex = true })
                }

                if (!showHex) {
                    ReceiptPaperPreview(sale, profile)
                    Text(
                        "* বাংলা যুক্তাক্ষর অক্ষত রাখতে মেমোটি ১-বিট বিটম্যাপে রূপান্তর করে ESC/POS হেডার ডেটায় পাঠানো হয়।",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    InfoBanner(
                        "ESC/POS প্রটোকল: GS v 0 (Raster Bit Image) · " +
                            "ডট প্রস্থ: ${raster?.widthDots ?: 0} px (${raster?.widthBytes ?: 0} বাইট/সারি) · " +
                            "উচ্চতা: ${raster?.heightDots ?: 0} px · সাইজ: ${fmtAmount((raster?.bytes?.size ?: 0) / 1024.0, 1)} KB · কাটার: GS V 66 0",
                        palette = com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Slate100, Slate500)
                    )
                    Box(
                        Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xFF0F172A)).padding(10.dp)
                    ) {
                        Text(
                            raster?.hexSample ?: "—",
                            fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                            color = androidx.compose.ui.graphics.Color(0xFF34D399)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    val r = raster
                    if (r != null) {
                        runCatching {
                            val name = "pharmapos-invoice-${sale.invoice_number}-${paperWidth}mm.bin"
                            val path = com.itamadersomajinc.pharmapos.data.backup.FileExporter.saveToDownloads(context, name, r.bytes, "application/octet-stream")
                            onMessage("ESC/POS ফাইল সংরক্ষিত হয়েছে: $path")
                        }.onFailure { onMessage(it.message ?: "ফাইল সংরক্ষণ ব্যর্থ হয়েছে") }
                    }
                }) { Text("ESC/POS (.bin)", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                TextButton(onClick = {
                    val b = bitmap
                    if (b != null) {
                        runCatching {
                            val name = "pharmapos-invoice-${sale.invoice_number}.png"
                            val bytes = java.io.ByteArrayOutputStream().use { out ->
                                b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                                out.toByteArray()
                            }
                            val path = com.itamadersomajinc.pharmapos.data.backup.FileExporter.saveToDownloads(context, name, bytes, "image/png")
                            onMessage("PNG ইমেজ সংরক্ষিত হয়েছে: $path")
                        }.onFailure { onMessage(it.message ?: "ছবি সংরক্ষণ ব্যর্থ হয়েছে") }
                    }
                }) { Text("PNG", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                TextButton(onClick = onClose) { Text("বন্ধ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        dismissButton = {
            AppButton(
                text = "থার্মাল প্রিন্ট করুন",
                onClick = {
                    val b = bitmap
                    if (b != null) {
                        runCatching {
                            ReceiptPrinter.print(context, b, "PharmaPOS-${sale.invoice_number}")
                            onMessage("সিস্টেম প্রিন্টারে পাঠানো হয়েছে (থার্মাল প্রিন্ট অ্যাপ বেছে নিন)")
                        }.onFailure { onMessage(it.message ?: "প্রিন্ট ব্যর্থ হয়েছে") }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                minHeight = 40.dp
            )
        }
    )
}

@Composable
fun ReceiptPaperPreview(sale: SaleTransaction, profile: PharmacyProfile) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .background(androidx.compose.ui.graphics.Color.White)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(profile.pharmacy_name.ifBlank { "ফার্মাপিওএস মডেল ফার্মেসি" }, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.Black, modifier = Modifier.fillMaxWidth())
        Text(profile.address, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("মোবাইল: ${profile.phone} · লাইসেন্স: ${profile.drug_license_no}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DashedLine()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ইনভয়েস: ${sale.invoice_number}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = androidx.compose.ui.graphics.Color.Black)
            Text(sale.timestamp.take(10), fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = androidx.compose.ui.graphics.Color.Black)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ক্যাশিয়ার: ${sale.cashier_name}", fontSize = 11.sp, color = androidx.compose.ui.graphics.Color.Black)
            Text(if (sale.payment_method == "CASH") "ক্যাশ" else sale.payment_method, fontSize = 11.sp, color = androidx.compose.ui.graphics.Color.Black)
        }
        if (sale.has_antibiotic && sale.prescription != null) {
            Text(
                "DGDA অ্যান্টিবায়োটিক প্রেসক্রিপশন নিবন্ধিত · রোগী: ${sale.prescription.patient_name.ifBlank { sale.customer_name ?: "সাধারণ ক্রেতা" }} · ডাক্তার: ${sale.prescription.doctor_name.ifBlank { "মৌখিক পরামর্শ" }}",
                fontSize = 10.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.Black).padding(4.dp)
            )
        }
        DashedLine()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ওষুধ ও পরিমাণ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.Black)
            Text("মোট (টাকা)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.Black)
        }
        DashedLine()
        sale.items.forEach { item ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.product.brand_name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.Black)
                Text("৳ ${fmtAmount(item.final_price)}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = androidx.compose.ui.graphics.Color.Black)
            }
            Text(
                "${bn(item.quantity)} ${UnitCalculator.unitLabelBn(item.selected_unit)} (${bn(item.total_pieces)} পিস) · ব্যাচ: ${item.allocated_batches.joinToString(",") { it.batch_number }}",
                fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DashedLine()
        ReceiptTotalRow("মোট দাম:", taka(sale.subtotal))
        ReceiptTotalRow("ছাড়:", "- ${taka(sale.discount_amount)}")
        ReceiptTotalRow("প্রদেয়:", taka(sale.net_payable), bold = true)
        ReceiptTotalRow("জমা:", taka(sale.paid_amount))
        ReceiptTotalRow("ফেরত:", taka(sale.change_returned))
        DashedLine()
        Text("ধন্যবাদ! আবার আসবেন।", fontSize = 11.sp, color = androidx.compose.ui.graphics.Color.Black, modifier = Modifier.fillMaxWidth())
        Text("PharmaPOS · IT Amadersomaj Inc", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReceiptTotalRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = if (bold) 12.sp else 11.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = androidx.compose.ui.graphics.Color.Black)
        Text(value, fontSize = if (bold) 12.sp else 11.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = FontFamily.Monospace, color = androidx.compose.ui.graphics.Color.Black)
    }
}

@Composable
private fun DashedLine() {
    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("----------------------------------------", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}
