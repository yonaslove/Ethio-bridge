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
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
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

    fun login() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val password = _uiState.value.password.ifBlank { "password123" }
            val result = AuthRepository.login(_uiState.value.emailOrUsername, password)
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
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val s = _uiState.value
            val result = AuthRepository.register(
                email = s.emailOrUsername,
                fullName = s.fullName,
                password = s.password,
                phoneNumber = s.phoneNumber,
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
