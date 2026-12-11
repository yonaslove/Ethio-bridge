package et.ethiobridge.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.repository.AuthRepository
import et.ethiobridge.app.data.repository.TestPersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val emailOrUsername: String = "",
    val password: String = "",
    val fullName: String = "",
    val phoneNumber: String = "+251 9",
    val selectedRole: String = "PROVIDER", // SEEKER, PROVIDER, DUAL
    val rememberMe: Boolean = true,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val testPersonas: List<TestPersona> = AuthRepository.testPersonas

    fun onEmailChange(value: String) {
        _uiState.value = _uiState.value.copy(emailOrUsername = value)
    }

    fun onPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(password = value)
    }

    fun onFullNameChange(value: String) {
        _uiState.value = _uiState.value.copy(fullName = value)
    }

    fun onPhoneChange(value: String) {
        _uiState.value = _uiState.value.copy(phoneNumber = value)
    }

    fun onRoleChange(role: String) {
        _uiState.value = _uiState.value.copy(selectedRole = role)
    }

    fun onRememberMeChange(checked: Boolean) {
        _uiState.value = _uiState.value.copy(rememberMe = checked)
    }

    fun socialLogin(provider: String, email: String, fullName: String) {
        val cleanEmail = email.trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Validation Error: Please enter a valid $provider email.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
            val result = AuthRepository.socialLogin(provider, cleanEmail, fullName)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "$provider sign-in failed."
                )
            }
        }
    }

    fun sendForgotPassword(identifier: String) {
        if (identifier.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Validation Error: Enter your email to reset password.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
            val result = AuthRepository.forgotPassword(identifier)
            result.onSuccess { msg ->
                _uiState.value = _uiState.value.copy(isLoading = false, infoMessage = msg)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = err.message)
            }
        }
    }

    fun sendPhoneLoginOtp(phoneNumber: String) {
        if (phoneNumber.trim().length < 9) {
            _uiState.value = _uiState.value.copy(errorMessage = "Validation Error: Enter a valid Ethiopian phone number.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
            AuthRepository.sendLoginOtp(phoneNumber).onSuccess { msg ->
                _uiState.value = _uiState.value.copy(isLoading = false, infoMessage = msg)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = err.message)
            }
        }
    }

    fun loginWithPhoneOtp(phoneNumber: String, code: String) {
        if (code.trim().length < 4) {
            _uiState.value = _uiState.value.copy(errorMessage = "Validation Error: Enter the SMS OTP code.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
            AuthRepository.loginWithPhoneOtp(phoneNumber, code).onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = err.message)
            }
        }
    }

    fun login() {
        val email = _uiState.value.emailOrUsername.trim()
        if (email.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Validation Error: Email or username is required.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val password = _uiState.value.password.ifBlank { "password123" }
            val result = AuthRepository.login(email, password)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Authentication failed. Check credentials or backend status."
                )
            }
        }
    }

    fun quickLoginAs(personaId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = AuthRepository.quickLoginAs(personaId)
            result.onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Quick login failed"
                )
            }
        }
    }

    fun register() {
        val s = _uiState.value
        val email = s.emailOrUsername.trim()
        val fullName = s.fullName.trim()
        val phone = s.phoneNumber.trim()

        val validationError = when {
            fullName.isBlank() -> "Validation Error: Full name is required."
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                "Validation Error: Please enter a valid email address (e.g. name@gmail.com)."
            s.password.length < 6 -> "Validation Error: Password must be at least 6 characters."
            phone.replace(" ", "").length < 9 ->
                "Validation Error: Enter a valid phone number (e.g. +251 912345678)."
            else -> null
        }
        if (validationError != null) {
            _uiState.value = s.copy(errorMessage = validationError)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = AuthRepository.register(
                email = email,
                fullName = fullName,
                password = s.password,
                phoneNumber = phone,
                role = s.selectedRole
            )
            result.onSuccess {
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Registration failed. Please try again."
                )
            }
        }
    }
}
