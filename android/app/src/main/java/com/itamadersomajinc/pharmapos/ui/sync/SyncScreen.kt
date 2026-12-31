package com.itamadersomajinc.pharmapos.ui.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.data.backup.BackupManager
import com.itamadersomajinc.pharmapos.domain.model.BackupConfig
import com.itamadersomajinc.pharmapos.domain.model.BackupSnapshot
import com.itamadersomajinc.pharmapos.domain.model.CRDTLogEntry
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.BadgePalette
import com.itamadersomajinc.pharmapos.ui.components.InfoBanner
import com.itamadersomajinc.pharmapos.ui.components.KeyValueRow
import com.itamadersomajinc.pharmapos.ui.components.MetricCard
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.bn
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SyncUiState(
    val crdtLog: List<CRDTLogEntry> = emptyList(),
    val backupConfig: BackupConfig = BackupConfig(),
    val backupHistory: List<BackupSnapshot> = emptyList(),
    val isBackingUp: Boolean = false,
    val backupMessage: String? = null
) {
    val pendingCount: Int get() = crdtLog.count { !it.synced }
    val latestHlc: String get() = crdtLog.maxByOrNull { it.hlc_timestamp }?.hlc_timestamp ?: "—"
}

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val repository: PharmaRepository,
    private val backupManager: BackupManager
) : ViewModel() {
    private val backupJob = MutableStateFlow<Pair<Boolean, String?>>(false to null)

    val state: StateFlow<SyncUiState> = combine(
        repository.crdtLog(), repository.backupConfig(), repository.backupHistory(), backupJob
    ) { crdt, config, history, job ->
        SyncUiState(
            crdtLog = crdt.sortedByDescending { it.hlc_timestamp },
            backupConfig = config,
            backupHistory = history.sortedByDescending { it.created_at },
            isBackingUp = job.first,
            backupMessage = job.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncUiState())

    init {
        viewModelScope.launch { repository.ensureSeeded() }
    }

    fun runBackup() {
        if (backupJob.value.first) return
        viewModelScope.launch {
            backupJob.value = true to "ব্যাকআপ তৈরি হচ্ছে..."
            runCatching { backupManager.createLocalSnapshot() }
                .onSuccess { snapshot ->
                    backupJob.value = false to "ব্যাকআপ সম্পন্ন হয়েছে: ${snapshot.filename} (${bn(snapshot.size_kb)} KB, AES-256-GCM এনক্রিপ্টেড, Downloads/PharmaPOS ফোল্ডারে সংরক্ষিত)"
                }
                .onFailure { e ->
                    backupJob.value = false to "ব্যাকআপ ব্যর্থ হয়েছে: ${e.message ?: "অজানা ত্রুটি"}"
                }
        }
    }
}

@Composable
fun SyncScreen(
    onOpenMobilePos: () -> Unit,
    onMessage: (String) -> Unit,
    viewModel: SyncViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InfoBanner(
            "অফলাইন-ফার্স্ট CRDT সিঙ্ক ইঞ্জিন — প্রতিটি ডেটা পরিবর্তন Hybrid Logical Clock (HLC) সময়চিহ্নসহ লোকাল CRDT লগে সংরক্ষিত হয়, যাতে ইন্টারনেট ছাড়াই কাজ করে এবং পরে নোডের মধ্যে একীভূত করা যায়।",
            BadgePalette(Indigo50, Indigo700)
        )

        val pending = state.pendingCount
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("মোট CRDT এন্ট্রি", bn(state.crdtLog.size), "লোকাল পরিবর্তনের লগ", Icons.Default.Refresh, BadgePalette(Navy50, Navy700), modifier = Modifier.weight(1f))
            MetricCard("সিঙ্ক বাকি (পেন্ডিং)", bn(pending), if (pending == 0) "সব লোকাল পরিবর্তন প্রস্তুত" else "রিমোট নোডে পাঠানো বাকি", Icons.Default.Refresh, BadgePalette(Rose50, Rose700), valueColor = if (pending == 0) Green700 else Rose700, modifier = Modifier.weight(1f))
        }

        // Local node card
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("সক্রিয় নোড", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Badge("এই ডিভাইস", BadgePalette(Green50, Green700))
                }
                KeyValueRow("নোড আইডি", "DESKTOP_MAIN")
                KeyValueRow("ডিভাইস", "Android ফোন / ট্যাব (লোকাল)")
                KeyValueRow("অবস্থা", "অফলাইন-প্রস্তুত (রুম ডেটাবেজ সক্রিয়)")
                KeyValueRow("সর্বশেষ পরিবর্তন (HLC)", state.latestHlc)
                Text(
                    "* মাল্টি-ডিভাইস LAN সিঙ্ক সার্ভার এই নেটিভ সংস্করণে নেই; CRDT লগ ভবিষ্যতের সিঙ্কের জন্য সব পরিবর্তন সংরক্ষণ করছে।",
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Backup card
        PharmaCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("লোকাল এনক্রিপ্টেড ব্যাকআপ", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Badge(if (state.backupConfig.encryption_enabled) "AES-256-GCM" else "এনক্রিপশন বন্ধ", if (state.backupConfig.encryption_enabled) BadgePalette(Green50, Green700) else BadgePalette(Slate100, Slate500))
                }
                KeyValueRow("শেষ ব্যাকআপ", state.backupConfig.last_backup_time.ifBlank { "এখনো হয়নি" })
                KeyValueRow("স্বয়ংক্রিয় ব্যাকআপ", "প্রতিদিন (WorkManager · রাত ১২:০০)")
                KeyValueRow("সংরক্ষণের স্থান", "ফোন স্টোরেজ + Downloads/PharmaPOS")
                if (state.backupMessage != null) {
                    InfoBanner(
                        state.backupMessage!!,
                        if (state.backupMessage!!.contains("ব্যর্থ")) BadgePalette(Rose50, Rose700) else BadgePalette(Green50, Green700)
                    )
                }
                AppButton(
                    text = if (state.isBackingUp) "ব্যাকআপ হচ্ছে..." else "এখনই ব্যাকআপ করুন",
                    onClick = { viewModel.runBackup() },
                    enabled = !state.isBackingUp,
                    icon = Icons.Default.Storage,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 46.dp
                )
            }
        }

        // Backup history
        if (state.backupHistory.isNotEmpty()) {
            PharmaCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ব্যাকআপ ইতিহাস", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    state.backupHistory.take(8).forEach { b ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.filename, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("${b.created_at} · ${bn(b.size_kb)} KB · ${b.storage_type}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Badge(b.status, BadgePalette(Green50, Green700))
                        }
                    }
                }
            }
        }

        AppButton(
            text = "মোবাইল বিক্রয় কাউন্টার খুলুন",
            onClick = onOpenMobilePos,
            icon = Icons.Default.Smartphone,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 46.dp
        )

        // CRDT log
        PharmaCard(contentPadding = PaddingValues(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CRDT পরিবর্তন ইতিহাস (সর্বশেষ ২০টি)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (state.crdtLog.isEmpty()) {
                    Text("এখনো কোনো পরিবর্তন লগ নেই। বিক্রয় করলে এখানে HLC এন্ট্রি যুক্ত হবে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.crdtLog.take(20).forEach { entry ->
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge("${entry.table_name} · ${entry.operation}", BadgePalette(Navy50, Navy700))
                            Spacer(Modifier.weight(1f))
                            Text(entry.hlc_timestamp, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                        }
                        Text("রেকর্ড: ${entry.record_id} · নোড: ${entry.node_id}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
