package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.Product

data class UnitBreakdown(
    val boxes: Int,
    val strips: Int,
    val pieces: Int,
    val formattedBengali: String
)

/** Multi-level unit calculations: Box, Strip, Piece. Base unit is always Piece. */
object UnitCalculator {
    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBengaliNumber(value: Any?): String {
        if (value == null) return ""
        val text = if (value is Double) {
            if (value == Math.floor(value)) value.toLong().toString() else value.toString()
        } else value.toString()
        return buildString(text.length) {
            for (ch in text) {
                append(if (ch in '0'..'9') bengaliDigits[ch - '0'] else ch)
            }
        }
    }

    fun convertToPieces(quantity: Int, unit: String, product: Product): Int {
        if (quantity <= 0) return 0
        return when (unit) {
            "box" -> quantity * product.pieces_per_box
            "strip" -> quantity * product.pieces_per_strip
            else -> quantity
        }
    }

    fun breakdownPieces(totalPieces: Int, product: Product): UnitBreakdown {
        if (totalPieces <= 0) return UnitBreakdown(0, 0, 0, "০ পিস")
        val piecesPerBox = product.pieces_per_box.takeIf { it > 0 }
            ?: (product.pieces_per_strip * product.strips_per_box)
        val piecesPerStrip = product.pieces_per_strip.takeIf { it > 0 } ?: 1
        val safeBox = piecesPerBox.coerceAtLeast(1)
        val boxes = totalPieces / safeBox
        val afterBoxes = totalPieces % safeBox
        val strips = afterBoxes / piecesPerStrip
        val pieces = afterBoxes % piecesPerStrip
        val parts = mutableListOf<String>()
        if (boxes > 0) parts.add("${toBengaliNumber(boxes)} বক্স")
        if (strips > 0) parts.add("${toBengaliNumber(strips)} পাতা")
        if (pieces > 0 || parts.isEmpty()) parts.add("${toBengaliNumber(pieces)} পিস")
        return UnitBreakdown(boxes, strips, pieces, parts.joinToString(", "))
    }

    fun getUnitPrice(product: Product, unit: String): Double = when (unit) {
        "box" -> product.mrp_per_box
        "strip" -> product.mrp_per_strip
        else -> product.mrp_per_piece
    }

    fun unitLabelBn(unit: String): String = when (unit) {
        "box" -> "বক্স"
        "strip" -> "পাতা"
        else -> "পিস"
    }

    fun unitLabelWithEnglish(unit: String): String = when (unit) {
        "box" -> "বক্স (Box)"
        "strip" -> "পাতা (Strip)"
        else -> "পিস (Piece)"
    }
}
