package com.itamadersomajinc.pharmapos.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.data.backup.BackupManager
import com.itamadersomajinc.pharmapos.domain.engine.SmsGateway
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import com.itamadersomajinc.pharmapos.domain.model.BackupSnapshot
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SmsGatewayConfig
import com.itamadersomajinc.pharmapos.domain.model.SmsLogEntry
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

enum class SettingsTab(val label: String) {
    PROFILE("প্রোফাইল"), USERS("ব্যবহারকারী ও RBAC"), SMS("এসএমএস গেটওয়ে"), BACKUP("ব্যাকআপ")
}

data class SettingsUiState(
    val profile: PharmacyProfile = PharmacyProfile(),
    val users: List<AppUser> = emptyList(),
    val smsConfig: SmsGatewayConfig = SmsGatewayConfig(),
    val smsLogs: List<SmsLogEntry> = emptyList(),
    val backupConfig: BackupConfig = BackupConfig(),
    val backupHistory: List<BackupSnapshot> = emptyList(),
    val tab: SettingsTab = SettingsTab.PROFILE,
    val isBusy: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false
)

private data class SettingsJob(val isBusy: Boolean = false, val message: String? = null, val isError: Boolean = false)

private data class SettingsCore(
    val profile: PharmacyProfile,
    val users: List<AppUser>,
    val smsConfig: SmsGatewayConfig,
    val smsLogs: List<SmsLogEntry>,
    val backupConfig: BackupConfig
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: PharmaRepository,
    private val backupManager: BackupManager
) : ViewModel() {
    private val job = MutableStateFlow(SettingsJob())
    private val tabFlow = MutableStateFlow(SettingsTab.PROFILE)

    private val core = combine(
        repository.profile(),
        repository.users(),
        repository.smsConfig(),
        repository.smsLogs(),
        repository.backupConfig()
    ) { profile, users, smsConfig, smsLogs, backupConfig ->
        SettingsCore(profile, users, smsConfig, smsLogs, backupConfig)
    }

    val state: StateFlow<SettingsUiState> = combine(
        core, repository.backupHistory(), tabFlow, job
    ) { c, history, tab, j ->
        SettingsUiState(
            profile = c.profile,
            users = c.users,
            smsConfig = c.smsConfig,
            smsLogs = c.smsLogs.sortedByDescending { it.sent_at },
            backupConfig = c.backupConfig,
            backupHistory = history.sortedByDescending { it.created_at },
            tab = tab,
            isBusy = j.isBusy,
            message = j.message,
            messageIsError = j.isError
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    init {
        viewModelScope.launch { repository.ensureSeeded() }
    }

    fun setTab(tab: SettingsTab) {
        job.value = job.value.copy(message = null)
        tabFlow.value = tab
    }

    private fun notify(message: String, isError: Boolean = false) {
        job.value = job.value.copy(message = message, isError = isError)
    }

    fun saveProfile(profile: PharmacyProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            notify("ফার্মেসি প্রোফাইল সংরক্ষিত হয়েছে")
        }
    }

    fun addUser(name: String, username: String, role: String, phone: String, pin: String) {
        viewModelScope.launch {
            val existing = state.value.users
            if (existing.any { it.username.equals(username, ignoreCase = true) }) {
                notify("এই ইউজারনেম ইতিমধ্যে ব্যবহৃত হয়েছে", true)
                return@launch
            }
            val user = AppUser(
                id = "usr-${System.currentTimeMillis()}",
                name = name.trim(),
                username = username.trim().lowercase(),
                role = role,
                phone = phone.trim(),
                pin = com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher.hashIfNeeded(pin.ifBlank { "1234" }),
                status = "ACTIVE",
                created_at = java.time.LocalDate.now().toString()
            )
            repository.saveUser(user)
            notify("নতুন ব্যবহারকারী যোগ হয়েছে: ${user.name} (${user.username})")
        }
    }

    fun saveSmsConfig(config: SmsGatewayConfig) {
        viewModelScope.launch {
            repository.saveSmsConfig(config)
            notify("এসএমএস গেটওয়ে কনফিগারেশন সংরক্ষিত হয়েছে")
        }
    }

    fun sendTestSms(phone: String, template: String) {
        val config = state.value.smsConfig
        viewModelScope.launch {
            job.value = job.value.copy(isBusy = true)
            val message = SmsGateway.compileSmsTemplate(
                template,
                customerName = "পরীক্ষামূলক গ্রাহক",
                dueAmount = "৫০০",
                pharmacyName = state.value.profile.pharmacy_name.ifBlank { "ফার্মাপিওস" },
                invoiceNo = "TEST-001",
                date = java.time.LocalDate.now().toString()
            )
            val outcome = SmsGateway.sendSmsViaGateway(config, phone, message, "পরীক্ষামূলক গ্রাহক")
            repository.addSmsLog(outcome.logEntry)
            if (outcome.result.success) {
                val updated = config.copy(balance = maxOf(0.0, config.balance - 0.35))
                repository.saveSmsConfig(updated)
                job.value = SettingsJob(false, "${outcome.result.responseMessage ?: "এসএমএস সফল"} · ব্যালেন্স: ৳ ${"%.2f".format(updated.balance)} (৳ ০.৩৫ কর্তন)", false)
            } else {
                job.value = SettingsJob(false, outcome.result.error ?: "এসএমএস পাঠানো ব্যর্থ হয়েছে", true)
            }
        }
    }

    fun runBackup() {
        if (job.value.isBusy) return
        viewModelScope.launch {
            job.value = SettingsJob(true, "ব্যাকআপ তৈরি হচ্ছে...", false)
            runCatching { backupManager.createLocalSnapshot() }
                .onSuccess { s -> job.value = SettingsJob(false, "ব্যাকআপ সম্পন্ন: ${s.filename} (${s.size_kb} KB)", false) }
                .onFailure { e -> job.value = SettingsJob(false, "ব্যাকআপ ব্যর্থ: ${e.message}", true) }
        }
    }

    /** Tests the Apps Script Web App and turns on Google Drive upload when the ping succeeds. */
    fun connectGoogleDrive(url: String, secret: String) {
        val trimmedUrl = url.trim()
        if (!trimmedUrl.startsWith("https://")) {
            notify("সঠিক Apps Script ওয়েব অ্যাপ URL দিন (https:// দিয়ে শুরু হবে)", true)
            return
        }
        viewModelScope.launch {
            job.value = SettingsJob(true, "Google Drive সংযোগ পরীক্ষা করা হচ্ছে...", false)
            val candidate = state.value.backupConfig.copy(
                drive_web_app_url = trimmedUrl,
                drive_shared_secret = secret.trim()
            )
            val result = com.itamadersomajinc.pharmapos.domain.engine.GoogleDriveBackup.ping(candidate)
            if (result.success) {
                repository.saveBackupConfig(candidate.copy(is_google_connected = true, google_account_email = "Google Apps Script"))
                job.value = SettingsJob(false, "Google Drive সংযোগ সফল: ${result.message ?: "ঠিক আছে"}", false)
            } else {
                job.value = SettingsJob(false, "Google Drive সংযোগ ব্যর্থ: ${result.error ?: "অজানা ত্রুটি"}", true)
            }
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            repository.saveBackupConfig(state.value.backupConfig.copy(is_google_connected = false, google_account_email = ""))
            notify("Google Drive সংযোগ বিচ্ছিন্ন করা হয়েছে")
        }
    }

    fun setEncryption(enabled: Boolean) {
        val config = state.value.backupConfig.copy(encryption_enabled = enabled)
        viewModelScope.launch {
            repository.saveBackupConfig(config)
            notify(if (enabled) "AES-256-GCM এনক্রিপশন চালু করা হয়েছে" else "এনক্রিপশন বন্ধ করা হয়েছে")
        }
    }

    fun clearMessage() { job.value = job.value.copy(message = null) }
}

@Suppress("unused")
private fun isoNow(): String = Instant.now().toString()
