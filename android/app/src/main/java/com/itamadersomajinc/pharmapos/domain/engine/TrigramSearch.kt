package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.Product

data class TrigramSearchResult(
    val product: Product,
    val score: Int,
    val matchType: String
)

/**
 * In-memory trigram search that reproduces the SQLite FTS5 trigram behaviour
 * of the original implementation. Used by the POS and mobile POS screens.
 */
object TrigramSearch {
    fun generateTrigrams(text: String): Set<String> {
        val normalized = text.lowercase().trim()
        val trigrams = linkedSetOf<String>()
        if (normalized.length < 3) {
            if (normalized.isNotEmpty()) trigrams.add(normalized)
            return trigrams
        }
        for (i in 0..normalized.length - 3) {
            trigrams.add(normalized.substring(i, i + 3))
        }
        return trigrams
    }

    fun search(query: String, products: List<Product>, selectedCategory: String = "ALL"): List<Product> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return filterByCategory(products, selectedCategory)

        val queryTrigrams = generateTrigrams(trimmed)
        val results = mutableListOf<TrigramSearchResult>()

        for (product in products) {
            val brandLower = product.brand_name.lowercase()
            val genericLower = product.generic_name.lowercase()
            val barcode = product.barcode_gtin
            val catLower = product.category.lowercase()

            if (barcode == trimmed || barcode.endsWith(trimmed)) {
                results.add(TrigramSearchResult(product, 1000, "barcode"))
                continue
            }
            if (brandLower.startsWith(trimmed)) {
                results.add(TrigramSearchResult(product, 500 - (brandLower.length - trimmed.length), "exact_prefix"))
                continue
            }
            if (brandLower.contains(trimmed)) {
                results.add(TrigramSearchResult(product, 300, "exact_prefix"))
                continue
            }
            if (genericLower.contains(trimmed)) {
                results.add(TrigramSearchResult(product, 200, "generic"))
                continue
            }
            if (queryTrigrams.isNotEmpty()) {
                val targetTrigrams = generateTrigrams("$brandLower $genericLower $catLower")
                var overlap = 0
                for (tg in queryTrigrams) if (targetTrigrams.contains(tg)) overlap++
                if (overlap > 0) {
                    val similarity = overlap.toDouble() / queryTrigrams.size
                    if (similarity >= 0.4) {
                        results.add(TrigramSearchResult(product, Math.round(similarity * 150).toInt(), "trigram"))
                    }
                }
            }
        }

        val sorted = results.sortedByDescending { it.score }.map { it.product }
        return filterByCategory(sorted, selectedCategory)
    }

    private fun filterByCategory(items: List<Product>, category: String): List<Product> = when (category) {
        "ANTIBIOTIC" -> items.filter { it.is_antibiotic }
        "OTC" -> items.filter { it.schedule == "OTC" }
        "PRESCRIPTION" -> items.filter { it.is_prescription_required }
        else -> items
    }
}
