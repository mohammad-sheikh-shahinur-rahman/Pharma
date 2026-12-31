package com.itamadersomajinc.pharmapos.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.data.session.SessionStore
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.CashierClosing
import com.itamadersomajinc.pharmapos.domain.model.CustomerDue
import com.itamadersomajinc.pharmapos.domain.model.OnboardingSetupPayload
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.model.SaleTransaction
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RootUiState(
    val loading: Boolean = true,
    val setupCompleted: Boolean = false,
    val users: List<AppUser> = emptyList(),
    val currentUser: AppUser? = null,
    val profile: PharmacyProfile = PharmacyProfile(),
    val themeMode: String = "system",
    val toast: String? = null,
    val toastIsError: Boolean = false
)

@HiltViewModel
class RootViewModel @Inject constructor(
    private val repository: PharmaRepository,
    private val sessionStore: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(RootUiState())
    val state: StateFlow<RootUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val session = sessionStore.snapshot()
            val users = repository.users().first()
            val savedUser = users.firstOrNull { it.id == session.currentUserId }
            _state.value = RootUiState(
                loading = false,
                setupCompleted = session.setupCompleted,
                users = users,
                currentUser = savedUser,
                profile = repository.profile().first(),
                themeMode = session.themeMode
            )
            // Keep the session in sync when the database flag exists (for example after migration).
            if (!session.setupCompleted && repository.isSetupCompleted()) {
                sessionStore.setSetupCompleted(true)
                _state.value = _state.value.copy(setupCompleted = true)
            }
            launch {
                repository.users().collect { list ->
                    val cur = _state.value.currentUser
                    val updated = list.firstOrNull { it.id == cur?.id } ?: cur
                    _state.value = _state.value.copy(users = list, currentUser = updated)
                }
            }
            launch {
                repository.profile().collect { profile ->
                    _state.value = _state.value.copy(profile = profile)
                }
            }
            launch {
                sessionStore.state.collect { s ->
                    _state.value = _state.value.copy(themeMode = s.themeMode)
                }
            }
        }
    }

    fun completeOnboarding(payload: OnboardingSetupPayload) {
        viewModelScope.launch {
            val admin = repository.bootstrapFirstTimeSetup(payload)
            sessionStore.setCurrentUserId(admin.id)
            sessionStore.setSetupCompleted(true)
            _state.value = _state.value.copy(
                setupCompleted = true,
                currentUser = admin,
                toast = "অভিনন্দন! ${payload.pharmacy.pharmacy_name} এর প্রাথমিক সেটআপ ও সুপার এডমিন অ্যাকাউন্ট সক্রিয় হয়েছে।"
            )
        }
    }

    fun startDemoMode() {
        viewModelScope.launch {
            val (demoUser, _) = repository.ensureDemoMode()
            sessionStore.setCurrentUserId(demoUser.id)
            sessionStore.setSetupCompleted(true)
            _state.value = _state.value.copy(
                setupCompleted = true,
                currentUser = demoUser,
                toast = "ডেমো মোড চালু হয়েছে। সব মডিউল ডেমো ডেটা দিয়ে কাজ করছে।"
            )
        }
    }

    fun login(user: AppUser) {
        viewModelScope.launch {
            sessionStore.setCurrentUserId(user.id)
            _state.value = _state.value.copy(currentUser = user)
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionStore.setCurrentUserId(null)
            _state.value = _state.value.copy(currentUser = null)
        }
    }

    fun rerunOnboarding() {
        viewModelScope.launch {
            sessionStore.setSetupCompleted(false)
            _state.value = _state.value.copy(setupCompleted = false)
        }
    }

    fun switchUserRole(role: String) {
        viewModelScope.launch {
            val users = repository.users().first()
            val current = _state.value.currentUser
            val target = users.firstOrNull { it.role == role } ?: run {
                val fallback = (current ?: users.firstOrNull() ?: return@launch).copy(
                    role = role,
                    name = if (role == "SUPER_ADMIN") "ফার্মাসিস্ট সাব্বির হোসেন" else "ক্যাশিয়ার তানভীর আহমেদ"
                )
                repository.saveUser(fallback)
                fallback
            }
            sessionStore.setCurrentUserId(target.id)
            _state.value = _state.value.copy(currentUser = target)
        }
    }

    fun setTheme(mode: String) {
        viewModelScope.launch { sessionStore.setThemeMode(mode) }
    }

    fun showToast(text: String, isError: Boolean = false) {
        _state.value = _state.value.copy(toast = text, toastIsError = isError)
    }

    fun clearToast() {
        _state.value = _state.value.copy(toast = null)
    }
}

@Composable
fun PharmaPosRoot() {
    // The root composable is implemented in PharmaPosRootUi.kt to keep the navigation graph separate.
    PharmaPosRootUi()
}
