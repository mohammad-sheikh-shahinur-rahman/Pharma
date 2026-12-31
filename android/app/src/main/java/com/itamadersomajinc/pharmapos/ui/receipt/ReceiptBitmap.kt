package com.itamadersomajinc.pharmapos.ui.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.itamadersomajinc.pharmapos.domain.engine.EscPos
import com.itamadersomajinc.pharmapos.domain.engine.UnitCalculator
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import java.io.File
import java.io.FileOutputStream

/** Renders a Bengali thermal receipt to a 1-bit style bitmap for preview and ESC/POS output. */
object ReceiptBitmap {
    fun dotsPerLine(paperWidthMm: Int): Int = if (paperWidthMm >= 80) 576 else 384

    fun render(context: Context, sale: SaleTransaction, profile: PharmacyProfile, paperWidthMm: Int): Bitmap {
        val width = dotsPerLine(paperWidthMm)
        val pad = 16f
        val contentWidth = width - pad * 2
        val hasLogo = !profile.logo_url.isNullOrBlank() && File(profile.logo_url).exists()
        val estimated = 470 + sale.items.size * 70 + (if (sale.has_antibiotic && sale.prescription != null) 110 else 0) + (if (hasLogo) 80 else 0)

        val bitmap = Bitmap.createBitmap(width, estimated, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; typeface = Typeface.create("sans-serif", Typeface.NORMAL) }
        val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL) }
        val monoBold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; strokeWidth = 1.5f; style = Paint.Style.STROKE }

        var y = 16f
        fun center(text: String, paint: Paint, size: Float) {
            paint.textSize = size
            canvas.drawText(text, (width - paint.measureText(text)) / 2f, y + size, paint)
            y += size + 6f
        }
        fun left(text: String, paint: Paint, size: Float, x: Float = pad) {
            paint.textSize = size
            canvas.drawText(text, x, y + size, paint)
        }
        fun right(text: String, paint: Paint, size: Float, xRight: Float = width - pad) {
            paint.textSize = size
            canvas.drawText(text, xRight - paint.measureText(text), y + size, paint)
        }
        fun dividerLine() {
            var x = pad
            while (x < width - pad) {
                canvas.drawLine(x, y + 4f, minOf(x + 6f, width - pad), y + 4f, divider)
                x += 12f
            }
            y += 12f
        }

        // 0. Logo
        if (hasLogo) {
            runCatching {
                val logo = BitmapFactory.decodeFile(profile.logo_url)
                if (logo != null) {
                    val targetW = 64f
                    val targetH = (64f * logo.height / logo.width).coerceAtMost(72f)
                    val scaled = Bitmap.createScaledBitmap(logo, targetW.toInt(), targetH.toInt(), true)
                    canvas.drawBitmap(scaled, (width - targetW) / 2f, y, null)
                    y += targetH + 8f
                }
            }
        }

        // 1. Header
        center(profile.pharmacy_name.ifBlank { "ফার্মাপিওএস মডেল ফার্মেসি" }, bold, 24f)
        if (profile.address.isNotBlank()) center(profile.address, normal, 15f)
        center("মোবাইল: ${profile.phone}", normal, 15f)
        center("ডিজিডিএ লাইসেন্স: ${profile.drug_license_no}", mono, 14f)
        dividerLine()

        // 2. Invoice meta
        left("ইনভয়েস: ${sale.invoice_number}", mono, 15f)
        right(sale.timestamp.take(10), mono, 15f)
        y += 24f
        left("ক্যাশিয়ার: ${sale.cashier_name}", mono, 15f)
        right(if (sale.payment_method == "CASH") "ক্যাশ" else sale.payment_method, normal, 15f)
        y += 24f
        left("ক্রেতা: ${sale.customer_name ?: "সাধারণ ক্রেতা"}${sale.customer_phone?.let { " ($it)" } ?: ""}", normal, 15f)
        y += 24f

        // 3. Antibiotic prescription badge
        if (sale.has_antibiotic && sale.prescription != null) {
            val p = sale.prescription
            canvas.drawRect(pad, y, width - pad, y + 24f, Paint().apply { color = Color.BLACK })
            val title = "DGDA অ্যান্টিবায়োটিক প্রেসক্রিপশন নিবন্ধিত"
            normal.textSize = 13f
            normal.color = Color.WHITE
            canvas.drawText(title, (width - normal.measureText(title)) / 2f, y + 17f, normal)
            normal.color = Color.BLACK
            y += 32f
            left("রোগী: ${p.patient_name.ifBlank { sale.customer_name ?: "সাধারণ ক্রেতা" }}${if (p.patient_age > 0) " (${UnitCalculator.toBengaliNumber(p.patient_age)} বছর)" else ""}", normal, 14f)
            y += 20f
            left("ডাক্তার: ${p.doctor_name.ifBlank { "মৌখিক পরামর্শ" }}${if (p.doctor_bmdc_reg.isNotBlank()) " (BMDC: ${p.doctor_bmdc_reg})" else ""}", normal, 14f)
            y += 24f
        }

        // 4. Item table header
        canvas.drawLine(pad, y, width - pad, y, divider)
        y += 8f
        left("ওষুধ ও পরিমাণ", bold, 15f)
        right("মোট (টাকা)", bold, 15f)
        y += 24f
        canvas.drawLine(pad, y, width - pad, y, divider)
        y += 8f

        // 5. Items
        for (item in sale.items) {
            left(item.product.brand_name, bold, 16f, pad)
            right("৳ ${String.format("%.2f", item.final_price)}", mono, 15f)
            y += 22f
            val unitLabel = UnitCalculator.unitLabelBn(item.selected_unit)
            val batches = item.allocated_batches.joinToString(",") { it.batch_number }
            left(
                "${UnitCalculator.toBengaliNumber(item.quantity)} $unitLabel (${UnitCalculator.toBengaliNumber(item.total_pieces)} পিস) · ব্যাচ: $batches",
                normal, 13f
            )
            y += 26f
        }
        dividerLine()

        // 6. Totals
        left("মোট দাম:", normal, 15f)
        right("৳ ${String.format("%.2f", sale.subtotal)}", mono, 15f)
        y += 24f
        left("ছাড়:", normal, 15f)
        right("- ৳ ${String.format("%.2f", sale.discount_amount)}", mono, 15f)
        y += 24f
        left("প্রদেয়:", bold, 17f)
        right("৳ ${String.format("%.2f", sale.net_payable)}", monoBold, 17f)
        y += 28f
        left("জমা:", normal, 15f)
        right("৳ ${String.format("%.2f", sale.paid_amount)}", mono, 15f)
        y += 24f
        left("ফেরত:", normal, 15f)
        right("৳ ${String.format("%.2f", sale.change_returned)}", mono, 15f)
        y += 26f
        canvas.drawLine(pad, y, width - pad, y, divider)
        y += 12f
        center("ধন্যবাদ! আবার আসবেন।", normal, 15f)
        center("PharmaPOS · IT Amadersomaj Inc", mono, 12f)
        y += 12f

        val finalHeight = minOf(estimated, y.toInt().coerceAtLeast(100))
        return Bitmap.createBitmap(bitmap, 0, 0, width, finalHeight)
    }

    /** Renders a plain multi-line report (e.g. Z-report) as a thermal-width bitmap. */
    fun renderTextReport(lines: List<String>, paperWidthMm: Int = 80): Bitmap {
        val width = dotsPerLine(paperWidthMm)
        val lineHeight = 26f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 17f
        }
        val height = (lines.size * lineHeight + 32f).toInt().coerceAtLeast(64)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var y = 16f
        for (line in lines) {
            canvas.drawText(line, 16f, y + 17f, paint)
            y += lineHeight
        }
        return bitmap
    }

    /** Converts a rendered receipt bitmap into ESC/POS raster bytes. */
    fun toEscPos(bitmap: Bitmap): EscPos.Raster {
        val threshold = 160
        return EscPos.encodeRaster(bitmap.width, bitmap.height) { x, y ->
            val pixel = bitmap.getPixel(x, y)
            val luminance = (Color.red(pixel) * 299 + Color.green(pixel) * 587 + Color.blue(pixel) * 114) / 1000
            luminance < threshold
        }
    }
}

/** Sends the rendered receipt bitmap to the Android print framework (PDF / thermal print service). */
object ReceiptPrinter {
    fun print(context: Context, bitmap: Bitmap, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    val document = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                    val page = document.startPage(pageInfo)
                    page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    document.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { document.writeTo(it) }
                    document.close()
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
