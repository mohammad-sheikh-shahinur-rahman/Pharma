package com.itamadersomajinc.pharmapos.domain.validation

/** Form validation rules ported 1:1 from the original React screens. */
object Validators {
    const val DEFAULT_PIN = "1234"
    private val defaultPasswords = setOf("pharmapos2026", "boribox2026", "admin")

    /** True for the legacy shared passwords that are still accepted at login. */
    fun isDefaultPassword(entered: String): Boolean = entered in defaultPasswords

    // --- Onboarding step 1: pharmacy profile ---
    fun validatePharmacyStep(
        pharmacyName: String,
        drugLicenseNo: String,
        phone: String
    ): String? = when {
        pharmacyName.isBlank() -> "অনুগ্রহ করে ফার্মেসির নাম লিখুন।"
        drugLicenseNo.isBlank() -> "ড্রাগ লাইসেন্স নম্বর আবশ্যক।"
        phone.isBlank() -> "ফার্মেসির যোগাযোগের মোবাইল নম্বর দিন।"
        else -> null
    }

    // --- Onboarding step 2: super admin ---
    fun validateAdminStep(
        adminName: String,
        username: String,
        password: String,
        confirmPassword: String,
        pin: String
    ): String? = when {
        adminName.isBlank() -> "সুপার এডমিনের পুরো নাম লিখুন।"
        username.trim().length < 3 -> "ব্যবহারকারী নাম কমপক্ষে ৩ অক্ষরের হতে হবে।"
        password.length < 6 -> "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
        password != confirmPassword -> "পাসওয়ার্ড দুটি হুবহু মিলছে না!"
        pin.length != 4 || !pin.all { it.isDigit() } ->
            "ক্যাশ কাউন্টার আনলকের জন্য ৪-সংখ্যার সঠিক কুইক পিন দিন (যেমন: 1234)।"
        else -> null
    }

    // --- Login: PIN or default password ---
    fun isValidLoginCredential(entered: String, userPin: String?): Boolean {
        val validPin = userPin?.ifBlank { DEFAULT_PIN } ?: DEFAULT_PIN
        return entered == validPin || entered in defaultPasswords
    }

    const val LOGIN_ERROR = "ভুল পিন বা পাসওয়ার্ড! অনুগ্রহ করে পুনরায় চেষ্টা করুন। (ডিফল্ট পিন: 1234)"

    // --- Logo upload ---
    fun validateLogo(fileSizeBytes: Long, mimeType: String?): String? = when {
        mimeType == null || !mimeType.startsWith("image/") ->
            "অনুগ্রহ করে শুধুমাত্র ছবি ফাইল (PNG, JPG, WebP) আপলোড করুন।"
        fileSizeBytes > 2 * 1024 * 1024 -> "ছবির সাইজ সর্বোচ্চ ২ মেগাবাইট হতে পারবে।"
        else -> null
    }

    // --- Add batch ---
    fun validateBatch(batchNumber: String, expiryDate: String, totalPieces: Int): String? = when {
        batchNumber.isBlank() -> "ব্যাচ নম্বর দেওয়া বাধ্যতামূলক (FEFO ট্র্যাকিংয়ের জন্য)।"
        expiryDate.isBlank() -> "মেয়াদোত্তীর্ণের তারিখ দেওয়া বাধ্যতামূলক।"
        totalPieces <= 0 -> "স্টকের পরিমাণ শূন্যের চেয়ে বেশি হতে হবে।"
        else -> null
    }

    // --- Add product ---
    fun validateProduct(
        brandName: String,
        genericName: String,
        dgdaDarNumber: String,
        includeInitialBatch: Boolean,
        initialBatchNumber: String,
        initialExpiryDate: String
    ): String? = when {
        brandName.isBlank() -> "ওষুধের ব্র্যান্ডের নাম দেওয়া আবশ্যক।"
        genericName.isBlank() -> "জেনেরিক নাম দেওয়া আবশ্যক।"
        dgdaDarNumber.isBlank() || dgdaDarNumber.trim() == "DAR-" ->
            "ডিজিডিএ রেজিস্ট্রেশন নম্বর (DAR No) দেওয়া আবশ্যক।"
        includeInitialBatch && (initialBatchNumber.isBlank() || initialExpiryDate.isBlank()) ->
            "প্রাথমিক স্টক ব্যাচের জন্য ব্যাচ নম্বর ও মেয়াদোত্তীর্ণের তারিখ আবশ্যক (FEFO)।"
        else -> null
    }

    // --- Add expense ---
    fun validateExpense(title: String, amount: Double?): String? = when {
        title.isBlank() -> "অনুগ্রহ করে খরচের বিবরণ বা শিরোনাম লিখুন"
        amount == null || amount <= 0 -> "সঠিক খরচের পরিমাণ (টাকা) উল্লেখ করুন"
        else -> null
    }

    // --- Cashier closing ---
    fun validateClosing(actualCash: Double?): String? =
        if (actualCash == null) "অনুগ্রহ করে ড্রয়ারে থাকা বাস্তব গণনাকৃত ক্যাশের পরিমাণ লিখুন" else null

    // --- Supplier payment / customer due ---
    fun validateSupplierPayment(amount: Double?, dueAmount: Double): String? = when {
        amount == null || amount <= 0 -> "পরিশোধের টাকার পরিমাণ দিন"
        amount > dueAmount -> "বকেয়া টাকার (৳ ${"%.2f".format(dueAmount)}) চেয়ে বেশি দেওয়া সম্ভব নয়"
        else -> null
    }

    fun validateCustomerDueCollection(amount: Double?, dueAmount: Double): String? = when {
        amount == null || amount <= 0 -> "আদায়ের টাকার পরিমাণ লিখুন"
        amount > dueAmount -> "বকেয়া বাকি টাকার (৳ ${"%.2f".format(dueAmount)}) চেয়ে বেশি আদায় সম্ভব নয়"
        else -> null
    }

    // --- Add user ---
    fun validateNewUser(name: String, username: String): String? = when {
        name.isBlank() -> "পুরো নাম দেওয়া আবশ্যক।"
        username.isBlank() -> "ইউজারনেম দেওয়া আবশ্যক।"
        else -> null
    }

    // --- Profile ---
    fun validateProfile(name: String, drugLicenseNo: String): String? = when {
        name.isBlank() -> "ফার্মেসির নাম আবশ্যক।"
        drugLicenseNo.isBlank() -> "ড্রাগ লাইসেন্স নম্বর আবশ্যক।"
        else -> null
    }
}
