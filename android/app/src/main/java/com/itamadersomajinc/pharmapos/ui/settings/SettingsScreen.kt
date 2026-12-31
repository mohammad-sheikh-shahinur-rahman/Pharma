package com.itamadersomajinc.pharmapos.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SmsGatewayConfig
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.ErrorBanner
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.KeyValueRow
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.fmtAmount
import com.itamadersomajinc.pharmapos.ui.components.taka
import com.itamadersomajinc.pharmapos.ui.theme.Amber50
import com.itamadersomajinc.pharmapos.ui.theme.Amber700
import com.itamadersomajinc.pharmapos.ui.theme.Green50
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Indigo50
import com.itamadersomajinc.pharmapos.ui.theme.Indigo700
import com.itamadersomajinc.pharmapos.ui.theme.Navy50
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Rose50
import com.itamadersomajinc.pharmapos.ui.theme.Rose700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate500

private data class RbacRow(val feature: String, val admin: Boolean, val cashier: Boolean)

private val rbacRows = listOf(
    RbacRow("ড্যাশবোর্ড", true, true),
    RbacRow("বিক্রয় কাউন্টার (POS)", true, true),
    RbacRow("মজুদ ও ব্যাচ ব্যবস্থাপনা", true, true),
    RbacRow("হিসাব ও খতিয়ান", true, true),
    RbacRow("লাভ-ক্ষতি (P&L) বিবরণী", true, false),
    RbacRow("DGDA অ্যান্টিবায়োটিক খাতা", true, true),
    RbacRow("সেটিংস ও কনফিগারেশন", true, false),
    RbacRow("ব্যবহারকারী ব্যবস্থাপনা", true, false),
    RbacRow("ব্যাকআপ ও CRDT সিঙ্ক", true, false)
)

@Composable
fun SettingsScreen(
    currentUser: AppUser,
    themeMode: String,
    onSwitchRole: () -> Unit,
    onLogout: () -> Unit,
    onRerunOnboarding: () -> Unit,
    onSetTheme: (String) -> Unit,
    onMessage: (String, Boolean) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddUser by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsTab.entries.forEach { tab -> SelectChip(tab.label, state.tab == tab, { viewModel.setTab(tab) }) }
        }

        state.message?.let { message ->
            val isError = state.messageIsError
            InfoBanner(message, if (isError) BadgePalette(Rose50, Rose700) else BadgePalette(Green50, Green700))
            androidx.compose.runtime.LaunchedEffect(message, isError) { onMessage(message, isError) }
        }

        when (state.tab) {
            SettingsTab.PROFILE -> ProfileTab(
                profile = state.profile,
                themeMode = themeMode,
                currentUser = currentUser,
                onSave = { viewModel.saveProfile(it) },
                onSetTheme = onSetTheme,
                onRerunOnboarding = onRerunOnboarding,
                onLogout = onLogout
            )
            SettingsTab.USERS -> UsersTab(
                users = state.users,
                currentUser = currentUser,
                onAddUser = { showAddUser = true },
                onSwitchRole = onSwitchRole,
                onLogout = onLogout
            )
            SettingsTab.SMS -> SmsTab(
                config = state.smsConfig,
                logs = state.smsLogs,
                isBusy = state.isBusy,
                pharmacyName = state.profile.pharmacy_name,
                onSave = { viewModel.saveSmsConfig(it) },
                onTestSms = { phone, template -> viewModel.sendTestSms(phone, template) }
            )
            SettingsTab.BACKUP -> BackupTab(
                config = state.backupConfig,
                history = state.backupHistory,
                isBusy = state.isBusy,
                onEncryption = { viewModel.setEncryption(it) },
                onGoogleConnect = { url, secret -> viewModel.connectGoogleDrive(url, secret) },
                onGoogleDisconnect = { viewModel.disconnectGoogleDrive() },
                onBackup = { viewModel.runBackup() }
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showAddUser) {
        AddUserDialog(
            onDismiss = { showAddUser = false },
            onSave = { name, username, role, phone, pin ->
                viewModel.addUser(name, username, role, phone, pin)
                showAddUser = false
            }
        )
    }
}

@Composable
private fun ProfileTab(
    profile: PharmacyProfile,
    themeMode: String,
    currentUser: AppUser,
    onSave: (PharmacyProfile) -> Unit,
    onSetTheme: (String) -> Unit,
    onRerunOnboarding: () -> Unit,
    onLogout: () -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile.pharmacy_name) }
    var owner by remember(profile) { mutableStateOf(profile.owner_name) }
    var license by remember(profile) { mutableStateOf(profile.drug_license_no) }
    var trade by remember(profile) { mutableStateOf(profile.trade_license_no) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var paper by remember(profile) { mutableStateOf(profile.printer_paper_width) }
    var error by remember { mutableStateOf<String?>(null) }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ফার্মেসি প্রোফাইল", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            error?.let { ErrorBanner(it) }
            AppTextField(name, { name = it }, "ফার্মেসির নাম", required = true)
            AppTextField(owner, { owner = it }, "মালিকের নাম", required = false)
            AppTextField(license, { license = it }, "ড্রাগ লাইসেন্স নম্বর", required = true)
            AppTextField(trade, { trade = it }, "ট্রেড লাইসেন্স নম্বর", required = false)
            AppTextField(address, { address = it }, "ঠিকানা", singleLine = false, required = false)
            AppTextField(phone, { phone = it }, "মোবাইল নম্বর", keyboardType = KeyboardType.Phone, required = false)
            AppTextField(email, { email = it }, "ইমেইল", keyboardType = KeyboardType.Email, required = false)
            Text("থার্মাল প্রিন্টার পেপার প্রস্থ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectChip("৫৮ মিমি", paper == "58mm", { paper = "58mm" })
                SelectChip("৮০ মিমি", paper == "80mm", { paper = "80mm" })
            }
            AppButton(
                "প্রোফাইল সংরক্ষণ করুন",
                {
                    val err = Validators.validateProfile(name, license)
                    if (err != null) error = err else {
                        error = null
                        onSave(
                            profile.copy(
                                pharmacy_name = name.trim(), owner_name = owner.trim(),
                                drug_license_no = license.trim(), trade_license_no = trade.trim(),
                                address = address.trim(), phone = phone.trim(), email = email.trim(),
                                printer_paper_width = paper
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 44.dp
            )
        }
    }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("থিম (Light / Dark)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("system" to "সিস্টেম", "light" to "লাইট", "dark" to "ডার্ক").forEach { (id, label) ->
                    SelectChip(label, themeMode == id, { onSetTheme(id) })
                }
            }
            Text("নির্বাচিত থিম সাথে সাথে প্রয়োগ হয় এবং DataStore-এ সংরক্ষিত থাকে।", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("লগইনকৃত ব্যবহারকারী", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            KeyValueRow("নাম", currentUser.name)
            KeyValueRow("ইউজারনেম", currentUser.username)
            KeyValueRow("ভূমিকা", if (currentUser.isSuperAdmin) "সুপার এডমিন" else "ক্যাশিয়ার")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    "ওনবোর্ডিং পুনরায় চালান",
                    onRerunOnboarding,
                    icon = Icons.Default.Refresh,
                    containerColor = Amber50,
                    contentColor = com.itamadersomajinc.pharmapos.ui.components.warningColor(),
                    modifier = Modifier.weight(1f),
                    minHeight = 42.dp
                )
                AppButton(
                    "লগআউট",
                    onLogout,
                    icon = Icons.Default.Logout,
                    containerColor = Rose50,
                    contentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                    minHeight = 42.dp
                )
            }
            Text(
                "PharmaPOS v${SeedData.APP_VERSION} · Pharmacy Management & POS System\nPharmacy • POS • Possibilities · IT Amadersomaj Inc",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UsersTab(
    users: List<AppUser>,
    currentUser: AppUser,
    onAddUser: () -> Unit,
    onSwitchRole: () -> Unit,
    onLogout: () -> Unit
) {
    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.width(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("ভূমিকা ও অনুমতি ম্যাট্রিক্স (RBAC)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth()) {
                Text("মডিউল", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("সুপার এডমিন", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(76.dp))
                Text("ক্যাশিয়ার", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(60.dp))
            }
            rbacRows.forEach { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.feature, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(if (row.admin) "✓ সম্পূর্ণ" else "✗", fontSize = 11.sp, color = if (row.admin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, modifier = Modifier.width(76.dp))
                    Text(if (row.cashier) "✓ সীমিত" else "✗ নিষিদ্ধ", fontSize = 11.sp, color = if (row.cashier) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, modifier = Modifier.width(60.dp))
                }
            }
        }
    }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ব্যবহারকারী তালিকা (${bn(users.size)})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                AppButton("নতুন ব্যবহারকারী", onAddUser, icon = Icons.Default.Add, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, minHeight = 36.dp)
            }
            users.forEach { user ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(user.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Badge(
                            if (user.isSuperAdmin) "সুপার এডমিন" else "ক্যাশিয়ার",
                            if (user.isSuperAdmin) BadgePalette(Indigo50, Indigo700) else BadgePalette(Green50, Green700)
                        )
                    }
                    Text(
                        "ইউজারনেম: ${user.username} · পিন: ${if (com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.isHashed(user.pin)) "সেট (Argon2id হ্যাশড)" else user.pin.ifBlank { Validators.DEFAULT_PIN }} · মোবাইল: ${user.phone.ifBlank { "—" }}",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace
                    )
                    Text("যোগদান: ${bn(user.created_at)} · অবস্থা: ${user.status}${if (user.id == currentUser.id) " · বর্তমান ব্যবহারকারী" else ""}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    if (currentUser.isSuperAdmin) "ক্যাশিয়ার ভূমিকায় যান" else "এডমিন ভূমিকায় যান",
                    onSwitchRole,
                    modifier = Modifier.weight(1f),
                    minHeight = 42.dp
                )
                AppButton("লগআউট", onLogout, icon = Icons.Default.Logout, containerColor = Rose50, contentColor = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f), minHeight = 42.dp)
            }
        }
    }
}

@Composable
private fun AddUserDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, username: String, role: String, phone: String, pin: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("CASHIER") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("1234") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ব্যবহারকারী যোগ করুন", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it) }
                AppTextField(name, { name = it }, "পুরো নাম", required = true)
                AppTextField(username, { username = it.filter { c -> !c.isWhitespace() } }, "ইউজারনেম", required = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip("ক্যাশিয়ার", role == "CASHIER", { role = "CASHIER" })
                    SelectChip("সুপার এডমিন", role == "SUPER_ADMIN", { role = "SUPER_ADMIN" })
                }
                AppTextField(phone, { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) }, "মোবাইল নম্বর", keyboardType = KeyboardType.Phone, required = false)
                AppTextField(
                    pin, { v -> pin = v.filter { it.isDigit() }.take(4) }, "৪-সংখ্যার কুইক পিন", keyboardType = KeyboardType.NumberPassword,
                    visualTransformation = PasswordVisualTransformation(), required = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val err = Validators.validateNewUser(name, username)
                    ?: if (pin.length != 4) "৪-সংখ্যার পিন দিন (ডিফল্ট 1234)।" else null
                if (err != null) error = err else onSave(name, username, role, phone, pin)
            }) { Text("যোগ করুন", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
private fun SmsTab(
    config: SmsGatewayConfig,
    logs: List<com.itamadersomajinc.pharmapos.domain.model.SmsLogEntry>,
    isBusy: Boolean,
    pharmacyName: String,
    onSave: (SmsGatewayConfig) -> Unit,
    onTestSms: (String, String) -> Unit
) {
    var provider by remember(config) { mutableStateOf(config.provider) }
    var token by remember(config) { mutableStateOf(config.api_token) }
    var senderId by remember(config) { mutableStateOf(config.sender_id) }
    var endpoint by remember(config) { mutableStateOf(config.endpoint_url) }
    var enabled by remember(config) { mutableStateOf(config.is_enabled) }
    val balance = config.balance

    var testPhone by remember { mutableStateOf("") }
    var templateType by remember { mutableStateOf("due") }
    var testError by remember { mutableStateOf<String?>(null) }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("এসএমএস গেটওয়ে কনফিগারেশন", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Badge("ব্যালেন্স: ${taka(balance)}", BadgePalette(Navy50, Navy700))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("GREENWEB" to "GreenWeb", "GOTISMS" to "GoTISMS", "SSL_WIRELESS" to "SSL Wireless").forEach { (id, label) ->
                    SelectChip(label, provider == id, { provider = id })
                }
            }
            AppTextField(token, { token = it }, "API টোকেন / কী", visualTransformation = PasswordVisualTransformation(), required = false)
            AppTextField(senderId, { senderId = it }, "সেন্ডার আইডি", required = false)
            AppTextField(endpoint, { endpoint = it }, "এন্ডপয়েন্ট URL", required = false)
            SelectChip(if (enabled) "✓ গেটওয়ে সক্রিয়" else "গেটওয়ে নিষ্ক্রিয়", enabled, { enabled = !enabled })
            Text("ডিফল্ট টেমপ্লেট (বকেয়া রিমাইন্ডার): ${config.due_reminder_template}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppButton(
                "কনফিগারেশন সংরক্ষণ করুন",
                { onSave(config.copy(provider = provider, api_token = token.trim(), sender_id = senderId.trim(), endpoint_url = endpoint.trim(), is_enabled = enabled)) },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 44.dp
            )
        }
    }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("পরীক্ষামূলক এসএমএস পাঠান", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            testError?.let { ErrorBanner(it) }
            AppTextField(testPhone, { testPhone = it.filter { c -> c.isDigit() || c == '+' }.take(15) }, "গ্রাহকের মোবাইল নম্বর", placeholder = "01712345678", keyboardType = KeyboardType.Phone, required = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectChip("বকেয়া রিমাইন্ডার", templateType == "due", { templateType = "due" })
                SelectChip("কম স্টক সতর্কতা", templateType == "low", { templateType = "low" })
            }
            AppButton(
                if (isBusy) "পাঠানো হচ্ছে..." else "পরীক্ষামূলক এসএমএস পাঠান (৳ ০.৩৫ কর্তন)",
                {
                    if (testPhone.isBlank()) testError = "মোবাইল নম্বর দিন"
                    else {
                        testError = null
                        val template = if (templateType == "due") config.due_reminder_template else config.low_stock_alert_template
                        onTestSms(testPhone.trim(), template)
                    }
                },
                enabled = !isBusy,
                containerColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 44.dp
            )
            Text("ফার্মেসি: ${pharmacyName.ifBlank { "ফার্মাপিওস" }} · নেটওয়ার্ক না থাকলে মেসেজ লোকালি কিউ হবে (অফলাইন ফলব্যাক)।", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    PharmaCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("এসএমএস লগ (${bn(logs.size)})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (logs.isEmpty()) Text("এখনো কোনো এসএমএস পাঠানো হয়নি।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            logs.take(15).forEach { log ->
                Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${log.recipient_name} · ${log.recipient_phone}", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Badge(log.status, if (log.status == "SENT") BadgePalette(Green50, Green700) else BadgePalette(Rose50, Rose700))
                    }
                    Text(log.message, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    Text("${log.provider} · ${log.sent_at.take(19).replace("T", " ")} · ${log.response_code ?: ""}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun BackupTab(
    config: BackupConfig,
    history: List<com.itamadersomajinc.pharmapos.domain.model.BackupSnapshot>,
    isBusy: Boolean,
    onEncryption: (Boolean) -> Unit,
    onGoogleConnect: (String, String) -> Unit,
    onGoogleDisconnect: () -> Unit,
    onBackup: () -> Unit
) {
    var driveUrl by remember(config.drive_web_app_url) { mutableStateOf(config.drive_web_app_url) }
    var driveSecret by remember(config.drive_shared_secret) { mutableStateOf(config.drive_shared_secret) }

    PharmaCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.width(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("ব্যাকআপ কনফিগারেশন", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            KeyValueRow("শেষ ব্যাকআপ", config.last_backup_time.ifBlank { "এখনো হয়নি" })
            KeyValueRow("ফ্রিকোয়েন্সি", "দৈনিক (WorkManager স্বয়ংক্রিয়)")
            KeyValueRow("এনক্রিপশন", config.encryption_algorithm)
            SelectChip(if (config.encryption_enabled) "✓ AES-256-GCM এনক্রিপশন চালু" else "এনক্রিপশন বন্ধ", config.encryption_enabled, { onEncryption(!config.encryption_enabled) })
            Spacer(Modifier.height(2.dp))
            Text("গুগল ড্রাইভ অটো-ব্যাকআপ (Apps Script ওয়েব অ্যাপ)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            InfoBanner(
                if (config.is_google_connected)
                    "সংযুক্ত: প্রতিটি ব্যাকআপের এনক্রিপ্টেড কপি আপনার গুগল ড্রাইভের \"${config.drive_folder_name}\" ফোল্ডারে আপলোড হবে।"
                else
                    "একবার আপনার গুগল ড্রাইভে Apps Script ওয়েব অ্যাপ বসিয়ে URL ও সিক্রেট এখানে দিন। সেটআপ কোড README-এর \"গুগল ড্রাইভ ব্যাকআপ\" অংশে আছে।",
                if (config.is_google_connected) BadgePalette(Green50, Green700) else BadgePalette(Indigo50, Indigo700)
            )
            AppTextField(driveUrl, { driveUrl = it }, "Apps Script ওয়েব অ্যাপ URL", placeholder = "https://script.google.com/macros/s/.../exec", enabled = !config.is_google_connected, required = false, keyboardType = KeyboardType.Uri)
            AppTextField(
                driveSecret, { driveSecret = it }, "শেয়ার্ড সিক্রেট (ঐচ্ছিক)", enabled = !config.is_google_connected, required = false,
                visualTransformation = PasswordVisualTransformation()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AppButton(
                    if (config.is_google_connected) "সংযোগ যাচাই করুন" else "সংযুক্ত করুন ও যাচাই করুন",
                    { onGoogleConnect(driveUrl, driveSecret) },
                    enabled = !isBusy && driveUrl.isNotBlank(),
                    minHeight = 40.dp
                )
                if (config.is_google_connected) {
                    SelectChip("বিচ্ছিন্ন করুন", false, onGoogleDisconnect)
                }
            }
            AppButton(
                if (isBusy) "ব্যাকআপ হচ্ছে..." else "এখনই ব্যাকআপ করুন",
                onBackup,
                enabled = !isBusy,
                icon = Icons.Default.Storage,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 44.dp
            )
            Text("ব্যাকআপে সম্পূর্ণ ডেটাবেজ JSON স্ন্যাপশট (ফার্মেসি প্রোফাইল, ওষুধ, ব্যাচ, বিক্রয়, খরচ, বকেয়া, ক্লোজিং, ব্যবহারকারী) অন্তর্ভুক্ত থাকে।", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    PharmaCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ব্যাকআপ ইতিহাস (${bn(history.size)})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (history.isEmpty()) Text("এখনো কোনো ব্যাকআপ নেই।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            history.take(10).forEach { b ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(b.filename, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("${b.created_at} · ${bn(b.size_kb)} KB · ${if (b.storage_type == "GOOGLE_DRIVE") "Google Drive" else "লোকাল"}${if (b.is_encrypted) " · এনক্রিপ্টেড" else ""}${if (!b.drive_file_id.isNullOrBlank()) " · ফাইল আইডি: ${b.drive_file_id}" else ""}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Badge(
                        if (b.status == "SUCCESS") "সফল" else "ব্যর্থ",
                        if (b.status == "SUCCESS") BadgePalette(Green50, Green700) else BadgePalette(Rose50, Rose700)
                    )
                }
            }
        }
    }
}

@Suppress("unused")
private fun unusedFmt(v: Double): String = fmtAmount(v)
