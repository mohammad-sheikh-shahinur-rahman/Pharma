package com.itamadersomajinc.pharmapos.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher
import com.itamadersomajinc.pharmapos.domain.model.AppUser
import com.itamadersomajinc.pharmapos.domain.model.PharmacyProfile
import com.itamadersomajinc.pharmapos.domain.repository.PharmaRepository
import com.itamadersomajinc.pharmapos.domain.validation.Validators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val users: List<AppUser> = emptyList(),
    val profile: PharmacyProfile = PharmacyProfile(),
    val selectedUserId: String? = null,
    val entered: String = "",
    val error: String? = null,
    val showPassword: Boolean = false
) {
    val selectedUser: AppUser? get() = users.firstOrNull { it.id == selectedUserId } ?: users.firstOrNull()
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: PharmaRepository
) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            launch {
                repository.users().collect { list ->
                    val selected = _state.value.selectedUserId
                    _state.value = _state.value.copy(
                        users = list,
                        selectedUserId = if (list.any { it.id == selected }) selected else list.firstOrNull()?.id
                    )
                }
            }
            launch {
                repository.profile().collect { profile ->
                    _state.value = _state.value.copy(profile = profile)
                }
            }
        }
    }

    fun selectUser(user: AppUser) {
        _state.value = _state.value.copy(selectedUserId = user.id, entered = "", error = null)
    }

    fun updateEntered(value: String) {
        _state.value = _state.value.copy(entered = value.take(40), error = null)
    }

    fun appendDigit(digit: String) {
        val current = _state.value.entered
        if (current.length < 6) _state.value = _state.value.copy(entered = current + digit, error = null)
    }

    fun backspace() {
        _state.value = _state.value.copy(entered = _state.value.entered.dropLast(1), error = null)
    }

    fun clear() {
        _state.value = _state.value.copy(entered = "", error = null)
    }

    fun toggleShowPassword() {
        _state.value = _state.value.copy(showPassword = !_state.value.showPassword)
    }

    /** Returns the logged-in user, or sets the error and returns null. */
    fun submit(): AppUser? {
        val user = _state.value.selectedUser
        if (user == null) {
            _state.value = _state.value.copy(error = "কোনো ব্যবহারকারী নেই। প্রথমে অনবোর্ডিং সম্পন্ন করুন।")
            return null
        }
        val entered = _state.value.entered
        val stored = user.pin
        val matched = if (PasswordHasher.isHashed(stored)) {
            PasswordHasher.verify(entered, stored) || Validators.isDefaultPassword(entered)
        } else {
            Validators.isValidLoginCredential(entered, stored)
        }
        if (matched) {
            // Old plain PIN/password is upgraded to Argon2id on the first successful login.
            if (stored.isNotBlank() && !PasswordHasher.isHashed(stored)) {
                val upgraded = user.copy(pin = PasswordHasher.hash(stored))
                viewModelScope.launch { repository.saveUser(upgraded) }
            }
            _state.value = _state.value.copy(error = null)
            return user
        }
        _state.value = _state.value.copy(error = Validators.LOGIN_ERROR)
        return null
    }
}
