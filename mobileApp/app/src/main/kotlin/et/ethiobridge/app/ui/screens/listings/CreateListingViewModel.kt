package et.ethiobridge.app.ui.screens.listings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import et.ethiobridge.app.data.api.RetrofitClient
import et.ethiobridge.app.data.local.MySqlConfig
import et.ethiobridge.app.data.model.Listing
import et.ethiobridge.app.data.model.ListingSkill
import et.ethiobridge.app.data.model.ListingType
import et.ethiobridge.app.data.model.ReferenceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class CreateListingUiState(
    val title: String = "",
    val description: String = "",
    val listingType: ListingType = ListingType.JOB,
    val selectedCategory: ReferenceItem? = null,
    val selectedLocation: ReferenceItem? = null,
    val workArrangement: String = "On-Site Only",
    val availability: String = "Full Time (40h/wk)",
    val experienceLevel: String = "Mid-Level (3-4 yrs)",
    val categories: List<ReferenceItem> = defaultCategories,
    val locations: List<ReferenceItem> = defaultLocations,
    val availableSkills: List<ReferenceItem> = defaultSkills,
    val addedSkills: List<ListingSkill> = emptyList(),
    val budgetMin: String = "",
    val budgetMax: String = "",
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
) {
    companion object {
        val defaultCategories = listOf(
            ReferenceItem(1, "Software & IT"),
            ReferenceItem(2, "Design & Creative"),
            ReferenceItem(3, "Electrical & Solar"),
            ReferenceItem(4, "Engineering & Construction"),
            ReferenceItem(5, "Business & Finance")
        )
        val defaultLocations = listOf(
            ReferenceItem(1, "Addis Ababa (Bole)"),
            ReferenceItem(2, "Addis Ababa (Kazanchis)"),
            ReferenceItem(3, "Adama"),
            ReferenceItem(4, "Hawassa"),
            ReferenceItem(5, "Bahir Dar"),
            ReferenceItem(6, "Mekelle"),
            ReferenceItem(7, "Remote (Ethiopia)")
        )
        val defaultSkills = listOf(
            ReferenceItem(1, "Java"),
            ReferenceItem(2, "Spring Boot"),
            ReferenceItem(3, "PostgreSQL"),
            ReferenceItem(4, "Kotlin"),
            ReferenceItem(5, "Angular"),
            ReferenceItem(6, "TypeScript"),
            ReferenceItem(7, "Solar Installation"),
            ReferenceItem(8, "Electrical Wiring")
        )
    }
}

class CreateListingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CreateListingUiState())
    val uiState: StateFlow<CreateListingUiState> = _uiState.asStateFlow()

    init {
        loadReferenceData()
    }

    private fun loadReferenceData() {
        viewModelScope.launch {
            val cats = try { RetrofitClient.apiService.getCategories().ifEmpty { CreateListingUiState.defaultCategories } }
            catch (_: Exception) { CreateListingUiState.defaultCategories }
            val locs = try { RetrofitClient.apiService.getLocations().ifEmpty { CreateListingUiState.defaultLocations } }
            catch (_: Exception) { CreateListingUiState.defaultLocations }
            val skills = try { RetrofitClient.apiService.getSkills().ifEmpty { CreateListingUiState.defaultSkills } }
            catch (_: Exception) { CreateListingUiState.defaultSkills }

            _uiState.value = _uiState.value.copy(
                categories = cats,
                locations = locs,
                availableSkills = skills,
                selectedLocation = _uiState.value.selectedLocation ?: locs.firstOrNull()
            )
        }
    }

    fun onTitleChange(v: String) { _uiState.value = _uiState.value.copy(title = v) }
    fun onDescChange(v: String) { _uiState.value = _uiState.value.copy(description = v) }
    fun onTypeChange(t: ListingType) { _uiState.value = _uiState.value.copy(listingType = t) }
    fun onCategorySelect(c: ReferenceItem) { _uiState.value = _uiState.value.copy(selectedCategory = c) }
    fun onLocationSelect(l: ReferenceItem) { _uiState.value = _uiState.value.copy(selectedLocation = l) }
    fun onWorkArrangementChange(v: String) { _uiState.value = _uiState.value.copy(workArrangement = v) }
    fun onAvailabilityChange(v: String) { _uiState.value = _uiState.value.copy(availability = v) }
    fun onExperienceChange(v: String) { _uiState.value = _uiState.value.copy(experienceLevel = v) }
    fun onBudgetMinChange(v: String) { _uiState.value = _uiState.value.copy(budgetMin = v) }
    fun onBudgetMaxChange(v: String) { _uiState.value = _uiState.value.copy(budgetMax = v) }

    fun addSkill(skill: ReferenceItem, requirement: String) {
        val current = _uiState.value.addedSkills
        if (current.any { it.skillName.equals(skill.name, ignoreCase = true) }) return
        val newSkill = ListingSkill(
            skillId = skill.id.toInt(),
            skillName = skill.name,
            requirement = requirement.uppercase(),
            weight = if (requirement.equals("REQUIRED", ignoreCase = true)) 1.0 else 0.6
        )
        _uiState.value = _uiState.value.copy(addedSkills = current + newSkill)
    }

    fun removeSkill(skillName: String) {
        _uiState.value = _uiState.value.copy(
            addedSkills = _uiState.value.addedSkills.filterNot { it.skillName == skillName }
        )
    }

    fun submit(publishImmediately: Boolean = true) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.title.isBlank() || state.description.isBlank()) {
                _uiState.value = state.copy(errorMessage = "Job title and description are required.")
                return@launch
            }

            _uiState.value = state.copy(isLoading = true, errorMessage = null)
            val isRemote = state.workArrangement.contains("Remote", ignoreCase = true) ||
                state.workArrangement.contains("Hybrid", ignoreCase = true)
            val availCode = when {
                state.availability.startsWith("Part") -> "PART_TIME"
                state.availability.startsWith("Contract") -> "PROJECT_BASED"
                else -> "FULL_TIME"
            }
            val seniorityCode = when {
                state.experienceLevel.startsWith("Entry") -> "ENTRY"
                state.experienceLevel.startsWith("Senior") -> "SENIOR"
                else -> "MID"
            }

            val payload = Listing(
                id = UUID.randomUUID().toString(),
                title = state.title.trim(),
                description = state.description.trim(),
                listingType = state.listingType,
                serviceCategoryId = state.selectedCategory?.id?.toInt(),
                serviceCategoryName = state.selectedCategory?.name,
                locationId = state.selectedLocation?.id?.toInt(),
                locationName = state.selectedLocation?.name ?: "Addis Ababa",
                isRemote = isRemote,
                budgetMin = state.budgetMin.toDoubleOrNull(),
                budgetMax = state.budgetMax.toDoubleOrNull(),
                availabilityRequired = availCode,
                seniority = seniorityCode,
                status = if (publishImmediately) "OPEN" else "DRAFT",
                skills = state.addedSkills
            )

            try {
                val created = RetrofitClient.apiService.createListing(payload)
                if (publishImmediately) {
                    try { RetrofitClient.apiService.publishListing(created.id) } catch (_: Exception) {}
                }
                try { MySqlConfig.localDatabase?.saveListings(listOf(created)) } catch (_: Exception) {}
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            } catch (e: Exception) {
                if (e is java.io.IOException) {
                    try { MySqlConfig.localDatabase?.saveListings(listOf(payload)) } catch (_: Exception) {}
                    _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to post listing"
                    )
                }
            }
        }
    }
}
