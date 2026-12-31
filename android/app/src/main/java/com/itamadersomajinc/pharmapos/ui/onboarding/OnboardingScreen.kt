package com.itamadersomajinc.pharmapos.ui.onboarding

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.domain.model.OnboardingSetupPayload
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import com.itamadersomajinc.pharmapos.ui.components.AppButton
import com.itamadersomajinc.pharmapos.ui.components.AppTextField
import com.itamadersomajinc.pharmapos.ui.components.ErrorBanner
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.PharmacyLogo
import com.itamadersomajinc.pharmapos.ui.components.SelectChip
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.theme.Green600
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import java.io.File

@Composable
fun OnboardingScreen(
    onCompleteSetup: (OnboardingSetupPayload) -> Unit,
    onSkipToDemo: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val result = saveLogoFromUri(context, uri)
        if (result.error != null) viewModel.setError(result.error) else viewModel.setLogo(result.path)
    }

    OnboardingContent(
        state = state,
        onStateChange = viewModel::update,
        onPickLogo = { logoPicker.launch("image/*") },
        onRemoveLogo = { viewModel.setLogo(null) },
        onNext = { if (state.step == 1) viewModel.nextFromStep1() else viewModel.nextFromStep2() },
        onBack = viewModel::back,
        onFinish = {
            viewModel.markSaving()
            onCompleteSetup(viewModel.buildPayload())
        },
        onSkipToDemo = onSkipToDemo
    )
}

private data class LogoResult(val path: String? = null, val error: String? = null)

private fun saveLogoFromUri(context: Context, uri: Uri): LogoResult {
    return try {
        val mime = context.contentResolver.getType(uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(2 * 1024 * 1024 + 1)
            var total = 0
            while (true) {
                val read = input.read(buffer, total, buffer.size - total)
                if (read <= 0) break
                total += read
                if (total >= buffer.size) break
            }
            buffer.copyOf(total)
        } ?: return LogoResult(error = "ছবি আপলোড করতে ব্যর্থ হয়েছে। পুনরায় চেষ্টা করুন।")
        val error = Validators.validateLogo(bytes.size.toLong(), mime)
        if (error != null) return LogoResult(error = error)
        val dir = File(context.filesDir, "logos").apply { mkdirs() }
        val ext = when {
            mime?.contains("png") == true -> "png"
            mime?.contains("webp") == true -> "webp"
            else -> "jpg"
        }
        val file = File(dir, "pharmacy_logo.$ext")
        file.writeBytes(bytes)
        LogoResult(path = file.absolutePath)
    } catch (_: Exception) {
        LogoResult(error = "ছবি আপলোড করতে ব্যর্থ হয়েছে। পুনরায় চেষ্টা করুন।")
    }
}

@Composable
fun OnboardingContent(
    state: OnboardingUiState,
    onStateChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit,
    onPickLogo: () -> Unit,
    onRemoveLogo: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onSkipToDemo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        // Brand header
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) { Text("ফ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp) }
            Spacer(Modifier.height(8.dp))
            Text("ফার্মাপিওএস", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text(
                "Pharmacy • POS • Possibilities · প্রাথমিক অনবোর্ডিং নির্দেশিকা",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(16.dp))

        // Step indicator
        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StepBadge(1, "ফার্মেসির তথ্য", state.step, Modifier.weight(1f))
                StepBadge(2, "সুপার এডমিন", state.step, Modifier.weight(1f))
                StepBadge(3, "চালু করুন", state.step, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(12.dp))

        if (state.error != null) {
            ErrorBanner(state.error, Modifier.testTag("onboarding_error"))
            Spacer(Modifier.height(12.dp))
        }

        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            when (state.step) {
                1 -> Step1Content(state, onStateChange, onPickLogo, onRemoveLogo, onSkipToDemo, onNext)
                2 -> Step2Content(state, onStateChange, onBack, onNext)
                else -> Step3Content(state, onBack, onFinish)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "IT Amadersomaj Inc দ্বারা তৈরিকৃত, পরিচালিত এবং স্বত্ত্ব নিয়ন্ত্রিত",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StepBadge(step: Int, label: String, current: Int, modifier: Modifier = Modifier) {
    val done = current > step
    val active = current == step
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    active -> if (step == 3) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                    done -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    else -> Color.Transparent
                }
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (done) {
            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
        } else {
            Box(
                modifier = Modifier.size(18.dp).clip(CircleShape)
                    .background(if (active) (if (step == 3) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(bn(step), fontSize = 10.sp, color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active || done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun Step1Content(
    state: OnboardingUiState,
    onStateChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit,
    onPickLogo: () -> Unit,
    onRemoveLogo: () -> Unit,
    onSkipToDemo: () -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
                Text("ফার্মেসির বিবরণ ও লোগো", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("এই তথ্য ইনভয়েস, হেডার ও প্রতিবেদনে দেখাবে", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ফার্মেসির লোগো (ঐচ্ছিক কিন্তু সুপারিশকৃত)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.logoPath != null) {
                    PharmacyLogo(state.logoPath, size = 68.dp)
                } else {
                    Box(
                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppButton(
                        text = if (state.logoPath != null) "লোগো পরিবর্তন করুন" else "লোগো আপলোড করুন",
                        onClick = onPickLogo,
                        icon = Icons.Default.Upload,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 42.dp
                    )
                    if (state.logoPath != null) {
                        TextButton(onClick = onRemoveLogo) { Text("মুছুন", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Text("পিএনজি, জেপিজি বা ওয়েবপি ফরম্যাট (সর্বোচ্চ ২ মেগাবাইট)।", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        AppTextField(state.pharmacyName, { v -> onStateChange { it.copy(pharmacyName = v) } }, "ফার্মেসির নাম", placeholder = "যেমন: জনতা মডেল ফার্মেসি", required = true)
        AppTextField(state.ownerName, { v -> onStateChange { it.copy(ownerName = v) } }, "মালিক / ফার্মাসিস্টের নাম", placeholder = "মালিকের নাম")
        AppTextField(state.drugLicenseNo, { v -> onStateChange { it.copy(drugLicenseNo = v) } }, "ড্রাগ লাইসেন্স নং", placeholder = "যেমন: DL-DHK-2026-8819", required = true)
        AppTextField(state.address, { v -> onStateChange { it.copy(address = v) } }, "ফার্মেসির ঠিকানা", placeholder = "যেমন: দোকান #৪, ধানমন্ডি, ঢাকা")
        AppTextField(state.pharmacyPhone, { v -> onStateChange { it.copy(pharmacyPhone = v) } }, "যোগাযোগের মোবাইল", placeholder = "০১৭১১-২২৩৩৪৪", keyboardType = KeyboardType.Phone, required = true)

        Column {
            Text("থার্মাল প্রিন্টার সাইজ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip("৮০ মিমি (স্ট্যান্ডার্ড)", state.printerPaperWidth == "80mm", { onStateChange { it.copy(printerPaperWidth = "80mm") } })
                SelectChip("৫৮ মিমি (মিনি)", state.printerPaperWidth == "58mm", { onStateChange { it.copy(printerPaperWidth = "58mm") } })
            }
        }

        TextButton(onClick = onSkipToDemo, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("ডেমো ডেটায় যান", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
        }
        AppButton("পরবর্তী ধাপ", onNext, icon = Icons.AutoMirrored.Filled.ArrowForward, modifier = Modifier.fillMaxWidth().testTag("onboarding_next"))
    }
}

@Composable
private fun Step2Content(
    state: OnboardingUiState,
    onStateChange: ((OnboardingUiState) -> OnboardingUiState) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
                Text("সুপার এডমিন অ্যাকাউন্ট তৈরি", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("মালিক বা প্রধান ফার্মাসিস্টের অ্যাকাউন্ট", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        AppTextField(state.adminName, { v -> onStateChange { it.copy(adminName = v) } }, "সম্পূর্ণ নাম", placeholder = "ফার্মাসিস্টের পুরো নাম", required = true)
        AppTextField(state.adminUsername, { v -> onStateChange { it.copy(adminUsername = v) } }, "লগইন ইউজারনেম", placeholder = "যেমন: admin", required = true)
        AppTextField(state.adminPhone, { v -> onStateChange { it.copy(adminPhone = v) } }, "মোবাইল নম্বর", placeholder = "০১৭১১-২২৩৩৪৪", keyboardType = KeyboardType.Phone)
        AppTextField(
            state.adminPassword, { v -> onStateChange { it.copy(adminPassword = v) } }, "লগইন পাসওয়ার্ড",
            placeholder = "কমপক্ষে ৬ অক্ষর", required = true,
            visualTransformation = PasswordVisualTransformation(), keyboardType = KeyboardType.Password
        )
        AppTextField(
            state.confirmPassword, { v -> onStateChange { it.copy(confirmPassword = v) } }, "পাসওয়ার্ড নিশ্চিত করুন",
            placeholder = "পুনরায় পাসওয়ার্ড লিখুন", required = true,
            visualTransformation = PasswordVisualTransformation(), keyboardType = KeyboardType.Password
        )
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp)
        ) {
            Text("ক্যাশ কাউন্টার ৪-সংখ্যার দ্রুত পিন (Quick PIN) *", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("ক্যাশ কাউন্টারে দ্রুত আনলক করতে এই ৪-সংখ্যার পিনটি ব্যবহৃত হবে", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            AppTextField(
                state.adminPin, { v -> onStateChange { it.copy(adminPin = v.filter { c -> c.isDigit() }.take(4)) } },
                "কুইক পিন", placeholder = "1234", keyboardType = KeyboardType.NumberPassword, required = true
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton("পূর্ববর্তী", onBack, icon = Icons.AutoMirrored.Filled.ArrowBack, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            AppButton("নিশ্চিতকরণ ধাপ", onNext, icon = Icons.AutoMirrored.Filled.ArrowForward, modifier = Modifier.weight(1f).testTag("onboarding_next"))
        }
    }
}

@Composable
private fun Step3Content(state: OnboardingUiState, onBack: () -> Unit, onFinish: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(com.itamadersomajinc.pharmapos.ui.theme.Green100), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
        }
        Text("সেটআপ সফলভাবে সম্পন্ন হয়েছে!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(
            "আপনার ফার্মেসি প্রোফাইল, লোগো এবং সুপার এডমিন অ্যাকাউন্ট নিরাপদ স্থানীয় ডেটাবেজে সংরক্ষিত হয়েছে।",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp)) {
            SummaryRow("ফার্মেসির নাম", state.pharmacyName)
            SummaryRow("ড্রাগ লাইসেন্স নং", state.drugLicenseNo)
            SummaryRow("সুপার এডমিন", "${state.adminName} (@${state.adminUsername})")
            SummaryRow("নিরাপত্তা স্তর", "লোকাল ডেটাবেজ সুরক্ষিত")
            SummaryRow("ডেটাবেজ স্টোরেজ", "১০০% অফলাইন লোকাল Room SQLite সচল")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton("তথ্য সংশোধন", onBack, icon = Icons.AutoMirrored.Filled.ArrowBack, containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            AppButton(if (state.saving) "সংরক্ষিত হচ্ছে..." else "সফটওয়্যার চালু করুন", onFinish, enabled = !state.saving, modifier = Modifier.weight(1f).testTag("onboarding_finish"))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}
