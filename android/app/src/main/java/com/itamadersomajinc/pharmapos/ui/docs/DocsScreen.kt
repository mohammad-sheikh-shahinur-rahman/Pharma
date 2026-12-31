package com.itamadersomajinc.pharmapos.ui.docs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.theme.Green50
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Indigo50
import com.itamadersomajinc.pharmapos.ui.theme.Indigo700
import com.itamadersomajinc.pharmapos.ui.theme.Navy50
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate500

private data class DocSection(val title: String, val lines: List<String>)

private val sections = listOf(
    DocSection(
        "১. প্ল্যাটফর্ম ও আর্কিটেকচার",
        listOf(
            "Kotlin + Jetpack Compose (Material 3 Expressive) দিয়ে সম্পূর্ণ নেটিভ UI — কোনো WebView, HTML, CSS বা JavaScript নেই।",
            "MVVM + Clean Architecture: ui → ViewModel → domain (model/engine/validation/repository) → data (Room/DataStore/Backup)।",
            "Hilt ডিপেন্ডেন্সি ইনজেকশন, Kotlin Coroutines + Flow, Navigation Compose, DataStore, WorkManager।",
            "ন্যূনতম Android 8.0 (API 26), টার্গেট API 35; ফোন ও ট্যাবের সব সাইজে রেসপন্সিভ লেআউট।"
        )
    ),
    DocSection(
        "২. অফলাইন-ফার্স্ট ডেটা",
        listOf(
            "Room ডেটাবেজ: products, batches, sales, expenses, supplier_bills, customer_dues, cashier_closings, users, sms_logs, backup_history, crdt_log + settings + meta।",
            "পুরোনো Tauri SQLite (pharmapos.db) ডেটা প্রথম চালুতে নিরাপদে ইমপোর্ট হয় (LegacyDataMigrator)।",
            "প্রতিটি পরিবর্তন Hybrid Logical Clock (HLC) সহ CRDT লগে সংরক্ষিত হয়।",
            "বিক্রয় একটি ট্রানজেকশনে সম্পন্ন হয়: ইনভয়েস সংরক্ষণ → FEFO ব্যাচ থেকে স্টক বিয়োগ → বাকি থাকলে গ্রাহক বকেয়া তৈরি → CRDT লগ।"
        )
    ),
    DocSection(
        "৩. ফার্মেসি বিজনেস লজিক",
        listOf(
            "মাল্টি-লেভেল ইউনিট: বক্স ⇄ পাতা ⇄ পিস (UnitCalculator); FEFO অ্যালোকেশন ও মেয়াদ বিশ্লেষণ (≤৩০ দিন জরুরি, ≤৯০ দিন সতর্কতা)।",
            "Trigram সার্চ ইঞ্জিন: ব্র্যান্ড, জেনেরিক, প্রস্তুতকারক, DAR ও বারকোড দিয়ে দ্রুত অনুসন্ধান।",
            "DGDA অ্যান্টিবায়োটিক খাতা: রোগী, ডাক্তার, BMDC ও ব্যাচসহ নিবন্ধন এবং CSV এক্সপোর্ট।",
            "হিসাব: দৈনিক বিক্রয় বিভাজন, লাভ-ক্ষতি (P&L), শীর্ষ বিক্রিত ওষুধ, ক্যাশ ক্লোজিং Z-রিপোর্ট, সাপ্লায়ার ও গ্রাহক বকেয়া খাতা।",
            "RBAC: সুপার এডমিন সব মডিউল দেখেন; ক্যাশিয়ারের জন্য P&L ও সেটিংসের সংবেদনশীল অংশ নিয়ন্ত্রিত।"
        )
    ),
    DocSection(
        "৪. থার্মাল প্রিন্টিং",
        listOf(
            "বাংলা মেমো ১-বিট বিটম্যাপে রেন্ডার করে ESC/POS Raster (GS v 0) কমান্ডে রূপান্তর করা হয়।",
            "৫৮ মিমি (৩৮৪ ডট) ও ৮০ মিমি (৫৭৬ ডট) সাপোর্ট; .bin ESC/POS, PNG ও PDF (সিস্টেম প্রিন্ট) এক্সপোর্ট।",
            "Z-রিপোর্ট টেক্সট প্রিভিউ, শেয়ার, টেক্সট সেভ ও প্রিন্ট সাপোর্ট করে।"
        )
    ),
    DocSection(
        "৫. ব্যাকআপ, সেশন ও নিরাপত্তা",
        listOf(
            "লোকাল ব্যাকআপ: সম্পূর্ণ ডেটাবেজ JSON স্ন্যাপশট AES-256-GCM (Android Keystore) দিয়ে এনক্রিপ্ট করে ফোনে ও Downloads/PharmaPOS ফোল্ডারে সংরক্ষণ।",
            "WorkManager দিয়ে প্রতিদিন স্বয়ংক্রিয় ব্যাকআপ শিডিউল করা হয়।",
            "সেশন, থিম ও সেটআপ ফ্ল্যাগ DataStore-এ সংরক্ষিত; পুরোনো ডিফল্ট পাসওয়ার্ড ও পিন লগইনে গ্রহণযোগ্য।",
            "গুগল ড্রাইভ কানেকশন শুধু কনফিগারেশন হিসেবে রাখা হয়েছে — প্রকৃত ক্লাউড আপলোড এই সংস্করণে নেই।"
        )
    ),
    DocSection(
        "৬. পরীক্ষা ও রিলিজ",
        listOf(
            "Unit Tests (JVM): ইউনিট ক্যালকুলেটর, FEFO, ট্রাইগ্রাম সার্চ, HLC, SMS গেটওয়ে, অ্যানালিটিক্স, ESC/POS, ফরম্যাটার, ভ্যালিডেটর, ViewModel।",
            "Database Tests (androidTest): Room ইন-মেমরি ডেটাবেজ ও বিক্রয়-ট্রানজেকশন যাচাই।",
            "Compose UI Tests ও Navigation Tests: স্ট্যাটলেস কম্পোজেবল ও NavHost রুট যাচাই।",
            "রিলিজ: স্বাক্ষরিত APK ও AAB GitHub Actions-এ বিল্ড ও যাচাই করে GitHub Release-এ প্রকাশ করা হয়।"
        )
    )
)

@Composable
fun DocsScreen() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("PharmaPOS · নেটিভ অ্যান্ড্রয়েড আর্কিটেকচার", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Pharmacy Management & POS System", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge("সংস্করণ ${bn(SeedData.APP_VERSION)}", BadgePalette(Navy50, Navy700))
                    Spacer(Modifier.width(6.dp))
                    Badge("Kotlin + Compose", BadgePalette(Green50, Green700))
                    Spacer(Modifier.width(6.dp))
                    Badge("অফলাইন-ফার্স্ট", BadgePalette(Indigo50, Indigo700))
                }
                Text("Pharmacy • POS • Possibilities", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("তৈরি ও রক্ষণাবেক্ষণ: IT Amadersomaj Inc", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        InfoBanner(
            "এই অ্যাপটি সম্পূর্ণ নেটিভ Kotlin + Jetpack Compose দিয়ে তৈরি। পুরোনো Tauri WebView, HTML/CSS/React/JavaScript ভিত্তিক UI সম্পূর্ণ বাদ দেওয়া হয়েছে।",
            BadgePalette(Green50, Green700)
        )

        sections.forEach { section ->
            PharmaCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(section.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    section.lines.forEach { line ->
                        Row(Modifier.fillMaxWidth()) {
                            Text("•", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text(line, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("বিল্ড ও রিলিজ", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Badge("v${SeedData.APP_VERSION}", BadgePalette(Slate100, Slate500))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
