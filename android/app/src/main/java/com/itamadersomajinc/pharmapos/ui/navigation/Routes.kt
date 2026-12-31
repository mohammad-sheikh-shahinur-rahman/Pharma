package com.itamadersomajinc.pharmapos.ui.navigation

object Routes {
    const val DASHBOARD = "dashboard"
    const val POS = "pos"
    const val INVENTORY = "inventory"
    const val ACCOUNTS = "accounts"
    const val DGDA = "dgda"
    const val SYNC = "sync"
    const val SETTINGS = "settings"
    const val DOCS = "docs"
    const val MOBILE_POS = "mobilepos"

    val bottomTabs = listOf(DASHBOARD, POS, INVENTORY, ACCOUNTS)
    val moreTabs = listOf(DGDA, SYNC, SETTINGS, DOCS)

    fun title(route: String?): String = when (route) {
        DASHBOARD -> "ড্যাশবোর্ড"
        POS -> "বিক্রয়"
        INVENTORY -> "মজুদ"
        ACCOUNTS -> "হিসাব"
        DGDA -> "রেজিস্টার"
        SYNC -> "সিঙ্ক"
        SETTINGS -> "সেটিংস"
        DOCS -> "ডকুমেন্টস"
        MOBILE_POS -> "মোবাইল কাউন্টার"
        else -> "ড্যাশবোর্ড"
    }
}
