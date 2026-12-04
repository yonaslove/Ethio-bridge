package et.ethiobridge.app.ui.screens.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.data.repository.ListingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BrowseUiState(
    val searchQuery: String = "",
    val selectedType: ListingType? = null,
    val isRemoteOnly: Boolean = false,
    val listings: List<Listing> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class BrowseViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    init {
        search()
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        search()
    }

    fun onTypeSelect(type: ListingType?) {
        _uiState.value = _uiState.value.copy(selectedType = type)
        search()
    }

    fun toggleRemoteOnly() {
        _uiState.value = _uiState.value.copy(isRemoteOnly = !_uiState.value.isRemoteOnly)
        search()
    }

    fun retry() = search()

    fun search() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val q = _uiState.value.searchQuery.ifBlank { null }
            val result = ListingRepository.getListings(type = _uiState.value.selectedType, query = q)

            result.onSuccess { rawListings ->
                val filtered = if (_uiState.value.isRemoteOnly) {
                    rawListings.filter { it.isRemote }
                } else {
                    rawListings
                }
                _uiState.value = _uiState.value.copy(listings = filtered, isLoading = false)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to fetch marketplace listings"
                )
            }
        }
    }
}
