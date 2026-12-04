package et.ethiobridge.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.data.model.User
import et.ethiobridge.app.data.repository.AuthRepository
import et.ethiobridge.app.data.repository.ListingRepository
import et.ethiobridge.app.data.repository.TestPersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val currentUser: User? = null,
    val selectedPillar: ListingType? = null,
    val listings: List<Listing> = emptyList(),
    val recommendedListings: List<Listing> = emptyList(),
    val isShowingRecommended: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val testPersonas: List<TestPersona> = AuthRepository.testPersonas

    init {
        viewModelScope.launch {
            AuthRepository.currentUser.collect { user ->
                _uiState.value = _uiState.value.copy(currentUser = user)
                if (user != null) {
                    loadRecommendations()
                }
            }
        }
        loadListings()
    }

    fun selectPillar(pillar: ListingType?) {
        _uiState.value = _uiState.value.copy(selectedPillar = pillar, isShowingRecommended = false)
        loadListings()
    }

    fun showRecommended() {
        _uiState.value = _uiState.value.copy(isShowingRecommended = true, selectedPillar = null)
        if (_uiState.value.recommendedListings.isEmpty()) {
            loadRecommendations()
        }
    }

    fun quickLogin(personaId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = AuthRepository.quickLoginAs(personaId)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = result.exceptionOrNull()?.message
            )
            loadRecommendations()
        }
    }

    fun logout() {
        AuthRepository.logout()
        _uiState.value = _uiState.value.copy(recommendedListings = emptyList(), isShowingRecommended = false)
    }

    fun loadListings() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = ListingRepository.getListings(type = _uiState.value.selectedPillar)
            result.onSuccess { list ->
                _uiState.value = _uiState.value.copy(listings = list, isLoading = false)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to load listings from Spring Boot API"
                )
            }
        }
    }

    fun loadRecommendations() {
        viewModelScope.launch {
            val result = ListingRepository.getRecommendedListings(method = "ai")
            result.onSuccess { recs ->
                _uiState.value = _uiState.value.copy(recommendedListings = recs)
            }
        }
    }

    fun retry() {
        if (_uiState.value.isShowingRecommended) {
            loadRecommendations()
        } else {
            loadListings()
        }
    }
}
