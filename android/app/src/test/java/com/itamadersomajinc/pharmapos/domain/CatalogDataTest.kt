package com.itamadersomajinc.pharmapos.domain

import com.itamadersomajinc.pharmapos.domain.model.CatalogData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogDataTest {

    @Test fun manufacturerListCoversMajorBangladeshiCompaniesAndHasNoDuplicates() {
        val list = CatalogData.manufacturers
        assertTrue("at least 80 manufacturers expected, was ${list.size}", list.size >= 80)
        list.forEach { assertTrue("blank manufacturer", it.isNotBlank()) }
        assertEquals(list.size, list.map { it.lowercase() }.toSet().size)
        listOf(
            "Square Pharmaceuticals PLC", "Incepta Pharmaceuticals Ltd.", "Beximco Pharmaceuticals Ltd.",
            "Renata Ltd.", "ACI Limited", "Healthcare Pharmaceuticals Ltd.", "Eskayef Pharmaceuticals Ltd.",
            "Opsonin Pharma Ltd.", "Acme Laboratories Ltd.", "Aristopharma Ltd.", "Beacon Pharmaceuticals PLC",
            "Popular Pharmaceuticals Ltd.", "Radiant Pharmaceuticals Ltd.", "Unimed Unihealth MFG. Ltd.",
            "Drug International Ltd.", "Delta Pharma Ltd.", "Essential Drugs Company Ltd. (EDCL)",
            "Gonoshasthaya Pharmaceuticals Ltd.", "Ibn Sina Pharmaceutical Industry Ltd."
        ).forEach { assertTrue("missing manufacturer: $it", it in list) }
    }

    @Test fun dosageFormsCoverAllCommonTypes() {
        val list = CatalogData.dosageForms
        assertTrue("at least 40 dosage forms expected, was ${list.size}", list.size >= 40)
        assertEquals(list.size, list.map { it.lowercase() }.toSet().size)
        listOf(
            "Tablet", "Capsule", "Softgel Capsule", "Syrup", "Suspension", "Injection", "IV Infusion",
            "Eye Drops", "Nasal Spray", "Inhaler", "Nebulizer Solution", "Cream", "Ointment", "Gel",
            "Suppository", "Sachet", "Vaccine", "Patch", "Mouth Wash", "Dispersible Tablet", "Other"
        ).forEach { assertTrue("missing dosage form: $it", it in list) }
    }

    @Test fun categoriesAndGenericsAndStorageAreRichAndUnique() {
        val categories = CatalogData.categories
        assertTrue("at least 60 categories expected, was ${categories.size}", categories.size >= 60)
        assertEquals(categories.size, categories.map { it.lowercase() }.toSet().size)
        listOf("Analgesic", "Antibiotic", "Antidiabetic", "Cardiovascular", "Dermatological", "Oncology", "Other")
            .forEach { assertTrue("missing category: $it", it in categories) }

        val generics = CatalogData.genericNames
        assertTrue("at least 150 generics expected, was ${generics.size}", generics.size >= 150)
        assertEquals(generics.size, generics.map { it.lowercase() }.toSet().size)
        listOf(
            "Paracetamol", "Omeprazole", "Cefixime", "Azithromycin", "Metformin", "Amlodipine",
            "Losartan", "Atorvastatin", "Salbutamol", "Montelukast", "Levothyroxine", "Insulin Human",
            "Vitamin D3", "ORS", "Povidone Iodine", "Tamsulosin", "Ondansetron", "Diclofenac Sodium"
        ).forEach { assertTrue("missing generic: $it", it in generics) }

        val storage = CatalogData.storageOptions
        assertTrue(storage.size >= 6)
        assertEquals(storage.size, storage.toSet().size)
        assertTrue("2-8°C (Cold Chain)" in storage)
        assertFalse("2-8°C (Cold Chain)" in CatalogData.genericNames)
    }

    @Test fun mergedKeepsBuiltInsFirstThenAddsCustomNames() {
        val merged = CatalogData.merged(CatalogData.manufacturers, listOf("  নিজস্ব ফার্মা  ", "Square Pharmaceuticals PLC", ""))
        assertEquals(CatalogData.manufacturers.first(), merged.first())
        assertTrue(merged.contains("নিজস্ব ফার্মা"))
        assertEquals(merged.size, merged.toSet().size)
        assertEquals(CatalogData.manufacturers.size + 1, merged.size)
    }

    @Test fun scheduleLabelsAreTranslated() {
        assertEquals("OTC (ওভার দ্য কাউন্টার)", CatalogData.scheduleLabel("OTC"))
        assertEquals("অ্যান্টিবায়োটিক", CatalogData.scheduleLabel("ANTIBIOTIC"))
        assertEquals("অজানা", CatalogData.scheduleLabel("অজানা"))
    }
}
