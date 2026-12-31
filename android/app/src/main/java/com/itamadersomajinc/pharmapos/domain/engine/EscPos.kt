package com.itamadersomajinc.pharmapos.domain.engine

/**
 * Pure ESC/POS raster encoder. Converts a 1-bit monochrome dot matrix
 * into the "GS v 0" raster bit-image command stream used by thermal printers.
 */
object EscPos {
    data class Raster(
        val widthDots: Int,
        val heightDots: Int,
        val widthBytes: Int,
        val bytes: ByteArray,
        val hexSample: String
    ) {
        override fun equals(other: Any?): Boolean = this === other
        override fun hashCode(): Int = bytes.contentHashCode()
    }

    fun encodeRaster(widthDots: Int, heightDots: Int, isBlack: (x: Int, y: Int) -> Boolean): Raster {
        val widthBytes = (widthDots + 7) / 8
        val image = ByteArray(widthBytes * heightDots)
        for (y in 0 until heightDots) {
            for (x in 0 until widthDots) {
                if (isBlack(x, y)) {
                    image[y * widthBytes + x / 8] =
                        (image[y * widthBytes + x / 8].toInt() or (0x80 ushr (x % 8))).toByte()
                }
            }
        }
        val output = java.io.ByteArrayOutputStream()
        // Initialize printer
        output.write(byteArrayOf(0x1B, 0x40))
        // GS v 0 m xL xH yL yH  (m = 0 normal density)
        val xL = widthBytes and 0xFF
        val xH = (widthBytes shr 8) and 0xFF
        val yL = heightDots and 0xFF
        val yH = (heightDots shr 8) and 0xFF
        output.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00, xL.toByte(), xH.toByte(), yL.toByte(), yH.toByte()))
        output.write(image)
        // Feed and full cut
        output.write(byteArrayOf(0x1B, 0x64, 0x03))
        output.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        val bytes = output.toByteArray()
        val hex = bytes.take(64).joinToString(" ") { String.format("%02X", it) }
        return Raster(widthDots, heightDots, widthBytes, bytes, hex)
    }
}
