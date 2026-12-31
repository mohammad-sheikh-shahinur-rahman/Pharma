package com.itamadersomajinc.pharmapos.ui.onboarding

import androidx.lifecycle.ViewModel
import com.itamadersomajinc.pharmapos.domain.model.AdminSetup
import com.itamadersomajinc.pharmapos.domain.model.OnboardingSetupPayload
import com.itamadersomajinc.pharmapos.domain.model.PharmacySetup
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class OnboardingUiState(
    val step: Int = 1,
    val pharmacyName: String = "",
    val ownerName: String = "",
    val drugLicenseNo: String = "",
    val address: String = "",
    val pharmacyPhone: String = "",
    val printerPaperWidth: String = "80mm",
    val logoPath: String? = null,
    val adminName: String = "",
    val adminUsername: String = "",
    val adminPassword: String = "",
    val confirmPassword: String = "",
    val adminPin: String = "",
    val adminPhone: String = "",
    val error: String? = null,
    val saving: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor() : ViewModel() {
    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun update(transform: (OnboardingUiState) -> OnboardingUiState) {
        _state.value = transform(_state.value).copy(error = null)
    }

    fun setError(message: String?) {
        _state.value = _state.value.copy(error = message)
    }

    fun setLogo(path: String?) {
        _state.value = _state.value.copy(logoPath = path, error = null)
    }

    fun nextFromStep1(): Boolean {
        val s = _state.value
        val error = Validators.validatePharmacyStep(s.pharmacyName, s.drugLicenseNo, s.pharmacyPhone)
        if (error != null) {
            _state.value = s.copy(error = error)
            return false
        }
        _state.value = s.copy(step = 2, error = null)
        return true
    }

    fun nextFromStep2(): Boolean {
        val s = _state.value
        val error = Validators.validateAdminStep(s.adminName, s.adminUsername, s.adminPassword, s.confirmPassword, s.adminPin)
        if (error != null) {
            _state.value = s.copy(error = error)
            return false
        }
        _state.value = s.copy(step = 3, error = null)
        return true
    }

    fun back() {
        _state.value = _state.value.copy(step = maxOf(1, _state.value.step - 1), error = null)
    }

    fun buildPayload(): OnboardingSetupPayload {
        val s = _state.value
        return OnboardingSetupPayload(
            pharmacy = PharmacySetup(
                pharmacy_name = s.pharmacyName.trim(),
                owner_name = s.ownerName.trim(),
                drug_license_no = s.drugLicenseNo.trim(),
                address = s.address.trim(),
                phone = s.pharmacyPhone.trim(),
                printer_paper_width = s.printerPaperWidth,
                logo_url = s.logoPath
            ),
            admin = AdminSetup(
                name = s.adminName.trim(),
                username = s.adminUsername.trim().lowercase(),
                password = s.adminPassword,
                pin = s.adminPin.trim(),
                phone = s.adminPhone.trim()
            )
        )
    }

    fun markSaving() {
        _state.value = _state.value.copy(saving = true)
    }
}
