package com.itamadersomajinc.pharmapos.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itamadersomajinc.pharmapos.data.local.SeedData
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.ui.components.Badge
import com.itamadersomajinc.pharmapos.ui.components.ErrorBanner
import com.itamadersomajinc.pharmapos.ui.components.PharmaCard
import com.itamadersomajinc.pharmapos.ui.components.PharmacyLogo
import com.itamadersomajinc.pharmapos.ui.components.bn
import com.itamadersomajinc.pharmapos.ui.components.statusPalette
import com.itamadersomajinc.pharmapos.ui.theme.Green50
import com.itamadersomajinc.pharmapos.ui.theme.Green700
import com.itamadersomajinc.pharmapos.ui.theme.Indigo50
import com.itamadersomajinc.pharmapos.ui.theme.Indigo700
import com.itamadersomajinc.pharmapos.ui.theme.Navy700
import com.itamadersomajinc.pharmapos.ui.theme.Slate100
import com.itamadersomajinc.pharmapos.ui.theme.Slate400
import com.itamadersomajinc.pharmapos.ui.theme.Slate500
import com.itamadersomajinc.pharmapos.ui.theme.Slate900
import com.itamadersomajinc.pharmapos.ui.theme.White

@Composable
fun LoginScreen(
    users: List<AppUser>,
    profile: PharmacyProfile,
    onLogin: (AppUser) -> Unit,
    onRerunOnboarding: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onSelectUser = viewModel::selectUser,
        onEnteredChange = viewModel::updateEntered,
        onKey = { key ->
            when (key) {
                "C" -> viewModel.clear()
                "⌫" -> viewModel.backspace()
                else -> viewModel.appendDigit(key)
            }
        },
        onTogglePassword = viewModel::toggleShowPassword,
        onSubmit = { viewModel.submit()?.let(onLogin) },
        onRerunOnboarding = onRerunOnboarding
    )
}

@Composable
fun LoginContent(
    state: LoginUiState,
    onSelectUser: (AppUser) -> Unit,
    onEnteredChange: (String) -> Unit,
    onKey: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onRerunOnboarding: () -> Unit
) {
    val profile = state.profile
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
            PharmacyLogo(profile.logo_url, size = 60.dp, fallback = profile.pharmacy_name.take(1).ifEmpty { "ফ" })
            Spacer(Modifier.height(8.dp))
            Text("ফার্মাপিওএস", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text("Pharmacy • POS • Possibilities", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("১০০% অফলাইন সিস্টেম সচল", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
            }
        }
        Spacer(Modifier.height(14.dp))

        // Pharmacy card
        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PharmacyLogo(profile.logo_url, size = 38.dp, fallback = "ফ")
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile.pharmacy_name.ifBlank { "জনতা মডেল ফার্মেসি" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(profile.drug_license_no.ifBlank { "ড্রাগ লাইসেন্সকৃত" }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Badge("সংস্করণ ${bn(SeedData.APP_VERSION)}", statusPalette("navy"))
            }
        }
        Spacer(Modifier.height(12.dp))

        // Login card
        PharmaCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("কাউন্টার ও স্টাফ লগইন", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("লগইন করতে আপনার ব্যবহারকারী নির্বাচন করে ৪-সংখ্যার পিন দিন", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }

                if (state.error != null) {
                    ErrorBanner(state.error, Modifier.testTag("login_error"))
                }

                Text("ব্যবহারকারী নির্বাচন করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.users.forEach { u ->
                        val selected = state.selectedUser?.id == u.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                                .clickable { onSelectUser(u) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(30.dp).clip(CircleShape)
                                    .background(if (u.isSuperAdmin) Indigo700 else MaterialTheme.colorScheme.secondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (u.isSuperAdmin) "অ্যা" else "ক্যা", color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(u.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("@${u.username}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f), fontFamily = FontFamily.Monospace)
                            }
                            Badge(
                                if (u.isSuperAdmin) "সুপার এডমিন" else "ক্যাশিয়ার",
                                if (u.isSuperAdmin) com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Indigo50, Indigo700) else com.itamadersomajinc.pharmapos.ui.components.BadgePalette(Green50, Green700)
                            )
                        }
                    }
                }

                Column {
                    Text("৪-সংখ্যার কুইক পিন বা পাসওয়ার্ড", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = state.entered,
                        onValueChange = onEnteredChange,
                        modifier = Modifier.fillMaxWidth().testTag("login_pin_input"),
                        placeholder = { Text("পিন লিখুন (যেমন: 1234)", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontSize = 16.sp),
                        visualTransformation = if (state.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        trailingIcon = {
                            IconButton(onClick = onTogglePassword) {
                                Icon(if (state.showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "পিন দেখুন", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                // Touch keypad
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "⌫")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    keys.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { onKey(key) }
                                        .testTag("login_key_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(key, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                com.itamadersomajinc.pharmapos.ui.components.AppButton(
                    text = "সফটওয়্যারে প্রবেশ করুন",
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth().testTag("login_submit")
                )

                TextButton(onClick = onRerunOnboarding, modifier = Modifier.fillMaxWidth().testTag("login_rerun_onboarding")) {
                    Text("প্রথমবারের অনবোর্ডিং সেটআপ উইজার্ড পুনরায় দেখুন", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "IT Amadersomaj Inc দ্বারা তৈরিকৃত, পরিচালিত এবং স্বত্ত্ব নিয়ন্ত্রিত",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}
