package et.ethiobridge.app.ui.screens.listings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.Application
import et.ethiobridge.app.data.model.ApplyRequest
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.repository.AuthRepository
import et.ethiobridge.app.data.repository.ListingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ListingDetailUiState(
    val listing: Listing? = null,
    val isLoading: Boolean = false,
    val isApplying: Boolean = false,
    val applySuccess: Boolean = false,
    val errorMessage: String? = null,
    val isOwner: Boolean = false
)

class ListingDetailViewModel(private val listingId: String) : ViewModel() {
    private val _uiState = MutableStateFlow(ListingDetailUiState(isLoading = true))
    val uiState: StateFlow<ListingDetailUiState> = _uiState.asStateFlow()

    init {
        loadListing()
    }

    fun loadListing() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = ListingRepository.getListingDetail(listingId)
            result.onSuccess { item ->
                val currentUserId = AuthRepository.currentUser.value?.userId
                val owner = currentUserId != null && currentUserId == item.ownerUserId
                _uiState.value = _uiState.value.copy(
                    listing = item,
                    isLoading = false,
                    isOwner = owner
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to load listing"
                )
            }
        }
    }

    fun apply(coverNote: String, proposedRate: Double?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isApplying = true, errorMessage = null)
            try {
                RetrofitClient.apiService.applyToListing(
                    listingId,
                    ApplyRequest(coverNote = coverNote, proposedRate = proposedRate)
                )
                _uiState.value = _uiState.value.copy(isApplying = false, applySuccess = true)
            } catch (e: Exception) {
                if (e is java.io.IOException || listingId.startsWith("demo-")) {
                    val user = AuthRepository.currentUser.value
                    val localApp = Application(
                        id = "app-${System.currentTimeMillis()}",
                        listingId = listingId,
                        listingTitle = _uiState.value.listing?.title ?: "Opportunity",
                        applicantName = user?.fullName ?: "EthioBridge Applicant",
                        coverNote = coverNote,
                        proposedRate = proposedRate,
                        status = "SUBMITTED",
                        createdAt = "Just now"
                    )
                    try { MySqlConfig.localDatabase?.saveApplications(listOf(localApp)) } catch (_: Exception) {}
                    _uiState.value = _uiState.value.copy(isApplying = false, applySuccess = true)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isApplying = false,
                        errorMessage = e.message ?: "Failed to submit application"
                    )
                }
            }
        }
    }
}
