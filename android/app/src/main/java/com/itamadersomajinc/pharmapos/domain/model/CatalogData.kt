package com.itamadersomajinc.pharmapos.domain.model

/**
 * Offline reference lists for the medicine entry form.
 *
 * - [manufacturers]: pharmaceutical manufacturers of Bangladesh (brand/legal names as printed on packs).
 *   The picker also lets the user type any company name that is not in this list.
 * - [dosageForms], [categories], [genericNames], [storageOptions], [schedules]: all common medicine
 *   types used in Bangladesh. Dosage form, category and storage also accept custom text.
 *
 * Every list is de-duplicated while keeping order, so the first entries stay the most used ones.
 */
object CatalogData {

    val manufacturers: List<String> = listOf(
        // Market leaders
        "Square Pharmaceuticals PLC",
        "Incepta Pharmaceuticals Ltd.",
        "Beximco Pharmaceuticals Ltd.",
        "Renata Ltd.",
        "ACI Limited",
        "Healthcare Pharmaceuticals Ltd.",
        "Eskayef Pharmaceuticals Ltd.",
        "Opsonin Pharma Ltd.",
        "Acme Laboratories Ltd.",
        "Aristopharma Ltd.",
        "Beacon Pharmaceuticals PLC",
        "Popular Pharmaceuticals Ltd.",
        "Radiant Pharmaceuticals Ltd.",
        "Unimed Unihealth MFG. Ltd.",
        "Drug International Ltd.",
        "Delta Pharma Ltd.",
        "Apex Pharmaceuticals Ltd.",
        "Amico Laboratories Ltd.",
        "Asiatic Laboratories Ltd.",
        "Aristo Pharma Ltd.",
        // National & multinational
        "GlaxoSmithKline Bangladesh Ltd.",
        "Novartis (Bangladesh) Ltd.",
        "Sanofi Bangladesh Ltd.",
        "SANDOZ (Bangladesh) Ltd.",
        "Nuvista Pharma Ltd.",
        "Navana Pharmaceuticals PLC",
        "Essential Drugs Company Ltd. (EDCL)",
        "Gonoshasthaya Pharmaceuticals Ltd.",
        "Ibn Sina Pharmaceutical Industry Ltd.",
        "Labaid Pharma Ltd.",
        "UCB Pharma Ltd.",
        "General Pharmaceuticals Ltd.",
        "Jayson Pharmaceuticals Ltd.",
        // Other DGDA-registered manufacturers and importers
        "Ad-din Pharmaceuticals Ltd.",
        "Alco Pharma Ltd.",
        "Amulet Pharmaceuticals Ltd.",
        "Aztec Pharmaceuticals Ltd.",
        "Belsen Pharmaceuticals Ltd.",
        "Benham Pharmaceuticals Ltd.",
        "Bengal Chemicals & Pharmaceuticals Ltd.",
        "Biopharma Laboratories Ltd.",
        "Bristol Pharma Ltd.",
        "Chemist Laboratories Ltd.",
        "Concord Pharmaceuticals Ltd.",
        "Cosmic Pharma Ltd.",
        "Coast Pharmaceuticals Ltd.",
        "Crescent Pharmaceuticals Ltd.",
        "Danish Pharmaceuticals Ltd.",
        "Decent Pharma Laboratories Ltd.",
        "Desh Pharmaceuticals Ltd.",
        "Eastern Pharma Ltd.",
        "Edruc Ltd.",
        "Ethical Drugs Ltd.",
        "Euro Pharma Ltd.",
        "Everest Pharmaceuticals Ltd.",
        "Getwell Ltd.",
        "Globe Pharmaceuticals Ltd.",
        "Greenland Pharmaceuticals Ltd.",
        "Hallmark Pharmaceuticals Ltd.",
        "Hudson Pharmaceuticals Ltd.",
        "Indo-Bangla Pharmaceuticals Ltd.",
        "Iris Pharmaceuticals Ltd.",
        "Jenphar Bangladesh Ltd.",
        "JMI Pharma Ltd.",
        "Kemiko Pharmaceuticals Ltd.",
        "Modern Pharmaceuticals Ltd.",
        "Mystic Pharmaceuticals Ltd.",
        "National Laboratories Ltd.",
        "Omega Pharma Ltd.",
        "Orion Pharma Ltd.",
        "Pacific Pharmaceuticals Ltd.",
        "Pharmasia Ltd.",
        "Prime Pharmaceuticals Ltd.",
        "Quality Pharmaceuticals Ltd.",
        "Rephco Pharmaceuticals Ltd.",
        "Sharif Pharmaceuticals Ltd.",
        "Silva Pharmaceuticals Ltd.",
        "Skylab Pharmaceuticals Ltd.",
        "Sonear Laboratories Ltd.",
        "Techno Drugs Ltd.",
        "The White Horse Pharma Ltd.",
        "Trust Pharmaceuticals Ltd.",
        "Ultra Pharma Ltd.",
        "Unique Pharmaceuticals Ltd.",
        "Veritas Pharmaceuticals Ltd.",
        "Virgo Pharmaceuticals Ltd.",
        "Zenith Pharmaceuticals Ltd.",
        "Ziska Pharmaceuticals Ltd.",
        // Common importers / trading houses whose packs are seen in Bangladesh pharmacies
        "Novo Nordisk Pharma (BD)",
        "AstraZeneca Bangladesh",
        "Roche Bangladesh Ltd.",
        "Bayer Bangladesh",
        "Pfizer Bangladesh Ltd.",
        "Abbott Laboratories Bangladesh Ltd.",
        "Menarini Bangladesh",
        "Servier Bangladesh",
        "Merck Bangladesh Ltd.",
        "Eli Lilly Bangladesh",
        "Boehringer Ingelheim Bangladesh",
        "Takeda Bangladesh",
        "Fresenius Kabi Bangladesh",
        "Baxter Bangladesh",
        "Amgen Bangladesh",
        "Viatris Bangladesh",
        "Mylan Bangladesh",
        "Sandoz Bangladesh",
        "Grunenthal Bangladesh",
        "Chiesi Bangladesh"
    ).distinct()

    val genericNames: List<String> = listOf(
        // Analgesic, antipyretic, NSAID
        "Paracetamol", "Paracetamol + Caffeine", "Ibuprofen", "Diclofenac Sodium", "Naproxen",
        "Aceclofenac", "Etoricoxib", "Ketorolac", "Tramadol", "Aspirin", "Paracetamol + Tramadol",
        "Diclofenac + Paracetamol", "Indomethacin", "Mefenamic Acid", "Piracetam",
        // Gastrointestinal
        "Omeprazole", "Esomeprazole", "Pantoprazole", "Rabeprazole", "Lansoprazole", "Ranitidine",
        "Famotidine", "Antacid", "Domperidone", "Metoclopramide", "Ondansetron", "Hyoscine Butylbromide",
        "Loperamide", "Lactulose", "Bisacodyl", "Rifaximin", "Sucralfate", "Simethicone",
        "Drotaverine", "Mebeverine", "Ursodeoxycholic Acid", "Pancreatin", "Omeprazole + Domperidone",
        // Antibiotics & antimicrobials
        "Cefixime", "Ceftriaxone", "Cefuroxime", "Cefalexin", "Cephradine", "Cefepime", "Ceftazidime",
        "Cefotaxime", "Amoxicillin", "Amoxicillin + Clavulanic Acid", "Ampicillin", "Flucloxacillin",
        "Benzylpenicillin", "Azithromycin", "Clarithromycin", "Erythromycin", "Ciprofloxacin",
        "Levofloxacin", "Moxifloxacin", "Ofloxacin", "Doxycycline", "Tetracycline", "Metronidazole",
        "Tinidazole", "Secnidazole", "Gentamicin", "Amikacin", "Linezolid", "Vancomycin",
        "Meropenem", "Imipenem", "Colistin", "Nitrofurantoin", "Cotrimoxazole", "Clindamycin",
        "Isoniazid", "Rifampicin", "Ethambutol", "Pyrazinamide", "Rifampicin + Isoniazid",
        // Antifungal, antiviral, antiparasitic
        "Fluconazole", "Itraconazole", "Ketoconazole", "Terbinafine", "Griseofulvin", "Nystatin",
        "Clotrimazole", "Miconazole", "Acyclovir", "Valacyclovir", "Oseltamivir", "Favipiravir",
        "Artemether + Lumefantrine", "Chloroquine", "Albendazole", "Mebendazole", "Ivermectin",
        "Praziquantel", "Permethrin",
        // Cardiovascular
        "Amlodipine", "Nifedipine", "Felodipine", "Bisoprolol", "Atenolol", "Metoprolol",
        "Propranolol", "Carvedilol", "Losartan", "Valsartan", "Olmesartan", "Ramipril", "Enalapril",
        "Telmisartan + Amlodipine", "Hydrochlorothiazide", "Furosemide", "Spironolactone",
        "Atorvastatin", "Rosuvastatin", "Simvastatin", "Aspirin + Clopidogrel", "Clopidogrel",
        "Warfarin", "Enoxaparin", "Isosorbide Mononitrate", "Glyceryl Trinitrate", "Digoxin",
        "Amiodarone", "Ivabradine", "Sacubitril + Valsartan", "Methyldopa", "Labetalol", "Hydralazine",
        // Diabetes
        "Metformin", "Glimepiride", "Gliclazide", "Glibenclamide", "Sitagliptin", "Vildagliptin",
        "Linagliptin", "Empagliflozin", "Dapagliflozin", "Pioglitazone", "Acarbose",
        "Insulin Human", "Insulin Glargine", "Insulin Isophane", "Insulin Aspart",
        // Respiratory / allergy
        "Cetirizine", "Levocetirizine", "Fexofenadine", "Loratadine", "Desloratadine",
        "Chlorpheniramine", "Rupatadine", "Montelukast", "Salbutamol", "Bambuterol", "Theophylline",
        "Ipratropium Bromide", "Budesonide + Formoterol", "Fluticasone + Salmeterol",
        "Dextromethorphan", "Guaifenesin", "Paracetamol + Pseudoephedrine", "Xylometazoline",
        "Oxymetazoline", "Sodium Cromoglycate",
        // Hormone, steroid, thyroid
        "Levothyroxine", "Carbimazole", "Thiamazole", "Prednisolone", "Dexamethasone",
        "Hydrocortisone", "Methylprednisolone", "Betamethasone", "Fludrocortisone", "Oxytocin",
        "Misoprostol", "Medroxyprogesterone Acetate", "Combined Oral Contraceptive Pill",
        "Progesterone", "Testosterone", "Tranexamic Acid", "Calcitriol", "Teriparatide",
        // CNS
        "Fluoxetine", "Sertraline", "Escitalopram", "Paroxetine", "Amitriptyline", "Imipramine",
        "Alprazolam", "Diazepam", "Clonazepam", "Lorazepam", "Risperidone", "Olanzapine",
        "Quetiapine", "Carbamazepine", "Phenytoin", "Sodium Valproate", "Levetiracetam",
        "Gabapentin", "Pregabalin", "Levodopa + Carbidopa", "Trihexyphenidyl", "Baclofen",
        "Donepezil", "Memantine", "Sumatriptan", "Zolpidem",
        // Vitamins, minerals, nutrition
        "Vitamin B1", "Vitamin B6", "Vitamin B12", "Vitamin C", "Vitamin D3", "Vitamin E",
        "Vitamin K1", "Folic Acid", "Ferrous Sulfate", "Ferrous Fumarate", "Iron + Folic Acid",
        "Calcium + Vitamin D3", "Zinc", "Multivitamin", "Multimineral", "ORS", "Thiamine + Pyridoxine + Cobalamin",
        "Amino Acid", "Albumin", "Dextrose", "Normal Saline", "Ringer's Lactate", "Plasma Expander",
        // Dermatology, eye, ENT, urology, others
        "Povidone Iodine", "Chlorhexidine", "Hydrogen Peroxide", "Silver Sulfadiazine",
        "Benzoic Acid + Salicylic Acid", "Clobetasol Propionate", "Mometasone Furoate",
        "Hydroquinone", "Tretinoin", "Adapalene", "Calcipotriol", "Coal Tar",
        "Timolol Maleate", "Latanoprost", "Moxifloxacin Eye Drops", "Ciprofloxacin Eye Drops",
        "Dexamethasone Eye Drops", "Carboxymethylcellulose Eye Drops", "Fluorometholone Eye Drops",
        "Tamsulosin", "Finasteride", "Sildenafil", "Tadalafil", "Solifenacin", "Oxybutynin",
        "Allopurinol", "Colchicine", "Febuxostat", "Orlistat", "Nicotine",
        "Mesalazine", "Sulfasalazine", "Methotrexate", "Hydroxychloroquine", "Azathioprine",
        "Tacrolimus", "Cyclosporine", "Mycophenolate Mofetil", "Rituximab", "Trastuzumab",
        "Imatinib", "Tamoxifen", "Letrozole", "Carboplatin", "Cisplatin", "Paclitaxel",
        "Doxorubicin", "Cyclophosphamide", "Methionine", "L-Carnitine", "Coenzyme Q10",
        "Collagen", "Glucosamine", "Probiotics"
    ).distinct()

    val dosageForms: List<String> = listOf(
        "Tablet", "Caplet", "Chewable Tablet", "Dispersible Tablet", "Sublingual Tablet",
        "Effervescent Tablet", "Extended Release Tablet", "Delayed Release Tablet",
        "Enteric Coated Tablet", "Film Coated Tablet", "Capsule", "Softgel Capsule",
        "Syrup", "Suspension", "Elixir", "Solution", "Oral Powder", "Dry Syrup",
        "Injection", "IV Infusion", "IM Injection", "SC Injection", "Prefilled Syringe",
        "Insulin Pen", "Insulin Cartridge", "Eye Drops", "Eye Ointment", "Eye Suspension",
        "Ear Drops", "Nasal Drops", "Nasal Spray", "Inhaler", "Nebulizer Solution", "Rotacap",
        "Cream", "Ointment", "Gel", "Lotion", "Paste", "Shampoo", "Foam", "Soap",
        "Suppository", "Pessary", "Powder", "Sachet", "Granules", "Mouth Wash", "Throat Paint",
        "Enema", "Patch", "Implant", "Vaccine", "Dialysis Solution", "Diagnostic Kit",
        "Medical Device", "Ayurvedic / Herbal", "Unani", "Homeopathic", "Other"
    ).distinct()

    val categories: List<String> = listOf(
        "Analgesic", "Antipyretic", "NSAID", "Opioid Analgesic",
        "Antibiotic", "Beta-lactam Antibiotic", "Cephalosporin", "Macrolide Antibiotic",
        "Fluoroquinolone", "Aminoglycoside", "Antitubercular", "Antifungal", "Antiviral",
        "Antimalarial", "Anthelmintic", "Antiprotozoal", "Antiseptic & Disinfectant",
        "Anti-ulcerant", "Proton Pump Inhibitor", "H2 Receptor Antagonist", "Antacid", "Antiemetic",
        "Antispasmodic", "Antidiarrheal", "Laxative", "Antihaemorrhoidal",
        "Cardiovascular", "Antihypertensive", "ACE Inhibitor", "ARB", "Beta Blocker",
        "Calcium Channel Blocker", "Diuretic", "Anti-anginal", "Anticoagulant", "Antiplatelet",
        "Lipid Lowering", "Statin", "Antidiabetic", "Oral Hypoglycemic", "Insulin",
        "Thyroid Hormone", "Antithyroid", "Corticosteroid", "Antihistamine",
        "Respiratory", "Bronchodilator", "Antiasthmatic", "Cough & Cold", "Expectorant",
        "Nasal Decongestant", "CNS", "Antidepressant", "Antipsychotic", "Antianxiety",
        "Antiepileptic", "Sedative & Hypnotic", "Antiparkinsonian", "Muscle Relaxant",
        "Vitamin & Mineral", "Calcium Supplement", "Iron Supplement", "Multivitamin",
        "Nutritional Supplement", "Electrolyte", "ORS", "Haematinic", "Hormone", "Contraceptive",
        "Gynecological", "Obstetric", "Dermatological", "Topical Steroid", "Antiscabies",
        "Anti-acne", "Ophthalmic", "Otic", "ENT", "Urological", "Nephrology", "Oncology",
        "Immunosuppressant", "Vaccine", "Immunoglobulin", "Antiallergic", "Antigout",
        "Anti-obesity", "Smoking Cessation", "Anesthetic", "Surgical & Dressing", "Antidote",
        "Chelating Agent", "Plasma Expander", "Dialysis", "Diagnostic", "Nutraceutical",
        "Ayurvedic / Herbal", "Unani", "Homeopathic", "Other"
    ).distinct()

    val schedules: List<String> = listOf("OTC", "PRESCRIPTION_ONLY", "ANTIBIOTIC", "NARCOTIC")

    val storageOptions: List<String> = listOf(
        "Below 30°C", "Below 25°C", "15-25°C (Room Temperature)", "2-8°C (Cold Chain)",
        "Below -20°C (Frozen)", "Cool & Dry Place", "Protect from Light", "Protect from Moisture"
    ).distinct()

    fun scheduleLabel(s: String): String = when (s) {
        "OTC" -> "OTC (ওভার দ্য কাউন্টার)"
        "PRESCRIPTION_ONLY" -> "প্রেসক্রিপশন আবশ্যক"
        "ANTIBIOTIC" -> "অ্যান্টিবায়োটিক"
        "NARCOTIC" -> "নারকোটিক"
        else -> s
    }

    /** Merge saved values with the built-in list so user-entered names stay selectable next time. */
    fun merged(base: List<String>, saved: List<String>): List<String> =
        (base + saved.map { it.trim() }.filter { it.isNotEmpty() }).distinct()
}
