package et.ethiobridge.app.ui.screens.listings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingSkill
import et.ethiobridge.app.data.model.ListingType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class CreateListingUiState(
    val title: String = "",
    val description: String = "",
    val listingType: ListingType = ListingType.JOB,
    val isRemote: Boolean = false,
    val budgetMin: String = "",
    val budgetMax: String = "",
    val skillsInput: String = "Java, Spring Boot, PostgreSQL",
    val locationName: String = "Addis Ababa",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

class CreateListingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CreateListingUiState())
    val uiState: StateFlow<CreateListingUiState> = _uiState.asStateFlow()

    fun onTitleChange(v: String) { _uiState.value = _uiState.value.copy(title = v) }
    fun onDescChange(v: String) { _uiState.value = _uiState.value.copy(description = v) }
    fun onTypeChange(t: ListingType) { _uiState.value = _uiState.value.copy(listingType = t) }
    fun onRemoteToggle() { _uiState.value = _uiState.value.copy(isRemote = !_uiState.value.isRemote) }
    fun onBudgetMaxChange(v: String) { _uiState.value = _uiState.value.copy(budgetMax = v) }
    fun onSkillsChange(v: String) { _uiState.value = _uiState.value.copy(skillsInput = v) }

    fun submit() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.title.isBlank() || state.description.isBlank()) {
                _uiState.value = state.copy(errorMessage = "Title and description are required")
                return@launch
            }

            _uiState.value = state.copy(isLoading = true, errorMessage = null)
            try {
                val parsedSkills = state.skillsInput.split(",").mapIndexed { idx, s ->
                    ListingSkill(
                        skillId = idx + 1,
                        skillName = s.trim(),
                        requirement = "REQUIRED",
                        weight = 1.0
                    )
                }

                val payload = Listing(
                    id = UUID.randomUUID().toString(),
                    title = state.title,
                    description = state.description,
                    listingType = state.listingType,
                    isRemote = state.isRemote,
                    budgetMax = state.budgetMax.toDoubleOrNull(),
                    locationName = state.locationName,
                    skills = parsedSkills
                )

                RetrofitClient.apiService.createListing(payload)
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to post listing to backend API"
                )
            }
        }
    }
}
